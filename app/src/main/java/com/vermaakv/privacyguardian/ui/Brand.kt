@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.vermaakv.privacyguardian.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.vermaakv.privacyguardian.data.RiskLevel

/** Colours taken from Ashok's logo: deep navy, teal shield, white lock. */
object Brand {
    val Navy = Color(0xFF071B31)
    val NavyLight = Color(0xFF123D5B)
    val Teal = Color(0xFF48E0D0)
    val Blue = Color(0xFF1686E8)
    val HighRed = Color(0xFFD92D20)
    val MediumAmber = Color(0xFFE0A100)
    val LowGreen = Color(0xFF12B76A)
    // Dark look (Ashok, 27 Dec 2026): near-black page, slightly lighter cards, indigo-to-navy header.
    val Night = Color(0xFF04080D)
    val Card = Color(0xFF111A23)
    val CardHigh = Color(0xFF1A2633)
    val Indigo = Color(0xFF4E5FA8)
    val Sky = Color(0xFF4FB3E0)
}

fun RiskLevel.color(): Color = when (this) {
    RiskLevel.HIGH -> Brand.HighRed
    RiskLevel.MEDIUM -> Brand.MediumAmber
    RiskLevel.LOW -> Brand.LowGreen
}

private val Dark = darkColorScheme(
    primary = Brand.Teal,
    onPrimary = Brand.Navy,
    secondary = Brand.Blue,
    primaryContainer = Brand.NavyLight,
    onPrimaryContainer = Color.White,
    background = Brand.Night,
    surface = Brand.Night,
    surfaceVariant = Brand.CardHigh,
    surfaceContainerLow = Brand.Card,
    surfaceContainer = Brand.Card,
    surfaceContainerHigh = Brand.CardHigh,
    surfaceContainerHighest = Brand.CardHigh,
)

/** Simple mode makes all text and touch targets about a third bigger, for older eyes. */
private const val SIMPLE_MODE_SCALE = 1.3f

@Composable
fun GuardTheme(simpleMode: Boolean, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val scaled = if (simpleMode) Density(density.density, density.fontScale * SIMPLE_MODE_SCALE) else density
    // Always the dark look (Ashok chose it on 27 Dec 2026), like MobiArmour.
    MaterialTheme(colorScheme = Dark) {
        CompositionLocalProvider(LocalDensity provides scaled, content = content)
    }
}
