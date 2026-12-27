package com.vermaakv.privacyguardian.data

import android.content.Context
import android.util.Log
import java.io.File
import java.io.IOException

/** User choices. Kept in the app's private storage; never backed up (see data_extraction_rules.xml). */
class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** English by default (Ashok, 7 Dec 2026); "hi" for Hindi, "auto" follows the phone. */
    var language: String
        get() = prefs.getString("language", "en") ?: "en"
        set(value) = prefs.edit().putString("language", value).apply()
    var simpleMode: Boolean
        get() = prefs.getBoolean("simple", false)
        set(value) = prefs.edit().putBoolean("simple", value).apply()
    var alertsOn: Boolean
        get() = prefs.getBoolean("alerts", true)
        set(value) = prefs.edit().putBoolean("alerts", value).apply()
    var weeklySummaryOn: Boolean
        get() = prefs.getBoolean("weekly", true)
        set(value) = prefs.edit().putBoolean("weekly", value).apply()
    var showSystemApps: Boolean
        get() = prefs.getBoolean("system", false)
        set(value) = prefs.edit().putBoolean("system", value).apply()
    var onboarded: Boolean
        get() = prefs.getBoolean("onboarded", false)
        set(value) = prefs.edit().putBoolean("onboarded", value).apply()
    var lastWeeklyMs: Long
        get() = prefs.getLong("lastWeekly", 0L)
        set(value) = prefs.edit().putLong("lastWeekly", value).apply()
    var lastScanMs: Long
        get() = prefs.getLong("lastScan", 0L)
        set(value) = prefs.edit().putLong("lastScan", value).apply()
    var fixDone: Set<String>
        get() = prefs.getStringSet("fixDone", emptySet()).orEmpty()
        set(value) = prefs.edit().putStringSet("fixDone", value).apply()

    /** Apps the user marked as "2-step verification done" (their own record; the app cannot see it). */
    var twoStepDone: Set<String>
        get() = prefs.getStringSet("twoStepDone", emptySet()).orEmpty()
        set(value) = prefs.edit().putStringSet("twoStepDone", value).apply()

    /**
     * Online checks (password breach check). OFF by default (Ashok, 25 Dec 2026): until the user
     * switches this on, the app sends nothing over the internet.
     */
    var onlineChecks: Boolean
        get() = prefs.getBoolean("online", false)
        set(value) = prefs.edit().putBoolean("online", value).apply()

    /** Weekly safety tip notification (Ashok, 27 Dec 2026: on by default, can be switched off). */
    var tipsOn: Boolean
        get() = prefs.getBoolean("tips", true)
        set(value) = prefs.edit().putBoolean("tips", value).apply()
    var lastTipMs: Long
        get() = prefs.getLong("lastTip", 0L)
        set(value) = prefs.edit().putLong("lastTip", value).apply()

    /** Last results, kept so the Home screen widget can show them without scanning again (-1 = not yet). */
    var lastPhoneScore: Int
        get() = prefs.getInt("lastScore", -1)
        set(value) = prefs.edit().putInt("lastScore", value).apply()
    var lastSafeCount: Int
        get() = prefs.getInt("lastSafe", -1)
        set(value) = prefs.edit().putInt("lastSafe", value).apply()
}

/** Last-check snapshot and tracker-kit results, as small text files in the app's private folder. */
class ScanStore(context: Context) {
    private val dir = context.filesDir
    private val snapshotFile = File(dir, "snapshot.txt")
    private val trackersFile = File(dir, "trackers.txt")

    fun loadSnapshot(): Map<String, AppSnap> {
        val text = readOrEmpty(snapshotFile)
        val (map, bad) = Snapshot.decode(text)
        if (bad > 0) Log.w(TAG, "Snapshot had $bad damaged lines; they were skipped")
        return map
    }

    fun saveSnapshot(apps: List<AppRecord>) = write(snapshotFile, Snapshot.encode(apps.map { Snapshot.of(it) }))

    /** Tracker results per app, valid while the app's last-update time is unchanged. */
    fun loadTrackers(): Map<String, Pair<Long, Set<String>>> = TrackerCache.decode(readOrEmpty(trackersFile))

    fun saveTrackers(cache: Map<String, Pair<Long, Set<String>>>) = write(trackersFile, TrackerCache.encode(cache))

    private fun readOrEmpty(file: File): String = try {
        if (file.exists()) file.readText() else ""
    } catch (e: IOException) {
        Log.w(TAG, "Could not read ${file.name}; starting fresh", e)
        ""
    }

    private fun write(file: File, text: String) {
        try {
            // Write to a temp file first so a crash mid-write never leaves a half file.
            val tmp = File(file.parentFile, file.name + ".tmp")
            tmp.writeText(text)
            if (!tmp.renameTo(file)) file.writeText(text)
        } catch (e: IOException) {
            Log.e(TAG, "Could not save ${file.name}", e)
        }
    }

    private companion object {
        const val TAG = "ScanStore"
    }
}

/** Text form of the tracker cache: package TAB lastUpdateMs TAB kit ids joined by commas. */
object TrackerCache {
    private const val FIELDS = 3

    fun encode(cache: Map<String, Pair<Long, Set<String>>>): String = cache.entries.sortedBy { it.key }
        .joinToString("\n") { (pkg, value) ->
            pkg + "\t" + value.first + "\t" + value.second.sorted().joinToString(",")
        }

    fun decode(text: String): Map<String, Pair<Long, Set<String>>> = text.lineSequence().mapNotNull { line ->
        val parts = line.split("\t")
        val time = parts.getOrNull(1)?.toLongOrNull()
        if (parts.size != FIELDS || time == null) {
            null
        } else {
            parts[0] to (time to parts[2].split(",").filter { it.isNotBlank() }.toSet())
        }
    }.toMap()
}
