package com.vermaakv.privacyguardian.data

/** Finds apps that still hold camera, microphone or location although they have not been opened lately. */
object UsageRules {
    const val UNUSED_DAYS = 30
    private const val DAY_MS = 24L * 60 * 60 * 1000
    private val watched = setOf(PermGroup.CAMERA, PermGroup.MICROPHONE, PermGroup.LOCATION)

    /**
     * [lastUsedMs] maps package to the last time it was in front (from Android's usage stats). Apps
     * installed within the window are skipped: they had no chance to be used yet.
     */
    fun unusedButAllowed(apps: List<AppRecord>, lastUsedMs: Map<String, Long>, nowMs: Long): List<AppRecord> {
        val cutoff = nowMs - UNUSED_DAYS * DAY_MS
        return apps.filter { app ->
            !app.isSystem &&
                app.firstInstallMs < cutoff &&
                (lastUsedMs[app.packageName] ?: 0L) < cutoff &&
                RiskEngine.grantedGroups(app).any { it in watched }
        }
    }
}
