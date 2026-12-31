package fr.respire.app

import org.junit.Assert.assertEquals
import org.junit.Test

class PauseClockTest {

    @Test
    fun initialRemainingUsesComputedDelayUnlessSavedOrBlocked() {
        assertEquals(10_000L, PauseClock.resolveInitialRemainingMs(null, blocked = false, computedDelaySeconds = 10))
        assertEquals(6_400L, PauseClock.resolveInitialRemainingMs(6_400L, blocked = false, computedDelaySeconds = 10))
        assertEquals(0L, PauseClock.resolveInitialRemainingMs(6_400L, blocked = true, computedDelaySeconds = 10))
        assertEquals(0L, PauseClock.resolveInitialRemainingMs(-500L, blocked = false, computedDelaySeconds = 10))
        assertEquals(0L, PauseClock.resolveInitialRemainingMs(null, blocked = false, computedDelaySeconds = -3))
    }

    @Test
    fun unblockBeforeRecreationAppliesFreshDelayInsteadOfZero() {
        assertEquals(
            10_000L,
            PauseClock.resolveInitialRemainingMs(
                savedRemainingMs = 0L,
                blocked = false,
                computedDelaySeconds = 10,
                wasBlocked = true,
            ),
        )
        assertEquals(
            0L,
            PauseClock.resolveInitialRemainingMs(
                savedRemainingMs = 0L,
                blocked = false,
                computedDelaySeconds = 10,
                wasBlocked = false,
            ),
        )
    }

    @Test
    fun remainingSecondsRoundsUpUntilZero() {
        assertEquals(0, PauseClock.remainingSeconds(0L))
        assertEquals(0, PauseClock.remainingSeconds(-10L))
        assertEquals(1, PauseClock.remainingSeconds(1L))
        assertEquals(1, PauseClock.remainingSeconds(1_000L))
        assertEquals(2, PauseClock.remainingSeconds(1_001L))
        assertEquals(10, PauseClock.remainingSeconds(10_000L))
    }

    @Test
    fun monotonicAdvanceNeverRewindsOrUnderflows() {
        assertEquals(9_750L, PauseClock.advanceRemainingMs(10_000L, 250L))
        assertEquals(10_000L, PauseClock.advanceRemainingMs(10_000L, -500L))
        assertEquals(0L, PauseClock.advanceRemainingMs(200L, 500L))

        assertEquals(4_250L, PauseClock.advanceBreathElapsedMs(4_000L, 250L))
        assertEquals(4_000L, PauseClock.advanceBreathElapsedMs(4_000L, -100L))
        assertEquals(0L, PauseClock.resolveInitialBreathElapsedMs(null))
        assertEquals(0L, PauseClock.resolveInitialBreathElapsedMs(-50L))
        assertEquals(3_200L, PauseClock.resolveInitialBreathElapsedMs(3_200L))
    }

    @Test
    fun translucentPauseAndResumeResyncsDiscInterpolationIncludingAtZeroCountdown() {
        // À t = 2 s (« Inspirer »), une activité translucide recouvre la pause pendant 5 s sans onStop.
        val pausedAtMs = 2_000L
        // Pendant onPause (clockRunning = false), l'interpolation ne dérive pas malgré 5 s écoulées.
        assertEquals(
            2_000L,
            PauseClock.interpolateBreathElapsedMs(
                anchorElapsedMs = pausedAtMs,
                frameDeltaMs = 5_000L,
                clockRunning = false,
            ),
        )
        // À onResume (y compris si remainingMs vaut déjà 0), l'interpolation repart de 2 000 ms.
        assertEquals(0L, PauseClock.advanceRemainingMs(0L, 250L))
        assertEquals(
            2_080L,
            PauseClock.interpolateBreathElapsedMs(
                anchorElapsedMs = pausedAtMs,
                frameDeltaMs = 80L,
                clockRunning = true,
            ),
        )
        val afterFirstTick = PauseClock.advanceBreathElapsedMs(pausedAtMs, 250L)
        assertEquals(2_250L, afterFirstTick)
        assertEquals(
            2_310L,
            PauseClock.interpolateBreathElapsedMs(
                anchorElapsedMs = afterFirstTick,
                frameDeltaMs = 60L,
                clockRunning = true,
            ),
        )
    }
}
