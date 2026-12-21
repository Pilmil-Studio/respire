package fr.respire.app

import fr.respire.shared.CoherenceTiming
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PauseCountdownTest {

    @Test
    fun phaseTransitionsFollowCoherenceTimingAt0_4_10_12Seconds() {
        val state = PauseCountdownState(initialSeconds = 12, elapsedMs = 0L)
        assertEquals(12, state.remainingSeconds)
        assertEquals(CoherenceTiming.Phase.INHALE, state.breathing.phase)

        val at4s = state.withElapsed(4_000L)
        assertEquals(8, at4s.remainingSeconds)
        assertEquals(CoherenceTiming.Phase.EXHALE, at4s.breathing.phase)

        val at10s = state.withElapsed(10_000L)
        assertEquals(2, at10s.remainingSeconds)
        assertEquals(CoherenceTiming.Phase.INHALE, at10s.breathing.phase)

        val at12s = state.withElapsed(12_000L)
        assertEquals(0, at12s.remainingSeconds)
        assertEquals(CoherenceTiming.Phase.INHALE, at12s.breathing.phase)
    }

    @Test
    fun breathingScaleMatchesPhaseDirectionAcrossRecreation() {
        // À 0 s (début d'inspiration) : minimum. À 4 s (début d'expiration) : maximum.
        assertEquals(0.62f, breathingScaleAt(0L), 0.001f)
        assertEquals(1.0f, breathingScaleAt(4_000L), 0.001f)

        // À 4,2 s (expiration après recréation) : le disque rétrécit (scale(4,2 s) < scale(4,0 s)).
        val at4200 = breathingScaleAt(4_200L)
        val at5000 = breathingScaleAt(5_000L)
        assertTrue(at4200 < 1.0f)
        assertTrue(at5000 < at4200)
        assertEquals(CoherenceTiming.Phase.EXHALE, PauseCountdownState(10, 4_200L).breathing.phase)
    }

    @Test
    fun unblockBeforeRecreationAppliesFreshDelayInsteadOfZero() {
        val resolved = resolveInitialCountdown(
            hasSavedState = true,
            wasBlocked = true,
            savedInitialSeconds = 0,
            savedElapsedMs = 0L,
            nowBlocked = false,
            freshInitialSeconds = 10,
        )
        assertEquals(10, resolved.remainingSeconds)
        assertEquals(0L, resolved.clampedElapsedMs)
    }

    @Test
    fun normalRecreationRestoresRemainingAndElapsed() {
        val resolved = resolveInitialCountdown(
            hasSavedState = true,
            wasBlocked = false,
            savedInitialSeconds = 10,
            savedElapsedMs = 4_200L,
            nowBlocked = false,
            freshInitialSeconds = 10,
        )
        assertEquals(6, resolved.remainingSeconds)
        assertEquals(CoherenceTiming.Phase.EXHALE, resolved.breathing.phase)
    }

    @Test
    fun negativeElapsedOrZeroInitialClampSafely() {
        val neg = PauseCountdownState(initialSeconds = 5, elapsedMs = -500L)
        assertEquals(5, neg.remainingSeconds)
        assertEquals(CoherenceTiming.Phase.INHALE, neg.breathing.phase)

        val blocked = PauseCountdownState(initialSeconds = 0, elapsedMs = 3_000L)
        assertEquals(0, blocked.remainingSeconds)

        val overrun = PauseCountdownState(initialSeconds = 5, elapsedMs = 9_500L)
        assertEquals(0, overrun.remainingSeconds)
    }
}
