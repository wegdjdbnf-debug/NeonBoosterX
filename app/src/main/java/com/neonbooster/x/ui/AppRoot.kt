package com.neonbooster.x.ui

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.neonbooster.x.R
import com.neonbooster.x.domain.AppSettings
import com.neonbooster.x.domain.Badge
import com.neonbooster.x.ui.components.GlassCard
import com.neonbooster.x.ui.components.NeonBackground
import com.neonbooster.x.ui.screens.AboutScreen
import com.neonbooster.x.ui.screens.BatteryScreen
import com.neonbooster.x.ui.screens.GamesScreen
import com.neonbooster.x.ui.screens.GraphicsGuideScreen
import com.neonbooster.x.ui.screens.HelpScreen
import com.neonbooster.x.ui.screens.HomeScreen
import com.neonbooster.x.ui.screens.LauncherScreen
import com.neonbooster.x.ui.screens.NetworkScreen
import com.neonbooster.x.ui.screens.PerformanceScreen
import com.neonbooster.x.ui.screens.PrivacyScreen
import com.neonbooster.x.ui.screens.ProfileScreen
import com.neonbooster.x.ui.screens.SessionsScreen
import com.neonbooster.x.ui.screens.SettingsScreen
import com.neonbooster.x.ui.screens.SplashScreen
import com.neonbooster.x.ui.screens.StorageScreen
import com.neonbooster.x.ui.screens.ToolsScreen
import com.neonbooster.x.ui.screens.badgeName
import com.neonbooster.x.ui.theme.LocalNeon
import com.neonbooster.x.ui.theme.TextMuted
import com.neonbooster.x.ui.theme.TextPrimary
import com.neonbooster.x.ui.theme.WarnAmber
import com.neonbooster.x.ui.vm.DeviceViewModel
import com.neonbooster.x.ui.vm.GamesViewModel
import com.neonbooster.x.ui.vm.MainViewModel
import com.neonbooster.x.ui.vm.PerformanceViewModel
import com.neonbooster.x.ui.vm.ToolsViewModel
import com.neonbooster.x.ui.vm.containerViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow

private data class TabItem(val route: String, @StringRes val label: Int, val icon: ImageVector)

private val Tabs = listOf(
    TabItem(Routes.HOME, R.string.nav_home, Icons.Rounded.Home),
    TabItem(Routes.GAMES, R.string.nav_games, Icons.Rounded.SportsEsports),
    TabItem(Routes.PERFORMANCE, R.string.nav_performance, Icons.Rounded.Speed),
    TabItem(Routes.TOOLS, R.string.nav_tools, Icons.Rounded.Build),
    TabItem(Routes.PROFILE, R.string.nav_profile, Icons.Rounded.Person)
)

