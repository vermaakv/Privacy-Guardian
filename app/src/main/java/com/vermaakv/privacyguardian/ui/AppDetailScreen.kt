@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.vermaakv.privacyguardian.ui

import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vermaakv.privacyguardian.data.PermState
import com.vermaakv.privacyguardian.data.PermissionCatalog
import com.vermaakv.privacyguardian.data.SpecialState
import com.vermaakv.privacyguardian.data.TrackerKits
import java.text.DateFormat
import java.util.Date

@Composable
fun AppDetailScreen(app: AppView?, speaker: Speaker?) {
    if (app == null) {
        Text(t("This app is no longer installed.", "यह ऐप अब इंस्टॉल नहीं है।"), Modifier.padding(16.dp))
        return
    }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val ctx = LocalContext.current
    val hindi = LocalHindi.current
    val spoken = summaryFor(app, hindi)
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AppIcon(app.record.packageName, 56.dp)
            Column(Modifier.weight(1f)) {
                Text(app.record.label, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Muted(t("Installed from: ", "कहाँ से इंस्टॉल: ") + t(app.record.installSource.title) +
                    (app.record.installedVia?.let { " ($it)" } ?: ""))
            }
            ScoreRing(app.score, 72.dp)
        }
        LevelChip(app.level)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(t("Risks", "जोखिम"), t("Permissions", "अनुमतियाँ"), t("Tracking kits", "ट्रैकिंग किट"), t("Details",
                "विवरण"))
                .forEachIndexed { i, label ->
                    FilterChip(selected = tab == i, onClick = { tab = i }, label = { Text(label) })
                }
        }
        when (tab) {
            0 -> RisksTab(app)
            1 -> PermissionsTab(app)
            2 -> TrackersTab(app)
            else -> DetailsTab(app)
        }
        ChangePermissionsButton(app.record.packageName)
        OutlinedButton(
            onClick = { Actions.playPage(ctx, app.record.packageName) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(t("Play Store page (maker's Data safety)", "प्ले स्टोर पेज (कंपनी की डेटा सुरक्षा जानकारी)"))
        }
        OutlinedButton(onClick = {
            if (speaker?.speak(spoken, hindi) != true) {
                val msg = if (hindi) "फ़ोन में आवाज़ उपलब्ध नहीं" else "Voice not available"
                Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
            }
        }, modifier = Modifier.fillMaxWidth()) {
            Text(t("Read aloud", "पढ़कर सुनाएँ"))
        }
        Muted(t("Privacy Guardian only explains. It never changes this app; you decide in Android settings.",
            "प्राइवेसी गार्जियन केवल समझाता है। यह इस ऐप को कभी नहीं बदलता; फ़ैसला आप Android सेटिंग में करते हैं।"))
    }
}

/** Reading only the top findings keeps the spoken summary short for elderly listeners. */
private const val SPOKEN_FINDINGS = 3

private fun summaryFor(app: AppView, hindi: Boolean): String {
    val head = if (hindi) "${app.record.label}। " +
        "${app.level.title.hi}।" else "${app.record.label}. ${app.level.title.en}."
    return head + " " + app.findings.take(SPOKEN_FINDINGS).joinToString(" ") { it.title.get(hindi) + "." }
}

@Composable
private fun RisksTab(app: AppView) {
    if (app.findings.isEmpty()) {
        InfoCard(t("No warnings", "कोई चेतावनी नहीं"), accent = Brand.LowGreen) {
            Text(t("No risky access or combinations found.", "कोई जोखिम भरी अनुमति या मेल नहीं मिला।"))
        }
    }
    app.findings.forEach { f ->
        InfoCard(t(f.title), accent = f.level.color()) { Text(t(f.detail)) }
    }
    Muted(t("\"Can\" means the app is allowed to. It does not prove the app used it or sent your data.",
        "\"सकता है\" का मतलब है ऐप को अनुमति है। इससे यह साबित नहीं होता कि ऐप ने इसे इस्तेमाल किया या आपका " +
            "डेटा भेजा।"))
}

