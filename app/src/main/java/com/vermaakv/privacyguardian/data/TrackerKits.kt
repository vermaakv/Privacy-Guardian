package com.vermaakv.privacyguardian.data

import java.io.InputStream

enum class KitKind(val title: Tx, val meaning: Tx) {
    ADS(Tx("Advertising", "विज्ञापन"), Tx("Shows ads and can build an ad profile of you.",
        "विज्ञापन दिखाता है और आपकी विज्ञापन-प्रोफ़ाइल बना सकता है।")),
    ANALYTICS(Tx("Analytics", "एनालिटिक्स"), Tx("Records how you use the app.",
        "आप ऐप कैसे इस्तेमाल करते हैं, यह दर्ज करता है।")),
    SCREEN_RECORDING(
        Tx("Screen recording", "स्क्रीन रिकॉर्डिंग"),
        Tx("Can record your taps and screens inside the app.", "ऐप के अंदर आपके टैप और स्क्रीन रिकॉर्ड कर सकता है।"),
    ),
    LOCATION_DATA(
        Tx("Location data", "लोकेशन डेटा"),
        Tx("Companies known to collect and sell location data.", "लोकेशन डेटा जमा करने और बेचने वाली कंपनियाँ।"),
    ),
    CRASH(Tx("Crash reports", "क्रैश रिपोर्ट"), Tx("Sends error reports to the app maker.",
        "गड़बड़ी की रिपोर्ट ऐप बनाने वाले को भेजता है।")),
}

/** A well-known tracking or ad kit and the code name prefixes (as stored in Android app code) that reveal it. */
data class TrackerKit(val id: String, val name: String, val kind: KitKind, val signatures: List<String>)

/**
 * Our own list of widely used kits. Finding a kit means the code is inside the app; it does not prove
 * what data the kit sent. Some apps hide or pack their code, so "none found" is not a guarantee.
 */