@Composable
fun AppRoot(main: MainViewModel, settings: AppSettings) {
    val nav = rememberNavController()
    val device = containerViewModel { DeviceViewModel(it) }
    val games = containerViewModel { GamesViewModel(it) }
    val perf = containerViewModel { PerformanceViewModel(it) }
    val tools = containerViewModel { ToolsViewModel(it) }
    val progress by main.progress.collectAsStateWithLifecycle()
    val active by tools.activeSession.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val env = LocalNeon.current
    val fancy = env.animate

    fun goTab(r: String) {
        nav.navigate(r) {
            popUpTo(Routes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun go(r: String) {
        if (r in Routes.TOP_LEVEL) goTab(r) else nav.navigate(r) { launchSingleTop = true }
    }

    val back: () -> Unit = { nav.popBackStack() }
    val enter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        if (fancy) fadeIn(tween(280)) + scaleIn(tween(280), 0.94f) + slideInHorizontally(tween(280)) { it / 10 }
        else EnterTransition.None
    }
    val exit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        if (fancy) fadeOut(tween(200)) + scaleOut(tween(200), 0.96f) else ExitTransition.None
    }
    val popEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        if (fancy) fadeIn(tween(280)) + scaleIn(tween(280), 1.04f) else EnterTransition.None
    }
    val popExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        if (fancy) fadeOut(tween(200)) + slideOutHorizontally(tween(200)) { it / 10 } else ExitTransition.None
    }

    NeonBackground {
        Box(Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = {
                    SnackbarHost(snackbar) { data ->
                        Snackbar(
                            data,
                            containerColor = Color(0xFF1A1830),
                            contentColor = TextPrimary,
                            actionColor = env.palette.secondary
                        )
                    }
                },
                bottomBar = { if (route in Routes.TOP_LEVEL) NeonBottomBar(route) { goTab(it) } }
            ) { padding ->
                NavHost(
                    navController = nav,
                    startDestination = Routes.SPLASH,
                    modifier = Modifier.padding(padding),
                    enterTransition = enter,
                    exitTransition = exit,
                    popEnterTransition = popEnter,
                    popExitTransition = popExit
                ) {
                    composable(Routes.SPLASH) {
                        SplashScreen {
                            nav.navigate(Routes.HOME) { popUpTo(Routes.SPLASH) { inclusive = true } }
                        }
                    }
                    composable(Routes.HOME) { HomeScreen(device, settings, progress, active) { go(it) } }
                    composable(Routes.GAMES) { GamesScreen(games, snackbar) }
                    composable(Routes.PERFORMANCE) { PerformanceScreen(perf, settings) }
                    composable(Routes.TOOLS) { ToolsScreen(tools, device, settings, snackbar) { go(it) } }
                    composable(Routes.PROFILE) { ProfileScreen(main, settings, progress) { go(it) } }
                    composable(Routes.SETTINGS) { SettingsScreen(main, settings, snackbar, back) }
                    composable(Routes.ABOUT) { AboutScreen(back) }
                    composable(Routes.PRIVACY) { PrivacyScreen(back) }
                    composable(Routes.HELP) { HelpScreen(back) }
                    composable(Routes.BATTERY) { BatteryScreen(device, back) }
                    composable(Routes.NETWORK) { NetworkScreen(device, back) }
                    composable(Routes.STORAGE) { StorageScreen(device, tools, snackbar, back) }
                    composable(Routes.GRAPHICS) { GraphicsGuideScreen(snackbar, back) }
                    composable(Routes.SESSIONS) { SessionsScreen(tools, back) }
                    composable(Routes.LAUNCHER) { LauncherScreen(games, snackbar, back) }
                }
            }
            AchievementHost(
                main.newBadges,
                settings.achievementAlerts,
                Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 8.dp, start = 16.dp, end = 16.dp)
            )
        }
    }
}

@Composable
private fun NeonBottomBar(current: String?, onSelect: (String) -> Unit) {
    val p = LocalNeon.current.palette
    NavigationBar(Modifier.testTag("bottom_nav"), containerColor = Color(0xE6090912), tonalElevation = 0.dp) {
        Tabs.forEach { tab ->
            NavigationBarItem(
                selected = current == tab.route,
                onClick = { onSelect(tab.route) },
                icon = { Icon(tab.icon, null) },
                label = { Text(stringResource(tab.label), maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = p.secondary,
                    selectedTextColor = p.secondary,
                    indicatorColor = p.primary.copy(alpha = 0.22f),
                    unselectedIconColor = TextMuted,
                    unselectedTextColor = TextMuted
                )
            )
        }
    }
}

/** Banner pencapaian: hanya muncul untuk badge yang terbuka saat aplikasi aktif; antre bila lebih dari satu. */
@Composable
private fun AchievementHost(flow: SharedFlow<Badge>, enabled: Boolean, modifier: Modifier) {
    val env = LocalNeon.current
    var badge by remember { mutableStateOf<Badge?>(null) }
    var visible by remember { mutableStateOf(false) }
    val queue = remember { Channel<Badge>(Channel.UNLIMITED) }
    val enabledNow by rememberUpdatedState(enabled)
    LaunchedEffect(flow) { flow.collect { if (enabledNow) queue.trySend(it) } }
    LaunchedEffect(queue) {
        for (b in queue) {
            badge = b
            visible = true
            delay(3200)
            visible = false
            delay(400)
        }
    }
    AnimatedVisibility(
        visible,
        modifier,
        enter = if (env.animate) slideInVertically { -it } + fadeIn() + scaleIn(initialScale = 0.85f) else EnterTransition.None,
        exit = if (env.animate) slideOutVertically { -it } + fadeOut() else ExitTransition.None
    ) {
        badge?.let { b ->
            GlassCard(Modifier.fillMaxWidth(), accent = WarnAmber) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.EmojiEvents, null, tint = WarnAmber)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        stringResource(R.string.badge_unlocked_fmt, badgeName(b)),
                        Modifier.weight(1f),
                        color = TextPrimary,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(stringResource(R.string.badge_xp_fmt, b.xpReward), color = WarnAmber, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
