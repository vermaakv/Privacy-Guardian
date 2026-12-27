@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.vermaakv.privacyguardian.ui

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vermaakv.privacyguardian.data.GuideKind
import com.vermaakv.privacyguardian.data.PermGroup
import com.vermaakv.privacyguardian.data.PhoneCheck
import com.vermaakv.privacyguardian.data.PhoneChecks
import com.vermaakv.privacyguardian.data.PhoneSafety
import com.vermaakv.privacyguardian.data.PhoneRules
import com.vermaakv.privacyguardian.data.RiskEngine
import com.vermaakv.privacyguardian.data.SpecialAccess
import com.vermaakv.privacyguardian.data.SpecialState
import com.vermaakv.privacyguardian.data.TwoStepGuides
import com.vermaakv.privacyguardian.data.WifiSafety

private val pagePadding = Modifier.fillMaxWidth().padding(16.dp)
private val pageGap = Arrangement.spacedBy(12.dp)

/** Rule that every protection page repeats, because it stops most account theft in India. */
@Composable
fun NeverShareCard() {
    InfoCard(t("Never share OTP, PIN or codes", "OTP, PIN या कोड कभी न बताएँ"), accent = Brand.HighRed) {
        Text(t("No bank, app, police or courier will ever ask for your OTP, UPI PIN, 2-step PIN or login code. " +
            "Anyone who asks, on a call, SMS or WhatsApp, is a fraud. Lost money? Call 1930.",
            "कोई भी बैंक, ऐप, पुलिस या कूरियर कभी आपका OTP, UPI PIN, 2-step PIN या लॉगिन कोड नहीं माँगेगा। " +
                "कॉल, SMS या WhatsApp पर माँगने वाला धोखेबाज़ है। पैसे गए? 1930 पर कॉल करें।"))
    }
}

/** "Protect your accounts with 2-step verification": the apps on this phone, each with a guide. */
@Composable
fun TwoStepScreen(state: GuardState, done: Set<String>, open: (Screen) -> Unit) {
    var showAll by rememberSaveable { mutableStateOf(false) }
    val installed = state.apps.map { it.record.packageName }.toSet()
    val guides = TwoStepGuides.forPhone(installed, showAll)
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            SectionTitle(t("Protect your accounts with 2-step verification",
                "2-step वेरिफ़िकेशन से अपने अकाउंट सुरक्षित करें"))
            Muted(t("2-step means a thief needs your password AND a second code or PIN. Tap an app for its steps.",
                "2-step का मतलब है चोर को पासवर्ड के साथ दूसरा कोड या PIN भी चाहिए। कदम देखने के लिए ऐप पर टैप करें।"))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(!showAll, { showAll = false }, { Text(t("Apps on this phone", "इस फ़ोन के ऐप")) })
                FilterChip(showAll, { showAll = true }, { Text(t("All apps", "सभी ऐप")) })
            }
            Muted(t("${guides.count { it.id in done }} of ${guides.size} marked done by you.",
                "${guides.size} में से ${guides.count { it.id in done }} आपने पूरे किए।"))
        }
        GuideKind.entries.forEach { kind ->
            val group = guides.filter { it.kind == kind }
            if (group.isNotEmpty()) {
                item { Text(t(kind.title), fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp)) }
                items(group, key = { it.id }) { g ->
                    Card(Modifier.fillMaxWidth().clickable { open(Screen.TwoStepGuide(g.id)) }) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AppIcon(g.packages.firstOrNull { it in installed } ?: g.packages.first())
                            Column(Modifier.weight(1f)) {
                                Text(g.name, fontWeight = FontWeight.SemiBold)
                                Muted(if (g.hasTwoStep) t("Has 2-step verification", "2-step वेरिफ़िकेशन है")
                                else t("App lock and PIN safety", "ऐप लॉक और PIN सुरक्षा"))
                            }
                            Text(if (g.id in done) "✓" else "›", fontWeight = FontWeight.Bold,
                                color = if (g.id in done) Brand.LowGreen else Brand.Blue)
                        }
                    }
                }
            }
        }
        if (guides.isEmpty()) item { Text(t("None of the listed apps is on this phone. Tap \"All apps\" to see them.",
            "सूची का कोई भी ऐप इस फ़ोन पर नहीं है। देखने के लिए \"सभी ऐप\" दबाएँ।")) }
        item { NeverShareCard() }
    }
}

