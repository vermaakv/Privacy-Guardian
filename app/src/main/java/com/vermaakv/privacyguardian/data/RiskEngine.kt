package com.vermaakv.privacyguardian.data

enum class RiskLevel(val title: Tx) {
    HIGH(Tx("High risk", "ज़्यादा जोखिम")),
    MEDIUM(Tx("Medium risk", "मध्यम जोखिम")),
    LOW(Tx("Low risk", "कम जोखिम")),
}

/** One warning about an app, written as what the app CAN do, never as proof that it did. */
data class Finding(val id: String, val level: RiskLevel, val title: Tx, val detail: Tx)

/**
 * Turns an [AppRecord] into findings and an exposure score from 0 (nothing allowed) to 100.
 * The score is the sum of the weights of the allowed permission groups plus a fixed amount per
 * warning, capped at 100, so the user can follow how it was worked out.
 */
object RiskEngine {
    const val MAX_SCORE = 100
    const val HIGH_FROM = 60
    const val MEDIUM_FROM = 25
    private const val HIGH_FINDING_POINTS = 20
    private const val MEDIUM_FINDING_POINTS = 8
    /** The phone score is the average of this many most-exposed apps, so a few bad apps are not hidden. */
    const val PHONE_SCORE_TOP_APPS = 10

    /** Groups the app can use now; none while the app is turned off, because it cannot run. */
    fun grantedGroups(app: AppRecord): Set<PermGroup> = if (!app.isEnabled) {
        emptySet()
    } else {
        app.permissions.filter { it.granted }.mapNotNull { PermissionCatalog.find(it.name)?.group }.toSet()
    }

    fun findings(app: AppRecord): List<Finding> {
        if (!app.isEnabled) return listOf(turnedOff)
        val groups = grantedGroups(app)
        val out = mutableListOf<Finding>()
        out += specialAccessFindings(app)
        out += combinationFindings(app, groups)
        out += sourceFindings(app, groups)
        return out.sortedBy { it.level.ordinal }
    }

    private val turnedOff = Finding(
        "turned-off",
        RiskLevel.LOW,
        Tx("Turned off on this phone", "इस फ़ोन पर बंद है"),
        Tx("This app cannot run, so it cannot use any access now. If you turn it on again, its " +
            "permissions apply again; check them then.",
            "यह ऐप चल नहीं सकता, इसलिए अभी कोई अनुमति इस्तेमाल नहीं कर सकता। दोबारा चालू करने पर इसकी " +
                "अनुमतियाँ फिर लागू होंगी; तब इन्हें जाँचें।"),
    )

    fun score(app: AppRecord): Int = score(grantedGroups(app), findings(app))

    fun score(groups: Set<PermGroup>, findings: List<Finding>): Int {
        val fromGroups = groups.sumOf { it.weight }
        val fromFindings = findings.sumOf {
            when (it.level) {
                RiskLevel.HIGH -> HIGH_FINDING_POINTS
                RiskLevel.MEDIUM -> MEDIUM_FINDING_POINTS
                RiskLevel.LOW -> 0
            }
        }
        return (fromGroups + fromFindings).coerceAtMost(MAX_SCORE)
    }

    fun level(score: Int): RiskLevel = when {
        score >= HIGH_FROM -> RiskLevel.HIGH
        score >= MEDIUM_FROM -> RiskLevel.MEDIUM
        else -> RiskLevel.LOW
    }

    /** Average score of the most exposed apps; 0 when there are no apps. */
    fun phoneScore(appScores: List<Int>): Int {
        val top = appScores.sortedDescending().take(PHONE_SCORE_TOP_APPS)
        return if (top.isEmpty()) 0 else top.sum() / top.size
    }

    private fun specialAccessFindings(app: AppRecord): List<Finding> {
        val out = mutableListOf<Finding>()
        val outside = app.installSource == InstallSource.OUTSIDE_STORE
        app.special.forEach { (access, state) ->
            val level = specialLevel(access, state, outside)
            val prefix = if (state == SpecialState.ON) {
                Tx("Switched on: ", "चालू है: ")
            } else {
                Tx("Can ask for (off now): ", "माँग सकता है (अभी बंद): ")
            }
            val fraudNote = if (access == SpecialAccess.ACCESSIBILITY && outside) {
                Tx(" Most banking-fraud apps in India work this way.",
                    " भारत में ज़्यादातर बैंक-धोखाधड़ी वाले ऐप ऐसे ही काम करते हैं।")
            } else {
                Tx("", "")
            }
            out += Finding(
                id = "special-${access.name}",
                level = level,
                title = Tx(prefix.en + access.title.en, prefix.hi + access.title.hi),
                detail = Tx(access.realLife.en + fraudNote.en, access.realLife.hi + fraudNote.hi),
            )
        }
        return out
    }

