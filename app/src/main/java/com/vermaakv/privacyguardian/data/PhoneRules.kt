package com.vermaakv.privacyguardian.data

import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit

/** What the phone itself says about its safety settings, read once when the page opens. */
data class PhoneState(
    val screenLockOn: Boolean,
    val securityPatch: String,
    val patchAgeDays: Long?,
    val developerOptionsOn: Boolean,
    val usbDebuggingOn: Boolean,
    val wifi: WifiSafety,
)

enum class WifiSafety { NOT_ON_WIFI, OPEN, WEAK, PROTECTED, UNKNOWN }

/** Rules kept apart from Android so they can be tested. */
object PhoneRules {
    /** Google ships security fixes every month; older than this means the phone missed several. */
    const val PATCH_OLD_DAYS = 90L

    fun patchAgeDays(patch: String, today: LocalDate): Long? = try {
        ChronoUnit.DAYS.between(LocalDate.parse(patch), today).coerceAtLeast(0)
    } catch (_: DateTimeParseException) {
        null
    }

    fun patchIsOld(ageDays: Long?): Boolean = ageDays != null && ageDays > PATCH_OLD_DAYS

    /** [type] is WifiInfo.SECURITY_TYPE_* (unknown = -1, open = 0, WEP = 1); null when Android gives none. */
    fun wifiSafety(type: Int?): WifiSafety = when (type) {
        null -> WifiSafety.UNKNOWN
        SECURITY_OPEN -> WifiSafety.OPEN
        SECURITY_WEP -> WifiSafety.WEAK
        SECURITY_UNKNOWN -> WifiSafety.UNKNOWN
        else -> WifiSafety.PROTECTED
    }

    private const val SECURITY_UNKNOWN = -1
    private const val SECURITY_OPEN = 0
    private const val SECURITY_WEP = 1
}

/** The six phone checks shown on "Secure your phone" and counted in the Home "X of 6" ring. */
enum class PhoneCheck { SCREEN_LOCK, SECURITY_UPDATE, DEVELOPER_OPTIONS, USB_DEBUGGING, APP_INSTALLERS, WIFI }

/** Result of the six checks: which passed. [installerApps] = user apps allowed to install other apps. */
data class PhoneSafety(val passed: Set<PhoneCheck>) {
    val count: Int get() = passed.size
    val total: Int get() = PhoneCheck.entries.size

    fun ok(check: PhoneCheck): Boolean = check in passed

    companion object {
        /** User apps that are allowed right now to install other apps. */
        fun installerApps(apps: List<AppRecord>): Int =
            apps.count { !it.isSystem && it.special[SpecialAccess.INSTALL_APPS] == SpecialState.ON }

        fun of(state: PhoneState, installerApps: Int): PhoneSafety = PhoneSafety(
            buildSet {
                if (state.screenLockOn) add(PhoneCheck.SCREEN_LOCK)
                if (!PhoneRules.patchIsOld(state.patchAgeDays)) add(PhoneCheck.SECURITY_UPDATE)
                if (!state.developerOptionsOn) add(PhoneCheck.DEVELOPER_OPTIONS)
                if (!state.usbDebuggingOn) add(PhoneCheck.USB_DEBUGGING)
                if (installerApps == 0) add(PhoneCheck.APP_INSTALLERS)
                if (state.wifi != WifiSafety.OPEN && state.wifi != WifiSafety.WEAK) add(PhoneCheck.WIFI)
            },
        )
    }
}
