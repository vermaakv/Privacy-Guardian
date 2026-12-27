@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.vermaakv.privacyguardian.ui

import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vermaakv.privacyguardian.BuildConfigInfo
import com.vermaakv.privacyguardian.report.ReportMaker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

private val pagePadding = Modifier.fillMaxWidth().padding(16.dp)
private val pageGap = Arrangement.spacedBy(12.dp)

@Composable
fun ReportScreen(state: GuardState) {
    val ctx = LocalContext.current
    val hindi = LocalHindi.current
    val scope = rememberCoroutineScope()
    fun make(pdf: Boolean) {
        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    val maker = ReportMaker(ctx, hindi)
                    if (pdf) maker.pdf(state.userApps) else maker.card(state.userApps)
                }
                Actions.share(ctx, file, if (pdf) "application/pdf" else "image/png", "Privacy Guardian")
            } catch (e: IOException) {
                Log.e("ReportScreen", "Could not make the report", e)
                val msg = if (hindi) "रिपोर्ट नहीं बन सकी" else "Could not make the report"
                Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
            }
        }
    }
    Column(pagePadding.verticalScroll(rememberScrollState()), verticalArrangement = pageGap) {
        SectionTitle(t("Report and share", "रिपोर्ट और शेयर"))
        InfoCard(t("PDF report", "PDF रिपोर्ट")) {
            Text(t("Phone summary, then a section for each app that can reach personal data.",
                "फ़ोन का सारांश, फिर हर उस ऐप का हिस्सा जो निजी जानकारी तक पहुँच सकता है।"))
            Button(onClick = { make(pdf = true) }, enabled = state.userApps.isNotEmpty()) {
                Text(t("Make PDF and share", "PDF बनाएँ और शेयर करें"))
            }
        }
        InfoCard(t("Picture for WhatsApp", "व्हाट्सऐप के लिए तस्वीर")) {
            Text(t("Your score and most exposed apps on one picture, to help family and friends check their " +
                "phones too.",
                "आपका स्कोर और सबसे खुले ऐप एक तस्वीर में, ताकि परिवार और दोस्त भी अपना फ़ोन जाँचें।"))
            Button(onClick = { make(pdf = false) }, enabled = state.userApps.isNotEmpty()) {
                Text(t("Make picture and share", "तस्वीर बनाएँ और शेयर करें"))
            }
        }
        Muted(t("Files are made on this phone. They are sent only to the app you choose in the share menu.",
            "फ़ाइलें इसी फ़ोन पर बनती हैं। वे केवल उसी ऐप को जाती हैं जिसे आप शेयर में चुनते हैं।"))
    }
}

@Composable
fun HelpScreen() {
    val ctx = LocalContext.current
    Column(pagePadding.verticalScroll(rememberScrollState()), verticalArrangement = pageGap) {
        SectionTitle(t("Help and safety", "मदद और सुरक्षा"))
        InfoCard(t("Lost money to online fraud?", "ऑनलाइन धोखाधड़ी में पैसे गए?"), accent = Brand.HighRed) {
            Text(t("Call 1930 at once (National Cyber Crime Helpline). The sooner you call, the better the chance of " +
                "stopping the money.",
                "तुरंत 1930 पर कॉल करें (राष्ट्रीय साइबर अपराध हेल्पलाइन)। जितनी जल्दी कॉल करेंगे, पैसा रुकने " +
                    "की उतनी संभावना।"))
            Button(onClick = { Actions.dial(ctx, Actions.HELPLINE) }) { Text(t("Call 1930", "1930 पर कॉल करें")) }
            OutlinedButton(onClick = { Actions.web(ctx, Actions.CYBERCRIME_URL) }) { Text("cybercrime.gov.in") }
        }
        InfoCard(t("Fraud calls, SMS and lost phones", "धोखाधड़ी कॉल, SMS और खोया फ़ोन")) {
            Text(t("Sanchar Saathi (Government of India): report fraud calls and messages (Chakshu), block a lost or " +
                "stolen phone, see which mobile numbers are in your name.",
                "संचार साथी (भारत सरकार): धोखाधड़ी कॉल और मैसेज की शिकायत (चक्षु), खोया या चोरी हुआ फ़ोन ब्लॉक करें, " +
                    "देखें आपके नाम पर कौन-से नंबर हैं।"))
            OutlinedButton(onClick = { Actions.web(ctx, Actions.SANCHAR_SAATHI_URL) }) { Text("sancharsaathi.gov.in") }
        }
        InfoCard(t("Five habits that keep you safe", "सुरक्षित रहने की पाँच आदतें")) {
            TIPS.forEach { Text("• " + t(it)) }
        }
        InfoCard(t("What this app can and cannot know", "यह ऐप क्या जान सकता है और क्या नहीं")) {
            LIMITS.forEach { Text("• " + t(it)) }
        }
    }
}

