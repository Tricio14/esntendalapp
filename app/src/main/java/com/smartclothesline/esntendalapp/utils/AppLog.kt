package com.smartclothesline.esntendalapp.utils

import android.util.Log
import com.smartclothesline.esntendalapp.BuildConfig

/**
 * Single entry point for app logging.
 * Debug builds: messages are sanitized with [LogSanitizer] and sent to Logcat.
 * Release builds: everything is dropped.
 */
object AppLog {
    fun d(tag: String, message: String) {
        if (BuildConfig.DEBUG) Log.d(tag, LogSanitizer.sanitize(message))
    }

    fun e(tag: String, message: String) {
        if (BuildConfig.DEBUG) Log.e(tag, LogSanitizer.sanitize(message))
    }
}
