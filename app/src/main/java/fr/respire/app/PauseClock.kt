package fr.respire.app

/**
 * Calculs purs du compte à rebours et de l'horloge respiratoire de l'écran de pause.
 * Isolés du framework Android pour être vérifiés par tests JVM déterministes.
 */
object PauseClock {

    /**
     * Détermine le temps d'attente initial en millisecondes lors de la création ou recréation
     * de l'activité. Si l'appli est bloquée, l'attente est toujours nulle ; sinon une valeur
     * sauvegardée valide prime afin de ne pas réinitialiser le compte à rebours lors d'une rotation.
     */
    fun resolveInitialRemainingMs(
        savedRemainingMs: Long?,
        blocked: Boolean,
        computedDelaySeconds: Int,
        wasBlocked: Boolean = false,
    ): Long {
        if (blocked) return 0L
        if (savedRemainingMs != null && !wasBlocked) return savedRemainingMs.coerceAtLeast(0L)
        return computedDelaySeconds.coerceAtLeast(0) * 1000L
    }

    /** Restaure la position respiratoire sauvegardée, bornée à >= 0. */
    fun resolveInitialBreathElapsedMs(savedBreathElapsedMs: Long?): Long =
        (savedBreathElapsedMs ?: 0L).coerceAtLeast(0L)

    /** Convertit un reste en millisecondes en secondes entières affichées (arrondi supérieur). */
    fun remainingSeconds(remainingMs: Long): Int =
        if (remainingMs <= 0L) 0 else ((remainingMs + 999L) / 1000L).toInt()

    /** Avance le compte à rebours d'un intervalle monotone [deltaMs] >= 0. */
    fun advanceRemainingMs(remainingMs: Long, deltaMs: Long): Long =
        (remainingMs - deltaMs.coerceAtLeast(0L)).coerceAtLeast(0L)

    /** Avance l'horloge respiratoire d'un intervalle monotone [deltaMs] >= 0. */
    fun advanceBreathElapsedMs(breathElapsedMs: Long, deltaMs: Long): Long =
        breathElapsedMs.coerceAtLeast(0L) + deltaMs.coerceAtLeast(0L)

    /**
     * Interpole la position respiratoire entre deux battements de l'activité.
     * En pause ([clockRunning] == false), fige exactement sur [anchorElapsedMs] sans dérive.
     * En marche, borne l'avance locale à [maxFrameLeadMs] au-delà du dernier battement reçu afin
     * qu'une suspension suivie d'une reprise (sans recréation, même à compte à rebours nul)
     * garde toujours les disques alignés sur le guidage textuel.
     */
    fun interpolateBreathElapsedMs(
        anchorElapsedMs: Long,
        frameDeltaMs: Long,
        clockRunning: Boolean,
        maxFrameLeadMs: Long = 300L,
    ): Long {
        val base = anchorElapsedMs.coerceAtLeast(0L)
        if (!clockRunning) return base
        return base + frameDeltaMs.coerceIn(0L, maxFrameLeadMs.coerceAtLeast(0L))
    }
}
