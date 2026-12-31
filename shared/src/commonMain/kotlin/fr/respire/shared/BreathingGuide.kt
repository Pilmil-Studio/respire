package fr.respire.shared

import kotlin.math.PI
import kotlin.math.cos

/**
 * Guidage respiratoire multimodal partagé entre Android et iOS.
 *
 * Calcule la phase courante (inspirer / retenir / expirer), la progression lisse ou par paliers
 * (pour le mode réduction des animations), l'échelle visuelle des disques sans flash lumineux,
 * ainsi que le repère haptique discret à chaque transition de phase.
 */
object BreathingGuide {

    enum class Phase { INHALE, HOLD, EXHALE }

    enum class HapticCue { NONE, INHALE_START, HOLD_START, EXHALE_START }

    data class Pattern(
        val inhaleMs: Long,
        val holdMs: Long,
        val exhaleMs: Long,
    ) {
        init {
            require(inhaleMs > 0L) { "inhaleMs must be positive" }
            require(holdMs >= 0L) { "holdMs must be non-negative" }
            require(exhaleMs > 0L) { "exhaleMs must be positive" }
        }

        val cycleMs: Long get() = inhaleMs + holdMs + exhaleMs
        val hasHold: Boolean get() = holdMs > 0L
        val phases: List<Phase>
            get() = if (hasHold) {
                listOf(Phase.INHALE, Phase.HOLD, Phase.EXHALE)
            } else {
                listOf(Phase.INHALE, Phase.EXHALE)
            }

        companion object {
            /** Cadence guidée 4 s / 1 s / 5 s (10 s = 6 cycles/min) avec courte rétention douce. */
            val GUIDED = Pattern(inhaleMs = 4_000L, holdMs = 1_000L, exhaleMs = 5_000L)

            /** Cohérence cardiaque classique 4 s / 6 s sans rétention. */
            val COHERENCE = Pattern(
                inhaleMs = CoherenceTiming.INHALE_MS,
                holdMs = 0L,
                exhaleMs = CoherenceTiming.EXHALE_MS,
            )
        }
    }

    data class State(
        val phase: Phase,
        val phaseProgress: Float,
        val steppedPhaseProgress: Float,
        val phaseSecondsRemaining: Int,
        val phaseDurationSeconds: Int,
        val cycleProgress: Float,
        val activeStepIndex: Int,
        val totalSteps: Int,
    )

    fun stateAt(elapsedMs: Long, pattern: Pattern = Pattern.COHERENCE): State {
        val cycleMs = pattern.cycleMs
        val wrapped = ((elapsedMs % cycleMs) + cycleMs) % cycleMs
        val holdEnd = pattern.inhaleMs + pattern.holdMs
        val totalSteps = if (pattern.hasHold) 3 else 2

        val phase: Phase
        val posInPhase: Long
        val phaseDurationMs: Long
        val activeStepIndex: Int

        when {
            wrapped < pattern.inhaleMs -> {
                phase = Phase.INHALE
                posInPhase = wrapped
                phaseDurationMs = pattern.inhaleMs
                activeStepIndex = 0
            }
            pattern.hasHold && wrapped < holdEnd -> {
                phase = Phase.HOLD
                posInPhase = wrapped - pattern.inhaleMs
                phaseDurationMs = pattern.holdMs
                activeStepIndex = 1
            }
            else -> {
                phase = Phase.EXHALE
                posInPhase = wrapped - holdEnd
                phaseDurationMs = pattern.exhaleMs
                activeStepIndex = if (pattern.hasHold) 2 else 1
            }
        }

        val phaseDurationSec = ((phaseDurationMs + 999L) / 1000L).toInt().coerceAtLeast(1)
        val remainingSec = ((phaseDurationMs - posInPhase + 999L) / 1000L).toInt().coerceIn(1, phaseDurationSec)
        val phaseProgress = (posInPhase.toFloat() / phaseDurationMs.toFloat()).coerceIn(0f, 1f)
        val completedSteps = (phaseDurationSec - remainingSec + 1).coerceIn(1, phaseDurationSec)
        val steppedProgress = completedSteps.toFloat() / phaseDurationSec.toFloat()
        val cycleProgress = (wrapped.toFloat() / cycleMs.toFloat()).coerceIn(0f, 1f)

        return State(
            phase = phase,
            phaseProgress = phaseProgress,
            steppedPhaseProgress = steppedProgress,
            phaseSecondsRemaining = remainingSec,
            phaseDurationSeconds = phaseDurationSec,
            cycleProgress = cycleProgress,
            activeStepIndex = activeStepIndex,
            totalSteps = totalSteps,
        )
    }

    /**
     * Échelle visuelle d'un disque à [elapsedMs], éventuellement décalé de [offsetMs].
     * En mode [reduceMotion], renvoie une échelle fixe calme sans mouvement ni flash.
     */
    fun discScaleAt(
        elapsedMs: Long,
        offsetMs: Long = 0L,
        pattern: Pattern = Pattern.COHERENCE,
        reduceMotion: Boolean = false,
        minScale: Float = 0.62f,
        maxScale: Float = 1.0f,
        staticScale: Float = 0.84f,
    ): Float {
        if (reduceMotion) return staticScale
        val state = stateAt(elapsedMs - offsetMs, pattern)
        val span = maxScale - minScale
        return when (state.phase) {
            Phase.INHALE -> minScale + span * easeInOut(state.phaseProgress)
            Phase.HOLD -> maxScale
            Phase.EXHALE -> maxScale - span * easeInOut(state.phaseProgress)
        }
    }

    /**
     * Décide du repère haptique doux lors d'un changement de phase.
     * Aucun déclenchement à l'ouverture initiale ([previous] == null), ni à l'intérieur d'une même phase.
     */
    fun hapticCueForTransition(
        previous: Phase?,
        current: Phase,
        enabled: Boolean,
    ): HapticCue {
        if (!enabled || previous == null || previous == current) return HapticCue.NONE
        return when (current) {
            Phase.INHALE -> HapticCue.INHALE_START
            Phase.HOLD -> HapticCue.HOLD_START
            Phase.EXHALE -> HapticCue.EXHALE_START
        }
    }

    const val TICK_INTERVAL_MS = 250L
    const val REDUCED_MOTION_TICK_INTERVAL_MS = 500L

    /** Intervalle de rafraîchissement recommandé : 250 ms en mode fluide, 500 ms en mode sans mouvement. */
    fun tickIntervalMs(reduceMotion: Boolean): Long =
        if (reduceMotion) REDUCED_MOTION_TICK_INTERVAL_MS else TICK_INTERVAL_MS

    private fun easeInOut(t: Float): Float {
        val clamped = t.coerceIn(0f, 1f)
        return ((1.0 - cos(clamped * PI)) * 0.5).toFloat()
    }
}
