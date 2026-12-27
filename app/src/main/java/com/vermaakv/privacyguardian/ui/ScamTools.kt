package com.vermaakv.privacyguardian.ui

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.vermaakv.privacyguardian.data.FamilySummary
import com.vermaakv.privacyguardian.data.MessageCheck
import com.vermaakv.privacyguardian.data.MessageSign
import com.vermaakv.privacyguardian.data.MessageVerdict
import com.vermaakv.privacyguardian.data.PayeeCheck
import com.vermaakv.privacyguardian.data.PayeeVerdict
import com.vermaakv.privacyguardian.data.RiskLevel

private val scamPadding = Modifier.fillMaxWidth().padding(16.dp)
private val scamGap = Arrangement.spacedBy(12.dp)
const val CHAKSHU_URL = "https://sancharsaathi.gov.in/sfc/"
const val APK_URL = "https://github.com/vermaakv/Privacy-Guardian/releases/latest/download/PrivacyGuardian.apk"

/** "Message check": paste an SMS or WhatsApp message; the phone looks for fraud signs. No SMS permission. */
@Composable
fun MessageCheckScreen() {
    val clipboard = LocalClipboardManager.current
    var text by rememberSaveable { mutableStateOf("") }
    var verdict by remember { mutableStateOf<MessageVerdict?>(null) }
    Column(scamPadding.verticalScroll(rememberScrollState()), verticalArrangement = scamGap) {
        SectionTitle(t("Message scam check", "संदेश धोखा जाँच"))
        Muted(t("Copy a suspicious SMS or WhatsApp message and paste it here. Checked on your phone only; " +
            "the app cannot and does not read your messages.",
            "शक वाला SMS या WhatsApp संदेश कॉपी करके यहाँ पेस्ट करें। जाँच केवल आपके फ़ोन पर होती है; " +
                "यह ऐप आपके संदेश नहीं पढ़ता।"))
        OutlinedTextField(value = text, onValueChange = { text = it.take(MessageCheck.MAX_CHARS); verdict = null },
            label = { Text(t("Paste the message", "संदेश पेस्ट करें")) }, modifier = Modifier.fillMaxWidth(), minLines = 4)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { verdict = MessageCheck.check(text) }, enabled = text.isNotBlank()) { Text(t("Check", "जाँचें")) }
            OutlinedButton(onClick = {
                val pasted = clipboard.getText()?.text.orEmpty().take(MessageCheck.MAX_CHARS)
                text = pasted
                verdict = if (pasted.isBlank()) null else MessageCheck.check(pasted)
            }) { Text(t("Paste and check", "पेस्ट करके जाँचें")) }
        }
        verdict?.let { MessageResult(it) }
        ReportFraudCard()
    }
}

@Composable
private fun MessageResult(v: MessageVerdict) {
    val title = when (v.level) {
        RiskLevel.HIGH -> t("Looks like a fraud. Do not reply, click or pay.", "धोखा लगता है। जवाब, क्लिक या भुगतान न करें।")
        RiskLevel.MEDIUM -> t("Be careful: this has common fraud signs.", "सावधान: इसमें धोखे के आम संकेत हैं।")
        RiskLevel.LOW -> t("No common fraud signs found.", "धोखे के आम संकेत नहीं मिले।")
    }
    InfoCard(title, accent = v.level.color()) {
        v.signs.forEach { SignLine(it) }
        v.links.forEach { link ->
            Text(t("Link: ", "लिंक: ") + (link.host ?: "?") + " — " + t(link.level.title),
                color = link.level.color(), fontWeight = FontWeight.SemiBold)
        }
        if (v.level == RiskLevel.LOW) Muted(t("Signs only: a clean result is not a guarantee.",
            "यह केवल संकेत हैं: साफ़ नतीजा गारंटी नहीं है।"))
    }
}

@Composable
private fun SignLine(sign: MessageSign) = Text("• " + t(sign.text), color = sign.level.color())

