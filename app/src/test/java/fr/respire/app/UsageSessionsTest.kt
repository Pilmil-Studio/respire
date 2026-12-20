package fr.respire.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UsageSessionsTest {
    private val sessions = UsageSessions()
    private val pkg = "app.example.feed"
    private val tenMinutes = 600_000L
    private val firstGrant = UsageSessions.Grant(tenMinutes, UsageSessions.Summary())

    @Test
    fun shortReturnResumesRemainingTimeAndCountsAnotherOpening() {
        sessions.enter(pkg, 0L) { firstGrant }
        sessions.leave(240_000L)
        assertNull(sessions.remaining(270_000L))

        sessions.enter(pkg, 270_000L) { null }
        assertEquals(360_000L, sessions.remaining(270_000L))
        assertNull(sessions.finishIfExpired(629_999L))
        assertEquals(UsageSessions.Summary(600_000L, 2), sessions.finishIfExpired(630_000L))
    }

    @Test
    fun longAbsenceRequiresAnotherGrantAndStartsFresh() {
        sessions.enter(pkg, 0L) { firstGrant }
        sessions.leave(240_000L)
        sessions.enter(pkg, 300_000L) { null }
        assertNull(sessions.remaining(300_000L))

        sessions.enter(pkg, 310_000L) { firstGrant }
        assertEquals(UsageSessions.Summary(600_000L, 1), sessions.finishIfExpired(910_000L))
    }

    @Test
    fun extensionSumsForegroundTimeWithoutCountingTheBreathingPause() {
        sessions.enter(pkg, 0L) { firstGrant }
        val previous = requireNotNull(sessions.finishIfExpired(tenMinutes))
        assertEquals(UsageSessions.Summary(600_000L, 1), previous)

        sessions.enter(pkg, 615_000L) { UsageSessions.Grant(tenMinutes, previous) }
        assertEquals(UsageSessions.Summary(1_200_000L, 2), sessions.finishIfExpired(1_215_000L))
    }

    @Test
    fun unlockingResumesTheSameOpening() {
        sessions.enter(pkg, 0L) { firstGrant }
        sessions.leave(240_000L)
        sessions.enter(pkg, 270_000L, countOpening = false) { null }
        assertEquals(UsageSessions.Summary(600_000L, 1), sessions.finishIfExpired(630_000L))
    }

    @Test
    fun switchingBetweenTargetsKeepsSeparateBudgets() {
        val other = "app.example.videos"
        sessions.enter(pkg, 0L) { firstGrant }
        sessions.enter(other, 20_000L) { firstGrant }
        sessions.enter(pkg, 50_000L) { null }
        assertEquals(580_000L, sessions.remaining(50_000L))
        sessions.enter(other, 60_000L) { null }
        assertEquals(570_000L, sessions.remaining(60_000L))
    }
}