object TrackerKits {
    val all: List<TrackerKit> = listOf(
        TrackerKit("meta", "Meta (Facebook) SDK", KitKind.ANALYTICS, listOf("Lcom/facebook/appevents/")),
        TrackerKit("meta-ads", "Meta Audience Network", KitKind.ADS, listOf("Lcom/facebook/ads/")),
        TrackerKit("admob", "Google AdMob", KitKind.ADS, listOf("Lcom/google/android/gms/ads/")),
        TrackerKit("firebase-analytics", "Google Firebase Analytics", KitKind.ANALYTICS,
            listOf("Lcom/google/firebase/analytics/", "Lcom/google/android/gms/measurement/")),
        TrackerKit(
            "google-analytics", "Google Analytics", KitKind.ANALYTICS,
            listOf("Lcom/google/android/gms/analytics/"),
        ),
        TrackerKit("crashlytics", "Firebase Crashlytics", KitKind.CRASH, listOf("Lcom/google/firebase/crashlytics/")),
        TrackerKit("appsflyer", "AppsFlyer", KitKind.ANALYTICS, listOf("Lcom/appsflyer/")),
        TrackerKit("adjust", "Adjust", KitKind.ANALYTICS, listOf("Lcom/adjust/sdk/")),
        TrackerKit("branch", "Branch", KitKind.ANALYTICS, listOf("Lio/branch/referral/")),
        TrackerKit("clevertap", "CleverTap", KitKind.ANALYTICS, listOf("Lcom/clevertap/android/")),
        TrackerKit("moengage", "MoEngage", KitKind.ANALYTICS, listOf("Lcom/moengage/")),
        TrackerKit("webengage", "WebEngage", KitKind.ANALYTICS, listOf("Lcom/webengage/")),
        TrackerKit("mixpanel", "Mixpanel", KitKind.ANALYTICS, listOf("Lcom/mixpanel/android/")),
        TrackerKit("amplitude", "Amplitude", KitKind.ANALYTICS, listOf("Lcom/amplitude/")),
        TrackerKit("segment", "Segment", KitKind.ANALYTICS, listOf("Lcom/segment/analytics/")),
        TrackerKit("singular", "Singular", KitKind.ANALYTICS, listOf("Lcom/singular/sdk/")),
        TrackerKit("kochava", "Kochava", KitKind.ANALYTICS, listOf("Lcom/kochava/")),
        TrackerKit("onesignal", "OneSignal", KitKind.ANALYTICS, listOf("Lcom/onesignal/")),
        TrackerKit("yandex", "Yandex AppMetrica", KitKind.ANALYTICS, listOf("Lcom/yandex/metrica/", "Lio/appmetrica/")),
        TrackerKit("applovin", "AppLovin", KitKind.ADS, listOf("Lcom/applovin/")),
        TrackerKit("unity-ads", "Unity Ads", KitKind.ADS, listOf("Lcom/unity3d/ads/", "Lcom/unity3d/services/")),
        TrackerKit("ironsource", "ironSource", KitKind.ADS, listOf("Lcom/ironsource/")),
        TrackerKit("inmobi", "InMobi", KitKind.ADS, listOf("Lcom/inmobi/")),
        TrackerKit("vungle", "Vungle (Liftoff)", KitKind.ADS, listOf("Lcom/vungle/")),
        TrackerKit("chartboost", "Chartboost", KitKind.ADS, listOf("Lcom/chartboost/")),
        TrackerKit("pangle", "Pangle (ByteDance)", KitKind.ADS, listOf("Lcom/bytedance/sdk/openadsdk/")),
        TrackerKit("mintegral", "Mintegral", KitKind.ADS, listOf("Lcom/mbridge/msdk/")),
        TrackerKit("startio", "Start.io", KitKind.ADS, listOf("Lcom/startapp/")),
        TrackerKit("huawei-ads", "Huawei Ads", KitKind.ADS, listOf("Lcom/huawei/hms/ads/")),
        TrackerKit("clarity", "Microsoft Clarity", KitKind.SCREEN_RECORDING, listOf("Lcom/microsoft/clarity/")),
        TrackerKit("smartlook", "Smartlook", KitKind.SCREEN_RECORDING, listOf("Lcom/smartlook/")),
        TrackerKit("uxcam", "UXCam", KitKind.SCREEN_RECORDING, listOf("Lcom/uxcam/")),
        TrackerKit("xmode", "X-Mode / Outlogic", KitKind.LOCATION_DATA, listOf("Lio/mysdk/", "Lio/xmode/")),
        TrackerKit("huq", "Huq", KitKind.LOCATION_DATA, listOf("Lio/huq/")),
        TrackerKit("cuebiq", "Cuebiq", KitKind.LOCATION_DATA, listOf("Lcom/cuebiq/")),
        TrackerKit("sentry", "Sentry", KitKind.CRASH, listOf("Lio/sentry/")),
        TrackerKit("bugsnag", "Bugsnag", KitKind.CRASH, listOf("Lcom/bugsnag/")),
    )

    private val byId = all.associateBy { it.id }

    fun find(id: String): TrackerKit? = byId[id]
}

/** Looks for kit signatures in app code read from a stream, in fixed-size pieces so memory stays small. */
object TrackerMatcher {
    const val CHUNK_BYTES = 1 shl 20  // 1 MB per piece

    /**
     * Returns the ids of kits whose signature appears in [input]. Pieces overlap by the longest
     * signature so a name split across two pieces is still found. Stops early once every kit is found
     * or after [maxBytes], so a huge app cannot stall the scan.
     */
    fun scan(input: InputStream, kits: List<TrackerKit>, maxBytes: Long): Set<String> {
        val found = mutableSetOf<String>()
        val overlap = (kits.flatMap { it.signatures }.maxOfOrNull { it.length } ?: 0)
        val buffer = ByteArray(CHUNK_BYTES + overlap)
        var carried = 0
        var total = 0L
        while (total < maxBytes && found.size < kits.size) {
            val read = input.read(buffer, carried, CHUNK_BYTES)
            if (read <= 0) break
            total += read
            val length = carried + read
            // ISO-8859-1 maps every byte to one character, so text search works on raw bytes.
            val text = String(buffer, 0, length, Charsets.ISO_8859_1)
            kits.filter { it.id !in found }.forEach { kit ->
                if (kit.signatures.any { text.contains(it) }) found += kit.id
            }
            carried = minOf(overlap, length)
            System.arraycopy(buffer, length - carried, buffer, 0, carried)
        }
        return found
    }
}
