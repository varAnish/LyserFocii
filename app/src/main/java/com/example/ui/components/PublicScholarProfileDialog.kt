package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.BotanicalCatalog
import com.example.data.remote.PublicUserProfileDto
import com.example.ui.screens.formatStudyTime
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLyserGlassColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PublicScholarProfileDialog(
    profile: PublicUserProfileDto?,
    isLoading: Boolean,
    fallbackUsername: String,
    onDismiss: () -> Unit
) {
    val glass = LocalLyserGlassColors.current
    val resolvedName = profile?.username?.takeIf { it.isNotBlank() } ?: fallbackUsername
    val speciesName = BotanicalCatalog.findSpecies(profile?.activeSpeciesId ?: "emerald_oak").name
    val streamItems = profile?.recentFocusStream
        ?.split("•")
        ?.map { it.trim() }
        ?.filter { it.isNotBlank() }
        .orEmpty()

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(
            elevated = true,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("public_scholar_profile_dialog"),
            contentPadding = PaddingValues(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                UserAvatar(
                    username = resolvedName,
                    avatarPath = null,
                    avatarBase64 = profile?.avatarData,
                    frameId = profile?.activeFrameId ?: "none",
                    size = 82.dp
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = resolvedName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = glass.textPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Surface(
                    shape = CircleShape,
                    color = glass.accentPrimary.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, glass.accentPrimary.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Eco,
                            contentDescription = null,
                            tint = glass.accentPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = speciesName,
                            style = MaterialTheme.typography.labelMedium,
                            color = glass.accentPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (isLoading && profile == null) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 2.5.dp,
                        color = glass.accentPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ScholarStatTile(
                            icon = Icons.Rounded.LocalFireDepartment,
                            tint = Color(0xFFF97316),
                            value = "${profile?.currentStreakDays ?: 0}d",
                            label = "Streak",
                            modifier = Modifier.weight(1f)
                        )
                        ScholarStatTile(
                            icon = Icons.Rounded.EmojiEvents,
                            tint = glass.coinGold,
                            value = "${profile?.longestStreakDays ?: 0}d",
                            label = "Best",
                            modifier = Modifier.weight(1f)
                        )
                        ScholarStatTile(
                            icon = Icons.Rounded.AccessTime,
                            tint = glass.accentPrimary,
                            value = formatStudyTime(profile?.totalFocusMinutes ?: 0),
                            label = "Total",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Focus stream",
                                tint = glass.accentPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Recent Focus Stream",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = glass.textPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        if (streamItems.isEmpty()) {
                            Text(
                                text = "No recent focus stream synced yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textSecondary
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                streamItems.forEach { entry ->
                                    Surface(
                                        shape = CircleShape,
                                        color = glass.accentPrimary.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, glass.accentPrimary.copy(alpha = 0.35f))
                                    ) {
                                        Text(
                                            text = entry,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = glass.textPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("close_public_profile_dialog")
                ) {
                    Text("Close")
                }
            }
        }
    }
}

@Composable
private fun ScholarStatTile(
    icon: ImageVector,
    tint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val glass = LocalLyserGlassColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = glass.textPrimary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = glass.textSecondary
            )
        }
    }
}
