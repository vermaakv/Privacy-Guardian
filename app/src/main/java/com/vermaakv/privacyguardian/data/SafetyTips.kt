package com.vermaakv.privacyguardian.data

import java.time.LocalDate
import java.time.temporal.IsoFields

/** One short safety tip per week, in Hindi and English, sent with the weekly notification. */
object SafetyTips {
    val all: List<Tx> = listOf(
        Tx("Never share an OTP or UPI PIN with anyone, even if they say they are from your bank.",
            "OTP या UPI PIN किसी को न बताएँ, चाहे वह ख़ुद को बैंक का बताए।"),
        Tx("You never need a PIN or QR scan to RECEIVE money. A request to do so is a fraud.",
            "पैसे पाने के लिए कभी PIN या QR स्कैन नहीं चाहिए। ऐसा कहने वाला धोखेबाज़ है।"),
        Tx("Police never do a \"digital arrest\" on video call. Cut the call and dial 1930.",
            "पुलिस कभी वीडियो कॉल पर \"डिजिटल अरेस्ट\" नहीं करती। कॉल काटें और 1930 डायल करें।"),
        Tx("Install apps only from Play Store, never from a link sent on WhatsApp or SMS.",
            "ऐप केवल Play Store से इंस्टॉल करें, WhatsApp या SMS के लिंक से कभी नहीं।"),
        Tx("Turn on 2-step verification in WhatsApp: Settings › Account › Two-step verification.",
            "WhatsApp में 2-step वेरिफ़िकेशन चालू करें: Settings › Account › Two-step verification।"),
        Tx("Keep a screen lock (PIN or fingerprint). A lost phone without one opens all your apps.",
            "स्क्रीन लॉक (PIN या फ़िंगरप्रिंट) रखें। बिना लॉक का खोया फ़ोन आपके सारे ऐप खोल देता है।"),
        Tx("Do not install AnyDesk or TeamViewer when a caller asks. They can then see your OTPs.",
            "कॉलर के कहने पर AnyDesk या TeamViewer न डालें। फिर वे आपके OTP देख सकते हैं।"),
        Tx("Check sancharsaathi.gov.in to see every SIM taken in your name, and block unknown ones.",
            "sancharsaathi.gov.in पर अपने नाम के सभी SIM देखें, और अनजान SIM बंद करवाएँ।"),
        Tx("Avoid banking on free public Wi-Fi. Use mobile data instead.",
            "मुफ़्त सार्वजनिक वाई-फ़ाई पर बैंकिंग न करें। मोबाइल डेटा इस्तेमाल करें।"),
        Tx("Remove apps you no longer use: they keep their permissions while sitting unused.",
            "जो ऐप इस्तेमाल नहीं करते उन्हें हटा दें: बिना इस्तेमाल भी उनके पास अनुमति रहती है।"),
        Tx("A message that rushes you (\"today only\", \"last warning\") is a warning sign. Stop and ask someone.",
            "जल्दी करवाने वाला संदेश (\"आज ही\", \"आख़िरी चेतावनी\") ख़तरे का संकेत है। रुकें और किसी से पूछें।"),
        Tx("Use a different password for email and banking, and change any that showed up in a leak.",
            "ईमेल और बैंकिंग के पासवर्ड अलग रखें, और लीक में मिला पासवर्ड बदलें।"),
        Tx("Lost money to a fraud? Call 1930 within the first hour: the money can often be stopped.",
            "धोखे में पैसे गए? पहले घंटे में 1930 पर कॉल करें: अक्सर पैसा रोका जा सकता है।"),
    )

    /** The same tip for the whole ISO week, so the notification and the Home card agree. */
    fun forWeek(date: LocalDate): Tx = all[(date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR) - 1) % all.size]
}
