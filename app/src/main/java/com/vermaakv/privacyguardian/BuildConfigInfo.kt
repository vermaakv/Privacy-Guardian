package com.vermaakv.privacyguardian

import android.content.Context

/** Version shown on the About card, read from Android so no generated BuildConfig is needed. */
object BuildConfigInfo {
    fun versionName(context: Context): String = runCatching {
        com.vermaakv.privacyguardian.data.PmCompat.installedVersion(context)
    }.getOrDefault("")
}
