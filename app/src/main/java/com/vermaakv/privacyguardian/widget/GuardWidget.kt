package com.vermaakv.privacyguardian.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import com.vermaakv.privacyguardian.MainActivity
import com.vermaakv.privacyguardian.R
import com.vermaakv.privacyguardian.data.PhoneCheck
import com.vermaakv.privacyguardian.data.Settings
import com.vermaakv.privacyguardian.data.Tx
import com.vermaakv.privacyguardian.ui.Lang

/**
 * Home screen widget: the last exposure score and phone safety count. It only shows what the app last
 * found (saved in Settings) and opens the app when tapped; it never scans by itself.
 */
class GuardWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { manager.updateAppWidget(it, views(context)) }
    }

    companion object {
        private const val TAG = "GuardWidget"

        /** Called after every check so the widget shows the new numbers. */
        fun refresh(context: Context) {
            try {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, GuardWidget::class.java))
                if (ids.isNotEmpty()) ids.forEach { manager.updateAppWidget(it, views(context)) }
            } catch (e: IllegalStateException) {
                Log.w(TAG, "Widget not updated", e)
            }
        }

        private fun views(context: Context): RemoteViews {
            val settings = Settings(context)
            val hindi = Lang.isHindi(context, settings.language)
            val score = settings.lastPhoneScore
            val safe = settings.lastSafeCount
            val total = PhoneCheck.entries.size
            return RemoteViews(context.packageName, R.layout.widget_guard).apply {
                setTextViewText(R.id.widget_score, if (score < 0) "–" else score.toString())
                setTextViewText(R.id.widget_score_label, Tx("Exposure / 100", "एक्सपोज़र / 100").get(hindi))
                setTextViewText(R.id.widget_safe, if (safe < 0) "–" else "$safe/$total")
                setTextViewText(R.id.widget_safe_label, Tx("Phone safety", "फ़ोन सुरक्षा").get(hindi))
                val open = PendingIntent.getActivity(
                    context, 0, Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
                setOnClickPendingIntent(R.id.widget_root, open)
            }
        }
    }
}
