package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.GlassThemeId
import com.example.data.remote.AppUpdateInfo
import com.example.data.remote.UpdateChecker
import com.example.ui.components.AccountAuthModal
import com.example.ui.components.AnimatedBotanicalBackdrop
import kotlinx.coroutines.flow.MutableStateFlow
import com.example.ui.screens.BlockerScreen
import com.example.ui.screens.ConservatoryScreen
import com.example.ui.screens.FocusScreen
import com.example.ui.screens.GardenAnalyticsScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.StudyGroupsScreen
import com.example.ui.theme.LocalLyserGlassColors
import com.example.ui.theme.LyserFociiTheme
import com.example.ui.viewmodel.AccountViewModel
import com.example.ui.viewmodel.AnalyticsViewModel
import com.example.ui.viewmodel.BlockerViewModel
import com.example.ui.viewmodel.ConservatoryViewModel
import com.example.ui.viewmodel.FocusViewModel
import com.example.ui.viewmodel.LeaderboardViewModel
import com.example.ui.viewmodel.StudyGroupsViewModel

private sealed class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    data object Focus : NavDestinationItem("focus", "Focus", Icons.Rounded.Timer, Icons.Outlined.Timer)
    data object Garden : NavDestinationItem("garden", "Garden", Icons.Rounded.Park, Icons.Outlined.Park)
    data object Groups : NavDestinationItem("groups", "Groups", Icons.Rounded.Groups, Icons.Outlined.Groups)
    data object Leaderboard : NavDestinationItem("leaderboard", "Ranks", Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents)
    data object Blocker : NavDestinationItem("blocker", "Blocker", Icons.Rounded.Shield, Icons.Outlined.Shield)
    data object Conservatory : NavDestinationItem("conservatory", "Shop", Icons.Rounded.Storefront, Icons.Outlined.Storefront)
}

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_BLOCKED_APP_LABEL = "extra_blocked_app_label"
        const val EXTRA_BLOCKED_APP_PKG = "extra_blocked_app_pkg"
    }

    private val pendingDeepLinkUri = MutableStateFlow<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingDeepLinkUri.value = intent?.data
        val container = (application as LyserFociiApp).container
        handleBlockedAppExtra(intent, container)

        setContent {
            val prefs by container.repository.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = com.example.data.local.AppPreferences()
            )
            LyserFociiTheme(
                themeMode = prefs.themeMode,
                glassThemeId = GlassThemeId.fromId(prefs.activeGlassThemeId)
            ) {
                LyserFociiRoot(
                    container = container,
                    deepLinkFlow = pendingDeepLinkUri,
                    onConsumeDeepLink = { pendingDeepLinkUri.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.data?.let { pendingDeepLinkUri.value = it }
        handleBlockedAppExtra(intent, (application as LyserFociiApp).container)
    }

    private fun handleBlockedAppExtra(intent: Intent?, container: AppContainer) {
        val label = intent?.getStringExtra(EXTRA_BLOCKED_APP_LABEL) ?: return
        val pkg = intent.getStringExtra(EXTRA_BLOCKED_APP_PKG).orEmpty()
        container.sessionManager.notifyBlockedAppIntercepted(label, pkg)
        intent.removeExtra(EXTRA_BLOCKED_APP_LABEL)
        intent.removeExtra(EXTRA_BLOCKED_APP_PKG)
    }
}

@Composable
private fun LyserFociiRoot(
    container: AppContainer,
    deepLinkFlow: MutableStateFlow<Uri?>,
    onConsumeDeepLink: () -> Unit
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val navItems = listOf(
        NavDestinationItem.Focus,
        NavDestinationItem.Garden,
        NavDestinationItem.Groups,
        NavDestinationItem.Leaderboard,
        NavDestinationItem.Blocker,
        NavDestinationItem.Conservatory
    )

    val focusVm: FocusViewModel = viewModel(
        factory = FocusViewModel.Factory(
            container.repository,
            container.sessionManager,
            container.soundscapeEngine
        )
    )
    val analyticsVm: AnalyticsViewModel = viewModel(
        factory = AnalyticsViewModel.Factory(container.repository)
    )
    val groupsVm: StudyGroupsViewModel = viewModel(
        factory = StudyGroupsViewModel.Factory(container.repository)
    )
    val leaderboardVm: LeaderboardViewModel = viewModel(
        factory = LeaderboardViewModel.Factory(container.repository)
    )
    val blockerVm: BlockerViewModel = viewModel(
        factory = BlockerViewModel.Factory(container.repository)
    )
    val conservatoryVm: ConservatoryViewModel = viewModel(
        factory = ConservatoryViewModel.Factory(container.repository)
    )
    val accountVm: AccountViewModel = viewModel(
        factory = AccountViewModel.Factory(container.repository)
    )

    var pendingAppUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                focusVm.syncTimerFromClock()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        blockerVm.refreshState(context)
        pendingAppUpdate = UpdateChecker.checkForUpdate()
    }

    val focusState by focusVm.uiState.collectAsStateWithLifecycle()
    val analyticsState by analyticsVm.uiState.collectAsStateWithLifecycle()
    val groupsState by groupsVm.uiState.collectAsStateWithLifecycle()
    val leaderboardState by leaderboardVm.uiState.collectAsStateWithLifecycle()
    val blockerState by blockerVm.uiState.collectAsStateWithLifecycle()
    val conservatoryState by conservatoryVm.uiState.collectAsStateWithLifecycle()
    val accountState by accountVm.uiState.collectAsStateWithLifecycle()
    val incomingDeepLink by deepLinkFlow.collectAsStateWithLifecycle()

    var showAuthModal by remember { mutableStateOf(false) }

    LaunchedEffect(incomingDeepLink) {
        incomingDeepLink?.let { uri ->
            accountVm.handleAuthCallback(uri)
            onConsumeDeepLink()
        }
    }

    LaunchedEffect(accountState.openModalFromDeepLink) {
        if (accountState.openModalFromDeepLink) {
            showAuthModal = true
            accountVm.consumeDeepLinkModalTrigger()
        }
    }

    val glass = LocalLyserGlassColors.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    AnimatedBotanicalBackdrop(isFocusActive = focusState.timerState.isRunning) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = glass.glassElevated,
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            navItems.forEach { item ->
                                val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.label,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = glass.accentPrimary,
                                        selectedTextColor = glass.accentPrimary,
                                        indicatorColor = glass.accentPrimary.copy(alpha = 0.16f),
                                        unselectedIconColor = glass.textSecondary,
                                        unselectedTextColor = glass.textSecondary
                                    ),
                                    modifier = Modifier.testTag("nav_${item.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(containerColor = glass.glassElevated) {
                            navItems.forEach { item ->
                                val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label) },
                                    modifier = Modifier.testTag("nav_${item.route}")
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = NavDestinationItem.Focus.route,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(NavDestinationItem.Focus.route) {
                            FocusScreen(
                                uiState = focusState,
                                viewModel = focusVm,
                                onOpenBlocker = { navigateTo(NavDestinationItem.Blocker.route) },
                                onOpenShop = { navigateTo(NavDestinationItem.Conservatory.route) },
                                onOpenAccount = { showAuthModal = true }
                            )
                        }
                        composable(NavDestinationItem.Garden.route) {
                            GardenAnalyticsScreen(
                                uiState = analyticsState,
                                viewModel = analyticsVm
                            )
                        }
                        composable(NavDestinationItem.Groups.route) {
                            StudyGroupsScreen(
                                uiState = groupsState,
                                viewModel = groupsVm,
                                onOpenAuthModal = { showAuthModal = true }
                            )
                        }
                        composable(NavDestinationItem.Leaderboard.route) {
                            LeaderboardScreen(
                                uiState = leaderboardState,
                                viewModel = leaderboardVm,
                                onOpenAuthModal = { showAuthModal = true }
                            )
                        }
                        composable(NavDestinationItem.Blocker.route) {
                            BlockerScreen(
                                uiState = blockerState,
                                viewModel = blockerVm
                            )
                        }
                        composable(NavDestinationItem.Conservatory.route) {
                            ConservatoryScreen(
                                uiState = conservatoryState,
                                viewModel = conservatoryVm,
                                onOpenAuthModal = { showAuthModal = true }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAuthModal) {
        AccountAuthModal(
            uiState = accountState,
            viewModel = accountVm,
            onDismiss = {
                accountVm.clearMessage()
                showAuthModal = false
            }
        )
    }

    pendingAppUpdate?.let { update ->
        AlertDialog(
            onDismissRequest = { pendingAppUpdate = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = "App update available",
                    tint = glass.accentPrimary
                )
            },
            title = {
                Text(
                    text = "Update Available (v${update.latestVersion})",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "You are currently running LyserFocii v${update.currentVersion}. A newer release (v${update.latestVersion}) is available on GitHub.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (!update.releaseNotes.isNullOrBlank()) {
                        Text(
                            text = update.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.textSecondary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(update.releaseUrl))
                            context.startActivity(intent)
                        }
                        pendingAppUpdate = null
                    },
                    modifier = Modifier.testTag("update_now_button")
                ) {
                    Text("Update on GitHub")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingAppUpdate = null },
                    modifier = Modifier.testTag("update_later_button")
                ) {
                    Text("Later")
                }
            }
        )
    }

    focusState.timerState.blockedAppAlert?.let { alert ->
        val canExitEarly = focusState.timerState.canExitEarly
        AlertDialog(
            onDismissRequest = { focusVm.dismissBlockedAppAlert() },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = "Blocked app intercepted",
                    tint = glass.witherCoral
                )
            },
            title = {
                Text(
                    text = "${alert.appLabel} is Blocked",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (canExitEarly) {
                        "LyserFocii automatically exited ${alert.appLabel} to protect your focus session. You can only open blocked apps after ending this session."
                    } else {
                        "LyserFocii automatically exited ${alert.appLabel}. Strict Session is locked on for Deep Work, so you cannot exit early or open blocked apps until the timer completes."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = { focusVm.dismissBlockedAppAlert() },
                    modifier = Modifier.testTag("blocked_alert_stay_focused_button")
                ) {
                    Text("Stay Focused")
                }
            },
            dismissButton = if (canExitEarly) {
                {
                    TextButton(
                        onClick = {
                            focusVm.dismissBlockedAppAlert()
                            focusVm.abandonSession()
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = glass.witherCoral),
                        modifier = Modifier.testTag("blocked_alert_end_session_button")
                    ) {
                        Text("End Session & Unlock")
                    }
                }
            } else {
                null
            }
        )
    }
}
