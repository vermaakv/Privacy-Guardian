package com.vermaakv.privacyguardian.data

/** Turns Android's "installer package" into a plain answer: Play Store, another store, phone, or outside. */
object InstallSources {
    const val PLAY = "com.android.vending"

    /** App stores run by phone makers and well-known stores. Apps from these went through a store review. */
    private val otherStores = setOf(
        "com.sec.android.app.samsungapps",  // Samsung Galaxy Store
        "com.amazon.venezia",               // Amazon Appstore
        "com.xiaomi.market",                // Xiaomi GetApps
        "com.xiaomi.mipicks",
        "com.heytap.market",                // OPPO / Realme / OnePlus
        "com.oppo.market",
        "com.bbk.appstore",                 // vivo
        "com.huawei.appmarket",             // Huawei AppGallery
        "com.indus.appstore",               // Indus Appstore (PhonePe)
        "com.transsion.phoenix",            // Tecno / Infinix / itel
        "com.motorola.ccc.ota",
    )

    /** Tools that copy apps from an old phone; the apps themselves came from a store on that phone. */
    private val restoreTools = setOf(
        "com.sec.android.easyMover",           // Samsung Smart Switch
        "com.google.android.apps.restore",    // Google backup and restore
    )

    /** Android's own "install from a file" screens: an app installed through them was side-loaded. */
    private val fileInstallers = setOf(
        "com.google.android.packageinstaller",
        "com.android.packageinstaller",
        "com.samsung.android.packageinstaller",
    )

    /**
     * [makerSigned]: signed with the same digital key as an app that came with the phone. Nobody else can
     * sign with that key, so such an app is from the phone's maker (or Google), even when Android names no
     * store. It is ignored when the app was installed from a file or by another app ([startedByOtherApp]).
     */
    fun classify(
        installer: String?,
        isSystem: Boolean,
        makerSigned: Boolean = false,
        startedByOtherApp: Boolean = false,
    ): InstallSource = when {
        installer == PLAY -> InstallSource.PLAY_STORE
        installer in otherStores -> InstallSource.OTHER_STORE
        installer in restoreTools -> InstallSource.RESTORED
        isSystem -> InstallSource.PREINSTALLED
        makerSigned && installer !in fileInstallers && !startedByOtherApp -> InstallSource.MAKER_SIGNED
        else -> InstallSource.OUTSIDE_STORE
    }
}