/** One app's full steps, a button that opens it, and the user's own "done" tick. */
@Composable
fun TwoStepGuideScreen(id: String, state: GuardState, done: Set<String>, setDone: (Set<String>) -> Unit) {
    val ctx = LocalContext.current
    val guide = TwoStepGuides.byId(id) ?: return Text(t("Guide not found.", "गाइड नहीं मिली।"))
    val installedPkg = guide.packages.firstOrNull { p -> state.apps.any { it.record.packageName == p } }
    Column(pagePadding.verticalScroll(rememberScrollState()), verticalArrangement = pageGap) {
        SectionTitle(guide.name)
        if (!guide.hasTwoStep) {
            InfoCard(t("No separate 2-step switch", "अलग 2-step स्विच नहीं"), accent = Brand.MediumAmber) {
                Text(t("This app has no separate 2-step setting. These steps give the strongest protection it offers.",
                    "इस ऐप में अलग 2-step सेटिंग नहीं है। ये कदम इसकी सबसे मज़बूत सुरक्षा देते हैं।"))
            }
        }
        InfoCard(t("Steps", "कदम")) {
            guide.steps.forEachIndexed { i, step -> Text("${i + 1}. " + t(step)) }
        }
        InfoCard(t("Good to know", "ध्यान दें")) { Text(t(guide.note)) }
        if (installedPkg != null) {
            Button(onClick = { Actions.openApp(ctx, installedPkg) }, modifier = Modifier.fillMaxWidth()) {
                Text(t("Open ${guide.name}", "${guide.name} खोलें"))
            }
        } else {
            OutlinedButton(onClick = { Actions.playPage(ctx, guide.packages.first()) }, modifier = Modifier.fillMaxWidth()) {
                Text(t("Not on this phone: open Play Store", "इस फ़ोन पर नहीं: Play Store खोलें"))
            }
        }
        Card(Modifier.fillMaxWidth().clickable { setDone(toggle(done, id)) }) {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = id in done, onCheckedChange = { setDone(toggle(done, id)) })
                Text(t("I have done this", "मैंने यह कर लिया"))
            }
        }
        Muted(t("Android does not let any app see whether 2-step is on inside another app, so this tick is your own note.",
            "Android किसी ऐप को यह देखने नहीं देता कि दूसरे ऐप में 2-step चालू है या नहीं, इसलिए यह टिक आपका अपना नोट है।"))
        Muted(t("Menus change with app updates. If a name differs, look for Security, Privacy or Login.",
            "अपडेट के साथ मेन्यू बदलते हैं। नाम अलग हो तो Security, Privacy या Login ढूँढें।"))
    }
}

private fun toggle(set: Set<String>, id: String) = if (id in set) set - id else set + id

/** One line of the "Secure your phone" checklist. */
private data class PhoneItem(val ok: Boolean, val title: String, val detail: String, val action: String?)

