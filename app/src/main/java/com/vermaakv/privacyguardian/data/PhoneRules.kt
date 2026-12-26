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
