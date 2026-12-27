@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.vermaakv.privacyguardian.ui

import android.graphics.drawable.Drawable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.vermaakv.privacyguardian.data.PmCompat
import com.vermaakv.privacyguardian.data.RiskEngine
import com.vermaakv.privacyguardian.data.RiskLevel

private const val FULL_CIRCLE = 360f
private const val RING_START = -90f

/** Round gauge for the exposure score: the coloured arc is the share of 100. */
@Composable
fun ScoreRing(score: Int, size: Dp = 132.dp) {
    val level = RiskEngine.level(score)
    val track = MaterialTheme.colorScheme.surfaceVariant
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val stroke = this.size.minDimension * 0.1f
            val inset = stroke / 2
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(track, 0f, FULL_CIRCLE, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
            drawArc(
                level.color(), RING_START, FULL_CIRCLE * score / RiskEngine.MAX_SCORE, false,
                Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$score", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text("/ 100", style = MaterialTheme.typography.labelMedium)
        }
    }
}

/** Round gauge for phone safety: [passed] of [total] checks; more is better. Null shows a dash while checking. */
@Composable
fun SafetyRing(passed: Int?, total: Int, size: Dp = 132.dp) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    val share = (passed ?: 0).toFloat() / total.coerceAtLeast(1)
    val colour = when {
        passed == null -> track
        passed == total -> Brand.LowGreen
        share >= SAFETY_OK_SHARE -> Brand.Teal
        else -> Brand.MediumAmber
    }
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val stroke = this.size.minDimension * 0.1f
            val inset = stroke / 2
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(track, 0f, FULL_CIRCLE, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
            drawArc(colour, RING_START, FULL_CIRCLE * share, false, Offset(inset, inset), arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(passed?.toString() ?: "–", style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold)
            Text(t("of $total", "$total में से"), style = MaterialTheme.typography.labelMedium)
        }
    }
}

/** At least this share of checks passed shows teal; fewer shows amber. */
private const val SAFETY_OK_SHARE = 0.66f

/** Small coloured label: High risk / Medium risk / Low risk. */
@Composable
fun LevelChip(level: RiskLevel) {
    Text(
        t(level.title),
        color = Color.White,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .background(level.color(), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 3.dp),
    )
}

/** Allowed / Not allowed label used on the permission lists. */
@Composable
fun AllowedChip(allowed: Boolean) {
    val color = if (allowed) Brand.HighRed else Brand.LowGreen
    Text(
        if (allowed) t("Allowed", "अनुमति है") else t("Not allowed", "अनुमति नहीं"),
        color = color,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
    )
}

/** The app's own icon from Android, drawn once and remembered. */
@Composable
fun AppIcon(packageName: String, size: Dp = 40.dp) {
    val ctx = LocalContext.current
    val bitmap: ImageBitmap? = remember(packageName) {
        runCatching {
            val pm = ctx.packageManager
            val drawable: Drawable = pm.getApplicationIcon(PmCompat.applicationInfo(pm, packageName))
            drawable.toBitmap(ICON_PX, ICON_PX).asImageBitmap()
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(bitmap, contentDescription = null, modifier = Modifier.size(size))
    } else {
        Box(Modifier.size(size).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)))
    }
}

private const val ICON_PX = 96

/** A titled card used on most pages. */
@Composable
fun InfoCard(title: String, modifier: Modifier = Modifier, accent: Color? = null, content: @Composable () -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            if (accent != null) Box(Modifier.width(5.dp).fillMaxHeight().background(accent))
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                content()
            }
        }
    }
}

@Composable
fun SectionTitle(text: String) {
    Spacer(Modifier.size(4.dp))
    Text(text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
}

@Composable
fun Muted(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/**
 * Android lets only the user change another app's permissions, so this opens the app's own Android
 * page and says where to tap. When the user comes back, the app checks again (see MainActivity).
 */
@Composable
fun ChangePermissionsButton(packageName: String, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        androidx.compose.material3.Button(
            onClick = { Actions.appSettings(ctx, packageName) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(t("Change permissions", "अनुमतियाँ बदलें"))
        }
        Muted(t("Opens Android's page for this app. Tap \"Permissions\", then choose \"Don't allow\" or " +
            "\"Only while using the app\".",
            "इस ऐप का Android पेज खुलेगा। \"अनुमतियाँ\" पर टैप करें, फिर \"अनुमति न दें\" या " +
                "\"केवल ऐप इस्तेमाल करते समय\" चुनें।"))
    }
}
