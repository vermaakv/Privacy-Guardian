package com.vermaakv.privacyguardian.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.vermaakv.privacyguardian.data.Tx

/** true = show Hindi. Set once at the top of the screen tree from the user's language setting. */
val LocalHindi = staticCompositionLocalOf { false }

object Lang {
    /** "auto" follows the phone: Hindi when the phone language is Hindi, otherwise English. */
    fun isHindi(context: Context, setting: String): Boolean = when (setting) {
        "hi" -> true
        "en" -> false
        else -> context.resources.configuration.locales[0]?.language == "hi"
    }
}

/** The right language of a [Tx] for the current screen. */
@Composable
@ReadOnlyComposable
fun t(tx: Tx): String = tx.get(LocalHindi.current)

/** Short form for text written in place: t("Apps", "ऐप"). */
@Composable
@ReadOnlyComposable
fun t(en: String, hi: String): String = if (LocalHindi.current) hi else en

/** "1 app", "5 apps" (Hindi uses ऐप for both). */
@Composable
@ReadOnlyComposable
fun appCount(n: Int): String = t(if (n == 1) "1 app" else "$n apps", "$n ऐप")
