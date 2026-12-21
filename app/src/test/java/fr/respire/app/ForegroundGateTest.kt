package fr.respire.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ForegroundGateTest {
    private val pkgA = "app.example.a"
    private val pkgB = "app.example.b"

    @Test
    fun rapidSwitchDoesNotPinDebouncedTargetAsCurrentPackage() {
        val gate = ForegroundGate(debounceMs = 1500L)

        assertTrue(gate.shouldProcessWindow(pkgA))
        assertTrue(gate.tryTrigger(pkgA, 1000L))
        assertEquals(pkgA, gate.currentPackage)

        // Passage bref par une autre fenêtre B à t = 1500 ms.
        assertTrue(gate.shouldProcessWindow(pkgB))
        gate.acceptForeground(pkgB)
        assertEquals(pkgB, gate.currentPackage)

        // Retour sur A à t = 2000 ms (dans la fenêtre d'anti-rebond) : rejeté sans figer currentPackage sur A ni sur B.
        assertTrue(gate.shouldProcessWindow(pkgA))
        assertFalse(gate.tryTrigger(pkgA, 2000L))
        assertNull(gate.currentPackage)
        assertTrue(gate.shouldProcessWindow(pkgB))

        // Nouvel événement de A à t = 2600 ms (hors anti-rebond) : toujours admissible.
        assertTrue(gate.shouldProcessWindow(pkgA))
        assertTrue(gate.tryTrigger(pkgA, 2600L))
        assertEquals(pkgA, gate.currentPackage)
    }

    @Test
    fun debouncedSwitchDoesNotBlockResumingPreviousPackageSession() {
        val gate = ForegroundGate(debounceMs = 1500L)
        val sessions = UsageSessions()
        val grantB = UsageSessions.Grant(600_000L, UsageSessions.Summary())

        assertTrue(gate.tryTrigger(pkgA, 0L))

        // Passage sur B (session autorisée).
        assertTrue(gate.shouldProcessWindow(pkgB))
        sessions.enter(pkgB, 700L, countOpening = gate.isNewPackage(pkgB)) { grantB }
        gate.acceptForeground(pkgB)

        // Retour rapide sur A : stopCounting() clôt B, puis tryTrigger(A) est rejeté.
        sessions.leave(1200L)
        assertFalse(gate.tryTrigger(pkgA, 1200L))
        assertNull(gate.currentPackage)

        // Le retour sur B reste admissible et reprend le décompte de sa session.
        assertTrue(gate.shouldProcessWindow(pkgB))
        sessions.enter(pkgB, 1400L, countOpening = gate.isNewPackage(pkgB)) { null }
        assertEquals(599_500L, sessions.remaining(1400L))
    }

    @Test
    fun firstTriggerShortlyAfterBootIsNotDebounced() {
        val gate = ForegroundGate(debounceMs = 1500L)

        assertTrue(gate.tryTrigger(pkgA, 200L))
        assertEquals(pkgA, gate.currentPackage)
        assertFalse(gate.tryTrigger(pkgA, 1699L))
        assertTrue(gate.tryTrigger(pkgA, 1700L))
    }

    @Test
    fun screenOffAllowsReprocessingSamePackageOnUnlock() {
        val gate = ForegroundGate(debounceMs = 1500L)
        gate.acceptForeground(pkgA)
        assertFalse(gate.shouldProcessWindow(pkgA))

        gate.onScreenOff()
        assertFalse(gate.shouldScheduleScreenResume(canCount = false))
        assertTrue(gate.shouldScheduleScreenResume(canCount = true))
        assertTrue(gate.shouldProcessWindow(pkgA))
        assertFalse(gate.isNewPackage(pkgA))

        gate.clearScreenSuspended()
        assertFalse(gate.shouldScheduleScreenResume(canCount = true))
        assertFalse(gate.shouldProcessWindow(pkgA))
    }
}
