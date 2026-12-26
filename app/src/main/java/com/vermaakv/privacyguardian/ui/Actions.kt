package com.vermaakv.privacyguardian.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

/**
 * Opens Android's own screens. Privacy Guardian never changes another app's settings itself: these
 * only take the user to the right place to decide.
 */
object Actions {
    private const val TAG = "Actions"
    private const val NO_SCREEN = "This phone has no screen for that. / इस फ़ोन में यह स्क्रीन नहीं है।"
    const val HELPLINE = "1930"
    const val CYBERCRIME_URL = "https://cybercrime.gov.in"
    const val SANCHAR_SAATHI_URL = "https://sancharsaathi.gov.in"

    fun appSettings(ctx: Context, pkg: String) =
        start(ctx, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", pkg, null)))

    /** Opens the app's Play Store page, where the maker's own "Data safety" section is shown. */
    fun playPage(ctx: Context, pkg: String) {
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg"))
        if (!start(ctx, market, quiet = true)) web(ctx, "https://play.google.com/store/apps/details?id=$pkg")
    }

    /** Opens one of Android's own settings pages, for example [Settings.ACTION_ACCESSIBILITY_SETTINGS]. */
    fun androidPage(ctx: Context, action: String) = start(ctx, Intent(action))

    /** Opens another installed app's start screen, so the user can follow a 2-step guide inside it. */
    fun openApp(ctx: Context, pkg: String) {
        val launch = ctx.packageManager.getLaunchIntentForPackage(pkg)
        if (launch == null) appSettings(ctx, pkg) else start(ctx, launch)
    }

    /** Opens the phone dialler with the number typed in; the user presses call. */
    fun dial(ctx: Context, number: String) = start(ctx, Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))

    fun web(ctx: Context, url: String) = start(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(url)))

    /** Shares a file from the app's cache/shared folder with any app the user picks (WhatsApp, email). */
    fun share(ctx: Context, file: File, mime: String, title: String) {
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        start(ctx, Intent.createChooser(send, title))
    }

    internal fun start(ctx: Context, intent: Intent, quiet: Boolean = false): Boolean = try {
        ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        Log.w(TAG, "No screen for ${intent.action}", e)
        if (!quiet) Toast.makeText(ctx, NO_SCREEN, Toast.LENGTH_SHORT).show()
        false
    }
}
