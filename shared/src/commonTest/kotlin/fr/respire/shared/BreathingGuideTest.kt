package fr.respire.shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class BreathingGuideTest {

    @Test
    fun guidedPatternCyclesThroughInhaleHoldAndExhale() {
        val start = BreathingGuide.stateAt(0L, BreathingGuide.Pattern.GUIDED)
        assertEquals(BreathingGuide.Phase.INHALE, start.phase)
        assertEquals(4, start.phaseSecondsRemaining)
        assertEquals(4, start.phaseDurationSeconds)
        assertEquals(0, start.activeStepIndex)
        assertEquals(3, start.totalSteps)
        assertEquals(0.25f, start.steppedPhaseProgress)

        val endInhale = BreathingGuide.stateAt(3_999L, BreathingGuide.Pattern.GUIDED)
        assertEquals(BreathingGuide.Phase.INHALE, endInhale.phase)
        assertEquals(1, endInhale.phaseSecondsRemaining)
        assertEquals(1.0f, endInhale.steppedPhaseProgress)

        val hold = BreathingGuide.stateAt(4_000L, BreathingGuide.Pattern.GUIDED)
        assertEquals(BreathingGuide.Phase.HOLD, hold.phase)
        assertEquals(1, hold.phaseSecondsRemaining)
        assertEquals(1, hold.phaseDurationSeconds)
        assertEquals(1, hold.activeStepIndex)
        assertEquals(1.0f, hold.steppedPhaseProgress)

        val startExhale = BreathingGuide.stateAt(5_000L, BreathingGuide.Pattern.GUIDED)
        assertEquals(BreathingGuide.Phase.EXHALE, startExhale.phase)
        assertEquals(5, startExhale.phaseSecondsRemaining)
        assertEquals(5, startExhale.phaseDurationSeconds)
        assertEquals(2, startExhale.activeStepIndex)
        assertEquals(0.2f, startExhale.steppedPhaseProgress)

        val endExhale = BreathingGuide.stateAt(9_999L, BreathingGuide.Pattern.GUIDED)
        assertEquals(BreathingGuide.Phase.EXHALE, endExhale.phase)
        assertEquals(1, endExhale.phaseSecondsRemaining)
        assertEquals(1.0f, endExhale.steppedPhaseProgress)

        val wrapped = BreathingGuide.stateAt(10_000L, BreathingGuide.Pattern.GUIDED)
        assertEquals(BreathingGuide.Phase.INHALE, wrapped.phase)
        assertEquals(4, wrapped.phaseSecondsRemaining)
        assertEquals(0, wrapped.activeStepIndex)
    }

    @Test
    fun defaultPatternIsCoherenceFourSix() {
        val inhale = BreathingGuide.stateAt(2_000L)
        assertEquals(BreathingGuide.Phase.INHALE, inhale.phase)
        assertEquals(2, inhale.totalSteps)

        val exhale = BreathingGuide.stateAt(4_000L)
        assertEquals(BreathingGuide.Phase.EXHALE, exhale.phase)
        assertEquals(6, exhale.phaseSecondsRemaining)
        assertEquals(2, exhale.totalSteps)
    }

    @Test
    fun coherencePatternSkipsHoldPhaseCleanly() {
        val pattern = BreathingGuide.Pattern.COHERENCE
        assertEquals(2, pattern.phases.size)

        val inhale = BreathingGuide.stateAt(2_000L, pattern)
        assertEquals(BreathingGuide.Phase.INHALE, inhale.phase)
        assertEquals(0, inhale.activeStepIndex)
        assertEquals(2, inhale.totalSteps)

        val exhale = BreathingGuide.stateAt(4_000L, pattern)
        assertEquals(BreathingGuide.Phase.EXHALE, exhale.phase)
        assertEquals(6, exhale.phaseSecondsRemaining)
        assertEquals(1, exhale.activeStepIndex)
        assertEquals(2, exhale.totalSteps)
    }

    @Test
    fun negativeAndMultiCycleElapsedTimesWrap() {
        val neg = BreathingGuide.stateAt(-1L, BreathingGuide.Pattern.GUIDED)
        assertEquals(BreathingGuide.Phase.EXHALE, neg.phase)
        assertEquals(1, neg.phaseSecondsRemaining)

        val multi = BreathingGuide.stateAt(24_500L, BreathingGuide.Pattern.GUIDED)
        assertEquals(BreathingGuide.Phase.HOLD, multi.phase)
        assertEquals(1, multi.phaseSecondsRemaining)
    }

    @Test
    fun discScaleIsStaticWhenReduceMotionEnabledAndSmoothOtherwise() {
        val staticStart = BreathingGuide.discScaleAt(0L, pattern = BreathingGuide.Pattern.GUIDED, reduceMotion = true)
        val staticHold = BreathingGuide.discScaleAt(4_500L, pattern = BreathingGuide.Pattern.GUIDED, reduceMotion = true)
        val staticExhale = BreathingGuide.discScaleAt(7_500L, pattern = BreathingGuide.Pattern.GUIDED, reduceMotion = true)
        assertEquals(0.84f, staticStart)
        assertEquals(0.84f, staticHold)
        assertEquals(0.84f, staticExhale)

        val s0 = BreathingGuide.discScaleAt(0L, pattern = BreathingGuide.Pattern.GUIDED, reduceMotion = false)
        val sMidInhale = BreathingGuide.discScaleAt(2_000L, pattern = BreathingGuide.Pattern.GUIDED, reduceMotion = false)
        val sHold = BreathingGuide.discScaleAt(4_500L, pattern = BreathingGuide.Pattern.GUIDED, reduceMotion = false)
        val sMidExhale = BreathingGuide.discScaleAt(7_500L, pattern = BreathingGuide.Pattern.GUIDED, reduceMotion = false)
        assertEquals(0.62f, s0, 0.001f)
        assertTrue(sMidInhale > s0 && sMidInhale < 1.0f)
        assertEquals(1.0f, sHold, 0.001f)
        assertTrue(sMidExhale < 1.0f && sMidExhale > 0.62f)
    }

    @Test
    fun hapticCueFiresOnlyOnPhaseTransitionWhenEnabled() {
        assertEquals(
            BreathingGuide.HapticCue.NONE,
            BreathingGuide.hapticCueForTransition(null, BreathingGuide.Phase.INHALE, enabled = true),
        )
        assertEquals(
            BreathingGuide.HapticCue.NONE,
            BreathingGuide.hapticCueForTransition(BreathingGuide.Phase.INHALE, BreathingGuide.Phase.INHALE, enabled = true),
        )
        assertEquals(
            BreathingGuide.HapticCue.NONE,
            BreathingGuide.hapticCueForTransition(BreathingGuide.Phase.INHALE, BreathingGuide.Phase.HOLD, enabled = false),
        )
        assertEquals(
            BreathingGuide.HapticCue.HOLD_START,
            BreathingGuide.hapticCueForTransition(BreathingGuide.Phase.INHALE, BreathingGuide.Phase.HOLD, enabled = true),
        )
        assertEquals(
            BreathingGuide.HapticCue.EXHALE_START,
            BreathingGuide.hapticCueForTransition(BreathingGuide.Phase.HOLD, BreathingGuide.Phase.EXHALE, enabled = true),
        )
        assertEquals(
            BreathingGuide.HapticCue.INHALE_START,
            BreathingGuide.hapticCueForTransition(BreathingGuide.Phase.EXHALE, BreathingGuide.Phase.INHALE, enabled = true),
        )
    }

    @Test
    fun tickIntervalAndPatternValidation() {
        assertEquals(250L, BreathingGuide.tickIntervalMs(reduceMotion = false))
        assertEquals(500L, BreathingGuide.tickIntervalMs(reduceMotion = true))
        assertFailsWith<IllegalArgumentException> { BreathingGuide.Pattern(0L, 1_000L, 5_000L) }
        assertFailsWith<IllegalArgumentException> { BreathingGuide.Pattern(4_000L, -1L, 5_000L) }
        assertFailsWith<IllegalArgumentException> { BreathingGuide.Pattern(4_000L, 1_000L, 0L) }
    }
}