/** "UPI ID / number check": warning signs in a UPI ID or phone number, plus where to report it. */
@Composable
fun PayeeCheckScreen() {
    var text by rememberSaveable { mutableStateOf("") }
    var verdict by remember { mutableStateOf<PayeeVerdict?>(null) }
    Column(scamPadding.verticalScroll(rememberScrollState()), verticalArrangement = scamGap) {
        SectionTitle(t("UPI ID and number check", "UPI ID और नंबर जाँच"))
        Muted(t("Before you pay or call back, type the UPI ID (name@bank) or phone number.",
            "भुगतान या वापस कॉल से पहले UPI ID (नाम@बैंक) या फ़ोन नंबर लिखें।"))
        OutlinedTextField(value = text, onValueChange = { text = it.take(PayeeCheck.MAX_CHARS); verdict = null },
            label = { Text(t("UPI ID or phone number", "UPI ID या फ़ोन नंबर")) }, singleLine = true,
            modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
        Button(onClick = { verdict = PayeeCheck.check(text) }, enabled = text.isNotBlank()) { Text(t("Check", "जाँचें")) }
        verdict?.let { v ->
            val title = when (v.level) {
                RiskLevel.HIGH -> t("Do not pay or call back", "भुगतान या वापस कॉल न करें")
                RiskLevel.MEDIUM -> t("Check carefully before paying", "भुगतान से पहले ध्यान से जाँचें")
                RiskLevel.LOW -> t("No warning signs found", "कोई चेतावनी संकेत नहीं मिला")
            }
            InfoCard(title, accent = v.level.color()) {
                Text(v.shown, fontWeight = FontWeight.Bold)
                v.signs.forEach { SignLine(it) }
                Muted(t("The app cannot see who owns an ID or number. On UPI, always check the name shown before you pay.",
                    "ऐप यह नहीं देख सकता कि ID या नंबर किसका है। UPI पर भुगतान से पहले दिखने वाला नाम ज़रूर जाँचें।"))
            }
        }
        ReportFraudCard()
    }
}

/** Where to report: Chakshu for fraud calls and messages, 1930 and cybercrime.gov.in for money lost. */
@Composable
fun ReportFraudCard() {
    val ctx = LocalContext.current
    InfoCard(t("Report a fraud", "धोखे की शिकायत करें"), accent = Brand.HighRed) {
        Text(t("Fraud call, SMS or WhatsApp: report it on Chakshu (Sanchar Saathi). Lost money: call 1930 at once.",
            "धोखे वाला कॉल, SMS या WhatsApp: चक्षु (संचार साथी) पर शिकायत करें। पैसे गए: तुरंत 1930 पर कॉल करें।"))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { Actions.web(ctx, CHAKSHU_URL) }) { Text(t("Chakshu", "चक्षु")) }
            Button(onClick = { Actions.dial(ctx, Actions.HELPLINE) }) { Text(t("Call 1930", "1930 कॉल")) }
            OutlinedButton(onClick = { Actions.web(ctx, Actions.CYBERCRIME_URL) }) { Text("cybercrime.gov.in") }
        }
    }
}

/** "Family check": share this phone's summary, or send the app to a parent so they can check theirs. */
@Composable
fun FamilyScreen(state: GuardState) {
    val ctx = LocalContext.current
    val hindi = LocalHindi.current
    val high = state.userApps.filter { it.level == RiskLevel.HIGH }.map { it.record.label }
    val summary = FamilySummary.text(state.phoneScore, state.phoneSafety, high, hindi)
    fun send(text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        Actions.start(ctx, Intent.createChooser(intent, t2(hindi, "Share", "शेयर करें")))
    }
    Column(scamPadding.verticalScroll(rememberScrollState()), verticalArrangement = scamGap) {
        SectionTitle(t("Family check", "परिवार की जाँच"))
        Muted(t("Help parents and grandparents stay safe, even from far away.",
            "माता-पिता और दादा-दादी को दूर से भी सुरक्षित रखने में मदद करें।"))
        InfoCard(t("1. Send this phone's summary", "1. इस फ़ोन का सारांश भेजें")) {
            Text(summary)
            Button(onClick = { send(summary) }, enabled = state.apps.isNotEmpty()) {
                Text(t("Share on WhatsApp or SMS", "WhatsApp या SMS पर शेयर करें"))
            }
            Muted(t("Only the score, the checks and app names are shared. Nothing is sent unless you press Share.",
                "केवल स्कोर, जाँच और ऐप के नाम शेयर होते हैं। Share दबाए बिना कुछ नहीं जाता।"))
        }
        InfoCard(t("2. Put the app on a parent's phone", "2. माता-पिता के फ़ोन पर ऐप डालें")) {
            Text(t("Send them the download link. On their phone: open it, allow \"Install unknown apps\" once, install, " +
                "then open the app and tap Family check › Share to send you their summary.",
                "उन्हें डाउनलोड लिंक भेजें। उनके फ़ोन पर: लिंक खोलें, एक बार \"अनजान ऐप इंस्टॉल\" की अनुमति दें, इंस्टॉल करें, " +
                    "फिर ऐप खोलकर परिवार की जाँच › शेयर दबाएँ ताकि सारांश आपको मिल जाए।"))
            OutlinedButton(onClick = {
                send(t2(hindi, "Install Privacy Guardian to check your phone's safety: ",
                    "अपने फ़ोन की सुरक्षा जाँचने के लिए Privacy Guardian इंस्टॉल करें: ") + APK_URL)
            }) { Text(t("Send the app link", "ऐप का लिंक भेजें")) }
        }
        InfoCard(t("3. Turn on Simple mode for them", "3. उनके लिए सरल मोड चालू करें")) {
            Text(t("Settings › Simple mode makes text bigger and reads pages aloud.",
                "सेटिंग › सरल मोड से अक्षर बड़े होते हैं और पेज पढ़कर सुनाए जाते हैं।"))
        }
    }
}

/** Plain (non-composable) pick of English or Hindi, for text built inside click handlers. */
private fun t2(hindi: Boolean, en: String, hi: String) = if (hindi) hi else en
