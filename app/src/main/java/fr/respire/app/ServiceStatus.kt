package fr.respire.app

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ServiceStatus { OFF, WAITING, CONNECTED }

/** Le service et l’activité partagent le même processus. Ne pas retenir de contexte Android. */
internal class PauseConnection {
    private val owner = MutableStateFlow<Any?>(null)
    val changes = owner.asStateFlow()

    fun connect(token: Any) {
        owner.value = token
    }

    fun disconnect(token: Any) {
        // Une ancienne instance peut se terminer après la connexion de la suivante.
        owner.compareAndSet(token, null)
    }

    fun status(enabled: Boolean): ServiceStatus = when {
        !enabled -> ServiceStatus.OFF
        owner.value == null -> ServiceStatus.WAITING
        else -> ServiceStatus.CONNECTED
    }
}
