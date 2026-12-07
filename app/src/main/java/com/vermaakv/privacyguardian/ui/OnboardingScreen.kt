@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.vermaakv.privacyguardian.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vermaakv.privacyguardian.R

/** Three short pages on first launch. The last one asks to allow notifications for alerts. */
@Composable
fun OnboardingScreen(finish: () -> Unit) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val (title, body) = ONBOARDING[page]
    Column(
        Modifier.fillMaxSize().background(Brand.Navy).safeDrawingPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Spacer(Modifier.weight(1f))
        Box(Modifier.size(180.dp).background(Brand.NavyLight, CircleShape), contentAlignment = Alignment.Center) {
            Image(
                painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.size(200.dp),
            )
        }
        Text("Privacy Guardian", color = Brand.Teal, style = MaterialTheme.typography.titleMedium)
        Text(t(title), color = Color.White, style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(t(body), color = Color.White.copy(alpha = 0.85f), textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ONBOARDING.indices.forEach { i ->
                Box(Modifier.size(if (i == page) 12.dp else 8.dp)
                    .background(if (i == page) Brand.Teal else Color.White.copy(alpha = 0.4f), CircleShape))
            }
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = finish) { Text(t("Skip", "छोड़ें"), color = Color.White) }
            Button(onClick = { if (page < ONBOARDING.lastIndex) page++ else finish() }) {
                Text(if (page < ONBOARDING.lastIndex) t("Next", "आगे") else t("Start check", "जाँच शुरू करें"))
            }
        }
    }
}
