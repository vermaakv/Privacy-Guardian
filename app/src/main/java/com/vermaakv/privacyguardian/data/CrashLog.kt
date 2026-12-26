package com.vermaakv.privacyguardian.data

import android.content.Context
import android.os.Build
import android.util.Log
import java.io.File
import java.io.IOException

/**
 * Keeps the reason of the last crash in the app's private folder, so the next start can show it
 * and the user can choose to send a screenshot. Nothing is uploaded: crash notes never leave the phone.
 */
object CrashLog {
    private const val FILE_NAME = "last_crash.txt"
    private const val MAX_CHARS = 6000  // enough for the useful top of a stack trace

    /** Call first thing when the app starts. Saves the crash, then lets Android close the app as usual. */
    fun install(context: Context) {
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            save(appContext, describe(appContext, error))
            previous?.uncaughtException(thread, error)
        }
    }

    fun read(context: Context): String? = file(context).takeIf { it.exists() }?.let {
        try {
            it.readText()
        } catch (e: IOException) {
            Log.w(TAG, "Could not read crash note", e)
            null
        }
    }

    fun clear(context: Context) {
        if (!file(context).delete()) Log.w(TAG, "Crash note was already gone")
    }

    /** Plain text: app version, Android version, phone model and the error. Pure so it can be unit-tested. */
    fun format(appVersion: String, androidVersion: String, phone: String, trace: String): String =
        ("Privacy Guardian $appVersion\nAndroid $androidVersion\nPhone $phone\n\n$trace").take(MAX_CHARS)

    private fun describe(context: Context, error: Throwable): String = format(
        appVersion = runCatching { PmCompat.installedVersion(context) }.getOrDefault("?"),
        androidVersion = Build.VERSION.RELEASE,
        phone = "${Build.MANUFACTURER} ${Build.MODEL}",
        trace = Log.getStackTraceString(error),
    )

    private fun save(context: Context, text: String) {
        try {
            file(context).writeText(text)
        } catch (e: IOException) {
            Log.e(TAG, "Could not save crash note", e)
        }
    }

    private fun file(context: Context) = File(context.filesDir, FILE_NAME)

    private const val TAG = "CrashLog"
}
