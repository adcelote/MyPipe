/*
 * SPDX-FileCopyrightText: 2026 MyPipe contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.schabi.newpipe.mypipe

import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageWindowTest {
    private val berlin = ZoneId.of("Europe/Berlin")

    private fun millis(hour: Int, minute: Int, zone: ZoneId = berlin): Long = ZonedDateTime.of(2026, 12, 17, hour, minute, 0, 0, zone).toInstant().toEpochMilli()

    @Test
    fun windowWithinOneDay() {
        assertFalse(UsageWindow.isOpenAtMinuteOfDay(18 * 60 + 59, 19 * 60, 20 * 60))
        assertTrue(UsageWindow.isOpenAtMinuteOfDay(19 * 60, 19 * 60, 20 * 60))
        assertTrue(UsageWindow.isOpenAtMinuteOfDay(19 * 60 + 59, 19 * 60, 20 * 60))
        assertFalse(UsageWindow.isOpenAtMinuteOfDay(20 * 60, 19 * 60, 20 * 60))
    }

    @Test
    fun windowSpanningMidnight() {
        assertTrue(UsageWindow.isOpenAtMinuteOfDay(23 * 60, 22 * 60, 60))
        assertTrue(UsageWindow.isOpenAtMinuteOfDay(30, 22 * 60, 60))
        assertFalse(UsageWindow.isOpenAtMinuteOfDay(60, 22 * 60, 60))
        assertFalse(UsageWindow.isOpenAtMinuteOfDay(12 * 60, 22 * 60, 60))
    }

    @Test
    fun configuredWindowIsSevenToEightPm() {
        assertFalse(UsageWindow.isOpenAt(millis(18, 59), berlin))
        assertTrue(UsageWindow.isOpenAt(millis(19, 30), berlin))
        assertFalse(UsageWindow.isOpenAt(millis(20, 0), berlin))
    }

    @Test
    fun otherDeviceTimeZoneDoesNotShiftWindow() {
        // 19:30 in New York is 01:30 in Berlin: must stay closed
        val newYorkEvening = millis(19, 30, ZoneId.of("America/New_York"))
        assertFalse(UsageWindow.isOpenAt(newYorkEvening, UsageWindow.ZONE))
    }

    @Test
    fun nextOpening() {
        assertEquals(
            ZonedDateTime.of(2026, 12, 17, 19, 0, 0, 0, berlin),
            UsageWindow.nextOpening(millis(10, 0), berlin)
        )
        assertEquals(
            ZonedDateTime.of(2026, 12, 18, 19, 0, 0, 0, berlin),
            UsageWindow.nextOpening(millis(20, 30), berlin)
        )
    }
}
