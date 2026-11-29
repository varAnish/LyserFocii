package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.blocker.InstalledAppsHelper
import com.example.ui.components.GlassCard
import com.example.ui.components.LyserGlassSwitch
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LocalLyserGlassColors
import com.example.ui.viewmodel.BlockerUiState
import com.example.ui.viewmodel.BlockerViewModel

@Composable
fun BlockerScreen(
    uiState: BlockerUiState,
    viewModel: BlockerViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val glass = LocalLyserGlassColors.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshState(context)
    }

    // Re-check system settings permissions whenever user returns from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshState(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader(
                    title = "Focus Shield & Blocker",
                    subtitle = "Usage Access + Overlay enforcement during active sessions",
                    trailing = {
                        IconButton(
                            onClick = { viewModel.refreshState(context) },
                            modifier = Modifier.testTag("refresh_apps_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh installed apps",
                                tint = glass.accentPrimary
                            )
                        }
                    }
                )
            }

            // Strict Blocking Master Toggle
            item {
                GlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = "Strict Shield",
                                tint = glass.accentPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Strict Overlay Shield",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = glass.textPrimary
                                )
                                Text(
                                    text = "Strictly blocks blacklisted apps under a full-screen Focus Shield the entire time they stay open.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = glass.textSecondary
                                )
                            }
                        }
                        LyserGlassSwitch(
                            checked = uiState.strictBlockingEnabled,
                            onCheckedChange = { viewModel.toggleStrictBlocking(it) },
                            checkedIcon = Icons.Rounded.Shield,
                            uncheckedIcon = Icons.Rounded.Close,
                            modifier = Modifier.testTag("strict_blocking_switch")
                        )
                    }
                }
            }

            // System Permissions Checklist
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Required Android Permissions",
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    PermissionRow(
                        icon = Icons.Rounded.QueryStats,
                        title = "Usage Access",
                        description = "Detects when a blacklisted app opens during a session.",
                        granted = uiState.hasUsageStatsPermission,
                        buttonTag = "grant_usage_access_button",
                        onGrant = { InstalledAppsHelper.openUsageAccessSettings(context) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    PermissionRow(
                        icon = Icons.Rounded.Layers,
                        title = "Display Over Other Apps",
                        description = "Renders the glass Focus Shield over blocked apps.",
                        granted = uiState.hasOverlayPermission,
                        buttonTag = "grant_overlay_button",
                        onGrant = { InstalledAppsHelper.openOverlaySettings(context) }
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Spacer(modifier = Modifier.height(10.dp))
                        PermissionRow(
                            icon = Icons.Rounded.NotificationsActive,
                            title = "Session Notifications",
                            description = "Keeps your live countdown visible in the status bar.",
                            granted = uiState.hasNotificationPermission,
                            buttonTag = "grant_notifications_button",
                            onGrant = {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        )
                    }
                }
            }

            // Quick Social Block + Search
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = { viewModel.updateSearchQuery(it) },
                        placeholder = { Text("Search installed apps...") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search apps"
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("app_search_input")
                    )

                    OutlinedButton(
                        onClick = { viewModel.blockSocialQuickPreset() },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("quick_block_social_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = "Quick block social apps",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Social")
                    }
                }
            }

            // Installed Apps List
            if (uiState.filteredApps.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (uiState.isLoadingApps) {
                                "Scanning installed launchable apps..."
                            } else {
                                "No matching apps found on this device."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textSecondary
                        )
                    }
                }
            } else {
                items(
                    items = uiState.filteredApps,
                    key = { it.packageName }
                ) { app ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.appLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = glass.textPrimary
                                )
                                Text(
                                    text = buildString {
                                        append(app.category)
                                        if (app.blockAttemptsCount > 0) {
                                            append(" • ${app.blockAttemptsCount} blocked")
                                        }
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (app.isBlocked) glass.accentPrimary else glass.textSecondary
                                )
                            }
                            LyserGlassSwitch(
                                checked = app.isBlocked,
                                onCheckedChange = { checked ->
                                    viewModel.toggleAppBlocked(app.packageName, checked)
                                },
                                checkedIcon = Icons.Rounded.Lock,
                                uncheckedIcon = Icons.Rounded.LockOpen,
                                modifier = Modifier.testTag("block_switch_${app.packageName}")
                            )
                        }
                    }
                }
            }

            item {
                com.example.ui.components.DevelopedByFooter()
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PermissionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    buttonTag: String,
    onGrant: () -> Unit
) {
    val glass = LocalLyserGlassColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
                contentDescription = title,
                tint = if (granted) glass.accentPrimary else glass.coinGold,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = glass.textPrimary
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = glass.textSecondary
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (granted) {
            Text(
                text = "Active",
                style = MaterialTheme.typography.labelMedium,
                color = glass.accentPrimary
            )
        } else {
            Button(
                onClick = onGrant,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = glass.accentPrimary),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.testTag(buttonTag)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = "Grant permission",
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Grant", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
