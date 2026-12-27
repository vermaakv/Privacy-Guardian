package com.vermaakv.privacyguardian.data

import java.net.IDN
import java.net.URI
import java.net.URISyntaxException
import java.util.Locale

/** One reason a link looks risky. */
data class LinkSign(val id: String, val level: RiskLevel, val text: Tx)

/** Result of checking one link offline. [signs] is empty when nothing looked wrong. */
data class LinkVerdict(val host: String?, val level: RiskLevel, val signs: List<LinkSign>)

/**
 * Checks a link on the phone, with no internet, for the signs that fake KYC, refund, reward and
 * courier links usually show. A clean result is not a guarantee; the screen says so.
 */
object LinkCheck {
    private const val LONG_HOST_CHARS = 40
    private const val MANY_DOTS = 4
    private const val MANY_HYPHENS = 3

    private val shorteners = setOf(
        "bit.ly", "tinyurl.com", "t.co", "goo.gl", "is.gd", "cutt.ly", "rb.gy", "shorturl.at", "tiny.cc",
        "ow.ly", "rebrand.ly", "s.id", "v.gd",
    )
    private val riskyEndings = setOf(
        "xyz", "top", "click", "zip", "mov", "icu", "cyou", "buzz", "rest", "sbs", "cfd", "lol", "monster",
        "quest", "live", "shop", "online", "site", "fun", "info", "work", "support",
    )

    /** Brand words often copied in fake links, with the real sites they belong to. */
    private val brands: Map<String, Set<String>> = mapOf(
        "sbi" to setOf("sbi.co.in", "onlinesbi.sbi", "sbi.bank.in", "yonobusiness.sbi", "yonosbi.com", "sbicard.com",
            "sbilife.co.in", "sbimf.com"),
        "hdfc" to setOf("hdfcbank.com", "hdfc.com", "hdfcbank.bank.in", "hdfclife.com", "hdfcsec.com", "hdfcfund.com"),
        "icici" to setOf("icicibank.com", "icici.bank.in", "icicidirect.com", "iciciprulife.com", "icicilombard.com"),
        "axisbank" to setOf("axisbank.com", "axis.bank.in"),
        "paytm" to setOf("paytm.com", "paytmbank.com"),
        "phonepe" to setOf("phonepe.com"),
        "gpay" to setOf("pay.google.com", "google.com"),
        "amazon" to setOf("amazon.in", "amazon.com", "amazonaws.com", "amazonpay.in"),
        "flipkart" to setOf("flipkart.com"),
        "whatsapp" to setOf("whatsapp.com", "wa.me"),
        "incometax" to setOf("incometax.gov.in"),
        "epfo" to setOf("epfindia.gov.in"),
        "aadhaar" to setOf("uidai.gov.in"),
        "indiapost" to setOf("indiapost.gov.in"),
        "parivahan" to setOf("parivahan.gov.in"),
        "echallan" to setOf("parivahan.gov.in"),
        "npci" to setOf("npci.org.in"),
    )
    private val lureWords = listOf(
        "kyc", "refund", "reward", "cashback", "lottery", "prize", "free", "gift", "bonus", "verify",
        "update-pan", "pan-update", "blocked", "suspend", "challan", "electricity", "loan", "otp",
    )

    fun check(input: String): LinkVerdict {
        val text = input.trim()
        val uri = parse(text)
        val host = uri?.host?.lowercase(Locale.ROOT)?.removePrefix("www.")
        if (uri == null || host == null) return LinkVerdict(null, RiskLevel.MEDIUM, listOf(sign(NOT_A_LINK)))
        val signs = hostSigns(host) + pathSigns(uri, text.lowercase(Locale.ROOT), host)
        val level = when {
            signs.any { it.level == RiskLevel.HIGH } -> RiskLevel.HIGH
            signs.isNotEmpty() -> RiskLevel.MEDIUM
            else -> RiskLevel.LOW
        }
        return LinkVerdict(host, level, signs)
    }

    private fun parse(text: String): URI? {
        val withScheme = if (text.isEmpty() || text.any { it.isWhitespace() }) {
            null
        } else {
            asciiHost(if ("://" in text) text else "https://$text")
        }
        return try {
            withScheme?.let { URI(it) }
        } catch (_: URISyntaxException) {
            null
        }
    }

