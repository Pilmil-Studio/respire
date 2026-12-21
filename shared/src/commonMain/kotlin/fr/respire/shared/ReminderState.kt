package fr.respire.shared

/** État du rappel quotidien local sur iOS, y compris le refus système des notifications. */
enum class ReminderState {
    DISABLED,
    ENABLED,
    PERMISSION_DENIED,
}

/** Transitions pures de l'état du rappel local. */
object ReminderStateLogic {
    fun initial(enabled: Boolean): ReminderState =
        if (enabled) ReminderState.ENABLED else ReminderState.DISABLED

    fun afterToggle(requestedEnabled: Boolean, permissionGranted: Boolean): ReminderState = when {
        !requestedEnabled -> ReminderState.DISABLED
        permissionGranted -> ReminderState.ENABLED
        else -> ReminderState.PERMISSION_DENIED
    }
}
