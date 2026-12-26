@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.vermaakv.privacyguardian.ui

import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vermaakv.privacyguardian.data.PermGroup
import com.vermaakv.privacyguardian.data.RiskEngine
import com.vermaakv.privacyguardian.data.RiskLevel
import com.vermaakv.privacyguardian.data.TrackerKits

private val listPadding = Modifier.fillMaxSize().padding(horizontal = 12.dp)
private val gap = Arrangement.spacedBy(8.dp)

/** "Camera: 17 of 40 apps" — each permission group with how many apps are allowed it and how many ask. */
@Composable
fun ByPermissionScreen(state: GuardState, open: (Screen) -> Unit) {
    val counts = PermGroup.entries.associateWith { g ->
        state.userApps.count { g in RiskEngine.grantedGroups(it.record) } to
            state.userApps.count { g in it.record.requestedGroups }
    }
    LazyColumn(listPadding, verticalArrangement = gap) {
        item {
            SectionTitle(t("Permissions", "अनुमतियाँ"))
            Muted(t("Tap a permission to see every app that asks for it, and switch it on or off in " +
                "Android's settings.",
                "कोई अनुमति दबाएँ: उसे माँगने वाले सभी ऐप दिखेंगे, और आप Android की सेटिंग में " +
                    "उसे चालू या बंद कर सकते हैं।"))
            PermissionManagerButton()
        }
        items(PermGroup.entries.filter { it != PermGroup.NOTIFICATIONS }) { g ->
            val (allowed, asking) = counts[g] ?: (0 to 0)
            Card(Modifier.fillMaxWidth().clickable { open(Screen.GroupApps(g)) }) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                        Text(t(g.title), fontWeight = FontWeight.SemiBold)
                        Muted(t(g.realLife))
                    }
                    androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.End) {
                        Text(t("$allowed allowed", "$allowed को अनुमति"), fontWeight = FontWeight.Bold)
                        Muted(t("$asking ask", "$asking माँगते हैं"))
                    }
                }
            }
        }
    }
}

/**
 * Every app that asks for [group], with a switch showing Allowed / Not allowed. Android does not let one
 * app change another's permissions, so the switch opens that app's Android page; the list re-checks on return.
 */
@Composable
fun GroupAppsScreen(state: GuardState, group: PermGroup, open: (Screen) -> Unit) {
    val ctx = LocalContext.current
    val asking = state.userApps.filter { group in it.record.requestedGroups }
        .sortedByDescending { group in RiskEngine.grantedGroups(it.record) }
    val allowedCount = asking.count { group in RiskEngine.grantedGroups(it.record) }
    LazyColumn(listPadding, verticalArrangement = gap) {
        item {
            SectionTitle(t(group.title))
            Muted(t("$allowedCount of ${asking.size} apps that ask are allowed this.",
                "माँगने वाले ${asking.size} में से $allowedCount ऐप को यह अनुमति है।"))
            Muted(t("The switch opens the app's Android page, where you decide. Come back and the list updates.",
                "स्विच ऐप का Android पेज खोलता है, वहाँ आप तय करें। वापस आने पर सूची अपडेट हो जाती है।"))
            PermissionManagerButton()
        }
        items(asking, key = { it.record.packageName }) { app ->
            val allowed = group in RiskEngine.grantedGroups(app.record)
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppIcon(app.record.packageName)
                    androidx.compose.foundation.layout.Column(
                        Modifier.weight(1f).clickable { open(Screen.Detail(app.record.packageName)) },
                    ) {
                        Text(app.record.label, fontWeight = FontWeight.SemiBold)
                        Text(if (allowed) t("Allowed", "अनुमति है") else t("Not allowed", "अनुमति नहीं"),
                            color = if (allowed) Brand.HighRed else Brand.LowGreen,
                            style = MaterialTheme.typography.bodySmall)
                    }
                    androidx.compose.material3.Switch(checked = allowed,
                        onCheckedChange = { Actions.appSettings(ctx, app.record.packageName) })
                }
            }
        }
        if (asking.isEmpty()) item { Text(t("No app asks for this.", "कोई ऐप यह नहीं माँगता।")) }
    }
}

/** Every high-risk warning on the phone in one place. */
@Composable
fun DangerScreen(state: GuardState, open: (Screen) -> Unit) {
    val rows = state.userApps.flatMap { app -> app.findings.filter { it.level == RiskLevel.HIGH }.map { app to it } }
    LazyColumn(listPadding, verticalArrangement = gap) {
        item {
            SectionTitle(t("Danger alerts", "ख़तरे की चेतावनी"))
            Muted(t("${rows.size} high-risk warnings.", "${rows.size} ज़्यादा जोखिम वाली चेतावनियाँ।"))
        }
        if (rows.isEmpty()) item { Text(t("Nothing high-risk found. Well done.",
            "कुछ भी ज़्यादा जोखिम वाला नहीं मिला। बढ़िया।")) }
        items(rows) { (app, f) ->
            Card(Modifier.fillMaxWidth().clickable { open(Screen.Detail(app.record.packageName)) }) {
                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppIcon(app.record.packageName)
                    androidx.compose.foundation.layout.Column {
                        Text(app.record.label, fontWeight = FontWeight.Bold)
                        Text(t(f.title), color = f.level.color(), fontWeight = FontWeight.SemiBold)
                        Muted(t(f.detail))
                    }
                }
            }
        }
    }
}

