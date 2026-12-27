package com.vermaakv.privacyguardian.data

import java.util.Locale

/** What the user typed: a UPI ID, an Indian mobile number, another number, or neither. */
enum class PayeeKind { UPI_ID, INDIAN_MOBILE, FOREIGN_NUMBER, SHORT_CODE, UNKNOWN }

data class PayeeVerdict(val kind: PayeeKind, val level: RiskLevel, val shown: String, val signs: List<MessageSign>)

/**
 * Checks a UPI ID or phone number for warning signs, on the phone only. It cannot know who owns it,
 * so the page also links to the government's Chakshu reporting site and the 1930 helpline.
 */
object PayeeCheck {
    const val MAX_CHARS = 100
    private val upiPattern = Regex("""^[a-z0-9._-]{2,64}@[a-z0-9]{2,32}$""")
    private const val INDIA_MOBILE_DIGITS = 10
    private const val SHORT_CODE_MAX_DIGITS = 6
    private const val MIN_FOREIGN_DIGITS = 8

    /** UPI handles of the big Indian apps and banks (NPCI list); an unknown handle is worth a second look. */
    private val knownHandles = setOf(
        "ybl", "ibl", "axl", "okaxis", "okhdfcbank", "okicici", "oksbi", "paytm", "ptyes", "ptaxis", "pthdfc", "ptsbi",
        "upi", "apl", "yapl", "rapl", "amazonpay", "jupiteraxis", "fbl", "freecharge", "airtel", "jio", "sbi", "icici",
        "hdfcbank", "axisbank", "kotak", "kkbk", "pnb", "barodampay", "boi", "cnrb", "unionbank", "idfcbank", "indus",
        "yesbank", "federal", "aubank", "idbi", "cbin", "mahb", "ucobank", "waaxis", "wahdfcbank", "wasbi", "waicici",
        "naviaxis", "superyes", "slc", "postbank", "ikwik", "abfspay", "timecosmos", "dbs", "hsbc", "sc", "citi",
    )
    private val bait = listOf(
        "refund", "support", "customercare", "helpline", "helpdesk", "kyc", "reward", "cashback", "prize", "lottery",
        "govtof", "rbiindia", "rbioffice", "npci", "customs", "police", "electricity", "bijli", "verify",
    )
    /** India's country code; calls from other codes that claim to be Indian banks or police are a known trick. */
    private const val INDIA_CODE = "91"

    fun check(input: String): PayeeVerdict {
        val text = input.trim().take(MAX_CHARS).lowercase(Locale.ROOT)
        return if ('@' in text) upi(text) else number(text)
    }

    private fun upi(id: String): PayeeVerdict {
        if (!upiPattern.matches(id)) {
            return PayeeVerdict(PayeeKind.UNKNOWN, RiskLevel.MEDIUM, id, listOf(sign("bad-upi", RiskLevel.MEDIUM,
                "This is not a valid UPI ID (name@bank).", "यह सही UPI ID नहीं है (नाम@बैंक)।")))
        }
        val name = id.substringBefore('@')
        val handle = id.substringAfter('@')
        val signs = buildList {
            if (handle !in knownHandles) add(sign("handle", RiskLevel.MEDIUM, "\"@$handle\" is not a common UPI bank or app.",
                "\"@$handle\" कोई आम UPI बैंक या ऐप नहीं है।"))
            bait.firstOrNull { it in name }?.let { word ->
                add(sign("bait", RiskLevel.HIGH, "The name has \"$word\". Banks, RBI, police and helplines never collect money by UPI.",
                    "नाम में \"$word\" है। बैंक, RBI, पुलिस और हेल्पलाइन कभी UPI से पैसे नहीं लेते।"))
            }
        }
        return PayeeVerdict(PayeeKind.UPI_ID, worst(signs), id, signs)
    }

    private fun number(text: String): PayeeVerdict {
        val plus = text.startsWith("+") || text.startsWith("00")
        val digits = text.filter { it.isDigit() }.removePrefix(if (text.startsWith("00")) "00" else "")
        return when {
            digits.isEmpty() -> odd(text, "empty", "Type a UPI ID (name@bank) or a phone number.",
                "UPI ID (नाम@बैंक) या फ़ोन नंबर लिखें।")
            plus && !digits.startsWith(INDIA_CODE) && digits.length >= MIN_FOREIGN_DIGITS -> foreign(digits)
            else -> local(text, localPart(digits, plus))
        }
    }

    /** The number without +91, 91 or a leading 0. */
    private fun localPart(digits: String, plus: Boolean): String = when {
        plus && digits.startsWith(INDIA_CODE) -> digits.removePrefix(INDIA_CODE)
        !plus && digits.length == INDIA_MOBILE_DIGITS + 1 && digits.startsWith("0") -> digits.drop(1)
        !plus && digits.length == INDIA_MOBILE_DIGITS + 2 && digits.startsWith(INDIA_CODE) -> digits.drop(2)
        else -> digits
    }

    private fun foreign(digits: String) = PayeeVerdict(PayeeKind.FOREIGN_NUMBER, RiskLevel.HIGH, "+$digits",
        listOf(sign("foreign", RiskLevel.HIGH,
            "Foreign number (not +91). Calls or WhatsApp from abroad claiming to be a bank, police or company are a common fraud.",
            "विदेशी नंबर (+91 नहीं)। विदेश से बैंक, पुलिस या कंपनी बनकर कॉल या WhatsApp आम धोखा है।")))

    private fun local(text: String, local: String): PayeeVerdict = when {
        local.length <= SHORT_CODE_MAX_DIGITS -> PayeeVerdict(PayeeKind.SHORT_CODE, RiskLevel.LOW, local, listOf(sign("short",
            RiskLevel.LOW, "Short code: used by banks and companies for SMS. Still never share an OTP.",
            "छोटा कोड: बैंक और कंपनियाँ SMS के लिए इस्तेमाल करती हैं। फिर भी OTP न बताएँ।")))
        local.length == INDIA_MOBILE_DIGITS && local.first() in '6'..'9' ->
            PayeeVerdict(PayeeKind.INDIAN_MOBILE, RiskLevel.LOW, "+91 $local", emptyList())
        local.length == INDIA_MOBILE_DIGITS && local.startsWith("140") -> PayeeVerdict(PayeeKind.INDIAN_MOBILE,
            RiskLevel.LOW, local, listOf(sign("140", RiskLevel.LOW, "140 series: registered sales calls.",
                "140 सीरीज़: रजिस्टर्ड सेल्स कॉल।")))
        else -> odd(text, "odd", "This number does not look like an Indian mobile number.",
            "यह नंबर भारतीय मोबाइल नंबर जैसा नहीं दिखता।")
    }

    private fun odd(text: String, id: String, en: String, hi: String) =
        PayeeVerdict(PayeeKind.UNKNOWN, RiskLevel.MEDIUM, text, listOf(sign(id, RiskLevel.MEDIUM, en, hi)))

    private fun worst(signs: List<MessageSign>): RiskLevel = when {
        signs.any { it.level == RiskLevel.HIGH } -> RiskLevel.HIGH
        signs.isNotEmpty() -> RiskLevel.MEDIUM
        else -> RiskLevel.LOW
    }

    private fun sign(id: String, level: RiskLevel, en: String, hi: String) = MessageSign(id, level, Tx(en, hi))
}
