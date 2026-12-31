package fr.respire.app

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import android.view.inputmethod.InputMethodManager
import androidx.core.content.ContextCompat

/**
 * Service d'accessibilité.
 *
 * Pauses : seul le nom du paquet de l'appli au premier plan est utilisé.
 *  1. Ouverture : passage d'une autre appli vers une appli ciblée.
 *  2. Fin de session : l'utilisateur est toujours dans l'appli quand la session autorisée expire.
 *
 * Reels / Shorts (options) : dans Instagram, YouTube et Facebook uniquement, les identifiants
 * techniques des vues (et, dans Facebook, des libellés d'accessibilité d'éléments d'interface) sont
 * consultés pour repérer le lecteur plein écran (voir ShortFormBlocker).
 */
class PauseService : AccessibilityService() {

    private val connectionToken = Any()
    private lateinit var prefs: Prefs
    private val handler = Handler(Looper.getMainLooper())

    private val gate = ForegroundGate()
    private var ignored: Set<String> = emptySet()

    private val sessions = UsageSessions()
    private val sessionCheck = Runnable { onSessionTimer() }

    private var screenReceiverRegistered = false
    private val screenResumeCheck = Runnable { resumeAfterUnlock() }
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            handler.removeCallbacks(screenResumeCheck)
            if (intent.action == Intent.ACTION_SCREEN_OFF) {
                gate.onScreenOff()
                stopCounting()
            } else if (gate.shouldScheduleScreenResume(canCount())) {
                handler.postDelayed(screenResumeCheck, SCREEN_RESUME_MS)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        ignored = computeIgnored()
        applyEventTypes()
        prefs.registerShortFilterListener(shortFilterListener)
        if (!screenReceiverRegistered) {
            ContextCompat.registerReceiver(this, screenReceiver, IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            }, ContextCompat.RECEIVER_NOT_EXPORTED)
            screenReceiverRegistered = true
        }
        // La version 3.3 mémorisait des identifiants trop larges : on les efface.
        prefs.clearLearnedShortIds()
        prefs.serviceSeenOn = true
        connection.connect(connectionToken)
    }

    // Référence forte : SharedPreferences ne garde que des références faibles à ses écouteurs.
    private val shortFilterListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == null || key in Prefs.SHORT_FILTER_KEYS) applyEventTypes()
    }

    /** Minimum (changements de fenêtre) tant que le filtre est coupé ; élargi quand il est activé. */
    private fun applyEventTypes() {
        val info = serviceInfo ?: return
        val types = ServiceEventTypes.forShortFilter(prefs.anyShortFilter)
        if (info.eventTypes == types) return
        info.eventTypes = types
        serviceInfo = info
    }

    /** Fenêtres qui ne doivent pas compter comme « changer d'appli » (clavier, barre système). */
    private fun computeIgnored(): Set<String> {
        val set = mutableSetOf("com.android.systemui", "android")
        getSystemService(InputMethodManager::class.java)
            ?.enabledInputMethodList
            ?.forEach { set.add(it.packageName) }
        return set
    }

    // ---- Reels / Shorts ---------------------------------------------------------

    // Les analyses tournent sur un fil à part : une exploration lente ne bloque jamais le service.
    private val shortThread = HandlerThread("respire-shorts").apply { start() }
    private val shortHandler = Handler(shortThread.looper)

    private val shortLock = Any()
    private var shortPkg: String? = null
    private var shortScheduled = false
    private val shortCheck = Runnable { runShortCheck() }

    private fun scheduleShortCheck(delayMs: Long) {
        synchronized(shortLock) {
            if (!shortScheduled) {
                shortScheduled = true
                shortHandler.postDelayed(shortCheck, delayMs)
            }
        }
    }

    private fun onShortFormCandidate(pkg: String) {
        val enabled = when {
            pkg == ShortFormBlocker.INSTAGRAM -> prefs.blockReels
            pkg == ShortFormBlocker.YOUTUBE -> prefs.blockShorts
            pkg in ShortFormBlocker.FACEBOOK_PACKAGES -> prefs.blockFacebookReels
            pkg in ShortFormBlocker.TIKTOK_PACKAGES -> prefs.blockTikTok
            pkg == ShortFormBlocker.SNAPCHAT -> prefs.blockSnapchatSpotlight
            else -> false
        }
        if (!enabled) return
        synchronized(shortLock) {
            shortPkg = pkg
            // Au plus une vérification toutes les 120 ms, même si les événements s'enchaînent.
            if (!shortScheduled) {
                shortScheduled = true
                shortHandler.postDelayed(shortCheck, SHORT_CHECK_MS)
            }
        }
    }

    private val shortGuard = ShortFormGuard()

    private fun runShortCheck() {
        val pkg = synchronized(shortLock) {
            shortScheduled = false
            shortPkg
        } ?: return
        val now = SystemClock.uptimeMillis()

        // Juste après un « retour », l'écran est encore en transition : on attend,
        // puis on vérifie une seule fois si le lecteur est toujours là.
        val pre = shortGuard.beforeScan(now)
        if (pre is ShortFormGuard.PreScan.Wait) {
            scheduleShortCheck(pre.delayMs)
            return
        }
        val explore = BuildConfig.DEBUG && (pre as ShortFormGuard.PreScan.Scan).explore

        val roots = ShortFormBlocker.roots(this, pkg) {
            if (BuildConfig.DEBUG) prefs.recordShortFailure(Prefs.FAIL_TREE_ERROR)
        }
        if (roots.isEmpty()) {
            if (BuildConfig.DEBUG) prefs.recordShortFailure(Prefs.FAIL_NO_WINDOW)
            return
        }

        val result = ShortFormBlocker.scan(roots, pkg, explore)
        val post = shortGuard.afterScan(now, result)
        if (BuildConfig.DEBUG && post.saveDiagnostic) {
            prefs.saveShortDiagnostic(pkg, result)
        }

        when (val action = post.action) {
            ShortFormGuard.Action.None,
            ShortFormGuard.Action.LimitReached -> return
            is ShortFormGuard.Action.Confirm -> {
                scheduleShortCheck(action.delayMs)
                return
            }
            is ShortFormGuard.Action.GoBack -> {
                ShortFormBlocker.goBack(this)
                prefs.recordShortBlocked(System.currentTimeMillis(), pkg)
                if (action.showToast) {
                    val msg = when {
                        pkg == ShortFormBlocker.YOUTUBE -> R.string.toast_shorts_blocked
                        pkg in ShortFormBlocker.TIKTOK_PACKAGES -> R.string.toast_tiktok_blocked
                        pkg == ShortFormBlocker.SNAPCHAT -> R.string.toast_spotlight_blocked
                        else -> R.string.toast_reels_blocked
                    }
                    handler.post { Toast.makeText(this, msg, Toast.LENGTH_SHORT).show() }
                }
                // Vérification de contrôle à la fin de la transition.
                scheduleShortCheck(action.recheckDelayMs)
            }
        }
    }

    // ---- Pauses -----------------------------------------------------------------

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg in ShortFormBlocker.PACKAGES) {
            onShortFormCandidate(pkg)
            // Facebook : on garde le nom technique des écrans pour le diagnostic.
            if (BuildConfig.DEBUG && pkg == ShortFormBlocker.FACEBOOK && prefs.blockFacebookReels &&
                event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
            ) {
                event.className?.toString()?.takeIf { it.startsWith("com.facebook") }
                    ?.let { prefs.noteScreen(pkg, it.removePrefix("com.facebook.")) }
            }
        }
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        if (canCount()) onWindowForeground(pkg)
    }

    private fun onWindowForeground(pkg: String) {
        if (pkg in ignored) return
        // L'appli ciblée qui finit de se charger derrière notre écran de pause : on ignore.
        if (PauseActivity.showingFor == pkg) return
        if (!gate.shouldProcessWindow(pkg)) return
        val countOpening = gate.isNewPackage(pkg)
        handler.removeCallbacks(screenResumeCheck)
        gate.clearScreenSuspended()
        onForeground(pkg, countOpening)
    }

    private fun resumeAfterUnlock() {
        if (!gate.shouldScheduleScreenResume(canCount())) return
        // Une notification peut ouvrir une autre appli au déverrouillage.
        val root = rootInActiveWindow ?: return
        val pkg = try {
            root.packageName?.toString()
        } finally {
            @Suppress("DEPRECATION")
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) root.recycle()
        }
        pkg?.let(::onWindowForeground)
    }

    private fun canCount(): Boolean =
        getSystemService(PowerManager::class.java)?.isInteractive == true &&
            getSystemService(KeyguardManager::class.java)?.isKeyguardLocked != true

    private fun onForeground(pkg: String, countOpening: Boolean) {
        stopCounting()
        if (PauseActivity.showingFor == pkg) return
        if (pkg == packageName || pkg !in prefs.targets) {
            gate.acceptForeground(pkg)
            return
        }

        val now = System.currentTimeMillis()
        val elapsed = SystemClock.elapsedRealtime()
        sessions.enter(pkg, elapsed, countOpening) { prefs.takeAllowance(pkg, now) }
        val remaining = sessions.remaining(elapsed)
        if (remaining != null) {
            gate.acceptForeground(pkg)
            handler.postDelayed(sessionCheck, remaining)
            return
        }
        if (!gate.tryTrigger(pkg, elapsed)) return

        prefs.recordAttempt(pkg, now)
        showPause(pkg, PauseActivity.MODE_OPEN)
    }

    private fun stopCounting() {
        handler.removeCallbacks(sessionCheck)
        sessions.leave(SystemClock.elapsedRealtime())
    }

    private fun onSessionTimer() {
        val pkg = gate.currentPackage ?: return
        if (!canCount() || pkg !in prefs.targets) {
            stopCounting()
            return
        }
        val now = SystemClock.elapsedRealtime()
        val remaining = sessions.remaining(now) ?: return
        if (remaining > 0L) {
            handler.postDelayed(sessionCheck, remaining)
            return
        }
        val summary = sessions.finishIfExpired(now) ?: return
        showPause(pkg, PauseActivity.MODE_SESSION_END, summary)
    }

    private fun showPause(pkg: String, mode: String, summary: UsageSessions.Summary = UsageSessions.Summary()) {
        val intent = Intent(this, PauseActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            putExtra(PauseActivity.EXTRA_PKG, pkg)
            putExtra(PauseActivity.EXTRA_MODE, mode)
            putExtra(PauseActivity.EXTRA_USED_MS, summary.usedMs)
            putExtra(PauseActivity.EXTRA_OPENS, summary.opens)
        }
        startActivity(intent)
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        connection.disconnect(connectionToken)
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        connection.disconnect(connectionToken)
        prefs.unregisterShortFilterListener(shortFilterListener)
        if (screenReceiverRegistered) unregisterReceiver(screenReceiver)
        handler.removeCallbacksAndMessages(null)
        shortHandler.removeCallbacksAndMessages(null)
        shortThread.quitSafely()
        super.onDestroy()
    }

    companion object {
        internal val connection = PauseConnection()
        private const val SHORT_CHECK_MS = 120L
        private const val SCREEN_RESUME_MS = 250L
    }
}
