package fr.respire.app

import org.junit.Assert.assertEquals
import org.junit.Test

class ServiceStatusTest {
    private val connection = PauseConnection()
    private val first = Any()

    @Test
    fun activationRequiresBothPermissionAndConnection() {
        assertEquals(ServiceStatus.OFF, connection.status(false))
        assertEquals(ServiceStatus.WAITING, connection.status(true))
        connection.connect(first)
        assertEquals(ServiceStatus.CONNECTED, connection.status(true))
        assertEquals(ServiceStatus.OFF, connection.status(false))
        connection.disconnect(first)
        assertEquals(ServiceStatus.OFF, connection.status(false))
    }

    @Test
    fun lossAndReconnectionWhileStillEnabled() {
        connection.connect(first)
        connection.disconnect(first)
        assertEquals(ServiceStatus.WAITING, connection.status(true))
        val next = Any()
        connection.connect(next)
        connection.disconnect(first)
        assertEquals(ServiceStatus.CONNECTED, connection.status(true))
        connection.disconnect(next)
        assertEquals(ServiceStatus.WAITING, connection.status(true))
    }
}
