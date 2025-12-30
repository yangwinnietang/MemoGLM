package com.example.open_autoglm_android.util

import android.content.Context
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ErrorLogger {
    private const val TAG = "ErrorLogger"
    private val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())

    fun log(context: Context, tag: String, message: String) {
        Log.e(tag, message)
        runCatching {
            val logDir = File(context.getExternalFilesDir("logs"), "")
            if (!logDir.exists()) {
                logDir.mkdirs()
            }
            val logFile = File(logDir, "error_log.txt")
            val timestamp = formatter.format(Date())
            logFile.appendText("[$timestamp][$tag] $message\n")
        }.onFailure {
            Log.e(TAG, "Failed to persist log: ${it.message}")
        }
    }
}
