package com.vermaakv.privacyguardian.ui

import android.content.Context
import android.util.Log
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.vermaakv.privacyguardian.data.BreachAnswer
import com.vermaakv.privacyguardian.data.BreachClient
import com.vermaakv.privacyguardian.data.LinkCheck
import com.vermaakv.privacyguardian.data.LinkVerdict
import com.vermaakv.privacyguardian.data.RiskLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val toolPadding = Modifier.fillMaxWidth().padding(16.dp)
private val toolGap = Arrangement.spacedBy(12.dp)
private const val TAG = "SafetyTools"
/** Links longer than this are not real links people are sent; the box refuses more. */
private const val MAX_LINK_CHARS = 2_000
/** No real password is longer; stops pasting a whole document into the box. */
private const val MAX_PASSWORD_CHARS = 128
const val HIBP_URL = "https://haveibeenpwned.com/"

/** "Link check": paste or scan a link; the phone checks it for fraud signs with no internet. */
@Composable
fun LinkCheckScreen(start: String) {
    val ctx = LocalContext.current
    var text by rememberSaveable { mutableStateOf(start.take(MAX_LINK_CHARS)) }
    var verdict by remember { mutableStateOf(if (start.isBlank()) null else LinkCheck.check(start)) }
    var scanError by remember { mutableStateOf<String?>(null) }
    val scanFailed = t("The QR scanner could not start. Update Google Play services, or paste the link instead.",
        "QR स्कैनर शुरू नहीं हुआ। Google Play services अपडेट करें, या लिंक पेस्ट करें।")
    Column(toolPadding.verticalScroll(rememberScrollState()), verticalArrangement = toolGap) {
        SectionTitle(t("Link check", "लिंक जाँच"))
        Muted(t("Got a link by SMS, WhatsApp or a QR code? Check it here before you open it. Checked on your phone only.",
            "SMS, WhatsApp या QR कोड से लिंक मिला? खोलने से पहले यहाँ जाँचें। जाँच केवल आपके फ़ोन पर होती है।"))
        OutlinedTextField(value = text, onValueChange = { text = it.take(MAX_LINK_CHARS); verdict = null },
            label = { Text(t("Paste the link", "लिंक पेस्ट करें")) }, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri), maxLines = 4)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { verdict = LinkCheck.check(text) }, enabled = text.isNotBlank()) {
                Text(t("Check", "जाँचें"))
            }
            OutlinedButton(onClick = {
                scanError = null
                scanQr(ctx, { text = it.take(MAX_LINK_CHARS); verdict = LinkCheck.check(it) }) { scanError = scanFailed }
            }) { Text(t("Scan QR code", "QR कोड स्कैन करें")) }
        }
        scanError?.let { Text(it, color = Brand.MediumAmber) }
        verdict?.let { VerdictCard(it) }
        InfoCard(t("Before you open any link", "कोई भी लिंक खोलने से पहले")) {
            Text(t("• Banks and government never send KYC, refund or reward links that ask for OTP or PIN.",
                "• बैंक और सरकार कभी OTP या PIN माँगने वाले KYC, रिफ़ंड या इनाम के लिंक नहीं भेजते।"))
            Text(t("• Never install an app (.apk) from a link. Use Play Store only.",
                "• किसी लिंक से ऐप (.apk) कभी इंस्टॉल न करें। केवल Play Store इस्तेमाल करें।"))
            Text(t("• Scanning a QR code to RECEIVE money is always a trick: you only scan to pay.",
                "• पैसे पाने के लिए QR स्कैन करवाना हमेशा धोखा है: QR केवल पैसे देने के लिए स्कैन होता है।"))
        }
        Muted(t("Signs only: a link with no warning can still be unsafe, so stay careful.",
            "यह केवल संकेत हैं: बिना चेतावनी वाला लिंक भी असुरक्षित हो सकता है, सावधान रहें।"))
    }
}

/** Starts Google's scanner from Play services; it reads the QR code and hands back only the text in it. */
private fun scanQr(ctx: Context, found: (String) -> Unit, failed: () -> Unit) {
    try {
        GmsBarcodeScanning.getClient(ctx).startScan()
            .addOnSuccessListener { code -> code.rawValue?.let(found) ?: failed() }
            .addOnFailureListener { e ->
                Log.w(TAG, "QR scan failed", e)
                failed()
            }
    } catch (e: IllegalStateException) {
        Log.w(TAG, "QR scanner not available", e)
        failed()
    }
}