/** "Secure your phone": what Android reports about the phone's own safety settings. */
@Composable
fun SecurePhoneScreen(state: GuardState, open: (Screen) -> Unit) {
    val ctx = LocalContext.current
    val resume by ResumeSignal.count
    val phone = remember(resume) { PhoneChecks.read(ctx) }
    val installers = PhoneSafety.installerApps(state.apps.map { it.record })
    // Same rules as the Home "X of 6" ring, so both always agree.
    val safety = PhoneSafety.of(phone, installers)
    val items = listOf(
        PhoneItem(safety.ok(PhoneCheck.SCREEN_LOCK), t("Screen lock", "स्क्रीन लॉक"),
            if (phone.screenLockOn) t("On. Good.", "चालू है। बढ़िया।")
            else t("Off: anyone who picks up the phone can open your apps. Set a PIN or fingerprint.",
                "बंद: फ़ोन उठाने वाला कोई भी आपके ऐप खोल सकता है। PIN या फ़िंगरप्रिंट लगाएँ।"),
            Settings.ACTION_SECURITY_SETTINGS),
        PhoneItem(safety.ok(PhoneCheck.SECURITY_UPDATE), t("Security update", "सुरक्षा अपडेट"),
            t("Last security update: ", "आख़िरी सुरक्षा अपडेट: ") + phone.securityPatch.ifEmpty { "?" } +
                if (PhoneRules.patchIsOld(phone.patchAgeDays)) t(". Older than 3 months: check for an update.",
                    "। 3 महीने से पुराना: अपडेट जाँचें।") else "",
            Settings.ACTION_DEVICE_INFO_SETTINGS),
        PhoneItem(safety.ok(PhoneCheck.DEVELOPER_OPTIONS), t("Developer options", "डेवलपर विकल्प"),
            if (phone.developerOptionsOn) t("On. Turn off unless you really use them.", "चालू है। ज़रूरत न हो तो बंद करें।")
            else t("Off. Good.", "बंद है। बढ़िया।"),
            Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS),
        PhoneItem(safety.ok(PhoneCheck.USB_DEBUGGING), t("USB debugging", "USB डिबगिंग"),
            if (phone.usbDebuggingOn) t("On: a computer can install apps and read data. Turn it off.",
                "चालू: कंप्यूटर ऐप इंस्टॉल कर सकता है और डेटा पढ़ सकता है। बंद करें।")
            else t("Off. Good.", "बंद है। बढ़िया।"),
            Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS),
        PhoneItem(safety.ok(PhoneCheck.APP_INSTALLERS), t("Apps that can install other apps", "दूसरे ऐप इंस्टॉल कर सकने वाले ऐप"),
            if (installers == 0) t("None. Good.", "कोई नहीं। बढ़िया।")
            else appCount(installers) + t(" allowed. Keep only your browser or file manager.",
                " को अनुमति है। केवल ब्राउज़र या फ़ाइल मैनेजर रखें।"),
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES),
        PhoneItem(safety.ok(PhoneCheck.WIFI), t("Wi-Fi", "वाई-फ़ाई"),
            wifiLine(phone.wifi), null),
    )
    Column(pagePadding.verticalScroll(rememberScrollState()), verticalArrangement = pageGap) {
        SectionTitle(t("Secure your phone", "अपना फ़ोन सुरक्षित करें"))
        Muted(t("${items.count { it.ok }} of ${items.size} look good.", "${items.size} में से ${items.count { it.ok }} ठीक हैं।"))
        items.forEach { item -> PhoneItemCard(ctx, item) }
        InfoCard(t("Also do these once", "ये भी एक बार कर लें")) {
            Text(t("• Play Protect: Play Store › profile › Play Protect › keep scanning on.",
                "• Play Protect: Play Store › प्रोफ़ाइल › Play Protect › स्कैनिंग चालू रखें।"))
            Text(t("• Find My Device: Settings › Google › Find My Device › on, to find or lock a lost phone.",
                "• Find My Device: Settings › Google › Find My Device › चालू, खोया फ़ोन ढूँढने या लॉक करने के लिए।"))
            Text(t("• SIM PIN: Settings › Security › SIM card lock, so a stolen SIM cannot receive your OTPs.",
                "• SIM PIN: Settings › Security › SIM card lock, ताकि चोरी हुआ SIM आपके OTP न पा सके।"))
        }
        OutlinedButton(onClick = { open(Screen.TwoStep) }, modifier = Modifier.fillMaxWidth()) {
            Text(t("Next: protect your accounts with 2-step", "आगे: 2-step से अकाउंट सुरक्षित करें"))
        }
    }
}

@Composable
private fun PhoneItemCard(ctx: Context, item: PhoneItem) {
    InfoCard((if (item.ok) "✓ " else "! ") + item.title, accent = if (item.ok) Brand.LowGreen else Brand.MediumAmber) {
        Text(item.detail)
        if (!item.ok && item.action != null) {
            OutlinedButton(onClick = { Actions.androidPage(ctx, item.action) }) { Text(t("Open settings", "सेटिंग खोलें")) }
        }
    }
}

@Composable
private fun wifiLine(wifi: WifiSafety): String = when (wifi) {
    WifiSafety.NOT_ON_WIFI -> t("Not on Wi-Fi now.", "अभी वाई-फ़ाई पर नहीं।")
    WifiSafety.OPEN -> t("This Wi-Fi has no password: others nearby may see what you send. Avoid banking on it.",
        "इस वाई-फ़ाई में पासवर्ड नहीं है: आसपास के लोग आपका भेजा देख सकते हैं। इस पर बैंकिंग न करें।")
    WifiSafety.WEAK -> t("This Wi-Fi uses old, weak protection (WEP). Ask its owner to switch to WPA2 or WPA3.",
        "यह वाई-फ़ाई पुरानी कमज़ोर सुरक्षा (WEP) पर है। मालिक से WPA2 या WPA3 करने को कहें।")
    WifiSafety.PROTECTED -> t("This Wi-Fi has a password and modern protection. Good.",
        "इस वाई-फ़ाई में पासवर्ड और आधुनिक सुरक्षा है। बढ़िया।")
    WifiSafety.UNKNOWN -> t("Android did not say how this Wi-Fi is protected.", "Android ने नहीं बताया कि यह वाई-फ़ाई कैसे सुरक्षित है।")
}

