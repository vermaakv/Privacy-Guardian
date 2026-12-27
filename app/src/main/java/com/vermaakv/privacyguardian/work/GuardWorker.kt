package com.vermaakv.privacyguardian.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.vermaakv.privacyguardian.MainActivity
import com.vermaakv.privacyguardian.R
import com.vermaakv.privacyguardian.data.AppRecord
import com.vermaakv.privacyguardian.data.AppScanner
import com.vermaakv.privacyguardian.data.PhoneChecks
import com.vermaakv.privacyguardian.data.PhoneSafety
import com.vermaakv.privacyguardian.data.SafetyTips
import com.vermaakv.privacyguardian.data.RiskEngine
import com.vermaakv.privacyguardian.data.RiskLevel
import com.vermaakv.privacyguardian.data.ScanStore
import com.vermaakv.privacyguardian.data.Settings
import com.vermaakv.privacyguardian.data.Snapshot
import com.vermaakv.privacyguardian.data.Tx
import com.vermaakv.privacyguardian.ui.Lang
import com.vermaakv.privacyguardian.widget.GuardWidget
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * Runs every few hours in the background (WorkManager, battery friendly). Compares the apps with the
 * last check and notifies about risky new apps and updates that added access, plus a weekly summary.
 * It only reads; it never changes anything on the phone.
 */
class GuardWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val settings = Settings(applicationContext)
        if (!settings.alertsOn) return Result.success()
        return try {
            check(settings)
            Result.success()
        } catch (e: SecurityException) {
            Log.e(TAG, "Background check failed", e)
            Result.retry()
        }
    }

    private fun check(settings: Settings) {
        val ctx = applicationContext
        val hindi = Lang.isHindi(ctx, settings.language)
        val store = ScanStore(ctx)
        val result = AppScanner(ctx).scan()
        val byPkg = result.apps.associateBy { it.packageName }
        val changes = Snapshot.diff(store.loadSnapshot(), result.apps.map { Snapshot.of(it) })
        store.saveSnapshot(result.apps)
        changes.newApps.mapNotNull { byPkg[it] }.forEach { app ->
            val top = RiskEngine.findings(app).firstOrNull { it.level == RiskLevel.HIGH } ?: return@forEach
            val title = Tx("New app: ${app.label}", "नया ऐप: ${app.label}").get(hindi)
            notify(ctx, app.packageName.hashCode(), title, top.title.get(hindi) + ". " + top.detail.get(hindi))
        }
        changes.addedAccess.forEach { added ->
            val label = byPkg[added.packageName]?.label ?: added.packageName
            val what = added.added.map { it.group.title.get(hindi) }.distinct().joinToString(", ")
            val title = Tx("$label update added access", "$label के अपडेट ने नई अनुमति माँगी").get(hindi)
            notify(ctx, added.packageName.hashCode() + 1, title, what)
        }
        weeklySummary(ctx, settings, result.apps, hindi)
        weeklyTip(ctx, settings, hindi)
        saveForWidget(ctx, settings, result.apps)
    }

    /** One safety tip a week (Ashok, 27 Dec 2026), separate from the summary so it can be switched off alone. */
    private fun weeklyTip(ctx: Context, settings: Settings, hindi: Boolean) {
        val now = System.currentTimeMillis()
        if (!settings.tipsOn || now - settings.lastTipMs < WEEK_MS) return
        val tip = SafetyTips.forWeek(LocalDate.now()).get(hindi)
        notify(ctx, TIP_ID, Tx("Safety tip of the week", "इस हफ़्ते का सुरक्षा सुझाव").get(hindi), tip)
        settings.lastTipMs = now
    }

    private fun saveForWidget(ctx: Context, settings: Settings, apps: List<AppRecord>) {
        settings.lastPhoneScore = RiskEngine.phoneScore(apps.filter { !it.isSystem }.map { RiskEngine.score(it) })
        settings.lastSafeCount = PhoneSafety.of(PhoneChecks.read(ctx), PhoneSafety.installerApps(apps)).count
        GuardWidget.refresh(ctx)
    }

    private fun weeklySummary(
        ctx: Context,
        settings: Settings,
        apps: List<AppRecord>,
        hindi: Boolean,
    ) {
        val now = System.currentTimeMillis()
        if (!settings.weeklySummaryOn || now - settings.lastWeeklyMs < WEEK_MS) return
        val scores = apps.filter { !it.isSystem }.map { RiskEngine.score(it) }
        val high = scores.count { RiskEngine.level(it) == RiskLevel.HIGH }
        val phone = RiskEngine.phoneScore(scores)
        val text = Tx(
            "Exposure score $phone/100. $high apps need a look. Tap to review.",
            "एक्सपोज़र स्कोर $phone/100. $high ऐप देखने लायक हैं। देखने के लिए टैप करें।",
        ).get(hindi)
        notify(ctx, WEEKLY_ID, Tx("Weekly privacy check", "साप्ताहिक प्राइवेसी जाँच").get(hindi), text)
        settings.lastWeeklyMs = now
    }

    companion object {
        private const val TAG = "GuardWorker"
        private const val CHANNEL = "alerts"
        private const val WORK_NAME = "guard-check"
        private const val WEEKLY_ID = 7
        private const val TIP_ID = 8
        private const val EVERY_HOURS = 6L
        private const val WEEK_MS = 7L * 24 * 60 * 60 * 1000

        /** Starts (or keeps) the background check; stops it when alerts are switched off. */
        fun schedule(context: Context, on: Boolean) {
            val wm = WorkManager.getInstance(context)
            if (!on) {
                wm.cancelUniqueWork(WORK_NAME)
                return
            }
            val request = PeriodicWorkRequestBuilder<GuardWorker>(EVERY_HOURS, TimeUnit.HOURS).build()
            wm.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        private fun notify(ctx: Context, id: Int, title: String, text: String) {
            val granted = ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted) return
            val nm = ctx.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Privacy alerts", NotificationManager.IMPORTANCE_DEFAULT),
            )
            val open = PendingIntent.getActivity(
                ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
            )
            val notification = NotificationCompat.Builder(ctx, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(ctx).notify(id, notification)
        }
    }
}
