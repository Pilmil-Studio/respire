package fr.respire.app

import android.content.Context
import android.content.SharedPreferences
import java.util.Calendar

/**
 * Stockage local (SharedPreferences). Aucune donnée ne quitte le téléphone :
 * l'appli ne demande même pas la permission INTERNET.
 */
class Prefs(context: Context) {

    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences("respire", Context.MODE_PRIVATE)

    // ---- Réglages ----------------------------------------------------------

    var targets: Set<String>
        get() = sp.getStringSet(K_TARGETS, emptySet())?.toSet() ?: emptySet()
        set(value) = sp.edit().putStringSet(K_TARGETS, HashSet(value)).apply()

    /** Attente de base avant de pouvoir ouvrir, en secondes. */
    var baseDelay: Int
        get() = sp.getInt(K_BASE, 10)
        set(v) = sp.edit().putInt(K_BASE, v).apply()

    /** Secondes ajoutées pour chaque tentative déjà faite dans l'heure. */
    var stepDelay: Int
        get() = sp.getInt(K_STEP, 5)
        set(v) = sp.edit().putInt(K_STEP, v).apply()

    /** Durée d'une session autorisée avant que la pause ne revienne, en minutes. */
    var sessionMinutes: Int
        get() = sp.getInt(K_SESSION, 10)
        set(v) = sp.edit().putInt(K_SESSION, v).apply()

    /** Nombre d'ouvertures (ou prolongations) autorisées par appli et par jour. 0 = illimité. */
    var dailyQuota: Int
        get() = sp.getInt(K_QUOTA, 6)
        set(v) = sp.edit().putInt(K_QUOTA, v).apply()

    /** Masquer les Reels d'Instagram. */
    var blockReels: Boolean
        get() = sp.getBoolean(K_REELS, false)
        set(v) = sp.edit().putBoolean(K_REELS, v).apply()

    /** Masquer les Shorts de YouTube. */
    var blockShorts: Boolean
        get() = sp.getBoolean(K_SHORTS, false)
        set(v) = sp.edit().putBoolean(K_SHORTS, v).apply()

    /** Masquer les Reels de Facebook (en test). */
    var blockFacebookReels: Boolean
        get() = sp.getBoolean(K_FB_REELS, false)
        set(v) = sp.edit().putBoolean(K_FB_REELS, v).apply()

    /** Masquer le flux vidéo vertical TikTok. */
    var blockTikTok: Boolean
        get() = sp.getBoolean(K_TIKTOK, false)
        set(v) = sp.edit().putBoolean(K_TIKTOK, v).apply()

    /** Masquer Snapchat Spotlight. */
    var blockSnapchatSpotlight: Boolean
        get() = sp.getBoolean(K_SNAP_SPOTLIGHT, false)
        set(v) = sp.edit().putBoolean(K_SNAP_SPOTLIGHT, v).apply()

    /** Au moins un des filtres formats courts est activé. */
    val anyShortFilter: Boolean
        get() = blockReels || blockShorts || blockFacebookReels || blockTikTok || blockSnapchatSpotlight

