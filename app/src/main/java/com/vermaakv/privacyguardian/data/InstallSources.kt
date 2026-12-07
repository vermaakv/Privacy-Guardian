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

    fun classify(installer: String?, isSystem: Boolean): InstallSource = when {
        installer == PLAY -> InstallSource.PLAY_STORE
        installer in otherStores -> InstallSource.OTHER_STORE
        isSystem -> InstallSource.PREINSTALLED
        else -> InstallSource.OUTSIDE_STORE
    }
}
