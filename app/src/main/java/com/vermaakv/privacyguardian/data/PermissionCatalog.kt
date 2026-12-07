package com.vermaakv.privacyguardian.data

/**
 * The permission groups Android shows on its own "App permissions" screen, with plain words for what
 * each one lets an app do in real life. [weight] is how much a granted group adds to the exposure score
 * (0-100 scale): data that can identify, follow or rob a person weighs most.
 */
enum class PermGroup(val title: Tx, val realLife: Tx, val weight: Int) {
    LOCATION(
        Tx("Location", "लोकेशन (स्थान)"),
        Tx("Can know where you are: home, office, every place you visit.",
            "जान सकता है कि आप कहाँ हैं: घर, दफ़्तर, हर जगह जहाँ आप जाते हैं।"),
        12,
    ),
    CAMERA(
        Tx("Camera", "कैमरा"),
        Tx("Can take photos and videos while the app is open.",
            "ऐप खुला रहने पर फ़ोटो और वीडियो ले सकता है।"),
        10,
    ),
    MICROPHONE(
        Tx("Microphone", "माइक्रोफ़ोन"),
        Tx("Can record what is said near your phone while the app is open.",
            "ऐप खुला रहने पर फ़ोन के पास की बातें रिकॉर्ड कर सकता है।"),
        12,
    ),
    CONTACTS(
        Tx("Contacts", "संपर्क (कॉन्टैक्ट)"),
        Tx("Can read the names and numbers of everyone you know, and your accounts on the phone.",
            "आपके सभी जान-पहचान वालों के नाम-नंबर और फ़ोन पर आपके अकाउंट पढ़ सकता है।"),
        10,
    ),
    CALENDAR(
        Tx("Calendar", "कैलेंडर"),
        Tx("Can read and change your calendar events, and send invites to guests.",
            "आपके कैलेंडर के कार्यक्रम पढ़ और बदल सकता है, मेहमानों को निमंत्रण भेज सकता है।"),
        5,
    ),
    PHONE(
        Tx("Phone", "फ़ोन (टेलीफ़ोन)"),
        Tx("Can see your phone number and phone details, and make calls.",
            "आपका फ़ोन नंबर और फ़ोन की जानकारी देख सकता है, कॉल कर सकता है।"),
        8,
    ),
    CALL_LOG(
        Tx("Call history", "कॉल हिस्ट्री"),
        Tx("Can read who you called and who called you, and when.",
            "पढ़ सकता है कि आपने किसे कॉल किया, किसने आपको किया, और कब।"),
        12,
    ),
    SMS(
        Tx("SMS", "SMS (मैसेज)"),
        Tx("Can read your SMS, including bank OTPs, and send SMS.",
            "आपके SMS पढ़ सकता है, बैंक OTP भी, और SMS भेज सकता है।"),
        15,
    ),
    MEDIA(
        Tx("Photos, videos, music and files", "फ़ोटो, वीडियो, गाने और फ़ाइलें"),
        Tx("Can see your photos, videos and files, and some apps can change or delete them.",
            "आपकी फ़ोटो, वीडियो और फ़ाइलें देख सकता है; कुछ ऐप उन्हें बदल या मिटा भी सकते हैं।"),
        6,
    ),
    BODY(
        Tx("Body sensors", "शरीर के सेंसर"),
        Tx("Can read heart rate and other health sensors.", "दिल की धड़कन और अन्य स्वास्थ्य सेंसर पढ़ सकता है।"),
        8,
    ),
    ACTIVITY(
        Tx("Physical activity", "शारीरिक गतिविधि"),
        Tx("Can know when you walk, run, drive or sleep.",
            "जान सकता है कि आप कब चलते, दौड़ते, गाड़ी चलाते या सोते हैं।"),
        4,
    ),
    NEARBY(
        Tx("Nearby devices", "आस-पास के डिवाइस"),
        Tx("Can find and connect to Bluetooth and Wi-Fi devices near you.",
            "आपके पास के ब्लूटूथ और वाई-फ़ाई डिवाइस ढूँढ और जोड़ सकता है।"),
        4,
    ),
    NOTIFICATIONS(
        Tx("Notifications", "सूचनाएँ (नोटिफ़िकेशन)"),
        Tx("Can show you notifications.", "आपको सूचनाएँ दिखा सकता है।"),
        1,
    ),
}