/** Tracking kits found across all apps, most common first. */
@Composable
fun TrackersScreen(state: GuardState) {
    val byKit = state.userApps.flatMap { app -> app.trackers.orEmpty().map { it to app } }
        .groupBy({ it.first }, { it.second })
        .entries.sortedByDescending { it.value.size }
    LazyColumn(listPadding, verticalArrangement = gap) {
        item {
            SectionTitle(t("Tracking kits in your apps", "आपके ऐप में ट्रैकिंग किट"))
            Muted(t("Found by looking inside each app's code on your phone. A kit being present does not prove " +
                "what it sent.",
                "हर ऐप के कोड में फ़ोन पर ही देखकर मिला। किट होने से यह साबित नहीं होता कि उसने क्या भेजा।"))
            if (state.trackerDone < state.trackerTotal) Muted(t("Checking",
                "जाँच जारी") + " ${state.trackerDone}/${state.trackerTotal}")
        }
        items(byKit, key = { it.key }) { (id, apps) ->
            val kit = TrackerKits.find(id) ?: return@items
            InfoCard("${kit.name} — " + appCount(apps.size)) {
                Text(t(kit.kind.title), fontWeight = FontWeight.SemiBold)
                Muted(t(kit.kind.meaning))
                Text(apps.joinToString(", ") { it.record.label }, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** Apps not opened for 30 days that can still use camera, microphone or location. */
@Composable
fun UnusedScreen(state: GuardState, open: (Screen) -> Unit) {
    val ctx = LocalContext.current
    val apps = state.userApps.filter { it.record.packageName in state.unusedPackages }
    LazyColumn(listPadding, verticalArrangement = gap) {
        item { SectionTitle(t("Allowed but not used", "अनुमति है पर इस्तेमाल नहीं")) }
        if (!state.usageAllowed) {
            item {
                InfoCard(t("Needs Usage access", "उपयोग की अनुमति चाहिए"), accent = Brand.MediumAmber) {
                    Text(t("Switch on Usage access for Privacy Guardian so it can see when apps were last opened. " +
                        "This stays on your phone.",
                        "प्राइवेसी गार्जियन के लिए 'उपयोग की अनुमति' चालू करें ताकि यह देख सके कि ऐप आख़िरी बार " +
                            "कब खुले। " +
                            "यह जानकारी फ़ोन में ही रहती है।"))
                    Button(onClick = { Actions.androidPage(ctx, Settings.ACTION_USAGE_ACCESS_SETTINGS) }) {
                        Text(t("Open Usage access", "उपयोग की अनुमति खोलें"))
                    }
                    Muted(t("Then come back and tap Check again on Home.",
                        "फिर वापस आकर होम पर 'फिर से जाँचें' दबाएँ।"))
                }
            }
        } else {
            item {
                Muted(t("Tip: Android can also pause unused apps by itself (App info › Pause app activity if unused).",
                    "सुझाव: Android खुद भी इस्तेमाल न होने वाले ऐप की अनुमतियाँ रोक सकता है (ऐप जानकारी › " +
                        "इस्तेमाल न होने पर ऐप गतिविधि रोकें)।"))
            }
            if (apps.isEmpty()) item { Text(t("None found.", "कोई नहीं मिला।")) }
            items(apps, key = { it.record.packageName }) { app ->
                AppRow(app) { open(Screen.Detail(app.record.packageName)) }
            }
        }
    }
}

/** New apps and updates that added access since the last check. */
@Composable
fun ChangesScreen(state: GuardState, open: (Screen) -> Unit) {
    val byPkg = state.apps.associateBy { it.record.packageName }
    LazyColumn(listPadding, verticalArrangement = gap) {
        item { SectionTitle(t("What changed", "क्या बदला")) }
        if (state.changes.newApps.isEmpty() && state.changes.addedAccess.isEmpty()) {
            item {
                InfoCard(t("No changes since the last check", "पिछली जाँच के बाद कोई बदलाव नहीं")) {
                    Muted(t("New apps, and updates that add access, will show here after the next check.",
                        "नए ऐप, और ऐसे अपडेट जो नई अनुमति जोड़ें, अगली जाँच के बाद यहाँ दिखेंगे।"))
                }
            }
        }
        items(state.changes.newApps.mapNotNull { byPkg[it] }) { app ->
            Muted(t("New app", "नया ऐप"))
            AppRow(app) { open(Screen.Detail(app.record.packageName)) }
        }
        items(state.changes.addedAccess) { added ->
            val app = byPkg[added.packageName] ?: return@items
            InfoCard(app.record.label + " — " + t("update added", "अपडेट ने जोड़ा"), accent = Brand.MediumAmber) {
                added.added.forEach { Text("• " + t(it.group.title) + ": " + t(it.line)) }
                Button(onClick = { open(Screen.Detail(app.record.packageName)) }) { Text(t("Open", "खोलें")) }
            }
        }
    }
}

/** Opens Android's privacy page, where its Permission manager lists every permission and the apps allowed it. */
@Composable
fun PermissionManagerButton() {
    val ctx = LocalContext.current
    androidx.compose.material3.OutlinedButton(
        onClick = { Actions.androidPage(ctx, Settings.ACTION_PRIVACY_SETTINGS) },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(t("Phone's permission manager", "फ़ोन का परमिशन मैनेजर"))
    }
    Muted(t("In Android's Privacy page, tap \"Permission manager\".",
        "Android के प्राइवेसी पेज में \"परमिशन मैनेजर\" पर टैप करें।"))
}
