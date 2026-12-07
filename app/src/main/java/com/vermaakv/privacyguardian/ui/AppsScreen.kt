@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.vermaakv.privacyguardian.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vermaakv.privacyguardian.data.InstallSource
import com.vermaakv.privacyguardian.data.RiskLevel

private const val MAX_SEARCH_CHARS = 60

@Composable
fun AppsScreen(state: GuardState, start: AppFilter, showSystem: Boolean, open: (Screen) -> Unit) {
    var filter by rememberSaveable(start) { mutableStateOf(start) }
    var query by rememberSaveable { mutableStateOf("") }
    val source = if (showSystem) state.apps else state.userApps
    val shown = source.filter { matches(it, filter) && matchesQuery(it, query) }
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = query,
            // Limit length: the box only filters names, so long input has no use.
            onValueChange = { query = it.take(MAX_SEARCH_CHARS) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            placeholder = { Text(t("Search apps", "ऐप खोजें")) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChoice(t("All", "सभी"), filter == AppFilter.ALL) { filter = AppFilter.ALL }
            FilterChoice(t("High", "ज़्यादा"), filter == AppFilter.HIGH) { filter = AppFilter.HIGH }
            FilterChoice(t("Medium", "मध्यम"), filter == AppFilter.MEDIUM) { filter = AppFilter.MEDIUM }
            FilterChoice(t("Low", "कम"), filter == AppFilter.LOW) { filter = AppFilter.LOW }
            FilterChoice(t("Not from a store", "स्टोर से नहीं"), filter == AppFilter.OUTSIDE_STORE) {
                filter = AppFilter.OUTSIDE_STORE
            }
        }
        Muted(t("${shown.size} apps. Tap an app to see what it can access.",
            "${shown.size} ऐप। कोई ऐप टैप करके देखें कि वह किन चीज़ों तक पहुँच सकता है।"))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(shown, key = { it.record.packageName }) { app ->
                AppRow(app) { open(Screen.Detail(app.record.packageName)) }
            }
        }
    }
}

private fun matches(app: AppView, filter: AppFilter): Boolean = when (filter) {
    AppFilter.ALL -> true
    AppFilter.HIGH -> app.level == RiskLevel.HIGH
    AppFilter.MEDIUM -> app.level == RiskLevel.MEDIUM
    AppFilter.LOW -> app.level == RiskLevel.LOW
    AppFilter.OUTSIDE_STORE -> app.record.installSource == InstallSource.OUTSIDE_STORE
}

private fun matchesQuery(app: AppView, query: String): Boolean =
    query.isBlank() || app.record.label.contains(query.trim(), ignoreCase = true) ||
        app.record.packageName.contains(query.trim(), ignoreCase = true)

@Composable
private fun FilterChoice(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}

@Composable
fun AppRow(app: AppView, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AppIcon(app.record.packageName)
            Column(Modifier.weight(1f)) {
                Text(app.record.label, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyLarge)
                val top = app.findings.firstOrNull()
                if (top != null) Muted(t(top.title)) else Muted(t("No warnings", "कोई चेतावनी नहीं"))
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${app.score}", fontWeight = FontWeight.Bold, color = app.level.color(),
                    style = MaterialTheme.typography.titleLarge)
                Text(t(app.level.title), style = MaterialTheme.typography.labelSmall, color = app.level.color())
            }
        }
    }
}
