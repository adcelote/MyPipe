/*
 * SPDX-FileCopyrightText: 2026 MyPipe contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.schabi.newpipe.mypipe

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import org.schabi.newpipe.MainActivity
import org.schabi.newpipe.R

/**
 * Shown instead of the app whenever it is used outside of [UsageWindow].
 */
class LockActivity : AppCompatActivity() {
    private val handler = Handler(Looper.getMainLooper())
    private val refresh = object : Runnable {
        override fun run() {
            update()
            handler.postDelayed(this, REFRESH_INTERVAL_MS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mypipe_lock)
    }

    override fun onResume() {
        super.onResume()
        handler.post(refresh)
    }

    override fun onPause() {
        handler.removeCallbacks(refresh)
        super.onPause()
    }

    private fun update() {
        if (UsageWindow.isOpen(this)) {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
            finish()
            return
        }

        val timeFormat = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
        findViewById<TextView>(R.id.mypipe_lock_message).text = getString(
            R.string.mypipe_lock_message,
            UsageWindow.startTime().format(timeFormat),
            UsageWindow.endTime().format(timeFormat)
        )

        val now = TrustedClock.now(this) ?: System.currentTimeMillis()
        val next = UsageWindow.nextOpening(now, UsageWindow.ZONE)
        findViewById<TextView>(R.id.mypipe_lock_next).text = getString(
            R.string.mypipe_lock_next_opening,
            next.format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT))
        )
    }

    companion object {
        private const val REFRESH_INTERVAL_MS = 15_000L
    }
}
