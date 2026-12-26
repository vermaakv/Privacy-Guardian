package com.vermaakv.privacyguardian.data

/** Powerful "special access" that Android keeps outside the normal permission screen. */
enum class SpecialAccess(val title: Tx, val realLife: Tx) {
    ACCESSIBILITY(
        Tx("Accessibility (screen reading and control)", "एक्सेसिबिलिटी (स्क्रीन पढ़ना और चलाना)"),
        Tx("Can see everything on your screen, including passwords and bank details, and tap for you.",
            "स्क्रीन पर सब कुछ देख सकता है, पासवर्ड और बैंक जानकारी भी, और आपकी जगह टैप कर सकता है।"),
    ),
    NOTIFICATION_ACCESS(
        Tx("Notification access", "नोटिफ़िकेशन पढ़ने की अनुमति"),
        Tx("Can read every notification, including OTPs and private messages.",
            "हर नोटिफ़िकेशन पढ़ सकता है, OTP और निजी मैसेज भी।"),
    ),
    DEVICE_ADMIN(
        Tx("Device admin", "डिवाइस एडमिन"),
        Tx("Can lock or wipe the phone and is hard to uninstall.",
            "फ़ोन लॉक या पूरा साफ़ कर सकता है, और आसानी से हटता नहीं।"),
    ),
    DISPLAY_OVER_APPS(
        Tx("Display over other apps", "दूसरे ऐप के ऊपर दिखना"),
        Tx("Can draw on top of other apps, for example a fake login box over your bank app.",
            "दूसरे ऐप के ऊपर दिख सकता है, जैसे बैंक ऐप के ऊपर नकली लॉगिन बॉक्स।"),
    ),
    INSTALL_APPS(
        Tx("Install other apps", "दूसरे ऐप इंस्टॉल करना"),
        Tx("Can ask to install more apps, which is how harmful apps often spread.",
            "और ऐप इंस्टॉल करवा सकता है; नुकसानदेह ऐप अक्सर ऐसे ही फैलते हैं।"),
    ),
    ALL_FILES(
        Tx("All files access", "सभी फ़ाइलों तक पहुँच"),
        Tx("Can read, change and delete every file on the phone storage.",
            "फ़ोन स्टोरेज की हर फ़ाइल पढ़, बदल और मिटा सकता है।"),
    ),
    USAGE_ACCESS(
        Tx("Usage access", "उपयोग की जानकारी"),
        Tx("Can see which apps you use and for how long.", "देख सकता है कि आप कौन-से ऐप कितनी देर इस्तेमाल करते हैं।"),
    ),
}

/** ON = Android confirms it is switched on now. ASKS = the app can ask for it, but it is off now. */
enum class SpecialState { ON, ASKS }

/** Where an app came from. Apps from outside an app store are the common route for fraud apps in India. */
enum class InstallSource(val title: Tx) {
    PLAY_STORE(Tx("Google Play Store", "गूगल प्ले स्टोर")),
    OTHER_STORE(Tx("Phone maker's app store", "फ़ोन कंपनी का ऐप स्टोर")),
    PREINSTALLED(Tx("Came with the phone", "फ़ोन के साथ आया")),
    MAKER_SIGNED(Tx("From your phone's maker (same digital key as its built-in apps)",
        "फ़ोन कंपनी से (बिल्ट-इन ऐप्स जैसी ही डिजिटल चाबी)")),
    RESTORED(Tx("Copied from your old phone", "पुराने फ़ोन से कॉपी किया गया")),
    OUTSIDE_STORE(Tx("Outside any app store (link, file or WhatsApp)",
        "किसी ऐप स्टोर से नहीं (लिंक, फ़ाइल या व्हाट्सऐप)")),
}

/** One permission an app declares, and whether the user has allowed it right now. */
data class PermState(val name: String, val granted: Boolean, val raw: String = "")

/** Everything the scan learns about one installed app. Times are milliseconds since 1970 (UTC). */
data class AppRecord(
    val packageName: String,
    val label: String,
    val versionName: String,
    val versionCode: Long,
    val firstInstallMs: Long,
    val lastUpdateMs: Long,
    val isSystem: Boolean,
    val installSource: InstallSource,
    val installedVia: String?,
    val permissions: List<PermState>,
    val special: Map<SpecialAccess, SpecialState>,
    val isDefaultSmsApp: Boolean = false,
    /** Package name of the installer exactly as Android reports it; null when Android gives none. */
    val installerPackage: String? = null,
    /**
     * False when the app is turned off (Android "Disable", or Samsung "Deep sleeping" that shows an
     * Enable button). A turned-off app cannot run, so it cannot use any permission until turned on.
     */
    val isEnabled: Boolean = true,
) {
    val grantedNames: Set<String> get() = permissions.filter { it.granted }.map { it.name }.toSet()
    val requestedNames: Set<String> get() = permissions.map { it.name }.toSet()

    fun hasGranted(permission: String): Boolean = permission in grantedNames

    /** Groups the app asks for in its manifest, allowed or not; used by the Permissions page. */
    val requestedGroups: Set<PermGroup>
        get() = permissions.mapNotNull { PermissionCatalog.find(it.name)?.group }.toSet()
}
