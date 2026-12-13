package com.vermaakv.privacyguardian.data

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AppOpsManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.provider.Telephony
import android.view.accessibility.AccessibilityManager
import androidx.core.app.NotificationManagerCompat
import java.security.MessageDigest

/** Result of one scan. [unreadable] counts apps Android would not let us read, so none vanish silently. */
data class ScanResult(val apps: List<AppRecord>, val unreadable: Int)

/**
 * Reads installed apps from Android. Only reads: it never changes any app or permission.
 * Must run off the main thread (a phone with 200 apps takes about a second).
 */
class AppScanner(private val context: Context) {
    private val pm: PackageManager = context.packageManager

    fun scan(): ScanResult {
        val ownPackage = context.packageName
        val packages = PmCompat.installedPackages(
            pm, PackageManager.GET_PERMISSIONS or PackageManager.GET_SIGNING_CERTIFICATES,
        )
        val builtInKeys = packages.filter { it.isSystemApp() }.flatMap { signerDigests(it) }.toSet()
        val active = ActiveSpecialAccess.read(context)
        val defaultSms = runCatching { Telephony.Sms.getDefaultSmsPackage(context) }.getOrNull()
        var unreadable = 0
        val apps = packages.filter { it.packageName != ownPackage }.mapNotNull { info ->
            runCatching { toRecord(info, active, defaultSms, builtInKeys) }.getOrElse {
                unreadable++
                null
            }
        }
        return ScanResult(apps.sortedBy { it.label.lowercase() }, unreadable)
    }

    private fun toRecord(
        info: PackageInfo,
        active: ActiveSpecialAccess,
        defaultSms: String?,
        builtInKeys: Set<String>,
    ): AppRecord? {
        val appInfo = info.applicationInfo ?: return null
        val isSystem = info.isSystemApp()
        val requested = info.requestedPermissions.orEmpty()
        val flags = info.requestedPermissionsFlags ?: IntArray(requested.size)
        val perms = requested.indices.mapNotNull { i ->
            val name = requested[i]
            if (PermissionCatalog.find(name) == null) {
                null
            } else {
                val flagGranted = flags.getOrElse(i) { 0 } and PackageInfo.REQUESTED_PERMISSION_GRANTED != 0
                PermState(name, flagGranted && allowedNow(name, appInfo.uid, info.packageName))
            }
        }.distinctBy { it.name }
        val installer = installerOf(info.packageName)
        val makerSigned = !isSystem && signerDigests(info).any { it in builtInKeys }
        return AppRecord(
            packageName = info.packageName,
            label = pm.getApplicationLabel(appInfo).toString(),
            versionName = info.versionName ?: "",
            versionCode = info.longVersionCode,
            firstInstallMs = info.firstInstallTime,
            lastUpdateMs = info.lastUpdateTime,
            isSystem = isSystem,
            installSource = InstallSources.classify(installer.store, isSystem, makerSigned, installer.viaIsUserApp),
            installedVia = installer.via,
            permissions = perms,
            special = specialAccess(info.packageName, appInfo.uid, requested.toSet(), active),
            isDefaultSmsApp = info.packageName == defaultSms,
            installerPackage = installer.store,
        )
    }

    /**
     * True only when Android would let the app use [permission] right now. The install-time flag alone
     * is not enough: Android can later remove access (unused-app clean-up, "Deep sleeping", restricted
     * SMS settings), and then the app's own permission page shows it as not allowed.
     */
    private fun allowedNow(permission: String, uid: Int, pkg: String): Boolean {
        val granted = pm.checkPermission(permission, pkg) == PackageManager.PERMISSION_GRANTED
        val op = AppOpsManager.permissionToOp(permission)
        val mode = if (op == null) {
            AppOpsManager.MODE_ALLOWED
        } else {
            runCatching {
                context.getSystemService(AppOpsManager::class.java).unsafeCheckOpNoThrow(op, uid, pkg)
            }.getOrDefault(AppOpsManager.MODE_ALLOWED)
        }
        return granted && mode in setOf(
            AppOpsManager.MODE_ALLOWED, AppOpsManager.MODE_FOREGROUND, AppOpsManager.MODE_DEFAULT,
        )
    }

    private fun PackageInfo.isSystemApp(): Boolean =
        (applicationInfo?.flags ?: 0) and ApplicationInfo.FLAG_SYSTEM != 0

    /** SHA-256 of each certificate the app is signed with, as hex; empty when Android gives none. */
    private fun signerDigests(info: PackageInfo): List<String> = runCatching {
        val signing = info.signingInfo ?: return emptyList()
        val certs = if (signing.hasMultipleSigners()) signing.apkContentsSigners else signing.signingCertificateHistory
        certs.orEmpty().map { cert ->
            MessageDigest.getInstance("SHA-256").digest(cert.toByteArray()).joinToString("") { "%02x".format(it) }
        }
    }.getOrDefault(emptyList())

    /** What Android says about who installed an app. */
    private data class Installer(val store: String?, val via: String?, val viaIsUserApp: Boolean = false)

