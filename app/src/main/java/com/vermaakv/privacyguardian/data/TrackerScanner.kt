package com.vermaakv.privacyguardian.data

import android.content.Context
import android.util.Log
import java.io.File
import java.io.IOException
import java.util.zip.ZipFile

/**
 * Looks inside each installed app's APK files (which Android lets any app read) for known tracking kits.
 * Reads only the app code files (classes*.dex), at most [MAX_CODE_BYTES] per app.
 */
class TrackerScanner(private val context: Context) {

    fun scanApp(packageName: String): Set<String> {
        val info = runCatching { PmCompat.applicationInfo(context.packageManager, packageName) }.getOrNull()
            ?: return emptySet()
        val apks = listOfNotNull(info.sourceDir) + info.splitSourceDirs.orEmpty()
        val found = mutableSetOf<String>()
        var budget = MAX_CODE_BYTES
        for (path in apks) {
            if (budget <= 0 || found.size == TrackerKits.all.size) break
            budget -= scanApk(path, packageName, budget, found)
        }
        return found
    }

    /** Scans one APK file; adds found kit names to [found] and returns how many code bytes were read. */
    private fun scanApk(path: String, packageName: String, budgetBytes: Long, found: MutableSet<String>): Long {
        var usedBytes = 0L
        try {
            ZipFile(File(path)).use { zip -> usedBytes = scanCode(zip, budgetBytes, found) }
        } catch (e: IOException) {
            Log.w(TAG, "Could not read code of $packageName", e)
        } catch (e: SecurityException) {
            Log.w(TAG, "Android blocked reading $packageName", e)
        }
        return usedBytes
    }

    private fun scanCode(zip: ZipFile, budgetBytes: Long, found: MutableSet<String>): Long {
        var usedBytes = 0L
        val codeEntries = zip.entries().asSequence()
            .filter { it.name.startsWith("classes") && it.name.endsWith(".dex") }
        for (entry in codeEntries) {
            val leftBytes = budgetBytes - usedBytes
            if (leftBytes <= 0) break
            zip.getInputStream(entry).use { stream -> found += TrackerMatcher.scan(stream, TrackerKits.all, leftBytes) }
            usedBytes += entry.size.coerceAtLeast(0)
        }
        return usedBytes
    }

    private companion object {
        const val TAG = "TrackerScanner"
        const val MAX_CODE_BYTES = 200L * 1024 * 1024  // 200 MB of code per app is the most we read
    }
}
