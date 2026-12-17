/*
 * SPDX-FileCopyrightText: 2026 MyPipe contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.schabi.newpipe.mypipe

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import androidx.core.content.edit
import java.util.Date
import java.util.concurrent.atomic.AtomicBoolean
import okhttp3.Request
import org.schabi.newpipe.App
import org.schabi.newpipe.DownloaderImpl

/**
 * A clock that can not be fooled by changing the system time.
 *
 * Every HTTP response NewPipe receives anyway (YouTube, PeerTube, ...) carries a `Date` header.
 * The most recent server time is stored together with [SystemClock.elapsedRealtime], which is
 * monotonic and can not be changed by the user. As long as the device has not been rebooted since,
 * the real time is `serverTime + (elapsedNow - elapsedAtServerTime)`.
 *
 * No additional servers are contacted: the only request this class makes itself is a `HEAD` request
 * to YouTube, a host the app talks to anyway, and only when no trusted time is known yet.
 */
object TrustedClock {
    private const val TAG = "MyPipeTrustedClock"
    private const val PREFS_NAME = "mypipe_trusted_clock"
    private const val KEY_SERVER_TIME = "server_time"
    private const val KEY_ELAPSED = "elapsed_realtime"
    private const val KEY_BOOT_COUNT = "boot_count"
    private const val VERIFY_URL = "https://www.youtube.com/"

    private val verificationRunning = AtomicBoolean(false)

    /**
     * @return the trusted current time in milliseconds since epoch, or `null` if no server time
     * has been seen since the last reboot.
     */
    @JvmStatic
    fun now(context: Context): Long? {
        val prefs = prefs(context)
        val serverTime = prefs.getLong(KEY_SERVER_TIME, -1L)
        val elapsedAtServerTime = prefs.getLong(KEY_ELAPSED, -1L)
        val bootCount = prefs.getInt(KEY_BOOT_COUNT, -1)
        if (serverTime < 0 || elapsedAtServerTime < 0) {
            return null
        }

        val elapsedNow = SystemClock.elapsedRealtime()
        if (elapsedNow < elapsedAtServerTime || bootCount != currentBootCount(context)) {
            // the device was rebooted, so the stored anchor is meaningless
            return null
        }
        return serverTime + (elapsedNow - elapsedAtServerTime)
    }

    /**
     * Called for every HTTP response the app receives, with the value of its `Date` header.
     */
    @JvmStatic
    fun onServerDate(context: Context, serverDate: Date?) {
        if (serverDate == null) {
            return
        }
        prefs(context).edit {
            putLong(KEY_SERVER_TIME, serverDate.time)
            putLong(KEY_ELAPSED, SystemClock.elapsedRealtime())
            putInt(KEY_BOOT_COUNT, currentBootCount(context))
        }
    }

    /**
     * Called by [DownloaderImpl] for every response. Does nothing if the app is not initialized
     * (e.g. in unit tests).
     */
    @JvmStatic
    fun onNetworkResponse(serverDate: Date?) {
        val context = try {
            App.instance
        } catch (e: UninitializedPropertyAccessException) {
            return
        }
        onServerDate(context, serverDate)
    }

    /**
     * Fetches the server time in the background if no trusted time is known yet.
     * Results are picked up by the next check of [UsageWindowEnforcer].
     */
    @JvmStatic
    fun verifyInBackgroundIfNeeded(context: Context) {
        if (now(context) != null || !verificationRunning.compareAndSet(false, true)) {
            return
        }
        val appContext = context.applicationContext
        Thread({
            try {
                val request = Request.Builder().head().url(VERIFY_URL).build()
                DownloaderImpl.getInstance().client.newCall(request).execute().use { response ->
                    onServerDate(appContext, response.headers.getDate("Date"))
                }
            } catch (e: Exception) {
                // offline: nothing can be streamed anyway, try again on the next check
                Log.i(TAG, "Could not verify time: ${e.message}")
            } finally {
                verificationRunning.set(false)
            }
        }, "MyPipeTimeVerification").start()
    }

    private fun currentBootCount(context: Context): Int = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)
    } else {
        0
    }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