    /** Store that installed the app, and the app that started the install (for example WhatsApp or Chrome). */
    private fun installerOf(pkg: String): Installer = runCatching {
        val source = pm.getInstallSourceInfo(pkg)
        val store = source.installingPackageName ?: legacyInstaller(pkg)
        val via = source.initiatingPackageName?.takeIf { it != store && it != pkg }
        val viaIsUserApp = via != null && runCatching {
            PmCompat.applicationInfo(pm, via).flags and ApplicationInfo.FLAG_SYSTEM == 0
        }.getOrDefault(true)
        Installer(store, via?.let { labelOf(it) }, viaIsUserApp)
    }.getOrElse { Installer(legacyInstaller(pkg), null) }

    /** Older Android record of the installer; some phones fill only this one. */
    @Suppress("DEPRECATION")
    private fun legacyInstaller(pkg: String): String? = runCatching { pm.getInstallerPackageName(pkg) }.getOrNull()

    private fun labelOf(pkg: String): String = runCatching {
        pm.getApplicationLabel(PmCompat.applicationInfo(pm, pkg)).toString()
    }.getOrDefault(pkg)

    private fun specialAccess(
        pkg: String,
        uid: Int,
        requested: Set<String>,
        active: ActiveSpecialAccess,
    ): Map<SpecialAccess, SpecialState> {
        val out = mutableMapOf<SpecialAccess, SpecialState>()
        if (pkg in active.accessibility) {
            out[SpecialAccess.ACCESSIBILITY] = SpecialState.ON
        } else if (pkg in active.hasAccessibilityService) {
            out[SpecialAccess.ACCESSIBILITY] = SpecialState.ASKS
        }
        if (pkg in active.notificationListeners) out[SpecialAccess.NOTIFICATION_ACCESS] = SpecialState.ON
        if (pkg in active.deviceAdmins) out[SpecialAccess.DEVICE_ADMIN] = SpecialState.ON
        opState(requested, P_OVERLAY, AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW, uid, pkg)
            ?.let { out[SpecialAccess.DISPLAY_OVER_APPS] = it }
        opState(requested, P_INSTALL, OP_INSTALL, uid, pkg)?.let { out[SpecialAccess.INSTALL_APPS] = it }
        opState(requested, P_ALL_FILES, OP_ALL_FILES, uid, pkg)?.let { out[SpecialAccess.ALL_FILES] = it }
        opState(requested, P_USAGE, AppOpsManager.OPSTR_GET_USAGE_STATS, uid, pkg)
            ?.let { out[SpecialAccess.USAGE_ACCESS] = it }
        return out
    }

    /** ON when Android confirms the switch is on now; ASKS when the app declares it but it is off. */
    private fun opState(requested: Set<String>, permission: String, op: String, uid: Int, pkg: String): SpecialState? {
        if (permission !in requested) return null
        val mode = runCatching {
            context.getSystemService(AppOpsManager::class.java).unsafeCheckOpNoThrow(op, uid, pkg)
        }.getOrNull()
        // MODE_DEFAULT means Android falls back to the permission itself.
        val on = mode == AppOpsManager.MODE_ALLOWED ||
            (mode == AppOpsManager.MODE_DEFAULT &&
                pm.checkPermission(permission, pkg) == PackageManager.PERMISSION_GRANTED)
        return if (on) SpecialState.ON else SpecialState.ASKS
    }

    private companion object {
        const val P_OVERLAY = "android.permission.SYSTEM_ALERT_WINDOW"
        const val P_INSTALL = "android.permission.REQUEST_INSTALL_PACKAGES"
        const val P_ALL_FILES = "android.permission.MANAGE_EXTERNAL_STORAGE"
        const val P_USAGE = "android.permission.PACKAGE_USAGE_STATS"
        const val OP_INSTALL = "android:request_install_packages"
        const val OP_ALL_FILES = "android:manage_external_storage"
    }
}

/** Apps Android confirms hold the most powerful access right now, read once per scan. */
data class ActiveSpecialAccess(
    val accessibility: Set<String>,
    val hasAccessibilityService: Set<String>,
    val notificationListeners: Set<String>,
    val deviceAdmins: Set<String>,
) {
    companion object {
        private const val ACCESSIBILITY_ACTION = "android.accessibilityservice.AccessibilityService"

        fun read(context: Context): ActiveSpecialAccess {
            val am = context.getSystemService(AccessibilityManager::class.java)
            val enabled = runCatching {
                am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                    .mapNotNull { it.resolveInfo?.serviceInfo?.packageName }.toSet()
            }.getOrDefault(emptySet())
            val declared = runCatching {
                PmCompat.services(context.packageManager, android.content.Intent(ACCESSIBILITY_ACTION))
                    .map { it.serviceInfo.packageName }.toSet()
            }.getOrDefault(emptySet())
            val listeners = runCatching { NotificationManagerCompat.getEnabledListenerPackages(context) }
                .getOrDefault(emptySet())
            val admins = runCatching {
                context.getSystemService(DevicePolicyManager::class.java).activeAdmins.orEmpty()
                    .map { it.packageName }.toSet()
            }.getOrDefault(emptySet())
            return ActiveSpecialAccess(enabled, declared, listeners, admins)
        }
    }
}
