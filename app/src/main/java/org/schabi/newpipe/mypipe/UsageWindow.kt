/*
 * SPDX-FileCopyrightText: 2026 MyPipe contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.schabi.newpipe.mypipe

import android.content.Context
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.schabi.newpipe.BuildConfig

/**
 * The daily time window in which MyPipe may be used.
 *
 * The window is compiled into the APK (see `MYPIPE_USAGE_WINDOW_*` in `ProjectConfig.kt`), so it
 * can neither be changed from inside the app nor be reset by clearing the app data.
 */
object UsageWindow {
    const val START_MINUTES: Int = BuildConfig.USAGE_WINDOW_START_MINUTES
    const val END_MINUTES: Int = BuildConfig.USAGE_WINDOW_END_MINUTES

    /** Fixed time zone, so that changing the device time zone does not shift the window. */
    @JvmField
    val ZONE: ZoneId = ZoneId.of(BuildConfig.USAGE_WINDOW_TIME_ZONE)

    /**
     * @return whether the app may be used right now. Uses [TrustedClock] when a trusted time is
     * known, otherwise the system time (and starts a background verification of it).
     */
    @JvmStatic
    fun isOpen(context: Context): Boolean {
        val trusted = TrustedClock.now(context)
        if (trusted == null) {
            TrustedClock.verifyInBackgroundIfNeeded(context)
        }
        return isOpenAt(trusted ?: System.currentTimeMillis(), ZONE)
    }

    @JvmStatic
    fun isOpenAt(epochMillis: Long, zone: ZoneId): Boolean = isOpenAtMinuteOfDay(minuteOfDay(epochMillis, zone), START_MINUTES, END_MINUTES)

    /**
     * @param minute minute of the day, 0 until 1439
     * @param start window start (inclusive)
     * @param end window end (exclusive); if smaller than [start] the window spans midnight
     */
    @JvmStatic
    fun isOpenAtMinuteOfDay(minute: Int, start: Int, end: Int): Boolean = if (start <= end) {
        minute in start until end
    } else {
        minute >= start || minute < end
    }

    /**
     * @return the next point in time at which the window opens, as seen from [epochMillis]
     */
    @JvmStatic
    fun nextOpening(epochMillis: Long, zone: ZoneId): ZonedDateTime {
        val now = Instant.ofEpochMilli(epochMillis).atZone(zone)
        val todayStart = now.toLocalDate().atTime(startTime()).atZone(zone)
        return if (todayStart.isAfter(now)) todayStart else todayStart.plusDays(1)
    }

    @JvmStatic
    fun startTime(): LocalTime = LocalTime.of(START_MINUTES / 60, START_MINUTES % 60)

    @JvmStatic
    fun endTime(): LocalTime = LocalTime.of((END_MINUTES / 60) % 24, END_MINUTES % 60)

    private fun minuteOfDay(epochMillis: Long, zone: ZoneId): Int {
        val time = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalTime()
        return time.hour * 60 + time.minute
    }
}
