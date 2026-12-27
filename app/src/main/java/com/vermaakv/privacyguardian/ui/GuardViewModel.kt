package com.vermaakv.privacyguardian.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vermaakv.privacyguardian.data.PhoneChecks
import com.vermaakv.privacyguardian.data.PhoneSafety
import com.vermaakv.privacyguardian.data.PhoneState
import com.vermaakv.privacyguardian.widget.GuardWidget
import com.vermaakv.privacyguardian.data.AppRecord
import com.vermaakv.privacyguardian.data.AppScanner
import com.vermaakv.privacyguardian.data.Changes
import com.vermaakv.privacyguardian.data.Finding
import com.vermaakv.privacyguardian.data.RiskEngine
import com.vermaakv.privacyguardian.data.RiskLevel
import com.vermaakv.privacyguardian.data.ScanStore
import com.vermaakv.privacyguardian.data.Settings
import com.vermaakv.privacyguardian.data.Snapshot
import com.vermaakv.privacyguardian.data.TrackerScanner
import com.vermaakv.privacyguardian.data.UsageReader
import com.vermaakv.privacyguardian.data.UsageRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One app with everything worked out for the screens. */
data class AppView(
    val record: AppRecord,
    val findings: List<Finding>,
    val score: Int,
    val level: RiskLevel,
    val trackers: Set<String>?,
    val lastUsedMs: Long?,
)

data class GuardState(
    val scanning: Boolean = false,
    val apps: List<AppView> = emptyList(),
    val unreadable: Int = 0,
    val changes: Changes = Changes(emptyList(), emptyList()),
    val trackerDone: Int = 0,
    val trackerTotal: Int = 0,
    val usageAllowed: Boolean = false,
    val unusedPackages: Set<String> = emptySet(),
    val error: String? = null,
    /** The six phone checks; null until the first check finishes. */
    val phoneSafety: PhoneSafety? = null,
    val phone: PhoneState? = null,
) {
    /** Apps the user installed (system apps are hidden unless the user asks for them). */
    val userApps: List<AppView> get() = apps.filter { !it.record.isSystem }
    val phoneScore: Int get() = RiskEngine.phoneScore(userApps.map { it.score })
}

class GuardViewModel(app: Application) : AndroidViewModel(app) {
    private val settings = Settings(app)
    private val store = ScanStore(app)
    private val _state = MutableStateFlow(GuardState())
    val state: StateFlow<GuardState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        if (_state.value.scanning) return
        _state.update { it.copy(scanning = true, error = null) }
        viewModelScope.launch {
            try {
                val views = withContext(Dispatchers.IO) { scanApps() }
                _state.update { it.copy(scanning = false) }
                scanTrackers(views)
            } catch (e: SecurityException) {
                Log.e(TAG, "Android refused the app list", e)
                _state.update { it.copy(scanning = false, error = e.message ?: "Android refused the app list") }
            } catch (@Suppress("TooGenericExceptionCaught") e: RuntimeException) {
                // Some phones' system services fail on unusual apps; show the reason instead of closing.
                Log.e(TAG, "Check failed", e)
                val reason = "Check failed: ${e.javaClass.simpleName} ${e.message}"
                _state.update { it.copy(scanning = false, error = reason) }
            }
        }
    }

    private fun scanApps(): List<AppView> {
        val ctx = getApplication<Application>()
        val result = AppScanner(ctx).scan()
        val old = store.loadSnapshot()
        val changes = Snapshot.diff(old, result.apps.map { Snapshot.of(it) })
        store.saveSnapshot(result.apps)
        val now = System.currentTimeMillis()
        settings.lastScanMs = now
        val lastUsed = UsageReader.lastUsed(ctx, now)
        val cache = store.loadTrackers()
        val views = result.apps.map { rec ->
            val findings = RiskEngine.findings(rec)
            val score = RiskEngine.score(RiskEngine.grantedGroups(rec), findings)
            val cached = cache[rec.packageName]?.takeIf { it.first == rec.lastUpdateMs }?.second
            AppView(rec, findings, score, RiskEngine.level(score), cached, lastUsed[rec.packageName])
        }.sortedByDescending { it.score }
        val unused = UsageRules.unusedButAllowed(result.apps, lastUsed, now).map { it.packageName }.toSet()
        val phone = PhoneChecks.read(ctx)
        val safety = PhoneSafety.of(phone, PhoneSafety.installerApps(result.apps))
        _state.update {
            it.copy(
                apps = views, unreadable = result.unreadable, changes = changes,
                usageAllowed = UsageReader.isAllowed(ctx), unusedPackages = unused, phone = phone, phoneSafety = safety,
            )
        }
        saveForWidget(ctx, views, safety)
        return views
    }

    private fun saveForWidget(ctx: Application, views: List<AppView>, safety: PhoneSafety) {
        settings.lastPhoneScore = RiskEngine.phoneScore(views.filter { !it.record.isSystem }.map { it.score })
        settings.lastSafeCount = safety.count
        GuardWidget.refresh(ctx)
    }

    /** Checks app code for tracking kits, one app at a time, reusing results for apps that did not change. */
    private suspend fun scanTrackers(views: List<AppView>) {
        val todo = views.filter { !it.record.isSystem && it.trackers == null }
        val scanner = TrackerScanner(getApplication())
        val cache = withContext(Dispatchers.IO) { store.loadTrackers() }.toMutableMap()
        _state.update { it.copy(trackerDone = 0, trackerTotal = todo.size) }
        todo.forEachIndexed { index, view ->
            val kits = withContext(Dispatchers.IO) { scanner.scanApp(view.record.packageName) }
            cache[view.record.packageName] = view.record.lastUpdateMs to kits
            _state.update { s ->
                s.copy(
                    trackerDone = index + 1,
                    apps = s.apps.map {
                        if (it.record.packageName == view.record.packageName) it.copy(trackers = kits) else it
                    },
                )
            }
        }
        withContext(Dispatchers.IO) { store.saveTrackers(cache) }
    }

    private companion object {
        const val TAG = "GuardViewModel"
    }
}