/** "Wi-Fi safety": the current connection and tips for public Wi-Fi. */
@Composable
fun WifiScreen() {
    val ctx = LocalContext.current
    val resume by ResumeSignal.count
    val wifi = remember(resume) { PhoneChecks.read(ctx).wifi }
    Column(pagePadding.verticalScroll(rememberScrollState()), verticalArrangement = pageGap) {
        SectionTitle(t("Wi-Fi safety", "वाई-फ़ाई सुरक्षा"))
        InfoCard(t("Your connection now", "अभी का कनेक्शन"),
            accent = if (wifi == WifiSafety.OPEN || wifi == WifiSafety.WEAK) Brand.HighRed else Brand.LowGreen) {
            Text(wifiLine(wifi))
        }
        InfoCard(t("On public Wi-Fi (station, hotel, café)", "सार्वजनिक वाई-फ़ाई पर (स्टेशन, होटल, कैफ़े)")) {
            Text(t("• Do not open bank or UPI apps; use mobile data instead.", "• बैंक या UPI ऐप न खोलें; मोबाइल डेटा इस्तेमाल करें।"))
            Text(t("• Never type passwords on a page that opens by itself after joining.",
                "• जुड़ने के बाद अपने-आप खुलने वाले पेज पर पासवर्ड न डालें।"))
            Text(t("• Fake hotspots copy real names, like \"Railway_Free_WiFi\". Ask staff for the exact name.",
                "• नकली हॉटस्पॉट असली नाम की नकल करते हैं, जैसे \"Railway_Free_WiFi\"। सही नाम स्टाफ़ से पूछें।"))
            Text(t("• Turn off \"auto-connect\" to open networks.", "• खुले नेटवर्क से \"ऑटो-कनेक्ट\" बंद करें।"))
        }
        OutlinedButton(onClick = { Actions.androidPage(ctx, Settings.ACTION_WIFI_SETTINGS) }, modifier = Modifier.fillMaxWidth()) {
            Text(t("Open Wi-Fi settings", "वाई-फ़ाई सेटिंग खोलें"))
        }
    }
}

/** "OTP safety": which apps can read SMS or notifications, where OTPs arrive, and the rules. */
@Composable
fun OtpSafetyScreen(state: GuardState, open: (Screen) -> Unit) {
    val sms = state.userApps.filter { PermGroup.SMS in RiskEngine.grantedGroups(it.record) && !it.record.isDefaultSmsApp }
    val notif = state.userApps.filter { it.record.special[SpecialAccess.NOTIFICATION_ACCESS] == SpecialState.ON }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            SectionTitle(t("OTP safety", "OTP सुरक्षा"))
            Muted(t("OTPs arrive by SMS and show in notifications. These apps can read them.",
                "OTP SMS से आते हैं और नोटिफ़िकेशन में दिखते हैं। ये ऐप उन्हें पढ़ सकते हैं।"))
            NeverShareCard()
            Text(t("Can read your SMS: ", "आपके SMS पढ़ सकते हैं: ") + appCount(sms.size), fontWeight = FontWeight.Bold)
        }
        items(sms, key = { "s" + it.record.packageName }) { app -> AppRow(app) { open(Screen.Detail(app.record.packageName)) } }
        item { Text(t("Can read every notification: ", "हर नोटिफ़िकेशन पढ़ सकते हैं: ") + appCount(notif.size),
            fontWeight = FontWeight.Bold) }
        items(notif, key = { "n" + it.record.packageName }) { app -> AppRow(app) { open(Screen.Detail(app.record.packageName)) } }
        item {
            InfoCard(t("Tips", "सुझाव")) {
                Text(t("• Read the whole OTP SMS: it says what the OTP is for. If you did not start it, stop.",
                    "• पूरा OTP SMS पढ़ें: उसमें लिखा होता है कि OTP किसलिए है। आपने शुरू नहीं किया तो रुक जाएँ।"))
                Text(t("• Hide OTPs on the lock screen: Settings › Notifications › hide sensitive content.",
                    "• लॉक स्क्रीन पर OTP छिपाएँ: Settings › Notifications › संवेदनशील सामग्री छिपाएँ।"))
                Text(t("• Screen-sharing apps (AnyDesk, TeamViewer) let a caller see your OTP. Never install one on a stranger's request.",
                    "• स्क्रीन शेयर ऐप (AnyDesk, TeamViewer) से कॉलर आपका OTP देख सकता है। अजनबी के कहने पर कभी इंस्टॉल न करें।"))
            }
        }
    }
}
