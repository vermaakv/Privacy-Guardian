package com.vermaakv.privacyguardian.data

/**
 * Decides whether an app may use a permission right now, from what Android reports.
 *
 * Why this exists: Android answers an app-op check for ANOTHER app as it applies at this moment.
 * For "Only while using the app" access (camera, microphone, location) it says IGNORED while that
 * app is in the background, even though the user allowed it. Treating that as "not allowed" made
 * Camera and Microphone show 0 apps in 1.1.21. So IGNORED only means "denied" for permissions that
 * have no while-in-use choice (for example SMS).
 */
object AccessRules {
    // Same numbers as android.app.AppOpsManager.MODE_*; kept here so plain JVM tests can use them.
    const val MODE_ALLOWED = 0
    const val MODE_IGNORED = 1
    const val MODE_ERRORED = 2
    const val MODE_DEFAULT = 3
    const val MODE_FOREGROUND = 4

    private const val P = "android.permission."

    /** Permissions where Android offers "Only while using the app". */
    val whileInUse: Set<String> = setOf(
        P + "CAMERA", P + "RECORD_AUDIO", P + "ACCESS_FINE_LOCATION", P + "ACCESS_COARSE_LOCATION",
        P + "BODY_SENSORS",
    )

    /** [opMode] is null when the permission has no app-op, or Android would not tell us. */
    fun allowedNow(permission: String, flagGranted: Boolean, checkGranted: Boolean, opMode: Int?): Boolean {
        if (!flagGranted || !checkGranted) return false
        return when (opMode) {
            null, MODE_ALLOWED, MODE_DEFAULT, MODE_FOREGROUND -> true
            MODE_IGNORED -> permission in whileInUse
            else -> false
        }
    }

    /** Short raw line for the Details tab, so a user can compare with Android's own page. */
    fun rawLine(flagGranted: Boolean, checkGranted: Boolean, opMode: Int?): String {
        val op = when (opMode) {
            null -> "-"
            MODE_ALLOWED -> "allowed"
            MODE_IGNORED -> "ignored"
            MODE_ERRORED -> "denied"
            MODE_DEFAULT -> "default"
            MODE_FOREGROUND -> "while-in-use"
            else -> opMode.toString()
        }
        return "flag ${yn(flagGranted)} · check ${yn(checkGranted)} · op $op"
    }

    private fun yn(b: Boolean) = if (b) "yes" else "no"
}
