package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BotanicalCatalog
import com.example.data.model.GlassThemeId
import com.example.data.model.SoundscapeId
import com.example.data.remote.SUPABASE_SETUP_SQL
import com.example.ui.components.CoinBadge
import com.example.ui.components.DevelopedByFooter
import com.example.ui.components.GardenPlantThumbnail
import com.example.ui.components.GiftCoinsDialog
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPill
import com.example.ui.components.LyserSegmentedToggle
import com.example.ui.components.SectionHeader
import com.example.ui.components.UserAvatar
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLyserGlassColors
import com.example.ui.viewmodel.ConservatoryUiState
import com.example.ui.viewmodel.ConservatoryViewModel

private enum class ShopCategory(val label: String) {
    ALL("All Items"),
    SPECIES("Species (${BotanicalCatalog.species.size})"),
    THEMES("Themes (${GlassThemeId.entries.size})"),
    SOUNDS("Sounds (${SoundscapeId.entries.count { it.priceCoins > 0 }})")
}

@Composable
fun ConservatoryScreen(
    uiState: ConservatoryUiState,
    viewModel: ConservatoryViewModel,
    onOpenAuthModal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val glass = LocalLyserGlassColors.current
    var showSqlDialog by remember { mutableStateOf(false) }
    var showGiftDialog by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf(ShopCategory.ALL) }
    val isOwner = uiState.preferences.isOwner

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionHeader(
                title = "Conservatory & Sync",
                subtitle = "Unlock botanical rewards, glass themes & Supabase sync",
                trailing = {
                    CoinBadge(
                        coins = uiState.preferences.coinBalance,
                        isInfinite = isOwner
                    )
                }
            )

            // Hero Conservatory Banner
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(0.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_conservatory_hero),
                        contentDescription = "LyserFocii Botanical Conservatory",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .background(glass.backgroundBase.copy(alpha = 0.72f))
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "Botanical Conservatory",
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.textPrimary
                        )
                        Text(
                            text = if (isOwner) {
                                "Owner Privilege Active • Infinite coins & direct user gifting unlocked."
                            } else {
                                "Earn 2 focus coins per minute to unlock rare flora, soundscapes, and glass tints."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textSecondary
                        )
                    }
                }
            }

            // Owner Infinite Coins & Gift Action Card
            if (isOwner) {
                GlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.AllInclusive,
                                    contentDescription = "Infinite coins",
                                    tint = glass.coinGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Owner Vault • Infinite Coins",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = glass.coinGold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Unlock any item freely or gift focus coins to scholars.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = glass.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = { showGiftDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = glass.coinGold),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("conservatory_gift_coins_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CardGiftcard,
                                contentDescription = "Gift coins",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Gift")
                        }
                    }
                }
            }

            // Adaptive Light / Dark / System Segmented Toggle
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = "Glass Appearance",
                        tint = glass.accentPrimary
                    )
                    Text(
                        text = "Adaptive Glass Appearance",
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.textPrimary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                LyserSegmentedToggle(
                    options = listOf("SYSTEM", "LIGHT", "DARK"),
                    selectedOption = uiState.preferences.themeMode,
                    onSelect = { viewModel.setThemeMode(it) },
                    labelProvider = { mode ->
                        when (mode) {
                            "LIGHT" -> "Light"
                            "DARK" -> "Dark"
                            else -> "Auto"
                        }
                    },
                    iconProvider = { mode ->
                        when (mode) {
                            "LIGHT" -> Icons.Rounded.LightMode
                            "DARK" -> Icons.Rounded.DarkMode
                            else -> Icons.Rounded.AutoAwesome
                        }
                    },
                    tagProvider = { mode -> "theme_mode_${mode.lowercase()}" }
                )
            }

            // Shop Category Filter Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShopCategory.entries.forEach { cat ->
                    val selected = selectedCategory == cat
                    GlassPill(
                        selected = selected,
                        onClick = { selectedCategory = cat },
                        modifier = Modifier.testTag("shop_category_${cat.name.lowercase()}")
                    ) {
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) glass.accentPrimary else glass.textSecondary
                        )
                    }
                }
            }

            // Botanical Species Shop
            if (selectedCategory == ShopCategory.ALL || selectedCategory == ShopCategory.SPECIES) {
                SectionHeader(title = "Plant Species", subtitle = "12 distinct botanical companions")
                BotanicalCatalog.species.forEach { sp ->
                    val unlocked = sp.id in uiState.unlockedSpeciesIds
                    val equipped = uiState.preferences.activeSpeciesId == sp.id
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GardenPlantThumbnail(
                                speciesId = sp.id,
                                isWithered = false,
                                modifier = Modifier.size(62.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sp.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = glass.textPrimary
                                )
                                Text(
                                    text = sp.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = glass.textSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    viewModel.purchaseOrSelectItem(sp.id, "SPECIES", sp.priceCoins, unlocked)
                                },
                                enabled = !equipped,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (unlocked) glass.accentPrimary else glass.coinGold
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("shop_species_${sp.id}")
                            ) {
                                Text(
                                    text = when {
                                        equipped -> "Equipped"
                                        unlocked -> "Equip"
                                        isOwner -> "Free (∞)"
                                        else -> "${sp.priceCoins} c"
                                    },
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }

            // Glass Themes
            if (selectedCategory == ShopCategory.ALL || selectedCategory == ShopCategory.THEMES) {
                SectionHeader(title = "Glass Tints", subtitle = "Refract your workspace palette")
                GlassThemeId.entries.forEach { themeSpec ->
                    val unlocked = themeSpec.id in uiState.unlockedThemeIds
                    val equipped = uiState.preferences.activeGlassThemeId == themeSpec.id
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(themeSpec.previewColor)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = themeSpec.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = glass.textPrimary
                                )
                                Text(
                                    text = themeSpec.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = glass.textSecondary
                                )
                            }
                            Button(
                                onClick = {
                                    viewModel.purchaseOrSelectItem(
                                        themeSpec.id,
                                        "THEME",
                                        themeSpec.priceCoins,
                                        unlocked
                                    )
                                },
                                enabled = !equipped,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (unlocked) glass.accentPrimary else glass.coinGold
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("shop_theme_${themeSpec.id}")
                            ) {
                                Text(
                                    text = when {
                                        equipped -> "Active"
                                        unlocked -> "Apply"
                                        isOwner -> "Free (∞)"
                                        else -> "${themeSpec.priceCoins} c"
                                    },
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }

            // Ambient Soundscapes
            if (selectedCategory == ShopCategory.ALL || selectedCategory == ShopCategory.SOUNDS) {
                SectionHeader(title = "Ambient Soundscapes", subtitle = "Procedural focus audio environments")
                SoundscapeId.entries.filter { it.priceCoins > 0 }.forEach { sound ->
                    val unlocked = sound.id in uiState.unlockedSoundIds
                    val equipped = uiState.preferences.activeSoundId == sound.id
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sound.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = glass.textPrimary
                                )
                                Text(
                                    text = sound.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = glass.textSecondary
                                )
                            }
                            Button(
                                onClick = {
                                    viewModel.purchaseOrSelectItem(sound.id, "SOUND", sound.priceCoins, unlocked)
                                },
                                enabled = !equipped,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (unlocked) glass.accentPrimary else glass.coinGold
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("shop_sound_${sound.id}")
                            ) {
                                Text(
                                    text = when {
                                        equipped -> "Active"
                                        unlocked -> "Use"
                                        isOwner -> "Free (∞)"
                                        else -> "${sound.priceCoins} c"
                                    },
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }

            // Supabase Cross-Platform Sync Card
            GlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (uiState.preferences.supabaseUserId != null) {
                                Icons.Rounded.CloudDone
                            } else {
                                Icons.Rounded.CloudSync
                            },
                            contentDescription = "Supabase Cloud Sync",
                            tint = glass.accentPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Supabase Cross-Device Sync",
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.textPrimary
                        )
                    }
                    TextButton(
                        onClick = { showSqlDialog = true },
                        modifier = Modifier.testTag("view_supabase_sql_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = "View SQL Schema",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("SQL")
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (uiState.isSupabaseConfigured) {
                        "Supabase credentials detected. Your local Room cache syncs automatically on sign-in."
                    } else {
                        "Offline Room cache active. Add SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets to enable cross-device sync."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = glass.textSecondary
                )

                if (uiState.statusMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = uiState.statusMessage,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (uiState.isError) glass.witherCoral else glass.accentPrimary
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (!uiState.preferences.isLoggedIn) {
                    Button(
                        onClick = onOpenAuthModal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_auth_from_shop_button")
                    ) {
                        Text("Sign In / Create Account / Recover")
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        UserAvatar(
                            username = uiState.preferences.username,
                            avatarPath = uiState.preferences.avatarPath,
                            avatarBase64 = uiState.preferences.avatarBase64,
                            size = 46.dp,
                            onClick = onOpenAuthModal
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = uiState.preferences.username ?: "Scholar",
                                style = MaterialTheme.typography.titleMedium,
                                color = glass.textPrimary
                            )
                            Text(
                                text = uiState.preferences.supabaseEmail ?: "Local username account",
                                style = MaterialTheme.typography.bodyMedium,
                                color = glass.textSecondary
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenAuthModal,
                            modifier = Modifier.testTag("manage_profile_button")
                        ) {
                            Text("Profile")
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!uiState.preferences.supabaseAccessToken.isNullOrBlank()) {
                            Button(
                                onClick = { viewModel.syncNow() },
                                enabled = !uiState.isAuthBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("supabase_sync_now_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudSync,
                                    contentDescription = "Sync now",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sync Now")
                            }
                        }
                        OutlinedButton(
                            onClick = { viewModel.signOut() },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("supabase_signout_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Logout,
                                contentDescription = "Sign out",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sign Out")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            DevelopedByFooter()
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showGiftDialog && isOwner) {
        GiftCoinsDialog(
            onSendGift = { recipient, amount, note ->
                viewModel.giftCoins(recipient, amount, note)
            },
            onDismiss = { showGiftDialog = false }
        )
    }

    if (showSqlDialog) {
        AlertDialog(
            onDismissRequest = { showSqlDialog = false },
            title = { Text("Supabase SQL Schema & Setup") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = "Paste and run this idempotent SQL in your Supabase SQL Editor, then add SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets.",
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
}
