package com.vermaakv.privacyguardian.data

import java.util.Locale

/** One fraud sign found in a pasted message. */
data class MessageSign(val id: String, val level: RiskLevel, val text: Tx)

/** Result of checking a message. [links] are the web links found in it, each checked by [LinkCheck]. */
data class MessageVerdict(val level: RiskLevel, val signs: List<MessageSign>, val links: List<LinkVerdict>)

/**
 * Checks a pasted SMS or WhatsApp message for the tricks used in Indian frauds (KYC, power cut,
 * parcel, prize, "digital arrest", job offers, OTP requests). Works on the phone only and needs no SMS
 * permission: the user copies the message in. Signs only, never proof.
 */
object MessageCheck {
    /** Messages longer than this are not SMS or chat messages; the box keeps only this much. */
    const val MAX_CHARS = 5_000
    private val linkPattern = Regex("""(https?://\S+|www\.\S+|\b[a-z0-9-]+\.(?:com|in|xyz|top|link|ly|me|co|info|online|site|app)(?:/\S*)?)""",
        RegexOption.IGNORE_CASE)

    private class Rule(val id: String, val level: RiskLevel, val words: List<String>, val text: Tx)

    private val rules = listOf(
        Rule("otp", RiskLevel.HIGH, listOf("share otp", "send otp", "tell otp", "otp batao", "otp bhejo", "share the code",
            "ओटीपी बताएं", "ओटीपी बताइए", "ओटीपी भेजें", "upi pin", "enter pin to receive", "pin daal"),
            Tx("Asks for an OTP or PIN. No bank, company or police ever asks for it.",
                "OTP या PIN माँगता है। कोई बैंक, कंपनी या पुलिस कभी नहीं माँगती।")),
        Rule("kyc", RiskLevel.HIGH, listOf("kyc", "pan update", "pan card update", "account will be blocked", "account blocked",
            "account suspended", "केवाईसी", "खाता बंद"),
            Tx("Says your KYC or account will be blocked. Banks never ask you to update KYC by a link.",
                "कहता है KYC या खाता बंद होगा। बैंक कभी लिंक से KYC अपडेट नहीं करवाते।")),
        Rule("power", RiskLevel.HIGH, listOf("electricity", "power will be disconnected", "bijli", "बिजली", "connection will be cut"),
            Tx("Threatens to cut your electricity. Power companies do not message from personal numbers.",
                "बिजली काटने की धमकी। बिजली कंपनी निजी नंबर से संदेश नहीं भेजती।")),
        Rule("arrest", RiskLevel.HIGH, listOf("digital arrest", "cbi", "customs", "narcotics", "police case", "arrest warrant",
            "money laundering", "गिरफ्तार", "पुलिस केस"),
            Tx("Mentions police, CBI or arrest. \"Digital arrest\" is always a fraud: police never call on video.",
                "पुलिस, CBI या गिरफ़्तारी की बात। \"डिजिटल अरेस्ट\" हमेशा धोखा है: पुलिस वीडियो कॉल नहीं करती।")),
        Rule("prize", RiskLevel.MEDIUM, listOf("lottery", "you have won", "you won", "prize", "lucky draw", "reward points",
            "cashback", "kbc", "लॉटरी", "इनाम", "जीत"),
            Tx("Promises a prize, lottery or reward. Real prizes never ask for a fee or OTP.",
                "इनाम, लॉटरी या रिवॉर्ड का वादा। असली इनाम कभी फ़ीस या OTP नहीं माँगता।")),
        Rule("parcel", RiskLevel.MEDIUM, listOf("parcel", "courier", "shipment", "delivery failed", "address incomplete", "पार्सल"),
            Tx("About a parcel held or not delivered. Check only on the courier's own app or website.",
                "पार्सल रुकने की बात। केवल कूरियर के अपने ऐप या वेबसाइट पर जाँचें।")),
        Rule("job", RiskLevel.MEDIUM, listOf("work from home", "part time job", "earn rs", "earn ₹", "daily income",
            "like videos", "task job", "telegram task", "घर बैठे"),
            Tx("Easy job or task money. These start small and then take your savings.",
                "आसान नौकरी या टास्क से कमाई। शुरू में थोड़ा देते हैं, फिर बचत ले लेते हैं।")),
        Rule("refund", RiskLevel.MEDIUM, listOf("refund", "income tax refund", "loan approved", "pre-approved loan",
            "रिफंड", "लोन"),
            Tx("Refund or instant loan offer. Check only in the official app, never through a link.",
                "रिफ़ंड या तुरंत लोन का ऑफ़र। केवल असली ऐप में जाँचें, लिंक से नहीं।")),
        Rule("app", RiskLevel.HIGH, listOf(".apk", "anydesk", "teamviewer", "quicksupport", "rustdesk", "install this app"),
            Tx("Asks you to install an app or screen-sharing app. That lets a fraudster see your OTPs.",
                "ऐप या स्क्रीन-शेयर ऐप इंस्टॉल करने को कहता है। इससे धोखेबाज़ आपके OTP देख सकता है।")),
        Rule("urgent", RiskLevel.MEDIUM, listOf("immediately", "within 24 hours", "today only", "last warning", "urgent",
            "तुरंत", "आज ही"),
            Tx("Pushes you to hurry. Fraudsters rush you so you do not think or ask anyone.",
                "जल्दी करने का दबाव। धोखेबाज़ जल्दी करवाते हैं ताकि आप सोचें या पूछें नहीं।")),
    )

    fun check(input: String): MessageVerdict {
        val text = input.take(MAX_CHARS)
        val lower = text.lowercase(Locale.ROOT)
        val signs = rules.filter { r -> r.words.any { it in lower } }.map { MessageSign(it.id, it.level, it.text) }
        val links = linksIn(text).map { LinkCheck.check(it) }
        val all = signs.map { it.level } + links.map { it.level }
        val level = when {
            RiskLevel.HIGH in all -> RiskLevel.HIGH
            RiskLevel.MEDIUM in all -> RiskLevel.MEDIUM
            else -> RiskLevel.LOW
        }
        return MessageVerdict(level, signs, links)
    }

    /** Web links in the message, trimmed of trailing punctuation; at most five, to keep the page short. */
    fun linksIn(text: String): List<String> =
        linkPattern.findAll(text).map { it.value.trimEnd('.', ',', ')', '!', '?', '"', '\'') }.distinct().take(MAX_LINKS).toList()

    private const val MAX_LINKS = 5
}
