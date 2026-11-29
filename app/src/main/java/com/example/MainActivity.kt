package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.GlassThemeId
import com.example.ui.components.AccountAuthModal
import com.example.ui.components.AnimatedBotanicalBackdrop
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
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as LyserFociiApp).container

        setContent {
            val prefs by container.repository.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = com.example.data.local.AppPreferences()
            )
            LyserFociiTheme(
                themeMode = prefs.themeMode,
                glassThemeId = GlassThemeId.fromId(prefs.activeGlassThemeId)
            ) {
                LyserFociiRoot(container = container)
            }
        }
    }
}

@Composable
private fun LyserFociiRoot(container: AppContainer) {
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

    LaunchedEffect(Unit) {
        blockerVm.refreshState(context)
    }

    val focusState by focusVm.uiState.collectAsStateWithLifecycle()
    val analyticsState by analyticsVm.uiState.collectAsStateWithLifecycle()
    val groupsState by groupsVm.uiState.collectAsStateWithLifecycle()
    val leaderboardState by leaderboardVm.uiState.collectAsStateWithLifecycle()
    val blockerState by blockerVm.uiState.collectAsStateWithLifecycle()
    val conservatoryState by conservatoryVm.uiState.collectAsStateWithLifecycle()
    val accountState by accountVm.uiState.collectAsStateWithLifecycle()

    var showAuthModal by remember { mutableStateOf(false) }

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
}
