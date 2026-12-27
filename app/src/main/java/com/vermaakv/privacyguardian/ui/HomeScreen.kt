@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.vermaakv.privacyguardian.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.vermaakv.privacyguardian.data.PhoneCheck
import com.vermaakv.privacyguardian.data.SafetyTips
import java.time.LocalDate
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
        HomeHeader(state, open)
        if (state.scanning) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        QuickTiles(open)
        TipCard()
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

/** Safety tools grid right below the score (Ashok, 25 Dec; dark style 27 Dec): three per row, like MobiArmour. */
@Composable
private fun QuickTiles(open: (Screen) -> Unit) {
    val tiles = listOf(
        Triple("🔐", t("2-step\nfor accounts", "अकाउंट\n2-step"), Screen.TwoStep),
        Triple("🔗", t("Link /\nQR check", "लिंक /\nQR जाँच"), Screen.LinkCheck()),
        Triple("💬", t("Message\nscam check", "संदेश\nधोखा जाँच"), Screen.MessageCheck),
        Triple("💳", t("UPI ID /\nnumber check", "UPI ID /\nनंबर जाँच"), Screen.PayeeCheck),
        Triple("🔑", t("Data leak\ncheck", "डेटा लीक\nजाँच"), Screen.Breach),
        Triple("🔢", t("OTP\nsafety", "OTP\nसुरक्षा"), Screen.OtpSafety),
        Triple("📶", t("Wi-Fi\nsafety", "वाई-फ़ाई\nसुरक्षा"), Screen.Wifi),
        Triple("🛂", t("App\npermissions", "ऐप\nअनुमतियाँ"), Screen.ByPermission),
        Triple("👪", t("Family\ncheck", "परिवार की\nजाँच"), Screen.Family),
    )
    Text(t("QUICK TILES", "त्वरित टाइल"), Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
        style = MaterialTheme.typography.titleMedium, letterSpacing = TILE_TITLE_SPACING)
    tiles.chunked(TILES_PER_ROW).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { (icon, label, screen) ->
                Card(
                    Modifier.weight(1f).clickable { open(screen) },
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Brand.Card),
                ) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 16.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(icon, style = MaterialTheme.typography.headlineMedium)
                        Text(label, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }
            }
        }
    }
}

private const val TILES_PER_ROW = 3
private val TILE_TITLE_SPACING = 2.sp

/** This week's anti-fraud tip; the same one the weekly notification sends. */
@Composable
private fun TipCard() {
    InfoCard(t("Tip of the week", "इस हफ़्ते का सुझाव"), accent = Brand.Sky) {
        Text(t(SafetyTips.forWeek(LocalDate.now())))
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

/** Dark header like MobiArmour: exposure score and phone safety rings, then a big Secure your phone button. */
@Composable
private fun HomeHeader(state: GuardState, open: (Screen) -> Unit) {
    // While the first scan runs there is no score yet; showing "0 / Low risk" would mislead.
    val waiting = state.scanning && state.apps.isEmpty()
    Column(
        Modifier.fillMaxWidth()
            .background(HEADER_BRUSH, RoundedCornerShape(28.dp))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = RING_GAP) {
                if (waiting) {
                    Box(Modifier.size(RING_SIZE), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color.White)
                    }
                } else {
                    ScoreRing(state.phoneScore, RING_SIZE)
                }
                Text(t("Exposure score", "एक्सपोज़र स्कोर"), color = Color.White, fontWeight = FontWeight.SemiBold)
                if (waiting) {
                    Text(t("Checking your apps…", "आपके ऐप जाँच रहे हैं…"), color = Color.White)
                } else {
                    LevelChip(RiskEngine.level(state.phoneScore))
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = RING_GAP) {
                SafetyRing(state.phoneSafety?.count, state.phoneSafety?.total ?: PhoneCheck.entries.size, RING_SIZE)
                Text(t("Phone safety", "फ़ोन सुरक्षा"), color = Color.White, fontWeight = FontWeight.SemiBold)
                Muted(t("checks OK", "जाँच ठीक"))
            }
        }
        Text(
            t("Exposure: higher means apps can reach more of your data. Phone safety: more is better.",
                "एक्सपोज़र: ज़्यादा = ऐप आपकी ज़्यादा जानकारी तक पहुँच सकते हैं। फ़ोन सुरक्षा: ज़्यादा = बेहतर।"),
            color = Color.White, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
        )
        Row(
            Modifier.fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(Brand.Sky, Brand.NavyLight)), RoundedCornerShape(50))
                .clickable { open(Screen.SecurePhone) }
                .padding(vertical = 16.dp, horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(t("Secure your phone", "अपना फ़ोन सुरक्षित करें"), color = Color.White,
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("🛡", style = MaterialTheme.typography.titleLarge)
        }
    }
}

private val RING_SIZE = 120.dp
private val RING_GAP = Arrangement.spacedBy(6.dp)
private val HEADER_BRUSH = Brush.verticalGradient(listOf(Brand.Indigo, Brand.Navy, Brand.Night))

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
