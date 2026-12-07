package com.vermaakv.privacyguardian.data

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process

/** Reads when apps were last opened. Works only after the user switches on "Usage access" for this app. */
object UsageReader {
    private const val DAY_MS = 24L * 60 * 60 * 1000
    private const val LOOK_BACK_DAYS = 60

    fun isAllowed(context: Context): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java)
        val mode = ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /** Package to last-used time; empty if Usage access is off. */
    fun lastUsed(context: Context, nowMs: Long): Map<String, Long> {
        if (!isAllowed(context)) return emptyMap()
        val usm = context.getSystemService(UsageStatsManager::class.java)
        return runCatching {
            usm.queryAndAggregateUsageStats(nowMs - LOOK_BACK_DAYS * DAY_MS, nowMs)
                .mapValues { it.value.lastTimeUsed }
        }.getOrDefault(emptyMap())
    }
}