    /**
     * Hindi or other non-English letters in a site name (for example "पेटीएम.com") make Java's URI drop the
     * host. Turning them into the xn-- form keeps the check working and lets the look-alike rule see them.
     */
    private fun asciiHost(link: String): String? {
        val host = link.substringAfter("://").substringBefore('/').substringBefore('?').substringBefore('#')
            .substringAfterLast('@').substringBefore(':')
        if (host.all { it.code < ASCII_LIMIT }) return link
        return try {
            link.replaceFirst(host, IDN.toASCII(host))
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private const val ASCII_LIMIT = 128

    private fun hostSigns(host: String): List<LinkSign> {
        val out = mutableListOf<LinkSign>()
        if (host.matches(Regex("""\d{1,3}(\.\d{1,3}){3}"""))) out += sign(IP_HOST)
        if (host.split('.').any { it.startsWith("xn--") }) out += sign(LOOKALIKE_LETTERS)
        if (host in shorteners) out += sign(SHORT_LINK)
        if (host.substringAfterLast('.') in riskyEndings) out += sign(RISKY_ENDING)
        if (host.length > LONG_HOST_CHARS || host.count { it == '.' } >= MANY_DOTS ||
            host.count { it == '-' } >= MANY_HYPHENS
        ) {
            out += sign(LONG_HOST)
        }
        brandCopy(host)?.let { out += it }
        return out
    }

    /** A brand word in a site that is not that brand's own site, e.g. "sbi-kyc-update.xyz". */
    private fun brandCopy(host: String): LinkSign? {
        val compact = host.replace("-", "")
        val hit = brands.entries.firstOrNull { (word, owners) ->
            word in compact && owners.none { host == it || host.endsWith(".$it") }
        } ?: return null
        return LinkSign("brand-copy", RiskLevel.HIGH,
            Tx("Uses the name \"${hit.key}\" but is not its real website.",
                "\"${hit.key}\" का नाम इस्तेमाल करता है, पर यह उसकी असली वेबसाइट नहीं है।"))
    }

    private fun pathSigns(uri: URI, lower: String, host: String): List<LinkSign> {
        val out = mutableListOf<LinkSign>()
        if (uri.scheme.equals("http", ignoreCase = true)) out += sign(NOT_SECURE)
        if (uri.rawUserInfo != null) out += sign(AT_TRICK)
        if (lower.substringBefore('?').endsWith(".apk")) out += sign(APK_FILE)
        if (!host.endsWith(".gov.in") && lureWords.any { it in lower }) out += sign(LURE_WORD)
        return out
    }

    private fun sign(id: String): LinkSign = signs.getValue(id)

    private const val NOT_A_LINK = "not-a-link"
    private const val IP_HOST = "ip-host"
    private const val LOOKALIKE_LETTERS = "lookalike"
    private const val SHORT_LINK = "short-link"
    private const val RISKY_ENDING = "risky-ending"
    private const val LONG_HOST = "long-host"
    private const val NOT_SECURE = "http"
    private const val AT_TRICK = "at-trick"
    private const val APK_FILE = "apk"
    private const val LURE_WORD = "lure"

    private val signs: Map<String, LinkSign> = listOf(
        LinkSign(NOT_A_LINK, RiskLevel.MEDIUM, Tx("This does not look like a web link.",
            "यह वेब लिंक जैसा नहीं दिखता।")),
        LinkSign(IP_HOST, RiskLevel.HIGH, Tx("Uses a number address instead of a website name.",
            "वेबसाइट के नाम की जगह नंबर वाला पता है।")),
        LinkSign(LOOKALIKE_LETTERS, RiskLevel.HIGH, Tx("Uses look-alike letters to copy a real website name.",
            "असली वेबसाइट जैसे दिखने वाले नकली अक्षर हैं।")),
        LinkSign(SHORT_LINK, RiskLevel.MEDIUM, Tx("Short link: it hides where it really goes.",
            "छोटा लिंक: असली मंज़िल छिपाता है।")),
        LinkSign(RISKY_ENDING, RiskLevel.MEDIUM, Tx("Website ending often used by fake sites.",
            "ऐसा वेबसाइट अंत जो अक्सर नकली साइटें इस्तेमाल करती हैं।")),
        LinkSign(LONG_HOST, RiskLevel.MEDIUM, Tx("Very long or oddly built website name.",
            "बहुत लंबा या अजीब बना वेबसाइट नाम।")),
        LinkSign(NOT_SECURE, RiskLevel.MEDIUM, Tx("Not secure (http, no lock): never type passwords or card details.",
            "सुरक्षित नहीं (http, ताला नहीं): पासवर्ड या कार्ड की जानकारी कभी न डालें।")),
        LinkSign(AT_TRICK, RiskLevel.HIGH, Tx("Has an \"@\" trick: the real website is after the @.",
            "\"@\" वाली चाल: असली वेबसाइट @ के बाद है।")),
        LinkSign(APK_FILE, RiskLevel.HIGH, Tx("Downloads an app file (.apk). Fake bank and KYC apps spread this way.",
            "ऐप फ़ाइल (.apk) डाउनलोड करता है। नकली बैंक और KYC ऐप ऐसे ही फैलते हैं।")),
        LinkSign(LURE_WORD, RiskLevel.MEDIUM, Tx("Uses bait words like KYC, refund, reward or blocked.",
            "KYC, रिफ़ंड, इनाम या ब्लॉक जैसे लालच वाले शब्द हैं।")),
    ).associateBy { it.id }
}
