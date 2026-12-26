package io.github.advaithsrinivas05.banyan.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DatesTest {
    @Test
    fun leapDayNeedsALeapYearOnlyWhenTheYearIsKnown() {
        assertTrue(isValidDate(29, 2, null))
        assertTrue(isValidDate(29, 2, 2024))
        assertFalse(isValidDate(29, 2, 2023))
    }

    @Test
    fun rejectsImpossibleAndUnsetDates() {
        assertFalse(isValidDate(31, 4, null))
        assertFalse(isValidDate(0, 5, null))
        assertFalse(isValidDate(12, 0, 1990))
    }
}