@Composable
private fun PermissionsTab(app: AppView) {
    val byGroup = app.record.permissions.mapNotNull { p -> PermissionCatalog.find(p.name)?.let { it to p.granted } }
        .groupBy { it.first.group }
    if (byGroup.isEmpty()) Text(t("This app asks for no personal-data permissions.",
        "यह ऐप कोई निजी-जानकारी वाली अनुमति नहीं माँगता।"))
    byGroup.toSortedMap().forEach { (group, perms) ->
        val anyAllowed = perms.any { it.second }
        InfoCard(t(group.title), accent = if (anyAllowed) Brand.HighRed else null) {
            Muted(t(group.realLife))
            perms.forEach { (info, granted) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("• " + t(info.line), Modifier.weight(1f))
                    AllowedChip(granted)
                }
            }
        }
    }
    if (app.record.special.isNotEmpty()) {
        SectionTitle(t("Special access", "विशेष अनुमतियाँ"))
        app.record.special.forEach { (access, state) ->
            InfoCard(t(access.title), accent = if (state == SpecialState.ON) Brand.HighRed else Brand.MediumAmber) {
                Text(t(access.realLife))
                Muted(if (state == SpecialState.ON) t("Switched on", "चालू है") else t("Can ask for it (off now)",
                    "माँग सकता है (अभी बंद)"))
            }
        }
    }
}

@Composable
private fun TrackersTab(app: AppView) {
    val kits = app.trackers
    when {
        kits == null -> Muted(t("Still checking this app's code…", "इस ऐप का कोड अभी जाँच रहे हैं…"))
        kits.isEmpty() -> Text(t("No known tracking kits found. Some apps hide their code, so this is not a guarantee.",
            "कोई जानी-पहचानी ट्रैकिंग किट नहीं मिली। कुछ ऐप अपना कोड छिपाते हैं, इसलिए यह गारंटी नहीं है।"))
        else -> kits.mapNotNull { TrackerKits.find(it) }.sortedBy { it.kind.ordinal }.forEach { kit ->
            InfoCard(kit.name) {
                Text(t(kit.kind.title), fontWeight = FontWeight.SemiBold)
                Muted(t(kit.kind.meaning))
            }
        }
    }
}

@Composable
private fun DetailsTab(app: AppView) {
    val df = DateFormat.getDateInstance(DateFormat.MEDIUM)
    val r = app.record
    InfoCard(t("App details", "ऐप विवरण")) {
        Text(t("Status", "स्थिति") + ": " + if (r.isEnabled) t("On", "चालू") else t("Turned off", "बंद"))
        Text(t("Version", "वर्ज़न") + ": " + r.versionName)
        Text(t("Installed on", "इंस्टॉल तारीख") + ": " + df.format(Date(r.firstInstallMs)))
        Text(t("Last updated", "आख़िरी अपडेट") + ": " + df.format(Date(r.lastUpdateMs)))
        Text(t("Last opened", "आख़िरी बार खोला") + ": " +
            (app.lastUsedMs?.takeIf { it > 0 }?.let { df.format(Date(it)) } ?: t("needs Usage access",
                "उपयोग की अनुमति चाहिए")))
        Text(t("Package", "पैकेज") + ": " + r.packageName)
        Text(t("Installer named by Android", "Android के अनुसार इंस्टॉलर") + ": " +
            (r.installerPackage ?: t("none given", "कोई नहीं बताया")))
    }
    RawPermissionsCard(r.permissions)
}

/** Android's own answers for each permission, so anyone can compare with the phone's App info page. */
@Composable
private fun RawPermissionsCard(perms: List<PermState>) {
    if (perms.isEmpty()) return
    InfoCard(t("What Android reports", "Android क्या बताता है")) {
        Muted(t("For checking only: flag = allowed at install, check = allowed now, op = Android's switch.",
            "केवल जाँच के लिए: flag = इंस्टॉल पर अनुमति, check = अभी अनुमति, op = Android का स्विच।"))
        perms.forEach { p ->
            Text(p.name.substringAfterLast('.') + ": " + p.raw, fontSize = RAW_TEXT_SP.sp)
        }
    }
}

private const val RAW_TEXT_SP = 12
