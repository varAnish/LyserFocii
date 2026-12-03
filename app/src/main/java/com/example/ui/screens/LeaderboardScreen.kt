package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BotanicalCatalog
import com.example.data.remote.HallOfFameWinnerDto
import com.example.data.remote.SUPABASE_SETUP_SQL
import com.example.ui.components.DevelopedByFooter
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPill
import com.example.ui.components.PublicScholarProfileDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.UserAvatar
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLyserGlassColors
import com.example.ui.viewmodel.LeaderboardUiState
import com.example.ui.viewmodel.LeaderboardViewModel
import com.example.ui.viewmodel.RankedScholar

@Composable
fun LeaderboardScreen(
    uiState: LeaderboardUiState,
    viewModel: LeaderboardViewModel,
    onOpenAuthModal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val glass = LocalLyserGlassColors.current
    var showSqlDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Current 3-Month, 1 = 3-Month Champions Archive

    LaunchedEffect(uiState.preferences.supabaseUserId, uiState.preferences.supabaseAccessToken) {
        viewModel.refreshLeaderboard()
    }

    val topThree = remember(uiState.rankedScholars) {
        uiState.rankedScholars.take(3)
    }
    val archivedSeasons = remember(uiState.hallOfFameWinners) {
        uiState.hallOfFameWinners
            .groupBy { it.seasonId to it.seasonLabel.ifBlank { it.seasonId } }
            .entries
            .sortedByDescending { it.key.first }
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
                    title = "Leaderboard",
                    subtitle = "${uiState.seasonLabel} • Resets in ${uiState.daysRemainingInSeason}d",
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { viewModel.refreshLeaderboard() },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("refresh_leaderboard_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Refresh leaderboard",
                                    tint = glass.accentPrimary
                                )
                            }
                            UserAvatar(
                                username = uiState.preferences.username,
                                avatarPath = uiState.preferences.avatarPath,
                                avatarBase64 = uiState.preferences.avatarBase64,
                                frameId = uiState.preferences.activeFrameId,
                                size = 38.dp,
                                onClick = onOpenAuthModal,
                                modifier = Modifier.testTag("leaderboard_avatar_button")
                            )
                        }
                    }
                )
            }

            // Segmented Switch: Current 3-Month Standings vs 3-Month Champions Space
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassPill(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("leaderboard_tab_current")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = if (selectedTab == 0) glass.accentPrimary else glass.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Current 3-Month",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selectedTab == 0) glass.accentPrimary else glass.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    GlassPill(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("leaderboard_tab_champions")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MilitaryTech,
                                contentDescription = null,
                                tint = if (selectedTab == 1) glass.coinGold else glass.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Top-3 Archive",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selectedTab == 1) glass.coinGold else glass.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (uiState.isRefreshing) {
                item {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape),
                        color = glass.accentPrimary,
                        trackColor = glass.glassSurface
                    )
                }
            }

            if (selectedTab == 0) {
                // Current Scholar Summary Card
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
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(glass.coinGold.copy(alpha = 0.16f))
                                        .border(1.dp, glass.coinGold.copy(alpha = 0.45f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EmojiEvents,
                                        contentDescription = "Your rank",
                                        tint = glass.coinGold,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = uiState.currentUserRank?.let { "Your Rank: #$it" } ?: "Your Rank",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = glass.textPrimary
                                    )
                                    Text(
                                        text = "${formatStudyTime(uiState.currentUserMinutes)} this quarter",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = glass.textSecondary
                                    )
                                }
                            }
                            if (!uiState.preferences.isLoggedIn || uiState.preferences.supabaseAccessToken.isNullOrBlank()) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = onOpenAuthModal,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.testTag("leaderboard_signin_button")
                                ) {
                                    Text("Sync Cloud")
                                }
                            }
                        }
                    }
                }

                if (!uiState.statusMessage.isNullOrBlank()) {
                    item {
                        Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                            Text(
                                text = uiState.statusMessage,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (uiState.isError) glass.witherCoral else glass.textSecondary
                            )
                            if (uiState.needsSqlSetup && uiState.preferences.isOwner) {
                                TextButton(onClick = { showSqlDialog = true }) {
                                    Text("Open & Copy Required Supabase SQL")
                                }
                            }
                        }
                    }
                }

                // Podium Card for Top 3 Scholars
                if (topThree.isNotEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WorkspacePremium,
                                    contentDescription = "Top scholars podium",
                                    tint = glass.coinGold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Top 3 This Quarter (${uiState.seasonId})",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = glass.textPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            val orderedPodium = if (topThree.size >= 3) {
                                listOf(topThree[1], topThree[0], topThree[2])
                            } else {
                                topThree
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                orderedPodium.forEach { scholar ->
                                    PodiumSlot(
                                        scholar = scholar,
                                        onClick = { viewModel.openScholarProfile(scholar) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Full Ranked List
                item {
                    Text(
                        text = "Quarter Rankings (${uiState.rankedScholars.size}) • Tap for stream",
                        style = MaterialTheme.typography.titleSmall,
                        color = glass.textSecondary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }

                items(items = uiState.rankedScholars, key = { it.userId }) { scholar ->
                    ScholarRankRow(
                        scholar = scholar,
                        onClick = { viewModel.openScholarProfile(scholar) }
                    )
                }
            } else {
                // Separate 3-Month Champions Space (Records ONLY the Top 3 winners' usernames of each 3-month cycle)
                item {
                    GlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MilitaryTech,
                                contentDescription = "Quarterly Champions",
                                tint = glass.coinGold,
                                modifier = Modifier.size(24.dp)
                            )
                            Column {
                                Text(
                                    text = "3-Month Hall of Champions",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = glass.textPrimary
                                )
                                Text(
                                    text = "Only the Top 3 winners' usernames are permanently recorded when the leaderboard resets every 3 months.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = glass.textSecondary
                                )
                            }
                        }
                    }
                }

                if (!uiState.hallOfFameMessage.isNullOrBlank()) {
                    item {
                        Text(
                            text = uiState.hallOfFameMessage,
                            style = MaterialTheme.typography.labelMedium,
                            color = glass.textSecondary,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }

                if (archivedSeasons.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = "No completed seasons yet",
                                    tint = glass.coinGold,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "First 3-Month Season In Progress",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = glass.textPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${uiState.seasonLabel} concludes in ${uiState.daysRemainingInSeason} days. The top 3 usernames will be enshrined here automatically.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = glass.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = archivedSeasons,
                        key = { it.key.first }
                    ) { (seasonPair, seasonWinners) ->
                        SeasonChampionsCard(
                            seasonLabel = seasonPair.second,
                            winners = seasonWinners.sortedBy { it.rank }.take(3)
                        )
                    }
                }
            }

            item {
                DevelopedByFooter()
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showSqlDialog) {
        AlertDialog(
            onDismissRequest = { showSqlDialog = false },
            title = { Text("Supabase Leaderboard & Study Groups SQL") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = "Run this idempotent script in your Supabase SQL Editor to enable total_focus_minutes and the get_study_leaderboard RPC.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = SUPABASE_SETUP_SQL,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("LyserFocii SQL", SUPABASE_SETUP_SQL))
                        Toast.makeText(context, "SQL copied to clipboard", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy SQL",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy SQL")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSqlDialog = false }) { Text("Close") }
            }
        )
    }

    uiState.selectedScholarFallbackName?.let { fallbackName ->
        PublicScholarProfileDialog(
            profile = uiState.selectedScholarProfile,
            isLoading = uiState.isProfileLoading,
            fallbackUsername = fallbackName,
            onDismiss = { viewModel.dismissScholarProfile() }
        )
    }
}

