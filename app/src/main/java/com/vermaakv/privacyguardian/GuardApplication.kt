package com.vermaakv.privacyguardian

import android.app.Application
import com.vermaakv.privacyguardian.data.CrashLog

/** Starts before any screen or background check, so even an early crash is noted for the user. */
class GuardApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashLog.install(this)
    }
}
