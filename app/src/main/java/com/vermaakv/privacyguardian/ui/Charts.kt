@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.vermaakv.privacyguardian.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vermaakv.privacyguardian.data.PermGroup
import com.vermaakv.privacyguardian.data.RiskEngine
import com.vermaakv.privacyguardian.data.RiskLevel

/** Bar chart: how many of your apps are allowed each kind of personal data. Tap a bar to see the apps. */
@Composable
fun ReachChart(state: GuardState, open: (Screen) -> Unit) {
    val apps = state.userApps
    val rows = PermGroup.entries.filter { it != PermGroup.NOTIFICATIONS }
        .map { g -> g to apps.count { g in RiskEngine.grantedGroups(it.record) } }
        .filter { it.second > 0 }.sortedByDescending { it.second }
    val max = rows.maxOfOrNull { it.second } ?: 1
    InfoCard(t("How many apps can reach…", "कितने ऐप पहुँच सकते हैं…")) {
        if (rows.isEmpty()) Muted(t("Nothing yet.", "अभी कुछ नहीं।"))
        rows.forEach { (group, count) ->
            Row(
                Modifier.fillMaxWidth().clickable { open(Screen.GroupApps(group)) }.padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    t(group.title), Modifier.width(LABEL_WIDTH),
                    style = MaterialTheme.typography.bodySmall, maxLines = 1,
                )
                Box(Modifier.weight(1f).height(16.dp)) {
                    Box(
                        Modifier.fillMaxWidth(count.toFloat() / max).height(16.dp)
                            .background(barColor(group), RoundedCornerShape(4.dp)),
                    )
                }
                Text(
                    "$count", Modifier.width(36.dp),
                    textAlign = TextAlign.End, style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

/** Stacked bar showing how many apps are high, medium and low risk. */
@Composable
fun LevelBar(state: GuardState) {
    val apps = state.userApps
    val counts = RiskLevel.entries.map { lvl -> lvl to apps.count { it.level == lvl } }.filter { it.second > 0 }
    if (counts.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().height(14.dp)) {
            counts.forEach { (lvl, n) -> Box(Modifier.weight(n.toFloat()).height(14.dp).background(lvl.color())) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            counts.forEach { (lvl, n) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(10.dp).height(10.dp).background(lvl.color(), RoundedCornerShape(2.dp)))
                    Text(" ${t(lvl.title)}: $n", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

private val LABEL_WIDTH = 116.dp

private fun barColor(group: PermGroup) = when {
    group.weight >= PermGroup.CALL_LOG.weight -> Brand.HighRed
    group.weight >= PermGroup.PHONE.weight -> Brand.MediumAmber
    else -> Brand.Blue
}
