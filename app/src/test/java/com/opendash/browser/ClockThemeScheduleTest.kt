package com.opendash.browser

import com.opendash.browser.ui.theme.ClockThemeSchedule
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClockThemeScheduleTest {
    @Test
    fun standardDayNightScheduleWorks() {
        assertFalse(ClockThemeSchedule.isDaytime(hour = 5, dayStartHour = 6, nightStartHour = 18))
        assertTrue(ClockThemeSchedule.isDaytime(hour = 6, dayStartHour = 6, nightStartHour = 18))
        assertTrue(ClockThemeSchedule.isDaytime(hour = 12, dayStartHour = 6, nightStartHour = 18))
        assertTrue(ClockThemeSchedule.isDaytime(hour = 17, dayStartHour = 6, nightStartHour = 18))
        assertFalse(ClockThemeSchedule.isDaytime(hour = 18, dayStartHour = 6, nightStartHour = 18))
        assertFalse(ClockThemeSchedule.isDaytime(hour = 23, dayStartHour = 6, nightStartHour = 18))
    }

    @Test
    fun wrappedScheduleWorks() {
        // Day starts at 20:00, night starts at 06:00
        assertTrue(ClockThemeSchedule.isDaytime(hour = 22, dayStartHour = 20, nightStartHour = 6))
        assertTrue(ClockThemeSchedule.isDaytime(hour = 3, dayStartHour = 20, nightStartHour = 6))
        assertFalse(ClockThemeSchedule.isDaytime(hour = 12, dayStartHour = 20, nightStartHour = 6))
    }
}