@Suppress("LongParameterList")
@Composable
fun SettingsScreen(
    language: String,
    setLanguage: (String) -> Unit,
    simple: Boolean,
    setSimple: (Boolean) -> Unit,
    alerts: Boolean,
    setAlerts: (Boolean) -> Unit,
    weekly: Boolean,
    setWeekly: (Boolean) -> Unit,
    showSystem: Boolean,
    setShowSystem: (Boolean) -> Unit,
) {
    val ctx = LocalContext.current
    Column(pagePadding.verticalScroll(rememberScrollState()), verticalArrangement = pageGap) {
        SectionTitle(t("Settings", "सेटिंग"))
        InfoCard(t("Language", "भाषा")) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("auto" to t("Phone", "फ़ोन जैसी"), "en" to "English", "hi" to "हिंदी").forEach { (code, label) ->
                    if (language == code) {
                        Button(onClick = {}) { Text(label) }
                    } else {
                        OutlinedButton(onClick = { setLanguage(code) }) { Text(label) }
                    }
                }
            }
        }
        SettingSwitch(t("Simple mode", "सरल मोड"), t("Bigger text, for older eyes",
            "बड़े अक्षर, बुज़ुर्गों के लिए"), simple, setSimple)
        SettingSwitch(t("Alerts", "चेतावनियाँ"), t("New risky app, or an update that adds access",
            "नया जोखिम भरा ऐप, या अपडेट जो नई अनुमति माँगे"),
            alerts, setAlerts)
        SettingSwitch(t("Weekly summary", "साप्ताहिक सारांश"), t("One notification a week with your score",
            "हफ़्ते में एक बार आपका स्कोर"),
            weekly, setWeekly)
        val prefs = remember { com.vermaakv.privacyguardian.data.Settings(ctx) }
        var tips by remember { mutableStateOf(prefs.tipsOn) }
        SettingSwitch(t("Weekly safety tip", "साप्ताहिक सुरक्षा सुझाव"),
            t("One short anti-fraud tip a week (needs Alerts on)",
            "हफ़्ते में एक छोटा धोखाधड़ी-बचाव सुझाव (चेतावनियाँ चालू होनी चाहिए)"),
            tips) { tips = it; prefs.tipsOn = it }
        SettingSwitch(t("Show system apps", "सिस्टम ऐप दिखाएँ"), t("Apps that came with the phone",
            "फ़ोन के साथ आए ऐप"),
            showSystem, setShowSystem)
        InfoCard(t("Usage access (optional)", "उपयोग की अनुमति (वैकल्पिक)")) {
            Text(t("Lets the app find apps you have not opened for 30 days.", "30 दिन से न खोले गए ऐप ढूँढने के लिए।"))
            OutlinedButton(onClick = { Actions.androidPage(ctx, Settings.ACTION_USAGE_ACCESS_SETTINGS) }) {
                Text(t("Open Usage access", "उपयोग की अनुमति खोलें"))
            }
        }
        InfoCard(t("About", "जानकारी")) {
            Text("Privacy Guardian ${BuildConfigInfo.versionName(ctx)}")
            Text(t("Nothing about your phone or apps leaves it. Internet is used only if you switch on the " +
                "password leak check, and then only a 5-letter code is sent.",
                "आपके फ़ोन या ऐप की कोई जानकारी बाहर नहीं जाती। इंटरनेट केवल तब, जब आप पासवर्ड लीक जाँच " +
                    "चालू करें, और तब भी केवल 5 अक्षर का कोड जाता है।"))
        }
    }
}

@Composable
private fun SettingSwitch(title: String, subtitle: String, on: Boolean, set: (Boolean) -> Unit) {
    Card(Modifier.fillMaxWidth().clickable { set(!on) }) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Muted(subtitle)
            }
            Switch(checked = on, onCheckedChange = set)
        }
    }
}

/** The "More" tab: the pages that do not fit on the bottom bar. */
@Composable
fun MoreScreen(open: (Screen) -> Unit) {
    Column(pagePadding.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(t("More", "और"))
        listOf(
            Screen.Report to t("Report and share", "रिपोर्ट और शेयर"),
            Screen.SecurePhone to t("Secure your phone", "अपना फ़ोन सुरक्षित करें"),
            Screen.TwoStep to t("Protect your accounts with 2-step verification",
                "2-step वेरिफ़िकेशन से अपने अकाउंट सुरक्षित करें"),
            Screen.LinkCheck() to t("Link and QR check", "लिंक और QR जाँच"),
            Screen.Breach to t("Leak check (email, password)", "लीक जाँच (ईमेल, पासवर्ड)"),
            Screen.MessageCheck to t("Message scam check", "संदेश धोखा जाँच"),
            Screen.PayeeCheck to t("UPI ID and number check", "UPI ID और नंबर जाँच"),
            Screen.Family to t("Family check", "परिवार की जाँच"),
            Screen.OtpSafety to t("OTP safety", "OTP सुरक्षा"),
            Screen.Wifi to t("Wi-Fi safety", "वाई-फ़ाई सुरक्षा"),
            Screen.Danger to t("Danger alerts", "ख़तरे की चेतावनी"),
            Screen.Trackers to t("Tracking kits", "ट्रैकिंग किट"),
            Screen.Unused to t("Allowed but not used", "अनुमति है पर इस्तेमाल नहीं"),
            Screen.Changes to t("What changed", "क्या बदला"),
            Screen.Help to t("Help and safety (1930)", "मदद और सुरक्षा (1930)"),
            Screen.Settings to t("Settings and language", "सेटिंग और भाषा"),
        ).forEach { (screen, label) ->
            Card(Modifier.fillMaxWidth().clickable { open(screen) }) {
                Text(label, Modifier.padding(16.dp), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
