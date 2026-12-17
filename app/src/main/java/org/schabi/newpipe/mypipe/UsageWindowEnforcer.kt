/*
 * SPDX-FileCopyrightText: 2026 MyPipe contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.schabi.newpipe.mypipe

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import java.util.concurrent.CopyOnWriteArraySet
import org.schabi.newpipe.ExitActivity
import org.schabi.newpipe.PanicResponderActivity

/**
 * Enforces [UsageWindow] for the whole app process:
 * - every activity that is resumed outside of the window is replaced by [LockActivity];
 * - while the process is alive, the window is re-checked periodically, so a running player
 *   (foreground, background or popup) is stopped as soon as the window closes.
 */
object UsageWindowEnforcer {
    private const val CHECK_INTERVAL_MS = 15_000L

    /** Activities that must keep working outside of the window. */
    private val EXEMPT_ACTIVITIES = setOf(
        LockActivity::class.java,
        ExitActivity::class.java,
        PanicResponderActivity::class.java
    )

    private val handler = Handler(Looper.getMainLooper())
    private val lockListeners = CopyOnWriteArraySet<Runnable>()
    private var resumedActivity: Activity? = null
    private lateinit var app: Application

    private val periodicCheck = object : Runnable {
        override fun run() {
            check()
            handler.postDelayed(this, CHECK_INTERVAL_MS)
        }
    }

    @JvmStatic
    fun start(application: Application) {
        app = application
        application.registerActivityLifecycleCallbacks(object : SimpleLifecycleCallbacks() {
            override fun onActivityResumed(activity: Activity) {
                resumedActivity = activity
                if (!UsageWindow.isOpen(activity)) {
                    lockListeners.forEach { it.run() }
                    showLockScreen(activity)
                }
            }

            override fun onActivityPaused(activity: Activity) {
                if (resumedActivity === activity) {
                    resumedActivity = null
                }
            }
        })
        handler.removeCallbacks(periodicCheck)
        handler.post(periodicCheck)
    }

    /**
     * Registers a callback that is run on the main thread whenever the window is found closed,
     * e.g. to stop the player.
     */
    @JvmStatic
    fun addLockListener(listener: Runnable) {
        lockListeners.add(listener)
    }

    @JvmStatic
    fun removeLockListener(listener: Runnable) {
        lockListeners.remove(listener)
    }

    private fun check() {
        if (!UsageWindow.isOpen(app)) {
            lockListeners.forEach { it.run() }
            resumedActivity?.let { showLockScreen(it) }
        }
    }

    private fun showLockScreen(activity: Activity) {
        if (activity.javaClass in EXEMPT_ACTIVITIES) {
            return
        }
        activity.startActivity(
            Intent(activity, LockActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        activity.finishAffinity()
    }

    private abstract class SimpleLifecycleCallbacks : Application.ActivityLifecycleCallbacks {
        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
        override fun onActivityStarted(activity: Activity) = Unit
        override fun onActivityResumed(activity: Activity) = Unit
        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivityStopped(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) = Unit
    }
}
