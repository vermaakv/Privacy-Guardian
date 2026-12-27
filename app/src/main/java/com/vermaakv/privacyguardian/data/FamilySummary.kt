package com.vermaakv.privacyguardian.data

/**
 * Plain-text summary a family member can send on WhatsApp so a son or daughter can check a parent's
 * phone from far away. It names only apps and counts, never personal data.
 */
object FamilySummary {
    /** Keeps the message short enough to read on a phone. */
    const val MAX_APPS = 5

    fun text(score: Int, safety: PhoneSafety?, highRiskApps: List<String>, hindi: Boolean): String {
        fun s(en: String, hi: String) = if (hindi) hi else en
        val lines = mutableListOf(
            s("Privacy Guardian check of my phone", "मेरे फ़ोन की Privacy Guardian जाँच"),
            s("Exposure score: $score/100 (", "एक्सपोज़र स्कोर: $score/100 (") + RiskEngine.level(score).title.get(hindi) + ")",
        )
        safety?.let { lines += s("Phone safety: ${it.count} of ${it.total} checks OK", "फ़ोन सुरक्षा: ${it.total} में से ${it.count} जाँच ठीक") }
        val missing = safety?.let { PhoneCheck.entries.filterNot(it::ok) }.orEmpty()
        if (missing.isNotEmpty()) lines += s("Needs fixing: ", "ठीक करना है: ") + missing.joinToString(", ") { name(it).get(hindi) }
        if (highRiskApps.isNotEmpty()) {
            lines += s("High-risk apps: ", "ज़्यादा जोखिम वाले ऐप: ") + highRiskApps.take(MAX_APPS).joinToString(", ") +
                if (highRiskApps.size > MAX_APPS) s(" and ${highRiskApps.size - MAX_APPS} more", " और ${highRiskApps.size - MAX_APPS}") else ""
        }
        lines += s("Please help me check these. Fraud? Call 1930.", "कृपया इन्हें जाँचने में मदद करें। धोखा हुआ? 1930 पर कॉल करें।")
        return lines.joinToString("\n")
    }

    fun name(check: PhoneCheck): Tx = when (check) {
        PhoneCheck.SCREEN_LOCK -> Tx("screen lock", "स्क्रीन लॉक")
        PhoneCheck.SECURITY_UPDATE -> Tx("security update", "सुरक्षा अपडेट")
        PhoneCheck.DEVELOPER_OPTIONS -> Tx("developer options on", "डेवलपर विकल्प चालू")
        PhoneCheck.USB_DEBUGGING -> Tx("USB debugging on", "USB डिबगिंग चालू")
        PhoneCheck.APP_INSTALLERS -> Tx("apps that can install apps", "ऐप इंस्टॉल कर सकने वाले ऐप")
        PhoneCheck.WIFI -> Tx("unsafe Wi-Fi", "असुरक्षित वाई-फ़ाई")
    }
}