@Composable
private fun PodiumSlot(
    scholar: RankedScholar,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLyserGlassColors.current
    val medalColor = rankMedalColor(scholar.rank, glass.accentPrimary)
    val isFirst = scholar.rank == 1

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .background(
                if (scholar.isCurrentUser) {
                    glass.accentPrimary.copy(alpha = if (glass.isDark) 0.20f else 0.12f)
                } else {
                    glass.glassSurface.copy(alpha = 0.55f)
                }
            )
            .border(
                width = if (isFirst) 1.5.dp else 1.dp,
                color = medalColor.copy(alpha = if (isFirst) 0.75f else 0.40f),
                shape = RoundedCornerShape(18.dp)
            )
            .padding(horizontal = 8.dp, vertical = if (isFirst) 14.dp else 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = medalColor.copy(alpha = 0.20f),
            border = BorderStroke(1.dp, medalColor.copy(alpha = 0.6f))
        ) {
            Text(
                text = "#${scholar.rank}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = medalColor,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        UserAvatar(
            username = scholar.username,
            avatarPath = scholar.avatarPath,
            avatarBase64 = scholar.avatarData,
            frameId = scholar.activeFrameId,
            size = if (isFirst) 52.dp else 42.dp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = scholar.username,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = glass.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = formatStudyTime(scholar.totalFocusMinutes),
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold
            ),
            color = medalColor,
            maxLines = 1
        )
    }
}

