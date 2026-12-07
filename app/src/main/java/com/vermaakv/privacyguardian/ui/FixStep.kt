@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.vermaakv.privacyguardian.ui

import android.provider.Settings
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.vermaakv.privacyguardian.data.InstallSource
import com.vermaakv.privacyguardian.data.RiskLevel
import com.vermaakv.privacyguardian.data.SpecialAccess
import com.vermaakv.privacyguardian.data.SpecialState
import com.vermaakv.privacyguardian.data.Tx

/** One step of the fix list. [go] opens the Android screen where the user can act. */
data class FixStep(val id: String, val title: Tx, val why: Tx, val button: Tx, val go: (Context) -> Unit)

/** Builds the steps from the scan: phone-wide checks first, then each high-risk app. */
fun fixSteps(state: GuardState): List<FixStep> {
    val apps = state.userApps
    fun anyOn(access: SpecialAccess) = apps.any { it.record.special[access] == SpecialState.ON }
    val steps = mutableListOf<FixStep>()
    if (anyOn(SpecialAccess.ACCESSIBILITY)) {
        steps += FixStep(
            "accessibility",
            Tx("Check apps with Accessibility", "एक्सेसिबिलिटी वाले ऐप जाँचें"),
            Tx("Switch it off for any app you do not know or trust.",
                "जिस ऐप को आप नहीं जानते या भरोसा नहीं, उसके लिए बंद करें।"),
            Tx("Open Accessibility", "एक्सेसिबिलिटी खोलें"),
        ) { Actions.androidPage(it, Settings.ACTION_ACCESSIBILITY_SETTINGS) }
    }
    if (anyOn(SpecialAccess.NOTIFICATION_ACCESS)) {
        steps += FixStep(
            "notification-access",
            Tx("Check who reads your notifications", "कौन आपके नोटिफ़िकेशन पढ़ता है, जाँचें"),
            Tx("Only your watch or a trusted app should have this.",
                "यह केवल आपकी घड़ी या भरोसेमंद ऐप के पास होना चाहिए।"),
            Tx("Open notification access", "नोटिफ़िकेशन अनुमति खोलें"),
        ) { Actions.androidPage(it, Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) }
    }
    if (anyOn(SpecialAccess.DEVICE_ADMIN)) {
        steps += FixStep(
            "device-admin",
            Tx("Check device admin apps", "डिवाइस एडमिन ऐप जाँचें"),
            Tx("Remove admin rights from apps you do not recognise (Security › Device admin apps).",
                "जिन ऐप को आप नहीं पहचानते, उनसे एडमिन अधिकार हटाएँ (सुरक्षा › डिवाइस एडमिन ऐप)।"),
            Tx("Open security settings", "सुरक्षा सेटिंग खोलें"),
        ) { Actions.androidPage(it, Settings.ACTION_SECURITY_SETTINGS) }
    }
    if (apps.any { SpecialAccess.INSTALL_APPS in it.record.special }) {
        steps += FixStep(
            "install-apps",
            Tx("Limit who can install apps", "ऐप इंस्टॉल करने की अनुमति सीमित करें"),
            Tx("Only your browser or file manager, and only when you install something on purpose.",
                "केवल ब्राउज़र या फ़ाइल मैनेजर, और तभी जब आप जान-बूझकर कुछ इंस्टॉल करें।"),
            Tx("Open install settings", "इंस्टॉल सेटिंग खोलें"),
        ) { Actions.androidPage(it, Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES) }
    }
    val toReview = apps.filter { it.level == RiskLevel.HIGH || it.record.installSource == InstallSource.OUTSIDE_STORE }
    toReview.forEach { app ->
        val pkg = app.record.packageName
        val top = app.findings.firstOrNull() ?: return@forEach
        steps += FixStep(
            "app-$pkg",
            Tx("Review ${app.record.label}", "${app.record.label} जाँचें"),
            Tx(top.title.en + ". Remove what it does not need, or uninstall it if you do not use it.",
                top.title.hi + "। जो ज़रूरी नहीं वह हटाएँ, या इस्तेमाल नहीं करते तो ऐप हटा दें।"),
            Tx("Open app settings", "ऐप सेटिंग खोलें"),
        ) { Actions.appSettings(it, pkg) }
    }
    return steps
}

@Composable
fun FixScreen(state: GuardState, done: Set<String>, setDone: (Set<String>) -> Unit) {
    val ctx = LocalContext.current
    val steps = fixSteps(state)
    var ticked by remember(done) { mutableStateOf(done) }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            SectionTitle(t("Fix list", "सुधार सूची"))
            Muted(t("${steps.count { it.id in ticked }} of ${steps.size} done. Each button opens Android's own " +
                "screen; you decide.",
                "${steps.size} में से ${steps.count { it.id in ticked }} पूरे। हर बटन Android की अपनी स्क्रीन " +
                    "खोलता है; फ़ैसला आपका।"))
        }
        if (steps.isEmpty()) item { Text(t("Nothing to fix right now.", "अभी कुछ ठीक करने को नहीं है।")) }
        items(steps, key = { it.id }) { step ->
            InfoCard(t(step.title), accent = if (step.id in ticked) Brand.LowGreen else Brand.MediumAmber) {
                Text(t(step.why))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { step.go(ctx) }) { Text(t(step.button)) }
                    Checkbox(checked = step.id in ticked, onCheckedChange = { on ->
                        ticked = if (on) ticked + step.id else ticked - step.id
                        setDone(ticked)
                    })
                    Text(t("Done", "हो गया"))
                }
            }
        }
    }
}
