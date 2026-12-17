/*
 * SPDX-FileCopyrightText: 2026 NewPipe e.V. <https://newpipe-ev.de>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

const val NEWPIPE_VERSION_SDK_COMPILE_MAJOR = 37
const val NEWPIPE_VERSION_SDK_COMPILE_MINOR = 0
const val NEWPIPE_VERSION_SDK_MIN = 23
const val NEWPIPE_VERSION_SDK_TARGET = 35

const val NEWPIPE_VERSION_CODE = 1017
const val NEWPIPE_VERSION_NAME = "0.29.3"

const val NEWPIPE_APPLICATION_ID_OLD = "org.schabi.newpipe"
const val NEWPIPE_APPLICATION_ID_NEW = "net.newpipe.app"

// MyPipe fork configuration
const val MYPIPE_APPLICATION_ID = "de.adcelote.mypipe"
const val MYPIPE_APP_NAME = "MyPipe"

// Daily usage window in minutes after local midnight (start inclusive, end exclusive).
// Fixed at build time on purpose: it cannot be changed from inside the app.
const val MYPIPE_USAGE_WINDOW_START_MINUTES = 19 * 60
const val MYPIPE_USAGE_WINDOW_END_MINUTES = 20 * 60
// Time zone of the window. Fixed as well, so changing the device time zone does not shift it.
const val MYPIPE_USAGE_WINDOW_TIME_ZONE = "Europe/Berlin"