    private fun specialLevel(access: SpecialAccess, state: SpecialState, outside: Boolean): RiskLevel {
        val alwaysHigh = access in setOf(
            SpecialAccess.ACCESSIBILITY, SpecialAccess.NOTIFICATION_ACCESS, SpecialAccess.DEVICE_ADMIN,
        )
        // Access that is off now adds nothing to the score: only what is allowed today counts.
        // The one exception is a side-loaded app that carries an accessibility service, the usual
        // shape of banking-fraud apps in India.
        return when {
            state != SpecialState.ON -> if (access == SpecialAccess.ACCESSIBILITY && outside) {
                RiskLevel.MEDIUM
            } else {
                RiskLevel.LOW
            }
            alwaysHigh -> RiskLevel.HIGH
            access == SpecialAccess.INSTALL_APPS && outside -> RiskLevel.HIGH
            access == SpecialAccess.ACCESSIBILITY && outside -> RiskLevel.HIGH
            else -> RiskLevel.MEDIUM
        }
    }

    private fun combinationFindings(app: AppRecord, groups: Set<PermGroup>): List<Finding> {
        val out = mutableListOf<Finding>()
        val readsSms = app.hasGranted(PermissionCatalog.READ_SMS) || app.hasGranted(PermissionCatalog.RECEIVE_SMS)
        if (readsSms) {
            out += Finding(
                "sms-otp",
                if (app.isDefaultSmsApp) RiskLevel.MEDIUM else RiskLevel.HIGH,
                Tx("Can read your SMS and bank OTPs", "आपके SMS और बैंक OTP पढ़ सकता है"),
                if (app.isDefaultSmsApp) {
                    Tx("This is your SMS app, so it needs this.", "यह आपका SMS ऐप है, इसलिए इसे इसकी ज़रूरत है।")
                } else {
                    Tx("An app that is not your SMS app rarely needs this. OTP theft starts here.",
                        "जो ऐप आपका SMS ऐप नहीं है, उसे इसकी शायद ही ज़रूरत हो। OTP चोरी यहीं से शुरू होती है।")
                },
            )
        }
        if (app.hasGranted(PermissionCatalog.BACKGROUND_LOCATION)) {
            out += Finding(
                "location-always",
                RiskLevel.HIGH,
                Tx("Can know your location all the time", "हर समय आपकी लोकेशन जान सकता है"),
                Tx("Even when the app is closed. Choose \"Only while using the app\" unless you really need it.",
                    "ऐप बंद होने पर भी। ज़रूरत न हो तो \"केवल ऐप इस्तेमाल करते समय\" चुनें।"),
            )
        }
        val seesHearsLocates = setOf(PermGroup.CAMERA, PermGroup.MICROPHONE, PermGroup.LOCATION)
        if (groups.containsAll(seesHearsLocates)) {
            out += Finding(
                "see-hear-locate",
                RiskLevel.MEDIUM,
                Tx("Can see, hear and locate you", "आपको देख, सुन और ढूँढ सकता है"),
                Tx("Camera, microphone and location are all allowed.",
                    "कैमरा, माइक्रोफ़ोन और लोकेशन तीनों की अनुमति है।"),
            )
        }
        if (PermGroup.CONTACTS in groups && (PermGroup.CALL_LOG in groups || PermGroup.SMS in groups)) {
            out += Finding(
                "social-map",
                RiskLevel.MEDIUM,
                Tx("Can map your whole circle of people", "आपके पूरे जान-पहचान का नक्शा बना सकता है"),
                Tx("Contacts together with call history or SMS show who you talk to and how often.",
                    "संपर्क के साथ कॉल हिस्ट्री या SMS से पता चलता है कि आप किससे और कितनी बार बात करते हैं।"),
            )
        }
        return out
    }

    private fun sourceFindings(app: AppRecord, groups: Set<PermGroup>): List<Finding> {
        if (app.installSource != InstallSource.OUTSIDE_STORE) return emptyList()
        val sensitive = groups.any { it.weight >= PermGroup.PHONE.weight } || app.special.isNotEmpty()
        return listOf(
            Finding(
                "outside-store",
                if (sensitive) RiskLevel.HIGH else RiskLevel.MEDIUM,
                Tx("Not from an app store", "किसी ऐप स्टोर से नहीं"),
                Tx("Installed from a link, file or chat. Fake KYC, challan, loan and bank apps spread this way. " +
                    "If you did not install it yourself, it may have come with the phone.",
                    "लिंक, फ़ाइल या चैट से इंस्टॉल हुआ। नकली KYC, चालान, लोन और बैंक ऐप ऐसे ही फैलते हैं। " +
                        "अगर आपने खुद इंस्टॉल नहीं किया, तो शायद यह फ़ोन के साथ आया हो।"),
            ),
        )
    }
}
