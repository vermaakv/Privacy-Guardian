@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.vermaakv.privacyguardian.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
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
}

fun RiskLevel.color(): Color = when (this) {
    RiskLevel.HIGH -> Brand.HighRed
    RiskLevel.MEDIUM -> Brand.MediumAmber
    RiskLevel.LOW -> Brand.LowGreen
}

private val Light = lightColorScheme(
    primary = Brand.NavyLight,
    onPrimary = Color.White,
    secondary = Color(0xFF0E8C80),
    primaryContainer = Color(0xFFD6F6F2),
    onPrimaryContainer = Brand.Navy,
    surfaceVariant = Color(0xFFEFF3F7),
)

private val Dark = darkColorScheme(
    primary = Brand.Teal,
    onPrimary = Brand.Navy,
    secondary = Brand.Blue,
    primaryContainer = Brand.NavyLight,
    onPrimaryContainer = Color.White,
    background = Color(0xFF06131F),
    surface = Color(0xFF06131F),
    surfaceVariant = Color(0xFF102538),
)

/** Simple mode makes all text and touch targets about a third bigger, for older eyes. */
private const val SIMPLE_MODE_SCALE = 1.3f

@Composable
fun GuardTheme(simpleMode: Boolean, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val scaled = if (simpleMode) Density(density.density, density.fontScale * SIMPLE_MODE_SCALE) else density
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light) {
        CompositionLocalProvider(LocalDensity provides scaled, content = content)
    }
}
