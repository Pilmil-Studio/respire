package fr.respire.app

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import fr.respire.app.ui.PauseScreen
import fr.respire.app.ui.PauseUi
import fr.respire.app.ui.RespireTheme
import fr.respire.app.ui.hourLabel

/**
 * Écran de pause : respiration guidée + question d'intention + compte à rebours.
 * « Fermer » est disponible tout de suite, « Ouvrir » seulement à la fin de l'attente.
 * Si le quota du jour est atteint, seule la fermeture est possible.
 */
class PauseActivity : ComponentActivity() {

    private lateinit var prefs: Prefs
    private var pkg: String = ""
    private var decided = false
    private var blocked = false
    private var usage = UsageSessions.Summary()

    private val countdown = mutableStateOf(PauseCountdownState(0))
    private var baseElapsedMs = 0L
    private var resumeRealtimeMs = 0L
    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            if (resumeRealtimeMs > 0L) {
                val delta = (SystemClock.elapsedRealtime() - resumeRealtimeMs).coerceAtLeast(0L)
                val next = countdown.value.withElapsed(baseElapsedMs + delta)
                countdown.value = next
                if (next.remainingSeconds > 0) handler.postDelayed(this, TICK_MS)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        val target = intent.getStringExtra(EXTRA_PKG)
        if (target == null) {
            finish()
            return
        }
        pkg = target
        val mode = intent.getStringExtra(EXTRA_MODE) ?: MODE_OPEN
        usage = UsageSessions.Summary(
            usedMs = intent.getLongExtra(EXTRA_USED_MS, 0L),
            opens = intent.getIntExtra(EXTRA_OPENS, 0),
        )
        prefs = Prefs(this)

        var label = pkg
        var icon: ImageBitmap? = null
        try {
            val ai = packageManager.getApplicationInfo(pkg, 0)
            label = packageManager.getApplicationLabel(ai).toString()
            icon = packageManager.getApplicationIcon(ai).toBitmap(96, 96).asImageBitmap()
        } catch (e: PackageManager.NameNotFoundException) {
            // Appli désinstallée entre-temps : on garde le nom du paquet.
        }

        val now = System.currentTimeMillis()
        val reason = prefs.blockReason(pkg, now)
        blocked = reason != Prefs.Block.NONE
        val riskStart = prefs.riskWindowStart(now)
        val freshInitialSeconds = when {
            blocked -> 0
            mode == MODE_SESSION_END -> Rules.continueDelay(prefs.baseDelay, riskStart != null)
            else -> prefs.delayFor(pkg, now)
        }
        val initialState = resolveInitialCountdown(
            hasSavedState = savedInstanceState != null && savedInstanceState.containsKey(STATE_INITIAL_SECONDS),
            wasBlocked = savedInstanceState?.getBoolean(STATE_WAS_BLOCKED, false) ?: false,
            savedInitialSeconds = savedInstanceState?.getInt(STATE_INITIAL_SECONDS, -1) ?: -1,
            savedElapsedMs = savedInstanceState?.getLong(STATE_ELAPSED_MS, 0L) ?: 0L,
            nowBlocked = blocked,
            freshInitialSeconds = freshInitialSeconds,
        )
        baseElapsedMs = initialState.clampedElapsedMs
        countdown.value = initialState
        val reducedMotion = isReducedMotionEnabled()

        val ui = PauseUi(
            appLabel = label,
            appIcon = icon,
            sessionEnd = mode == MODE_SESSION_END,
            blocked = blocked,
            opensToday = prefs.opensToday(pkg),
            quota = prefs.dailyQuota,
            usageMinutes = usage.usedMs / 60_000L,
            usageOpens = usage.opens,
            riskBlocked = reason == Prefs.Block.RISK,
            riskEnd = hourLabel(prefs.riskEnd),
            riskOpens = riskStart?.let { prefs.opensSince(pkg, it) },
            riskQuota = prefs.riskQuota,
        )

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = giveUp()
        })

        setContent {
            val state = countdown.value
            RespireTheme {
                PauseScreen(
                    ui = ui,
                    remaining = state.remainingSeconds,
                    onClose = ::giveUp,
                    onOpen = ::openAnyway,
                    breathingPhase = state.breathing.phase,
                    reducedMotion = reducedMotion,
                    elapsedMsProvider = ::currentElapsedMs,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        showingFor = pkg
        // Le compte à rebours et la phase respiratoire n'avancent que si l'écran est visible.
        handler.removeCallbacks(tick)
        baseElapsedMs = countdown.value.clampedElapsedMs
        if (countdown.value.remainingSeconds > 0) {
            resumeRealtimeMs = SystemClock.elapsedRealtime()
            handler.postDelayed(tick, TICK_MS)
        } else {
            resumeRealtimeMs = 0L
        }
    }

    override fun onPause() {
        if (showingFor == pkg) showingFor = null
        commitElapsed()
        handler.removeCallbacks(tick)
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(STATE_WAS_BLOCKED, blocked)
        outState.putInt(STATE_INITIAL_SECONDS, countdown.value.initialSeconds)
        outState.putLong(STATE_ELAPSED_MS, currentElapsedMs())
        super.onSaveInstanceState(outState)
    }

    private fun currentElapsedMs(): Long =
        if (resumeRealtimeMs > 0L) {
            baseElapsedMs + (SystemClock.elapsedRealtime() - resumeRealtimeMs).coerceAtLeast(0L)
        } else {
            countdown.value.clampedElapsedMs
        }

    private fun commitElapsed() {
        if (resumeRealtimeMs > 0L) {
            baseElapsedMs = currentElapsedMs()
            countdown.value = countdown.value.withElapsed(baseElapsedMs)
            resumeRealtimeMs = 0L
        }
    }

    private fun isReducedMotionEnabled(): Boolean =
        runCatching {
            Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)

    override fun onStop() {
        super.onStop()
        // Parti sans ouvrir l'appli (Accueil, applis récentes, écran éteint...) :
        // ça compte comme un renoncement, et on ne laisse pas traîner l'écran.
        if (!decided && !isChangingConfigurations) {
            decided = true
            prefs.recordGiveUp(System.currentTimeMillis(), pkg)
            finish()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun giveUp() {
        if (decided) return
        decided = true
        prefs.recordGiveUp(System.currentTimeMillis(), pkg)
        RespireWidget.refreshAll(this)
        // Récompense immédiate : le temps qu'aurait duré la session, rendu visible tout de suite.
        android.widget.Toast.makeText(
            applicationContext,
            getString(R.string.toast_giveup, prefs.sessionMinutes.coerceAtLeast(1)),
            android.widget.Toast.LENGTH_SHORT,
        ).show()
        startActivity(
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        finish()
    }

    private fun openAnyway() {
        if (decided || blocked || countdown.value.remainingSeconds > 0) return
        decided = true
        val now = System.currentTimeMillis()
        prefs.recordOpen(pkg, now)
        val duration = prefs.sessionMinutes * 60_000L
        prefs.allow(pkg, now + duration, duration, usage)
        RespireWidget.refreshAll(this)
        packageManager.getLaunchIntentForPackage(pkg)?.let { launch ->
            launch.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            )
            startActivity(launch)
        }
        finish()
    }

    companion object {
        const val EXTRA_PKG = "pkg"
        const val EXTRA_MODE = "mode"
        const val EXTRA_USED_MS = "used_ms"
        const val EXTRA_OPENS = "opens"
        const val MODE_OPEN = "open"
        const val MODE_SESSION_END = "session_end"
        private const val TICK_MS = 200L
        private const val STATE_WAS_BLOCKED = "was_blocked"
        private const val STATE_INITIAL_SECONDS = "initial_seconds"
        private const val STATE_ELAPSED_MS = "elapsed_ms"

        /** Paquet pour lequel l'écran de pause est actuellement au premier plan. */
        @Volatile
        var showingFor: String? = null
    }
}