@Composable
private fun VerdictCard(v: LinkVerdict) {
    val title = when (v.level) {
        RiskLevel.HIGH -> t("Do not open this link", "यह लिंक न खोलें")
        RiskLevel.MEDIUM -> t("Be careful with this link", "इस लिंक से सावधान रहें")
        RiskLevel.LOW -> t("No common fraud signs found", "आम धोखे के संकेत नहीं मिले")
    }
    InfoCard(title, accent = v.level.color()) {
        v.host?.let { Text(t("Website: ", "वेबसाइट: ") + it, fontWeight = FontWeight.SemiBold) }
        v.signs.forEach { Text("• " + t(it.text), color = it.level.color()) }
    }
}

/** "Password leak check" (online, off by default) and the email leak check on the haveibeenpwned website. */
@Composable
fun BreachScreen(online: Boolean, setOnline: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    // Never saved: plain remember (not rememberSaveable), so the password is gone when the page closes.
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var answer by remember { mutableStateOf<BreachAnswer?>(null) }
    Column(toolPadding.verticalScroll(rememberScrollState()), verticalArrangement = toolGap) {
        SectionTitle(t("Leak check", "लीक जाँच"))
        InfoCard(t("Is your email in a data leak?", "क्या आपका ईमेल किसी डेटा लीक में है?")) {
            Text(t("Opens the free haveibeenpwned.com website in your browser. Type your email there.",
                "ब्राउज़र में मुफ़्त haveibeenpwned.com वेबसाइट खुलेगी। वहाँ अपना ईमेल डालें।"))
            OutlinedButton(onClick = { Actions.web(ctx, HIBP_URL) }) { Text(t("Open website", "वेबसाइट खोलें")) }
        }
        InfoCard(t("Was your password leaked?", "क्या आपका पासवर्ड लीक हुआ?")) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t("Allow online checks", "ऑनलाइन जाँच की अनुमति"), Modifier.weight(1f))
                Switch(checked = online, onCheckedChange = setOnline)
            }
            Muted(t("Your password never leaves the phone. Only the first 5 letters of its scrambled code (SHA-1) " +
                "go to api.pwnedpasswords.com, which cannot tell what the password is. Nothing is saved.",
                "आपका पासवर्ड फ़ोन से बाहर नहीं जाता। केवल उसके बदले हुए कोड (SHA-1) के पहले 5 अक्षर " +
                    "api.pwnedpasswords.com पर जाते हैं, जिससे पासवर्ड पता नहीं चल सकता। कुछ भी सेव नहीं होता।"))
            if (online) {
                OutlinedTextField(value = password, onValueChange = { password = it.take(MAX_PASSWORD_CHARS); answer = null },
                    label = { Text(t("Password", "पासवर्ड")) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false))
                Button(enabled = password.isNotEmpty() && !busy, onClick = {
                    busy = true
                    scope.launch {
                        answer = withContext(Dispatchers.IO) { BreachClient.check(password) }
                        busy = false
                    }
                }) { Text(if (busy) t("Checking…", "जाँच हो रही है…") else t("Check password", "पासवर्ड जाँचें")) }
                answer?.let { BreachAnswerText(it) }
            }
        }
        NeverShareCard()
    }
}

@Composable
private fun BreachAnswerText(a: BreachAnswer) = when (a) {
    is BreachAnswer.Done -> if (a.timesSeen > 0) {
        Text(t("Found in leaks ${a.timesSeen} times. Stop using it: change it everywhere you use it, and turn on 2-step.",
            "लीक में ${a.timesSeen} बार मिला। इसे इस्तेमाल न करें: जहाँ भी लगाया है वहाँ बदलें, और 2-step चालू करें।"),
            color = Brand.HighRed, fontWeight = FontWeight.SemiBold)
    } else {
        Text(t("Not found in known leaks. Still use a different password for each account.",
            "किसी ज्ञात लीक में नहीं मिला। फिर भी हर अकाउंट का पासवर्ड अलग रखें।"), color = Brand.LowGreen)
    }
    is BreachAnswer.Failed -> Text(t("Could not check now (no internet or the service is busy). Try again later.",
        "अभी जाँच नहीं हो सकी (इंटरनेट नहीं है या सेवा व्यस्त है)। बाद में फिर कोशिश करें।"), color = Brand.MediumAmber)
}
