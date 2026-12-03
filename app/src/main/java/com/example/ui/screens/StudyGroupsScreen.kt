package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.remote.SUPABASE_SETUP_SQL
import com.example.ui.components.CoinBadge
import com.example.ui.components.GiftCoinsDialog
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPill
import com.example.ui.components.PublicScholarProfileDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.UserAvatar
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLyserGlassColors
import com.example.ui.viewmodel.StudyGroupsUiState
import com.example.ui.viewmodel.StudyGroupsViewModel

@Composable
fun StudyGroupsScreen(
    uiState: StudyGroupsUiState,
    viewModel: StudyGroupsViewModel,
    onOpenAuthModal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val glass = LocalLyserGlassColors.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var showGiftDialog by remember { mutableStateOf(false) }
    var showSqlDialog by remember { mutableStateOf(false) }
    var addMemberTargetGroup by remember { mutableStateOf<Pair<String, String>?>(null) }

    LaunchedEffect(uiState.preferences.supabaseUserId) {
        if (!uiState.preferences.supabaseAccessToken.isNullOrBlank()) {
            viewModel.refreshGroups()
        }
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
                    title = "Study Groups",
                    subtitle = "Focus circles curated by the LyserFocii owner",
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { viewModel.refreshGroups() },
                                modifier = Modifier.testTag("refresh_groups_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Refresh study groups",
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
                                modifier = Modifier.testTag("groups_avatar_button")
                            )
                        }
                    }
                )
            }

            // Owner Creation Banner OR Regular User Notice
            item {
                GlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                    if (uiState.isOwner) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.Shield,
                                            contentDescription = "Owner badge",
                                            tint = glass.coinGold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Developer Owner Access",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = glass.coinGold
                                        )
                                    }
                                    CoinBadge(
                                        coins = uiState.preferences.coinBalance,
                                        isInfinite = true
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Signed in as ${uiState.preferences.username ?: "Anish"} (Developer Owner). You have infinite coins, can gift coins, and manage study groups.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = glass.textSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { showCreateDialog = true },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = glass.accentPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("owner_create_group_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Create study group"
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create Study Group")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showGiftDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("owner_gift_coins_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CardGiftcard,
                                    contentDescription = "Gift coins",
                                    tint = glass.coinGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Gift Coins", color = glass.coinGold)
                            }
                            OutlinedButton(
                                onClick = { showSqlDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("owner_view_sql_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Code,
                                    contentDescription = "View SQL RLS",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("SQL RLS")
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (uiState.preferences.isLoggedIn) {
                                        "Assigned Study Circles"
                                    } else {
                                        "Sign In to View Study Groups"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = glass.textPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Study groups and membership are managed exclusively by the developer owner. Tap any member to view their streak and focus stream.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = glass.textSecondary
                                )
                            }
                            if (!uiState.preferences.isLoggedIn) {
                                Spacer(modifier = Modifier.width(10.dp))
                                Button(
                                    onClick = onOpenAuthModal,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.testTag("groups_signin_prompt_button")
                                ) {
                                    Text("Sign In")
                                }
                            }
                        }
                    }
                }
            }

            if (uiState.statusMessage != null) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                        Text(
                            text = uiState.statusMessage,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (uiState.isError) glass.witherCoral else glass.accentPrimary
                        )
                        if (uiState.isError && uiState.isOwner &&
                            (uiState.statusMessage.contains("404") || uiState.statusMessage.contains("SQL", ignoreCase = true))
                        ) {
                            TextButton(onClick = { showSqlDialog = true }) {
                                Text("Open & Copy Required Supabase SQL")
                            }
                        }
                    }
                }
            }

            if (uiState.groups.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = "No study groups",
                                tint = glass.accentPrimary,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No Study Groups Yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = glass.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (uiState.isOwner) {
                                    "Tap \"Create Study Group\" above to launch the first study circle."
                                } else {
                                    "Tap Refresh after the owner publishes study groups, or sign in with your verified email."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = glass.textSecondary
                            )
                        }
                    }
                }
            } else {
                items(items = uiState.groups, key = { it.id }) { group ->
                    val members = uiState.membersByGroup[group.id].orEmpty()
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Surface(
                                    shape = CircleShape,
                                    color = glass.accentPrimary.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, glass.accentPrimary.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = group.subjectTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = glass.accentPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = group.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = glass.textPrimary
                                )
                            }
                            if (uiState.isOwner) {
                                IconButton(
                                    onClick = { viewModel.deleteGroup(group.id) },
                                    modifier = Modifier.testTag("delete_group_${group.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete study group",
                                        tint = glass.witherCoral
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = group.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textSecondary
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        if (members.isNotEmpty()) {
                            Text(
                                text = "Assigned Scholars (${members.size}) • Tap to inspect stream",
                                style = MaterialTheme.typography.labelMedium,
                                color = glass.textSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            members.forEach { member ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.openMemberProfile(member.userId, member.username)
                                        }
                                        .padding(vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        UserAvatar(
                                            username = member.username,
                                            avatarPath = null,
                                            avatarBase64 = member.avatarData,
                                            size = 30.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = member.username,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = glass.textPrimary
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "${member.focusMinutes}m focused",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = glass.accentPrimary
                                        )
                                        if (uiState.isOwner) {
                                            IconButton(
                                                onClick = {
                                                    viewModel.removeMemberFromGroup(
                                                        groupId = group.id,
                                                        userId = member.userId,
                                                        username = member.username
                                                    )
                                                },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("remove_member_${group.id}_${member.userId}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PersonRemove,
                                                    contentDescription = "Remove ${member.username} from group",
                                                    tint = glass.witherCoral,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val hostUsername = group.ownerUsername.trim().takeIf { it.isNotEmpty() }
                                ?: members.firstOrNull { it.userId == group.createdBy }?.username
                                ?: "Anish"
                            Text(
                                text = "Host: $hostUsername",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.textSecondary
                            )
                            if (uiState.isOwner) {
                                Button(
                                    onClick = { addMemberTargetGroup = group.id to group.name },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("add_member_group_${group.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PersonAdd,
                                        contentDescription = "Add user to group",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add User")
                                }
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = if (group.isJoined) {
                                        glass.accentPrimary.copy(alpha = 0.16f)
                                    } else {
                                        glass.glassSurface.copy(alpha = 0.6f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (group.isJoined) {
                                            glass.accentPrimary.copy(alpha = 0.45f)
                                        } else {
                                            glass.glassBorderEnd
                                        }
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (!group.isJoined) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = null,
                                                tint = glass.textSecondary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                        Text(
                                            text = if (group.isJoined) "Member" else "Owner Managed",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (group.isJoined) glass.accentPrimary else glass.textSecondary
                                        )
                                    }
                                }
                            }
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

    if (showCreateDialog && uiState.isOwner) {
        var name by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        val subjectOptions = listOf("Multiple Subjects", "Coding", "Math", "Reading")
        var selectedSubject by remember { mutableStateOf(subjectOptions.first()) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create Study Group (Owner)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Group Name") },
                        singleLine = true,
                        modifier = Modifier.testTag("create_group_name_input")
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description / Focus Goal") },
                        modifier = Modifier.testTag("create_group_desc_input")
                    )
                    Text("Subject Tag", style = MaterialTheme.typography.labelLarge)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        subjectOptions.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                pair.forEach { subj ->
                                    GlassPill(
                                        selected = selectedSubject == subj,
                                        onClick = { selectedSubject = subj },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(subj, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.createGroup(name, description, selectedSubject)
                        showCreateDialog = false
                    },
                    modifier = Modifier.testTag("confirm_create_group_button")
                ) {
                    Text("Publish Group")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showGiftDialog && uiState.isOwner) {
        val suggested = uiState.membersByGroup.values
            .flatten()
            .map { it.username }
            .filter { it.isNotBlank() && !it.equals(uiState.preferences.username, ignoreCase = true) }
        GiftCoinsDialog(
            suggestedUsernames = suggested,
            onSendGift = { recipient, amount, note ->
                viewModel.giftCoins(recipient, amount, note)
            },
            onDismiss = { showGiftDialog = false }
        )
    }

    if (showSqlDialog) {
        AlertDialog(
            onDismissRequest = { showSqlDialog = false },
            title = { Text("Supabase Study Groups & Owner SQL") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = "Paste and run this idempotent script in your Supabase SQL Editor. It creates study_groups, coin_gifts, owner RLS, and reloads the schema.",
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

    addMemberTargetGroup?.let { (groupId, groupName) ->
        var identifier by remember(groupId) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { addMemberTargetGroup = null },
            title = { Text("Add Scholar to $groupName") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter the scholar's exact username or verified email. Only the owner can add or remove members.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = identifier,
                        onValueChange = { identifier = it },
                        label = { Text("Username or Email") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owner_add_member_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addMemberToGroup(groupId, identifier)
                        addMemberTargetGroup = null
                    },
                    enabled = identifier.isNotBlank(),
                    modifier = Modifier.testTag("confirm_add_member_button")
                ) {
                    Text("Add to Group")
                }
            },
            dismissButton = {
                TextButton(onClick = { addMemberTargetGroup = null }) { Text("Cancel") }
            }
        )
    }

    uiState.selectedMemberFallbackName?.let { fallbackName ->
        PublicScholarProfileDialog(
            profile = uiState.selectedMemberProfile,
            isLoading = uiState.isProfileLoading,
            fallbackUsername = fallbackName,
            onDismiss = { viewModel.dismissMemberProfile() }
        )
    }
}