    /** Prévient quand un des réglages de filtre Reels / Shorts change. Garder l'écouteur en référence forte. */
    fun registerShortFilterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) =
        sp.registerOnSharedPreferenceChangeListener(listener)

    fun unregisterShortFilterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) =
        sp.unregisterOnSharedPreferenceChangeListener(listener)

    /** Repère haptique doux aux changements de phase respiratoire pendant la pause. */
    var hapticGuidance: Boolean
        get() = sp.getBoolean(K_HAPTIC_GUIDANCE, true)
        set(v) = sp.edit().putBoolean(K_HAPTIC_GUIDANCE, v).apply()

    /** L'utilisateur a accepté l'écran d'information sur l'accessibilité (exigé par Google Play). */
    var accessibilityConsent: Boolean
        get() = sp.getBoolean("a11y_consent", false)
        set(v) = sp.edit().putBoolean("a11y_consent", v).apply()

    /** L'accueil du premier lancement a été terminé ou passé : on ne le remontre pas tout seul. */
    var onboardingDone: Boolean
        get() = sp.getBoolean("onboarding_done", false)
        set(v) = sp.edit().putBoolean("onboarding_done", v).apply()

    // ---- Notifications -------------------------------------------------------

    /** Vrai dès que le service a été vu actif : un arrêt ensuite mérite d'être signalé. */
    var serviceSeenOn: Boolean
        get() = sp.getBoolean("service_seen_on", false)
        set(v) = sp.edit().putBoolean("service_seen_on", v).apply()

    /** Demande d'avis sur le Play Store déjà proposée (acceptée ou refusée) : on ne la remontre pas. */
    var reviewPromptDone: Boolean
        get() = sp.getBoolean("review_prompt_done", false)
        set(v) = sp.edit().putBoolean("review_prompt_done", v).apply()

    /** Dernier avertissement « Respire est en pause », pour ne pas le répéter plus d'une fois par jour. */
    var lastServiceWarning: Long
        get() = sp.getLong("service_warning_at", 0L)
        set(v) = sp.edit().putLong("service_warning_at", v).apply()


    // ---- Heures à risque --------------------------------------------------------

    /** Plage où les règles se durcissent (attente doublée, ouvertures plafonnées). */
    var riskEnabled: Boolean
        get() = sp.getBoolean(K_RISK_ON, false)
        set(v) = sp.edit().putBoolean(K_RISK_ON, v).apply()

    /** Heure de début (0-23). */
    var riskStart: Int
        get() = sp.getInt(K_RISK_START, 22)
        set(v) = sp.edit().putInt(K_RISK_START, v).apply()

    /** Heure de fin (0-23), exclue. Peut être avant le début : la plage passe minuit. */
    var riskEnd: Int
        get() = sp.getInt(K_RISK_END, 7)
        set(v) = sp.edit().putInt(K_RISK_END, v).apply()

    /** Ouvertures autorisées par appli pendant une plage. 0 = applis bloquées. */
    var riskQuota: Int
        get() = sp.getInt(K_RISK_QUOTA, 0)
        set(v) = sp.edit().putInt(K_RISK_QUOTA, v).apply()

    /** Début de la plage en cours, ou null si on n'est pas dans une plage. */
    fun riskWindowStart(now: Long = System.currentTimeMillis()): Long? =
        if (riskEnabled) Rules.riskWindowStart(now, riskStart, riskEnd) else null

    fun inRiskWindow(now: Long = System.currentTimeMillis()) = riskWindowStart(now) != null

    fun opensSince(pkg: String, since: Long) = readLog("open_$pkg").count { it >= since }

    enum class Block { NONE, DAILY, RISK }

    /** Pourquoi l'appli est bloquée maintenant, s'il y a lieu. */
    fun blockReason(pkg: String, now: Long = System.currentTimeMillis()): Block {
        val start = riskWindowStart(now)
        return Rules.blockReason(
            dailyQuota = dailyQuota,
            opensToday = opensToday(pkg),
            riskStart = start,
            opensSinceRisk = if (start != null) opensSince(pkg, start) else 0,
            riskQuota = riskQuota,
        )
    }

    // ---- Autorisations temporaires -----------------------------------------

    fun allowedUntil(pkg: String): Long = sp.getLong("allow_$pkg", 0L)

    internal fun allow(
        pkg: String,
        until: Long,
        durationMs: Long = 0L,
        previous: UsageSessions.Summary = UsageSessions.Summary(),
    ) {
        sp.edit()
            .putLong("allow_$pkg", until)
            .putLong("usage_duration_$pkg", durationMs)
            .putLong("usage_used_$pkg", previous.usedMs)
            .putInt("usage_opens_$pkg", previous.opens)
            .apply()
    }

    /** Transmet l'autorisation de l'activité au service lors du retour au premier plan. */
    internal fun takeAllowance(pkg: String, now: Long): UsageSessions.Grant? {
        val until = allowedUntil(pkg)
        if (until == 0L) return null
        val duration = sp.getLong("usage_duration_$pkg", 0L)
        val previous = UsageSessions.Summary(
            usedMs = sp.getLong("usage_used_$pkg", 0L),
            opens = sp.getInt("usage_opens_$pkg", 0),
        )
        sp.edit()
            .remove("allow_$pkg")
            .remove("usage_duration_$pkg")
            .remove("usage_used_$pkg")
            .remove("usage_opens_$pkg")
            .apply()
        if (until <= now) return null
        return UsageSessions.Grant(duration.takeIf { it > 0L } ?: (until - now), previous)
    }

    // ---- Journaux (horodatages des dernières 24 h) --------------------------

    private fun readLog(key: String): List<Long> =
        sp.getString(key, "").orEmpty()
            .split(',')
            .mapNotNull { it.toLongOrNull() }

    // Lecture puis écriture : verrou commun à toutes les instances (service, activité, thread respire-shorts).
    private fun appendLog(key: String, now: Long) = synchronized(LOCK) {
        val kept = readLog(key).filter { now - it < DAY_MS } + now
        sp.edit().putString(key, kept.joinToString(",")).apply()
    }

    /** Tentative d'ouverture (la pause s'est affichée). */
    fun recordAttempt(pkg: String, now: Long) {
        appendLog("att_$pkg", now)
        bumpDay("d_att", now)
        bumpHour("h_att", now)
        bumpDay("pd_att_$pkg", now)
        bumpHour("ph_att_$pkg", now)
    }

    /** L'utilisateur a choisi d'ouvrir ou de prolonger. */
    fun recordOpen(pkg: String, now: Long) {
        appendLog("open_$pkg", now)
        bumpDay("pd_open_$pkg", now)
    }

    /** L'utilisateur a renoncé. */
    fun recordGiveUp(now: Long, pkg: String? = null) {
        appendLog("giveup", now)
        bumpDay("d_give", now)
        bumpHour("h_give", now)
        if (pkg != null) bumpDay("pd_give_$pkg", now)
    }

    // ---- Historique par jour (pour le graphique de la semaine) ----------------

    private fun dayKey(prefix: String, time: Long): String {
        val c = Calendar.getInstance().apply { timeInMillis = time }
        val y = c.get(Calendar.YEAR)
        val d = c.get(Calendar.DAY_OF_YEAR)
        return "${prefix}_${y}_$d"
    }

    private fun bumpDay(prefix: String, now: Long) = synchronized(LOCK) {
        val key = dayKey(prefix, now)
        sp.edit().putInt(key, sp.getInt(key, 0) + 1).apply()
    }

    /** Dernière analyse Reels/Shorts, affichée dans l'écran de diagnostic. */
    fun saveShortDiagnostic(pkg: String, r: ShortFormBlocker.Result) {
        val time = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.ROOT).format(java.util.Date())
        val text = buildString {
            append(time).append("  ").append(pkg).append('\n')
            append("fenêtres ").append(r.windows).append(", méthode ").append(r.method)
            append(", ").append(r.durationMs).append(" ms")
            if (r.nodes > 0) append(", nœuds ").append(r.nodes).append(" (dont ").append(r.withId).append(" avec identifiant)")
            append('\n')
            append("résultat : ").append(r.reason).append('\n')
            append("identifiants : ").append(if (r.seen.isEmpty()) "aucun" else r.seen.joinToString(", "))
            if (r.descriptions.isNotEmpty()) {
                // Facebook : libellés d'éléments d'interface (jamais de texte saisi), pour les copier.
                append('\n').append("libellés :")
                r.descriptions.forEach { append("\n- ").append(it) }
            }
            val screens = sp.getString("scr_$pkg", null)
            if (!screens.isNullOrEmpty()) append('\n').append("écrans récents : ").append(screens)
        }
        val edit = sp.edit().putString("diag_$pkg", text)
        if (pkg == ShortFormBlocker.FACEBOOK && r.method == "exploration") {
            edit.putString(K_FB_EXPLORATION, text)
        }
        edit.apply()
    }

    /**
     * Nom technique (classe) des derniers écrans ouverts dans l'appli, pour le diagnostic.
     * Ce sont des noms de code de l'appli, jamais du contenu affiché.
     */
    fun noteScreen(pkg: String, className: String) = synchronized(LOCK) {
        val list = sp.getString("scr_$pkg", null)?.split(", ")?.filter { it.isNotEmpty() }.orEmpty()
        val next = (listOf(className) + list.filter { it != className }).take(6)
        sp.edit().putString("scr_$pkg", next.joinToString(", ")).apply()
    }

    fun clearLearnedShortIds() {
        val keys = sp.all.keys.filter { it.startsWith("learned_") }
        if (keys.isNotEmpty()) sp.edit().apply { keys.forEach { remove(it) } }.apply()
    }

    /** Échec de lecture de l'écran (aucune fenêtre lisible, erreur d'arbre) : compteur et dernière heure, sans contenu. */
    fun recordShortFailure(kind: String, now: Long = System.currentTimeMillis()) = synchronized(LOCK) {
        sp.edit()
            .putInt("fail_$kind", sp.getInt("fail_$kind", 0) + 1)
            .putLong("fail_at_$kind", now)
            .apply()
    }

    fun shortDiagnostic(): String {
        val screens = listOf(
            ShortFormBlocker.YOUTUBE,
            ShortFormBlocker.INSTAGRAM,
            ShortFormBlocker.FACEBOOK,
            ShortFormBlocker.TIKTOK,
            ShortFormBlocker.SNAPCHAT,
        ).mapNotNull { sp.getString("diag_$it", null) }
        val facebookExploration = sp.getString(K_FB_EXPLORATION, null)
        val fails = listOf(FAIL_NO_WINDOW to "aucune fenêtre lisible", FAIL_TREE_ERROR to "erreur de lecture de l'arbre")
            .mapNotNull { (kind, label) ->
                val n = sp.getInt("fail_$kind", 0)
                if (n == 0) return@mapNotNull null
                val at = java.text.SimpleDateFormat("dd/MM HH:mm:ss", java.util.Locale.ROOT)
                    .format(java.util.Date(sp.getLong("fail_at_$kind", 0L)))
                "$label : $n fois, dernière le $at"
            }
        return (screens + listOfNotNull(facebookExploration)).distinct()
            .plus(listOfNotNull(fails.takeIf { it.isNotEmpty() }?.joinToString("\n")))
            .joinToString("\n\n")
    }

    fun recordShortBlocked(now: Long, pkg: String? = null) {
        bumpDay("d_short", now)
        bumpHour("h_short", now)
        if (pkg != null) {
            bumpDay("pd_short_$pkg", now)
            bumpHour("ph_short_$pkg", now)
        }
    }

    /** Semaine d'une appli : 7 valeurs par jour (du plus ancien à aujourd'hui) et 24 par heure. */
    data class AppWeek(
        val attempts: List<Int>,
        val opens: List<Int>,
        val giveUps: List<Int>,
        val shorts: List<Int>,
        /** Tentations cumulées sur la semaine, heure par heure. */
        val hours: List<Int>,
    ) {
        val isEmpty get() = attempts.sum() + opens.sum() + giveUps.sum() + shorts.sum() == 0
    }

    fun appWeek(pkg: String, now: Long = System.currentTimeMillis()): AppWeek {
        val days = Rules.pastDays(now)
        fun daily(prefix: String) = days.map { sp.getInt(dayKey(prefix, it), 0) }
        val hours = IntArray(24)
        for (d in days) {
            val a = readHours(dayKey("ph_att_$pkg", d))
            val sh = readHours(dayKey("ph_short_$pkg", d))
            for (h in 0 until 24) hours[h] += a[h] + sh[h]
        }
        return AppWeek(
            attempts = daily("pd_att_$pkg"),
            opens = daily("pd_open_$pkg"),
            giveUps = daily("pd_give_$pkg"),
            shorts = daily("pd_short_$pkg"),
            hours = hours.toList(),
        )
    }

    /** Supprime les compteurs journaliers de plus de 60 jours. */
    fun pruneOldDays(now: Long = System.currentTimeMillis()) {
        val today = java.time.Instant.ofEpochMilli(now)
            .atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay()
        synchronized(LOCK) {
            val old = sp.all.keys.filter { isExpiredDayKey(it, today) }
            if (old.isNotEmpty()) sp.edit().apply { old.forEach { remove(it) } }.apply()
        }
    }

    // ---- Historique par heure (24 compteurs par jour) -------------------------------

    private fun readHours(key: String): IntArray {
        val out = IntArray(24)
        sp.getString(key, null)?.split(',')?.forEachIndexed { i, v ->
            if (i < 24) out[i] = v.toIntOrNull() ?: 0
        }
        return out
    }

    private fun bumpHour(prefix: String, now: Long) = synchronized(LOCK) {
        val key = dayKey(prefix, now)
        val hours = readHours(key)
        val h = Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY)
        hours[h]++
        sp.edit().putString(key, hours.joinToString(",")).apply()
    }

    /** Tentatives (pauses affichées), renoncements et vidéos courtes écartées, heure par heure. */
    data class DayHours(val attempts: List<Int>, val giveUps: List<Int>, val shorts: List<Int>)

    fun hoursOf(dayTime: Long): DayHours = DayHours(
        attempts = readHours(dayKey("h_att", dayTime)).toList(),
        giveUps = readHours(dayKey("h_give", dayTime)).toList(),
        shorts = readHours(dayKey("h_short", dayTime)).toList(),
    )

    fun shortsBlockedToday(now: Long = System.currentTimeMillis()): Int =
        sp.getInt(dayKey("d_short", now), 0)

    /** Renoncements des derniers jours, du plus ancien à aujourd'hui (par défaut 56 jours = 8 semaines). */
    fun giveUpsLastWeek(now: Long = System.currentTimeMillis(), count: Int = 56): List<Int> =
        Rules.pastDays(now, count).map { day -> sp.getInt(dayKey("d_give", day), 0) }

    fun attemptsSince(pkg: String, since: Long) = readLog("att_$pkg").count { it >= since }

    fun opensToday(pkg: String) = readLog("open_$pkg").count { it >= startOfDay() }

    fun giveUpsToday() = readLog("giveup").count { it >= startOfDay() }

    fun attemptsTodayAll(): Int {
        val start = startOfDay()
        return sp.all.keys
            .filter { it.startsWith("att_") }
            .sumOf { key -> readLog(key).count { it >= start } }
    }

    fun quotaReached(pkg: String): Boolean = blockReason(pkg) != Block.NONE

    /**
     * Délai croissant : base + pas x (tentatives précédentes dans l'heure).
     * À appeler après recordAttempt, la tentative en cours est donc déjà comptée.
     */
    fun delayFor(pkg: String, now: Long): Int =
        Rules.delay(baseDelay, stepDelay, attemptsSince(pkg, now - HOUR_MS), inRiskWindow(now))

    companion object {
        private val LOCK = Any()

        const val FAIL_NO_WINDOW = "no_window"
        const val FAIL_TREE_ERROR = "tree_error"

        /**
         * Vrai si la clé « préfixe_année_jour » date de plus de [maxAgeDays] jours.
         * Le jour de l'année est converti en jour absolu (epochDay) : exact au passage d'année.
         */
        fun isExpiredDayKey(key: String, todayEpochDay: Long, maxAgeDays: Int = 60): Boolean {
            val parts = key.split('_')
            val y = parts.getOrNull(parts.size - 2)?.toIntOrNull() ?: return false
            val d = parts.lastOrNull()?.toIntOrNull() ?: return false
            if (y !in 2000..3000) return false
            val keyDay = try {
                java.time.LocalDate.ofYearDay(y, d).toEpochDay()
            } catch (e: java.time.DateTimeException) {
                return false
            }
            return todayEpochDay - keyDay > maxAgeDays
        }

        private const val K_TARGETS = "targets"
        private const val K_BASE = "base_delay"
        private const val K_STEP = "step_delay"
        private const val K_SESSION = "session_minutes"
        private const val K_QUOTA = "daily_quota"
        private const val K_REELS = "block_reels"
        private const val K_SHORTS = "block_shorts"
        const val K_FB_REELS = "block_fb_reels"
        private const val K_TIKTOK = "block_tiktok"
        private const val K_SNAP_SPOTLIGHT = "block_snap_spotlight"
        private const val K_FB_EXPLORATION = "diag_fb_exploration"
        val SHORT_FILTER_KEYS = setOf(K_REELS, K_SHORTS, K_FB_REELS, K_TIKTOK, K_SNAP_SPOTLIGHT)
        private const val K_RISK_ON = "risk_on"
        private const val K_RISK_START = "risk_start"
        private const val K_RISK_END = "risk_end"
        private const val K_RISK_QUOTA = "risk_quota"
        private const val K_HAPTIC_GUIDANCE = "haptic_guidance"

        fun riskHours(start: Int, end: Int): Set<Int> = Rules.riskHours(start, end)

        const val HOUR_MS = Rules.HOUR_MS
        const val DAY_MS = Rules.DAY_MS
        const val MAX_DELAY_S = Rules.MAX_DELAY_S

        fun startOfDay(now: Long = System.currentTimeMillis()): Long = Rules.startOfDay(now)
    }
}
