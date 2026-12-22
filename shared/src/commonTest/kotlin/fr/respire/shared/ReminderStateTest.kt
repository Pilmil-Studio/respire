package fr.respire.shared

import kotlin.test.Test
import kotlin.test.assertEquals

class ReminderStateTest {

    @Test
    fun initial_mapsStoredPreference() {
        assertEquals(ReminderState.DISABLED, ReminderStateLogic.initial(false))
        assertEquals(ReminderState.ENABLED, ReminderStateLogic.initial(true))
    }

    @Test
    fun afterToggle_handlesEnableDisableAndPermissionDenied() {
        assertEquals(
            ReminderState.ENABLED,
            ReminderStateLogic.afterToggle(requestedEnabled = true, permissionGranted = true),
        )
        assertEquals(
            ReminderState.PERMISSION_DENIED,
            ReminderStateLogic.afterToggle(requestedEnabled = true, permissionGranted = false),
        )
        assertEquals(
            ReminderState.DISABLED,
            ReminderStateLogic.afterToggle(requestedEnabled = false, permissionGranted = false),
        )
        assertEquals(
            ReminderState.DISABLED,
            ReminderStateLogic.afterToggle(requestedEnabled = false, permissionGranted = true),
        )
    }
}
