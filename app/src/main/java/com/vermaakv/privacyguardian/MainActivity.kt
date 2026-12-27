package com.vermaakv.privacyguardian

import android.Manifest
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.vermaakv.privacyguardian.data.CrashLog
import com.vermaakv.privacyguardian.data.Settings
import com.vermaakv.privacyguardian.ui.CrashScreen
import com.vermaakv.privacyguardian.ui.GuardApp
import com.vermaakv.privacyguardian.ui.ResumeSignal
import com.vermaakv.privacyguardian.ui.Speaker
import com.vermaakv.privacyguardian.work.GuardWorker

class MainActivity : ComponentActivity() {
    private var speaker: Speaker? = null
    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Dark look everywhere, so the status bar icons are always light.
        val bars = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        val settings = Settings(this)
        speaker = runCatching { Speaker(this) }.onFailure { Log.w(TAG, "No text-to-speech", it) }.getOrNull()
        runCatching { GuardWorker.schedule(this, settings.alertsOn) }
            .onFailure { Log.e(TAG, "Could not set up background alerts", it) }
        val crash = CrashLog.read(this)
        setContent {
            var crashReport by remember { mutableStateOf(crash) }
            val report = crashReport
            if (report != null) {
                CrashScreen(report) {
                    CrashLog.clear(this)
                    crashReport = null
                }
            } else {
                GuardApp(
                    settings = settings,
                    speaker = speaker,
                    askNotifications = { askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS) },
                )
            }
        }
        // Coming back from Android settings (for example after removing a permission): check again.
        lifecycle.addObserver(LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) ResumeSignal.count.intValue++
        })
    }

    private companion object {
        const val TAG = "MainActivity"
    }

    override fun onDestroy() {
        speaker?.shutdown()
        speaker = null
        super.onDestroy()
    }
}
