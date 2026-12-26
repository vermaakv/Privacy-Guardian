package com.vermaakv.privacyguardian.data

import android.app.KeyguardManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.os.Build
import android.provider.Settings
import java.time.LocalDate

/** Reads [PhoneState] from Android. Only reads; every change is made by the user in Android settings. */
object PhoneChecks {
    fun read(context: Context): PhoneState {
        val patch = Build.VERSION.SECURITY_PATCH.orEmpty()
        val age = PhoneRules.patchAgeDays(patch, LocalDate.now())
        val resolver = context.contentResolver
        return PhoneState(
            screenLockOn = runCatching {
                context.getSystemService(KeyguardManager::class.java).isDeviceSecure
            }.getOrDefault(true),
            securityPatch = patch,
            patchAgeDays = age,
            developerOptionsOn = runCatching {
                Settings.Global.getInt(resolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1
            }.getOrDefault(false),
            usbDebuggingOn = runCatching {
                Settings.Global.getInt(resolver, Settings.Global.ADB_ENABLED, 0) == 1
            }.getOrDefault(false),
            wifi = wifi(context),
        )
    }

    private fun wifi(context: Context): WifiSafety = runCatching {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
        if (caps == null || !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            WifiSafety.NOT_ON_WIFI
        } else {
            PhoneRules.wifiSafety((caps.transportInfo as? WifiInfo)?.currentSecurityType)
        }
    }.getOrDefault(WifiSafety.UNKNOWN)
}
