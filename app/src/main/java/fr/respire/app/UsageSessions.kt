package fr.respire.app

/** Temps au premier plan, mesuré avec une horloge monotone. */
internal class UsageSessions {
    data class Summary(val usedMs: Long = 0L, val opens: Int = 0)
    data class Grant(val durationMs: Long, val previous: Summary)

    private data class Session(
        var usedMs: Long,
        var remainingMs: Long,
        var opens: Int,
        var leftAt: Long,
    )

    private val sessions = mutableMapOf<String, Session>()
    private var activePkg: String? = null
    private var enteredAt = 0L

    fun enter(pkg: String, now: Long, countOpening: Boolean = true, takeGrant: () -> Grant?) {
        leave(now)
        sessions.values.removeAll { now - it.leftAt >= RETURN_WINDOW_MS }
        val grant = takeGrant()
        if (grant != null) {
            sessions[pkg] = Session(
                usedMs = grant.previous.usedMs,
                remainingMs = grant.durationMs,
                opens = grant.previous.opens + 1,
                leftAt = now,
            )
        } else {
            val session = sessions[pkg] ?: return
            if (countOpening) session.opens++
        }
        activePkg = pkg
        enteredAt = now
    }

    fun remaining(now: Long): Long? {
        val pkg = activePkg ?: return null
        val session = sessions.getValue(pkg)
        return (session.remainingMs - (now - enteredAt)).coerceAtLeast(0L)
    }

    fun leave(now: Long) {
        val pkg = activePkg ?: return
        val session = sessions.getValue(pkg)
        val elapsed = now - enteredAt
        session.usedMs += elapsed
        session.remainingMs = (session.remainingMs - elapsed).coerceAtLeast(0L)
        session.leftAt = now
        activePkg = null
    }

    fun finishIfExpired(now: Long): Summary? {
        val pkg = activePkg ?: return null
        if (remaining(now) != 0L) return null
        leave(now)
        return sessions.remove(pkg)?.let { Summary(it.usedMs, it.opens) }
    }

    companion object {
        private const val RETURN_WINDOW_MS = 60_000L
    }
}
