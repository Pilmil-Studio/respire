package fr.respire.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests unitaires des pas bornés utilisés par les boutons − / + des dialogues de réglages. */
class SettingStepperTest {

    @Test
    fun stepValue_incrementsAndDecrementsWithinBounds() {
        assertEquals(9, SettingStepper.stepValue(10, -1, 3, 60))
        assertEquals(11, SettingStepper.stepValue(10, 1, 3, 60))
    }

    @Test
    fun stepValue_clampsAtMinAndMax() {
        assertEquals(3, SettingStepper.stepValue(3, -1, 3, 60))
        assertEquals(60, SettingStepper.stepValue(60, 1, 3, 60))
        assertEquals(0, SettingStepper.stepValue(0, -5, 0, 23))
        assertEquals(23, SettingStepper.stepValue(22, 5, 0, 23))
    }

    @Test
    fun stepValue_clampsOutOfRangeCurrentValue() {
        assertEquals(3, SettingStepper.stepValue(-10, 1, 3, 60))
        assertEquals(60, SettingStepper.stepValue(100, -1, 3, 60))
    }

    @Test
    fun stepValue_handlesIntOverflowSafely() {
        assertEquals(60, SettingStepper.stepValue(Int.MAX_VALUE, 1, 3, 60))
        assertEquals(3, SettingStepper.stepValue(Int.MIN_VALUE, -1, 3, 60))
    }

    @Test(expected = IllegalArgumentException::class)
    fun stepValue_rejectsInvertedBounds() {
        SettingStepper.stepValue(5, 1, 10, 3)
    }

    @Test
    fun canStep_reflectsBoundsForAllRules() {
        for (rule in Rule.entries) {
            assertFalse(SettingStepper.canStepDown(rule.min, rule.min))
            assertTrue(SettingStepper.canStepUp(rule.min, rule.max))
            assertTrue(SettingStepper.canStepDown(rule.max, rule.min))
            assertFalse(SettingStepper.canStepUp(rule.max, rule.max))
        }
    }
}
