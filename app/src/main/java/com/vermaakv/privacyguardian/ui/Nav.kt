package com.vermaakv.privacyguardian.ui

import com.vermaakv.privacyguardian.data.PermGroup

/** Filters on the app list. */
enum class AppFilter { ALL, HIGH, MEDIUM, LOW, OUTSIDE_STORE }

/** Every page of the app. The bottom bar shows the first five; the rest open on top of them. */
sealed interface Screen {
    data object Home : Screen
    data class Apps(val filter: AppFilter = AppFilter.ALL) : Screen
    data object Fix : Screen
    data object Report : Screen
    data object More : Screen
    data class Detail(val packageName: String) : Screen
    data object ByPermission : Screen
    data class GroupApps(val group: PermGroup) : Screen
    data object Danger : Screen
    data object Trackers : Screen
    data object Unused : Screen
    data object Changes : Screen
    data object Help : Screen
    data object Settings : Screen
    data object TwoStep : Screen
    data class TwoStepGuide(val id: String) : Screen
    data object SecurePhone : Screen
    data object OtpSafety : Screen
    data object Wifi : Screen
    data class LinkCheck(val link: String = "") : Screen
    data object Breach : Screen
    data object MessageCheck : Screen
    data object PayeeCheck : Screen
    data object Family : Screen
}
