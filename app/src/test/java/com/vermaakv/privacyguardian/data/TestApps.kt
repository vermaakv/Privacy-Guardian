package com.vermaakv.privacyguardian.data

/** Builds fake apps for the tests. */
object TestApps {
    fun app(
        pkg: String = "com.example.app",
        granted: List<String> = emptyList(),
        asked: List<String> = emptyList(),
        source: InstallSource = InstallSource.PLAY_STORE,
        special: Map<SpecialAccess, SpecialState> = emptyMap(),
        isSystem: Boolean = false,
        defaultSms: Boolean = false,
        firstInstallMs: Long = 0L,
        versionCode: Long = 1L,
        enabled: Boolean = true,
    ) = AppRecord(
        packageName = pkg,
        label = pkg.substringAfterLast('.'),
        versionName = "1.0",
        versionCode = versionCode,
        firstInstallMs = firstInstallMs,
        lastUpdateMs = 0L,
        isSystem = isSystem,
        installSource = source,
        installedVia = null,
        permissions = granted.map { PermState(it, true) } + asked.map { PermState(it, false) },
        special = special,
        isDefaultSmsApp = defaultSms,
        isEnabled = enabled,
    )

    const val P = "android.permission."
}
