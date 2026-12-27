@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.vermaakv.privacyguardian.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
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
    var twoStepDone by remember { mutableStateOf(settings.twoStepDone) }
    var online by remember { mutableStateOf(settings.onlineChecks) }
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

    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    ModalNavigationDrawer(
        drawerState = drawer,
        drawerContent = {
            SideMenu { s ->
                scope.launch { drawer.close() }
                if (s in tabs || s is Screen.Apps) tab(s) else open(s)
            }
        },
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(if (current is Screen.Detail) "" else "Privacy Guardian") },
                    navigationIcon = {
                        if (current != Screen.Home) {
                            IconButton(onClick = { back() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = t("Back", "वापस"))
                            }
                        } else {
                            IconButton(onClick = { scope.launch { drawer.open() } }) {
                                Icon(Icons.Filled.Menu, contentDescription = t("Menu", "मेन्यू"))
                            }
                        }
                    },
                    actions = { TopMenu(::open, vm::refresh) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Brand.Night,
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
                    BarItem(root is Screen.ByPermission, Icons.Filled.Lock, t("Permissions", "अनुमतियाँ")) {
                        tab(Screen.ByPermission)
                    }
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
                    Screen.TwoStep -> TwoStepScreen(state, twoStepDone, ::open)
                    is Screen.TwoStepGuide -> TwoStepGuideScreen(s.id, state, twoStepDone) {
                        twoStepDone = it
                        settings.twoStepDone = it
                    }
                    Screen.SecurePhone -> SecurePhoneScreen(state, ::open)
                    Screen.OtpSafety -> OtpSafetyScreen(state, ::open)
                    Screen.Wifi -> WifiScreen()
                    is Screen.LinkCheck -> LinkCheckScreen(s.link)
                    Screen.Breach -> BreachScreen(online) { online = it; settings.onlineChecks = it }
                    Screen.MessageCheck -> MessageCheckScreen()
                    Screen.PayeeCheck -> PayeeCheckScreen()
                    Screen.Family -> FamilyScreen(state)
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
}

/** Pages that sit on the bottom bar; the side menu opens them as a fresh tab. */
private val tabs = setOf(Screen.Home, Screen.Fix, Screen.ByPermission, Screen.More)

/** The ☰ side menu on Home: every page, in the order a new user would look at them. */
@Composable
private fun SideMenu(go: (Screen) -> Unit) {
    val pages = listOf(
        Screen.Home to t("Home", "होम"),
        Screen.Apps() to t("All apps", "सभी ऐप"),
        Screen.ByPermission to t("Permissions", "अनुमतियाँ"),
        Screen.SecurePhone to t("Secure your phone", "अपना फ़ोन सुरक्षित करें"),
        Screen.TwoStep to t("Protect your accounts with 2-step verification",
            "2-step वेरिफ़िकेशन से अपने अकाउंट सुरक्षित करें"),
        Screen.LinkCheck() to t("Link and QR check", "लिंक और QR जाँच"),
        Screen.Breach to t("Leak check", "लीक जाँच"),
        Screen.MessageCheck to t("Message scam check", "संदेश धोखा जाँच"),
        Screen.PayeeCheck to t("UPI ID and number check", "UPI ID और नंबर जाँच"),
        Screen.Family to t("Family check", "परिवार की जाँच"),
        Screen.OtpSafety to t("OTP safety", "OTP सुरक्षा"),
        Screen.Wifi to t("Wi-Fi safety", "वाई-फ़ाई सुरक्षा"),
        Screen.Danger to t("Danger alerts", "ख़तरे की चेतावनी"),
        Screen.Fix to t("Fix list", "सुधार सूची"),
        Screen.Unused to t("Allowed but not used", "अनुमति है पर इस्तेमाल नहीं"),
        Screen.Trackers to t("Tracking kits", "ट्रैकिंग किट"),
        Screen.Changes to t("What changed", "क्या बदला"),
        Screen.Report to t("Report and share", "रिपोर्ट और शेयर"),
        Screen.Help to t("Help and safety", "मदद और सुरक्षा"),
        Screen.Settings to t("Settings", "सेटिंग्स"),
    )
    // The menu has more items than fit on a phone screen, so it must scroll (Ashok, 27 Dec).
    ModalDrawerSheet {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text("Privacy Guardian", Modifier.padding(SIDE_MENU_PAD), style = MaterialTheme.typography.titleLarge)
            pages.forEach { (screen, label) ->
                NavigationDrawerItem(label = { Text(label) }, selected = false, onClick = { go(screen) })
            }
        }
    }
}

private val SIDE_MENU_PAD = 16.dp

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
        DropdownMenuItem(text = { Text(t("Report and share", "रिपोर्ट और शेयर")) },
            onClick = { pick { open(Screen.Report) } })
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
