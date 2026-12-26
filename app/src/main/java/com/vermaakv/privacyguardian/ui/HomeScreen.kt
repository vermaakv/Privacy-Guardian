@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.vermaakv.privacyguardian.ui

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
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vermaakv.privacyguardian.data.InstallSource
import com.vermaakv.privacyguardian.data.RiskEngine
import com.vermaakv.privacyguardian.data.RiskLevel

@Composable
fun HomeScreen(state: GuardState, open: (Screen) -> Unit, rescan: () -> Unit) {
    val apps = state.userApps
    val high = apps.count { it.level == RiskLevel.HIGH }
    val outside = apps.count { it.record.installSource == InstallSource.OUTSIDE_STORE }
    val kits = apps.sumOf { it.trackers?.size ?: 0 }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScoreCard(state)
        if (state.scanning) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        QuickTiles(open)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Stat(t("Apps checked", "जाँचे गए ऐप"), apps.size.toString(), Modifier.weight(1f)) { open(Screen.Apps()) }
            Stat(t("High risk", "ज़्यादा जोखिम"), high.toString(), Modifier.weight(1f), Brand.HighRed) {
                open(Screen.Apps(AppFilter.HIGH))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Stat(t("Not from a store", "स्टोर से नहीं"), outside.toString(), Modifier.weight(1f), Brand.MediumAmber) {
                open(Screen.Apps(AppFilter.OUTSIDE_STORE))
            }
            Stat(t("Tracking kits", "ट्रैकिंग किट"), kits.toString(), Modifier.weight(1f)) { open(Screen.Trackers) }
        }
        if (state.trackerTotal > 0 && state.trackerDone < state.trackerTotal) {
            Muted(t("Checking app code for tracking kits", "ऐप के कोड में ट्रैकिंग किट जाँच रहे हैं") +
                " ${state.trackerDone}/${state.trackerTotal}")
            LinearProgressIndicator(
                progress = { state.trackerDone.toFloat() / state.trackerTotal },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        LevelBar(state)
        ReachChart(state, open)
        if (!state.changes.isEmpty) {
            InfoCard(t("What changed since the last check",
                "पिछली जाँच के बाद क्या बदला"), accent = Brand.MediumAmber) {
                Text(t("${state.changes.newApps.size} new apps, ${state.changes.addedAccess.size} updates added access",
                    "${state.changes.newApps.size} नए ऐप, ${state.changes.addedAccess.size} अपडेट ने नई अनुमति माँगी"))
                Button(onClick = { open(Screen.Changes) }) { Text(t("See changes", "बदलाव देखें")) }
            }
        }
        HomeTiles(open)
        Button(onClick = rescan, enabled = !state.scanning, modifier = Modifier.fillMaxWidth()) {
            Text(t("Check again", "फिर से जाँचें"))
        }
        if (state.unreadable > 0) {
            Muted(t("${state.unreadable} apps could not be read by Android rules.",
                "Android के नियमों से ${state.unreadable} ऐप पढ़े नहीं जा सके।"))
        }
    }
}

/** Safety tools grid right below the score (Ashok 25 Dec): two per row, short labels. */
@Composable
private fun QuickTiles(open: (Screen) -> Unit) {
    val tiles = listOf(
        Triple("🛡", t("Secure phone", "फ़ोन सुरक्षा"), Screen.SecurePhone),
        Triple("🔐", t("2-step for accounts", "अकाउंट 2-step"), Screen.TwoStep),
        Triple("🔗", t("Link / QR check", "लिंक / QR जाँच"), Screen.LinkCheck()),
        Triple("🔑", t("Leak check", "लीक जाँच"), Screen.Breach),
        Triple("💬", t("OTP safety", "OTP सुरक्षा"), Screen.OtpSafety),
        Triple("📶", t("Wi-Fi safety", "वाई-फ़ाई सुरक्षा"), Screen.Wifi),
    )
    tiles.chunked(2).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { (icon, label, screen) ->
                Card(Modifier.weight(1f).clickable { open(screen) }) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(icon, style = MaterialTheme.typography.titleLarge)
                        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/** Shortcut tiles to every check, so a first-time user sees all features from Home. */
@Composable
private fun HomeTiles(open: (Screen) -> Unit) {
    Tile(t("Danger alerts", "ख़तरे की चेतावनी"), t("Risky combinations on your phone",
        "आपके फ़ोन पर जोखिम भरे मेल")) {
        open(Screen.Danger)
    }
    Tile(t("Fix list", "सुधार सूची"), t("Step by step, you decide", "एक-एक कदम, फ़ैसला आपका")) { open(Screen.Fix) }
    Tile(t("Permissions by type", "अनुमति के अनुसार"), t("Which apps can use camera, mic, SMS…",
        "कौन-से ऐप कैमरा, माइक, SMS… इस्तेमाल कर सकते हैं")) { open(Screen.ByPermission) }
    Tile(t("Allowed but not used", "अनुमति है पर इस्तेमाल नहीं"), t("Apps not opened for 30 days",
        "30 दिन से नहीं खोले गए ऐप")) { open(Screen.Unused) }
    Tile(t("Protect your accounts with 2-step verification", "2-step वेरिफ़िकेशन से अपने अकाउंट सुरक्षित करें"),
        t("WhatsApp, Instagram, PhonePe, GPay and more", "WhatsApp, Instagram, PhonePe, GPay और अन्य")) {
        open(Screen.TwoStep)
    }
    Tile(t("Report and share", "रिपोर्ट और शेयर"), t("PDF report and a picture for WhatsApp",
        "PDF रिपोर्ट और व्हाट्सऐप के लिए तस्वीर")) { open(Screen.Report) }
    Tile(t("Help and safety", "मदद और सुरक्षा"), t("Cyber fraud helpline 1930 and tips",
        "साइबर धोखाधड़ी हेल्पलाइन 1930 और सुझाव")) { open(Screen.Help) }
}

@Composable
private fun ScoreCard(state: GuardState) {
    val score = state.phoneScore
    Card(colors = CardDefaults.cardColors(containerColor = Brand.Navy)) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // While the first scan runs there is no score yet; showing "0 / Low risk" would mislead.
            val waiting = state.scanning && state.apps.isEmpty()
            if (waiting) {
                androidx.compose.material3.CircularProgressIndicator(color = Color.White)
            } else {
                ScoreRing(score)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(t("Exposure score",
                    "एक्सपोज़र स्कोर"), color = Color.White, style = MaterialTheme.typography.titleMedium)
                if (waiting) {
                    Text(t("Checking your apps…", "आपके ऐप जाँच रहे हैं…"), color = Color.White,
                        fontWeight = FontWeight.SemiBold)
                } else {
                    LevelChip(RiskEngine.level(score))
                }
                Text(
                    t("Higher means your apps can reach more of your personal data. Average of your " +
                        "${RiskEngine.PHONE_SCORE_TOP_APPS} most exposed apps.",
                        "ज़्यादा स्कोर = आपके ऐप आपकी ज़्यादा निजी जानकारी तक पहुँच सकते हैं। आपके " +
                            "${RiskEngine.PHONE_SCORE_TOP_APPS} सबसे ज़्यादा खुले ऐप का औसत।"),
                    color = Color.White,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier, color: Color? = null, onClick: () -> Unit) {
    Card(modifier.clickable(onClick = onClick)) {
        Column(Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
                color = color ?: MaterialTheme.colorScheme.onSurface)
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun Tile(title: String, subtitle: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Muted(subtitle)
        }
    }
}
