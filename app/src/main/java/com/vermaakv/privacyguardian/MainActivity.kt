package com.vermaakv.privacyguardian

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.vermaakv.privacyguardian.data.Settings
import com.vermaakv.privacyguardian.ui.GuardApp
import com.vermaakv.privacyguardian.ui.ResumeSignal
import com.vermaakv.privacyguardian.ui.Speaker
import com.vermaakv.privacyguardian.work.GuardWorker

class MainActivity : ComponentActivity() {
    private var speaker: Speaker? = null
    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settings = Settings(this)
        speaker = Speaker(this)
        GuardWorker.schedule(this, settings.alertsOn)
        setContent {
            GuardApp(
                settings = settings,
                speaker = speaker,
                askNotifications = { askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS) },
            )
        }
        // Coming back from Android settings (for example after removing a permission): check again.
        lifecycle.addObserver(LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) ResumeSignal.count.intValue++
        })
    }

    override fun onDestroy() {
        speaker?.shutdown()
        speaker = null
        super.onDestroy()
    }
}
