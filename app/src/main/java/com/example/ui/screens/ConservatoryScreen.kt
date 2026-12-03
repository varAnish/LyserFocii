package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BotanicalCatalog
import com.example.data.model.GlassThemeId
import com.example.data.model.ProfileFrameId
import com.example.data.model.SoundscapeId
import com.example.data.remote.SUPABASE_SETUP_SQL
import com.example.ui.components.CoinBadge
import com.example.ui.components.DailyGiftRewardModal
import com.example.ui.components.DevelopedByFooter
import com.example.ui.components.GardenPlantThumbnail
import com.example.ui.components.GiftCoinsDialog
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPill
import com.example.ui.components.LyserSegmentedToggle
import com.example.ui.components.ProfileFramePreview
import com.example.ui.components.SectionHeader
import com.example.ui.components.UserAvatar
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLyserGlassColors
import com.example.ui.viewmodel.ConservatoryUiState
import com.example.ui.viewmodel.ConservatoryViewModel

private enum class ShopCategory(val label: String) {
    ALL("All Items"),
    FRAMES("Frames (${ProfileFrameId.entries.size})"),
    SPECIES("Species (${BotanicalCatalog.species.size})"),
    THEMES("Themes (${GlassThemeId.entries.size})"),
    SOUNDS("Music (${SoundscapeId.entries.count { it.priceCoins > 0 }})")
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
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionHeader(
                title = "Conservatory & Shop",
                subtitle = "Animated frames, botanical flora, binaural music & cloud sync",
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
                                "Earn 2 focus coins per minute to unlock rare frames, flora, music, and glass tints."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.textSecondary
                        )
                    }
                }
            }

            // Daily Gift Mystery Chest Card
            DailyGiftChestCard(
                canClaim = uiState.canClaimDailyGift,
                popupMessage = uiState.dailyGiftPopupMessage,
                onClaim = { viewModel.claimDailyGift() },
                onDismissPopup = { viewModel.dismissDailyGiftPopup() }
            )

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
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("conservatory_gift_coins_button")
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

            AnimatedContent(
                targetState = selectedCategory,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                label = "shop_category_transition"
            ) { activeCat ->
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Exclusive Animated & Non-Animated Profile Frames
                    if (activeCat == ShopCategory.ALL || activeCat == ShopCategory.FRAMES) {
                        SectionHeader(
                            title = "Exclusive Profile Frames",
                            subtitle = "Rare sculpted bezels & animated cosmic coronas"
                        )
                        ProfileFrameId.entries.forEach { frame ->
                            val unlocked = frame.id in uiState.unlockedFrameIds
                            val equipped = uiState.preferences.activeFrameId == frame.id
                            val scale by animateFloatAsState(
                                targetValue = if (equipped) 1.015f else 1f,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "frame_scale_${frame.id}"
                            )
                            GlassCard(
                                elevated = equipped,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .scale(scale),
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ProfileFramePreview(frame = frame, size = 58.dp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = frame.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = glass.textPrimary
                                            )
                                            Surface(
                                                shape = CircleShape,
                                                color = frame.primaryColor.copy(alpha = 0.16f),
                                                border = BorderStroke(1.dp, frame.primaryColor.copy(alpha = 0.45f))
                                            ) {
                                                Text(
                                                    text = if (frame.isAnimated) "${frame.rarityLabel} • ANIMATED" else frame.rarityLabel,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = frame.primaryColor,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = frame.subtitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = glass.textSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    ShopActionButton(
                                        equipped = equipped,
                                        unlocked = unlocked,
                                        isOwner = isOwner,
                                        priceCoins = frame.priceCoins,
                                        equippedLabel = "Equipped",
                                        unlockedLabel = "Equip",
                                        testTag = "shop_frame_${frame.id}",
                                        onClick = {
                                            viewModel.purchaseOrSelectItem(frame.id, "FRAME", frame.priceCoins, unlocked)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Botanical Species Shop
                    if (activeCat == ShopCategory.ALL || activeCat == ShopCategory.SPECIES) {
                        SectionHeader(
                            title = "Plant Species",
                            subtitle = "${BotanicalCatalog.species.size} distinct botanical companions"
                        )
                        BotanicalCatalog.species.forEach { sp ->
                            val unlocked = sp.id in uiState.unlockedSpeciesIds
                            val equipped = uiState.preferences.activeSpeciesId == sp.id
                            val scale by animateFloatAsState(
                                targetValue = if (equipped) 1.015f else 1f,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "species_scale_${sp.id}"
                            )
                            GlassCard(
                                elevated = equipped,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .scale(scale),
                                contentPadding = PaddingValues(14.dp)
                            ) {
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
                                    ShopActionButton(
                                        equipped = equipped,
                                        unlocked = unlocked,
                                        isOwner = isOwner,
                                        priceCoins = sp.priceCoins,
                                        equippedLabel = "Equipped",
                                        unlockedLabel = "Equip",
                                        testTag = "shop_species_${sp.id}",
                                        onClick = {
                                            viewModel.purchaseOrSelectItem(sp.id, "SPECIES", sp.priceCoins, unlocked)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Glass Themes
                    if (activeCat == ShopCategory.ALL || activeCat == ShopCategory.THEMES) {
                        SectionHeader(
                            title = "Glass Tints",
                            subtitle = "${GlassThemeId.entries.size} luminous workspace palettes"
                        )
                        GlassThemeId.entries.forEach { themeSpec ->
                            val unlocked = themeSpec.id in uiState.unlockedThemeIds
                            val equipped = uiState.preferences.activeGlassThemeId == themeSpec.id
                            GlassCard(
                                elevated = equipped,
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(themeSpec.previewColor)
                                            .border(1.5.dp, glass.glassBorderStart, CircleShape)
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
                                    Spacer(modifier = Modifier.width(8.dp))
                                    ShopActionButton(
                                        equipped = equipped,
                                        unlocked = unlocked,
                                        isOwner = isOwner,
                                        priceCoins = themeSpec.priceCoins,
                                        equippedLabel = "Active",
                                        unlockedLabel = "Apply",
                                        testTag = "shop_theme_${themeSpec.id}",
                                        onClick = {
                                            viewModel.purchaseOrSelectItem(
                                                themeSpec.id,
                                                "THEME",
                                                themeSpec.priceCoins,
                                                unlocked
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Binaural & Ambient Soundscapes
                    if (activeCat == ShopCategory.ALL || activeCat == ShopCategory.SOUNDS) {
                        SectionHeader(
                            title = "Binaural & Ambient Music",
                            subtitle = "Stereo brainwave entrainment & conservatory soundscapes"
                        )
                        SoundscapeId.entries.filter { it.priceCoins > 0 }.forEach { sound ->
                            val unlocked = sound.id in uiState.unlockedSoundIds
                            val equipped = uiState.preferences.activeSoundId == sound.id
                            GlassCard(
                                elevated = equipped,
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.GraphicEq,
                                                contentDescription = sound.title,
                                                tint = if (sound.isBinaural) glass.coinGold else glass.accentPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = sound.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = glass.textPrimary
                                            )
                                            if (sound.isBinaural) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = glass.coinGold.copy(alpha = 0.16f),
                                                    border = BorderStroke(1.dp, glass.coinGold.copy(alpha = 0.4f))
                                                ) {
                                                    Text(
                                                        text = "BINAURAL",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = glass.coinGold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = sound.description,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = glass.textSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    ShopActionButton(
                                        equipped = equipped,
                                        unlocked = unlocked,
                                        isOwner = isOwner,
                                        priceCoins = sound.priceCoins,
                                        equippedLabel = "Active",
                                        unlockedLabel = "Use",
                                        testTag = "shop_sound_${sound.id}",
                                        onClick = {
                                            viewModel.purchaseOrSelectItem(sound.id, "SOUND", sound.priceCoins, unlocked)
                                        }
                                    )
                                }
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
                        "Supabase credentials detected. Your local Room cache syncs automatically on sign-in, and old caches auto-clear every 3 days to fetch fresh cloud data."
                    } else {
                        "Offline Room cache active. Old temporary caches auto-clear every 3 days. Add SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets for cloud sync."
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
                            size = 48.dp,
                            frameId = uiState.preferences.activeFrameId,
                            onClick = onOpenAuthModal
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = uiState.preferences.username ?: "Scholar",
                                style = MaterialTheme.typography.titleMedium,
                                color = glass.textPrimary
                            )
                            Text(
                                text = uiState.preferences.supabaseEmail ?: "Verified account",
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
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { viewModel.refreshCachesNow(context) },
                        enabled = !uiState.isAuthBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("refresh_cache_button")
                    ) {
                        Text("Clear Cache & Fetch Fresh Data")
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            DevelopedByFooter()
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    uiState.claimedDailyGift?.let { claimed ->
        DailyGiftRewardModal(
            claimed = claimed,
            onDismiss = { viewModel.dismissClaimedDailyGift() }
        )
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

@Composable
private fun ShopActionButton(
    equipped: Boolean,
    unlocked: Boolean,
    isOwner: Boolean,
    priceCoins: Int,
    equippedLabel: String,
    unlockedLabel: String,
    testTag: String,
    onClick: () -> Unit
) {
    val glass = LocalLyserGlassColors.current
    Button(
        onClick = onClick,
        enabled = !equipped,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (unlocked) glass.accentPrimary else glass.coinGold
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Text(
            text = when {
                equipped -> equippedLabel
                unlocked -> unlockedLabel
                isOwner -> "Free (∞)"
                else -> "$priceCoins c"
            },
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
private fun DailyGiftChestCard(
    canClaim: Boolean,
    popupMessage: String?,
    onClaim: () -> Unit,
    onDismissPopup: () -> Unit
) {
    val glass = LocalLyserGlassColors.current
    val pulseTransition = rememberInfiniteTransition(label = "daily_gift_pulse")
    val chestScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (canClaim) 1.08f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "chest_scale"
    )

    GlassCard(
        elevated = canClaim,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_gift_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .scale(chestScale)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        (if (canClaim) glass.coinGold else glass.accentPrimary).copy(alpha = 0.18f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Redeem,
                    contentDescription = "Daily gift",
                    tint = if (canClaim) glass.coinGold else glass.accentPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Daily Focus Gift",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = glass.textPrimary
                )
                Text(
                    text = "80% • 20 coins  |  10% • 100 coins  |  10% • Unowned Theme or Music",
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.textSecondary
                )
            }

            Button(
                onClick = onClaim,
                enabled = canClaim,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (canClaim) glass.coinGold else glass.glassSurface
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("claim_daily_gift_button")
            ) {
                Text(
                    text = if (canClaim) "Open" else "Claimed",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        AnimatedVisibility(visible = !popupMessage.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = glass.coinGold.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, glass.coinGold.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = popupMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = glass.coinGold,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onDismissPopup) {
                        Text("OK")
                    }
                }
            }
        }
    }
}