/** One Android permission, the group it belongs to and Android-style wording for it. */
data class PermInfo(val name: String, val group: PermGroup, val line: Tx)

object PermissionCatalog {
    private const val P = "android.permission."
    const val FINE_LOCATION = P + "ACCESS_FINE_LOCATION"
    const val COARSE_LOCATION = P + "ACCESS_COARSE_LOCATION"
    const val BACKGROUND_LOCATION = P + "ACCESS_BACKGROUND_LOCATION"
    const val READ_SMS = P + "READ_SMS"
    const val RECEIVE_SMS = P + "RECEIVE_SMS"
    const val READ_CALL_LOG = P + "READ_CALL_LOG"

    val all: List<PermInfo> = listOf(
        PermInfo(FINE_LOCATION, PermGroup.LOCATION, Tx("access precise location", "सटीक लोकेशन")),
        PermInfo(COARSE_LOCATION, PermGroup.LOCATION, Tx("access approximate location", "अनुमानित लोकेशन")),
        PermInfo(
            BACKGROUND_LOCATION, PermGroup.LOCATION,
            Tx("access location all the time, even when the app is closed", "हर समय लोकेशन, ऐप बंद होने पर भी"),
        ),
        PermInfo(P + "CAMERA", PermGroup.CAMERA, Tx("take pictures and videos", "फ़ोटो और वीडियो लेना")),
        PermInfo(P + "RECORD_AUDIO", PermGroup.MICROPHONE, Tx("record audio", "आवाज़ रिकॉर्ड करना")),
        PermInfo(P + "READ_CONTACTS", PermGroup.CONTACTS, Tx("read your contacts", "आपके संपर्क पढ़ना")),
        PermInfo(P + "WRITE_CONTACTS", PermGroup.CONTACTS, Tx("modify your contacts", "आपके संपर्क बदलना")),
        PermInfo(P + "GET_ACCOUNTS", PermGroup.CONTACTS, Tx("find accounts on the device", "फ़ोन पर अकाउंट ढूँढना")),
        PermInfo(P + "READ_CALENDAR", PermGroup.CALENDAR, Tx("read calendar events", "कैलेंडर कार्यक्रम पढ़ना")),
        PermInfo(
            P + "WRITE_CALENDAR", PermGroup.CALENDAR,
            Tx("add or modify calendar events and send emails to guests",
                "कैलेंडर कार्यक्रम जोड़ना/बदलना और मेहमानों को ईमेल भेजना"),
        ),
        PermInfo(
            P + "READ_PHONE_STATE", PermGroup.PHONE,
            Tx("read phone status and identity", "फ़ोन की स्थिति और पहचान पढ़ना"),
        ),
        PermInfo(P + "READ_PHONE_NUMBERS", PermGroup.PHONE, Tx("read your phone numbers", "आपके फ़ोन नंबर पढ़ना")),
        PermInfo(P + "CALL_PHONE", PermGroup.PHONE, Tx("directly call phone numbers", "सीधे फ़ोन नंबर पर कॉल करना")),
        PermInfo(P + "ANSWER_PHONE_CALLS", PermGroup.PHONE, Tx("answer phone calls", "फ़ोन कॉल उठाना")),
        PermInfo(P + "USE_SIP", PermGroup.PHONE, Tx("make internet calls", "इंटरनेट कॉल करना")),
        PermInfo(P + "READ_CALL_LOG", PermGroup.CALL_LOG, Tx("read call history", "कॉल हिस्ट्री पढ़ना")),
        PermInfo(P + "WRITE_CALL_LOG", PermGroup.CALL_LOG, Tx("change call history", "कॉल हिस्ट्री बदलना")),
        PermInfo(
            P + "PROCESS_OUTGOING_CALLS", PermGroup.CALL_LOG,
            Tx("see numbers you dial", "आपके डायल किए नंबर देखना"),
        ),
        PermInfo(READ_SMS, PermGroup.SMS, Tx("read your SMS", "आपके SMS पढ़ना")),
        PermInfo(RECEIVE_SMS, PermGroup.SMS, Tx("receive SMS", "SMS प्राप्त करना")),
        PermInfo(P + "SEND_SMS", PermGroup.SMS, Tx("send SMS (may cost money)", "SMS भेजना (पैसे लग सकते हैं)")),
        PermInfo(P + "RECEIVE_MMS", PermGroup.SMS, Tx("receive MMS", "MMS प्राप्त करना")),
        PermInfo(P + "READ_MEDIA_IMAGES", PermGroup.MEDIA, Tx("see your photos", "आपकी फ़ोटो देखना")),
        PermInfo(P + "READ_MEDIA_VIDEO", PermGroup.MEDIA, Tx("see your videos", "आपके वीडियो देखना")),
        PermInfo(P + "READ_MEDIA_AUDIO", PermGroup.MEDIA, Tx("see your music and audio", "आपके गाने और ऑडियो देखना")),
        PermInfo(
            P + "READ_MEDIA_VISUAL_USER_SELECTED", PermGroup.MEDIA,
            Tx("see only the photos you pick", "केवल आपकी चुनी हुई फ़ोटो देखना"),
        ),
        PermInfo(
            P + "READ_EXTERNAL_STORAGE", PermGroup.MEDIA,
            Tx("read the contents of your shared storage", "आपके फ़ोन स्टोरेज की फ़ाइलें पढ़ना"),
        ),
        PermInfo(
            P + "WRITE_EXTERNAL_STORAGE", PermGroup.MEDIA,
            Tx("modify or delete the contents of your shared storage", "आपके फ़ोन स्टोरेज की फ़ाइलें बदलना या मिटाना"),
        ),
        PermInfo(P + "BODY_SENSORS", PermGroup.BODY, Tx("access body sensors like heart rate",
            "दिल की धड़कन जैसे सेंसर")),
        PermInfo(
            P + "BODY_SENSORS_BACKGROUND", PermGroup.BODY,
            Tx("access body sensors all the time", "हर समय शरीर के सेंसर"),
        ),
        PermInfo(P + "ACTIVITY_RECOGNITION", PermGroup.ACTIVITY, Tx("recognise physical activity",
            "शारीरिक गतिविधि पहचानना")),
        PermInfo(P + "BLUETOOTH_SCAN", PermGroup.NEARBY, Tx("find nearby Bluetooth devices",
            "पास के ब्लूटूथ डिवाइस ढूँढना")),
        PermInfo(P + "BLUETOOTH_CONNECT", PermGroup.NEARBY, Tx("connect to paired devices",
            "जुड़े हुए डिवाइस से कनेक्ट करना")),
        PermInfo(P + "BLUETOOTH_ADVERTISE", PermGroup.NEARBY, Tx("be visible to nearby devices",
            "पास के डिवाइस को दिखना")),
        PermInfo(P + "NEARBY_WIFI_DEVICES", PermGroup.NEARBY, Tx("find nearby Wi-Fi devices",
            "पास के वाई-फ़ाई डिवाइस ढूँढना")),
        PermInfo(P + "UWB_RANGING", PermGroup.NEARBY, Tx("measure distance to nearby devices",
            "पास के डिवाइस की दूरी मापना")),
        PermInfo(P + "POST_NOTIFICATIONS", PermGroup.NOTIFICATIONS, Tx("show notifications", "सूचनाएँ दिखाना")),
    )

    private val byName: Map<String, PermInfo> = all.associateBy { it.name }

    fun find(permission: String): PermInfo? = byName[permission]
}
