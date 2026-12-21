package fr.respire.app

import fr.respire.shared.CoherenceTiming
import kotlin.math.PI
import kotlin.math.cos

/**
 * État pur du compte à rebours et du cycle respiratoire pendant une pause.
 * Synchronise la phase textuelle sur [CoherenceTiming] et préserve le temps
 * écoulé lors d'une recréation d'activité.
 */
data class PauseCountdownState(
    val initialSeconds: Int,
    val elapsedMs: Long = 0L,
) {
    val clampedElapsedMs: Long
        get() = elapsedMs.coerceAtLeast(0L)

    val remainingSeconds: Int
        get() {
            if (initialSeconds <= 0) return 0
            val elapsedSec = (clampedElapsedMs / 1000L).toInt()
            return (initialSeconds - elapsedSec).coerceAtLeast(0)
        }

    val breathing: CoherenceTiming.Snapshot
        get() = CoherenceTiming.snapshotAt(clampedElapsedMs)

    fun withElapsed(nextElapsedMs: Long): PauseCountdownState =
        copy(elapsedMs = nextElapsedMs.coerceAtLeast(0L))
}

/**
 * Échelle d'un disque respiratoire (entre 0,62 et 1,00) dérivée de la même horloge
 * que [CoherenceTiming.snapshotAt], avec un décalage optionnel par anneau.
 */
fun breathingScaleAt(elapsedMs: Long, offsetMs: Long = 0L): Float {
    val snap = CoherenceTiming.snapshotAt(elapsedMs - offsetMs)
    val eased = (0.5 - 0.5 * cos(snap.progress * PI)).toFloat()
    val minScale = 0.62f
    val span = 1f - minScale
    return if (snap.phase == CoherenceTiming.Phase.INHALE) {
        minScale + span * eased
    } else {
        1f - span * eased
    }
}

/**
 * Résout l'état initial du compte à rebours lors d'une création ou recréation :
 * si l'écran était bloqué auparavant et ne l'est plus (fin de plage à risque ou
 * changement de jour), on recalcule un délai complet au lieu de restaurer 0 s.
 */
fun resolveInitialCountdown(
    hasSavedState: Boolean,
    wasBlocked: Boolean,
    savedInitialSeconds: Int,
    savedElapsedMs: Long,
    nowBlocked: Boolean,
    freshInitialSeconds: Int,
): PauseCountdownState {
    if (nowBlocked) return PauseCountdownState(initialSeconds = 0, elapsedMs = 0L)
    if (hasSavedState && !wasBlocked && savedInitialSeconds >= 0) {
        return PauseCountdownState(
            initialSeconds = savedInitialSeconds,
            elapsedMs = savedElapsedMs.coerceAtLeast(0L),
        )
    }
    return PauseCountdownState(initialSeconds = freshInitialSeconds, elapsedMs = 0L)
}
