package com.vermaakv.privacyguardian.ui

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

/**
 * Shown once after the app closed by itself: says sorry and shows the reason so the user can send a
 * screenshot to the developer. Kept very simple (no theme extras) so it works even if the main screens fail.
 */
@Composable
fun CrashScreen(report: String, onContinue: () -> Unit) {
    val ctx = LocalContext.current
    MaterialTheme {
        Surface(Modifier.fillMaxSize()) {
            Column(
                Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("The app closed last time / पिछली बार ऐप बंद हो गया", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Please send a screenshot of this page to the developer. It stays on your phone " +
                        "unless you share it.\nकृपया इस पेज का स्क्रीनशॉट डेवलपर को भेजें। आप शेयर न करें तो " +
                        "यह फ़ोन में ही रहता है।",
                )
                Button(onClick = {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, report)
                    Actions.start(ctx, Intent.createChooser(send, "Privacy Guardian"))
                }, modifier = Modifier.fillMaxWidth()) { Text("Share / शेयर करें") }
                OutlinedButton(onClick = onContinue, modifier = Modifier.fillMaxWidth()) {
                    Text("Continue / आगे बढ़ें")
                }
                SelectionContainer {
                    Text(report, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