@Composable
private fun ScholarRankRow(
    scholar: RankedScholar,
    onClick: () -> Unit
) {
    val glass = LocalLyserGlassColors.current
    val medalColor = rankMedalColor(scholar.rank, glass.textSecondary)
    val speciesName = remember(scholar.activeSpeciesId) {
        BotanicalCatalog.species.firstOrNull { it.id == scholar.activeSpeciesId }?.name ?: "Emerald Oak"
    }

    GlassCard(
        elevated = scholar.isCurrentUser,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("leaderboard_row_${scholar.rank}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (scholar.rank <= 3) medalColor.copy(alpha = 0.18f)
                            else glass.glassSurface.copy(alpha = 0.65f)
                        )
                        .border(
                            1.dp,
                            if (scholar.rank <= 3) medalColor.copy(alpha = 0.55f) else glass.glassBorderEnd,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${scholar.rank}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (scholar.rank <= 3) medalColor else glass.textPrimary
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                UserAvatar(
                    username = scholar.username,
                    avatarPath = scholar.avatarPath,
                    avatarBase64 = scholar.avatarData,
                    frameId = scholar.activeFrameId,
                    size = 40.dp
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = scholar.username,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = glass.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (scholar.isCurrentUser) {
                            Surface(
                                shape = CircleShape,
                                color = glass.accentPrimary.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, glass.accentPrimary.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "You",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = glass.accentPrimary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Eco,
                            contentDescription = "Active plant species",
                            tint = glass.accentSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = speciesName,
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (scholar.currentStreakDays > 0) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Streak days",
                                tint = Color(0xFFF97316),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${scholar.currentStreakDays}d",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFF97316)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = CircleShape,
                color = glass.accentPrimary.copy(alpha = if (glass.isDark) 0.22f else 0.14f),
                border = BorderStroke(1.dp, glass.accentPrimary.copy(alpha = 0.38f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccessTime,
                        contentDescription = "Study time",
                        tint = glass.accentPrimary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = formatStudyTime(scholar.totalFocusMinutes),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = glass.accentPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun SeasonChampionsCard(
    seasonLabel: String,
    winners: List<HallOfFameWinnerDto>
) {
    val glass = LocalLyserGlassColors.current
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("season_champions_$seasonLabel")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = seasonLabel,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = glass.textPrimary
            )
            Surface(
                shape = CircleShape,
                color = glass.coinGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, glass.coinGold.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "Top 3",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = glass.coinGold,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            winners.forEach { winner ->
                val medalColor = rankMedalColor(winner.rank, glass.accentPrimary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(medalColor.copy(alpha = 0.10f))
                        .border(1.dp, medalColor.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(medalColor.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "#${winner.rank}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = medalColor
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = winner.username,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = glass.textPrimary
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = "Winner rank ${winner.rank}",
                        tint = medalColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private fun rankMedalColor(rank: Int, fallback: Color): Color = when (rank) {
    1 -> Color(0xFFF59E0B) // Gold
    2 -> Color(0xFF94A3B8) // Silver
    3 -> Color(0xFFD97706) // Bronze
    else -> fallback
}

internal fun formatStudyTime(totalMinutes: Int): String {
    val safeMin = totalMinutes.coerceAtLeast(0)
    val hours = safeMin / 60
    val mins = safeMin % 60
    return if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
}
