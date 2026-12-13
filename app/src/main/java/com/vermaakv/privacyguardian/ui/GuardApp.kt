@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.vermaakv.privacyguardian.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vermaakv.privacyguardian.data.Settings
import com.vermaakv.privacyguardian.work.GuardWorker

/** Root of the screens: language, theme, the page stack and the bottom bar. */
@Composable
fun GuardApp(settings: Settings, speaker: Speaker?, askNotifications: () -> Unit) {
    val ctx = LocalContext.current
    var language by remember { mutableStateOf(settings.language) }
    var simple by remember { mutableStateOf(settings.simpleMode) }
    var onboarded by remember { mutableStateOf(settings.onboarded) }
    val hindi = Lang.isHindi(ctx, language)
    CompositionLocalProvider(LocalHindi provides hindi) {
        GuardTheme(simpleMode = simple) {
            if (!onboarded) {
                OnboardingScreen {
                    settings.onboarded = true
                    onboarded = true
                    askNotifications()
                }
            } else {
                MainShell(settings, speaker, language, { language = it; settings.language = it }, simple) {
                    simple = it
                    settings.simpleMode = it
                }
            }
        }
    }
}

@Suppress("LongMethod", "CyclomaticComplexMethod", "LongParameterList")
@Composable
private fun MainShell(
    settings: Settings,
    speaker: Speaker?,
    language: String,
    setLanguage: (String) -> Unit,
    simple: Boolean,
    setSimple: (Boolean) -> Unit,
) {
    val vm: GuardViewModel = viewModel()
    val state by vm.state.collectAsState()
    val resumeCount by ResumeSignal.count
    LaunchedEffect(resumeCount) { if (resumeCount > 1) vm.refresh() }
    val stack = remember { mutableStateListOf<Screen>(Screen.Home) }
    var alerts by remember { mutableStateOf(settings.alertsOn) }
    var weekly by remember { mutableStateOf(settings.weeklySummaryOn) }
    var showSystem by remember { mutableStateOf(settings.showSystemApps) }
    val ctx = LocalContext.current
    val current = stack.last()
    fun open(s: Screen) = stack.add(s)
    fun tab(s: Screen) {
        stack.clear()
        stack.add(s)
    }
    // Back goes one page up; from the first page of any other tab it goes to Home.
    fun back() {
        if (stack.size > 1) stack.removeAt(stack.lastIndex) else tab(Screen.Home)
    }
    BackHandler(enabled = current != Screen.Home) { back() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (current is Screen.Detail) "" else "Privacy Guardian") },
                navigationIcon = {
                    if (current != Screen.Home) {
                        IconButton(onClick = { back() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = t("Back", "वापस"))
                        }
                    }
                },
                actions = { TopMenu(::open, vm::refresh) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Brand.Navy,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White,
                ),
            )
        },
        bottomBar = {
            NavigationBar {
                val root = stack.first()
                BarItem(root is Screen.Home, Icons.Filled.Home, t("Home", "होम")) { tab(Screen.Home) }
                BarItem(root is Screen.Apps, Icons.AutoMirrored.Filled.List, t("Apps", "ऐप")) { tab(Screen.Apps()) }
                BarItem(root is Screen.Fix, Icons.Filled.Build, t("Fix", "सुधार")) { tab(Screen.Fix) }
                BarItem(root is Screen.Report, Icons.Filled.Share, t("Report", "रिपोर्ट")) { tab(Screen.Report) }
                BarItem(root is Screen.More, Icons.Filled.Menu, t("More", "और")) { tab(Screen.More) }
            }
        },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) {
            when (val s = current) {
                Screen.Home -> HomeScreen(state, ::open, vm::refresh)
                is Screen.Apps -> AppsScreen(state, s.filter, showSystem, ::open)
                Screen.Fix -> FixScreen(state, settings.fixDone) { settings.fixDone = it }
                Screen.Report -> ReportScreen(state)
                Screen.More -> MoreScreen(::open)
                is Screen.Detail -> AppDetailScreen(
                    state.apps.firstOrNull { it.record.packageName == s.packageName }, speaker,
                )
                Screen.ByPermission -> ByPermissionScreen(state, ::open)
                is Screen.GroupApps -> GroupAppsScreen(state, s.group, ::open)
                Screen.Danger -> DangerScreen(state, ::open)
                Screen.Trackers -> TrackersScreen(state)
                Screen.Unused -> UnusedScreen(state, ::open)
                Screen.Changes -> ChangesScreen(state, ::open)
                Screen.Help -> HelpScreen()
                Screen.Settings -> SettingsScreen(
                    language, setLanguage, simple, setSimple,
                    alerts, { alerts = it; settings.alertsOn = it; GuardWorker.schedule(ctx, it) },
                    weekly, { weekly = it; settings.weeklySummaryOn = it },
                    showSystem, { showSystem = it; settings.showSystemApps = it },
                )
            }
        }
    }
}

/** The ⋮ menu on every page: quick ways to the pages that are not on the bottom bar. */
@Composable
private fun TopMenu(open: (Screen) -> Unit, checkAgain: () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    IconButton(onClick = { shown = true }) {
        Icon(Icons.Filled.MoreVert, contentDescription = t("Menu", "मेन्यू"))
    }
    DropdownMenu(expanded = shown, onDismissRequest = { shown = false }) {
        fun pick(action: () -> Unit) {
            shown = false
            action()
        }
        DropdownMenuItem(text = { Text(t("Check again", "फिर से जाँचें")) }, onClick = { pick(checkAgain) })
        DropdownMenuItem(text = { Text(t("Permissions by type", "अनुमति के अनुसार")) },
            onClick = { pick { open(Screen.ByPermission) } })
        DropdownMenuItem(text = { Text(t("Danger alerts", "ख़तरे की चेतावनी")) },
            onClick = { pick { open(Screen.Danger) } })
        DropdownMenuItem(text = { Text(t("What changed", "क्या बदला")) }, onClick = { pick { open(Screen.Changes) } })
        DropdownMenuItem(text = { Text(t("Help and safety", "मदद और सुरक्षा")) },
            onClick = { pick { open(Screen.Help) } })
        DropdownMenuItem(text = { Text(t("Settings", "सेटिंग्स")) }, onClick = { pick { open(Screen.Settings) } })
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.BarItem(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = { Icon(icon, contentDescription = null) },
        label = { Text(label) },
    )
}

/** Counts how often the app came back to the front, so the screens can check the phone again. */
object ResumeSignal {
    val count = mutableIntStateOf(0)
}
