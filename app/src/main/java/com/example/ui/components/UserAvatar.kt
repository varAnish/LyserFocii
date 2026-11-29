package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.security.AvatarStorageHelper
import com.example.ui.theme.LocalLyserGlassColors

@Composable
fun UserAvatar(
    username: String?,
    avatarPath: String?,
    avatarBase64: String?,
    size: Dp = 42.dp,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val glass = LocalLyserGlassColors.current
    val bitmap = remember(avatarPath, avatarBase64) {
        AvatarStorageHelper.decodeAvatarBitmap(avatarPath, avatarBase64)
    }

    val clickMod = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .then(clickMod)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        glass.accentPrimary.copy(alpha = 0.28f),
                        glass.accentSecondary.copy(alpha = 0.22f)
                    )
                )
            )
            .border(1.5.dp, glass.accentPrimary.copy(alpha = 0.65f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Profile picture",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (!username.isNullOrBlank()) {
            Text(
                text = username.trim().first().uppercase(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = glass.accentPrimary
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = "Account avatar",
                tint = glass.accentPrimary,
                modifier = Modifier.size(size * 0.55f)
            )
        }
    }
}
