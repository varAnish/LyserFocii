package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.data.model.GlassThemeId

@Immutable
data class LyserGlassColors(
    val isDark: Boolean,
    val backgroundBase: Color,
    val backgroundMist: Color,
    val meshOrbPrimary: Color,
    val meshOrbSecondary: Color,
    val glassSurface: Color,
    val glassElevated: Color,
    val glassBorderStart: Color,
    val glassBorderEnd: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val coinGold: Color,
    val witherCoral: Color,
    val textPrimary: Color,
    val textSecondary: Color
)

val LocalLyserGlassColors = staticCompositionLocalOf {
    LyserGlassColors(
        isDark = false,
        backgroundBase = LightBackgroundBase,
        backgroundMist = LightBackgroundMist,
        meshOrbPrimary = EmeraldPrimaryLight.copy(alpha = 0.22f),
        meshOrbSecondary = AmberCoinLight.copy(alpha = 0.14f),
        glassSurface = LightGlassSurface,
        glassElevated = LightGlassElevated,
        glassBorderStart = LightGlassBorderStart,
        glassBorderEnd = LightGlassBorderEnd,
        accentPrimary = EmeraldPrimaryLight,
        accentSecondary = AuroraTealLight,
        coinGold = AmberCoinLight,
        witherCoral = WitherCoralLight,
        textPrimary = LightTextPrimary,
        textSecondary = LightTextSecondary
    )
}

@Composable
fun LyserFociiTheme(
    themeMode: String = "SYSTEM",
    glassThemeId: GlassThemeId = GlassThemeId.BOTANICAL,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        "DARK" -> true
        "LIGHT" -> false
        else -> systemDark
    }

    val accent = when (glassThemeId) {
        GlassThemeId.BOTANICAL -> if (useDark) EmeraldPrimaryDark else EmeraldPrimaryLight
        GlassThemeId.AURORA_TEAL -> if (useDark) AuroraTealDark else AuroraTealLight
        GlassThemeId.SUNLIT_AMBER -> if (useDark) SunlitAmberDark else SunlitAmberLight
        GlassThemeId.ROSE_QUARTZ -> if (useDark) RoseQuartzDark else RoseQuartzLight
        GlassThemeId.TWILIGHT_AMETHYST -> if (useDark) TwilightAmethystDark else TwilightAmethystLight
        GlassThemeId.OCEANIC_SAPPHIRE -> if (useDark) OceanicSapphireDark else OceanicSapphireLight
        GlassThemeId.CRIMSON_MAPLE -> if (useDark) CrimsonMapleDark else CrimsonMapleLight
        GlassThemeId.MIDNIGHT_CYBER -> if (useDark) MidnightCyberDark else MidnightCyberLight
        GlassThemeId.LAVENDER_MIST -> if (useDark) LavenderMistDark else LavenderMistLight
        GlassThemeId.SOLAR_OBSIDIAN -> if (useDark) SolarObsidianDark else SolarObsidianLight
        GlassThemeId.FOREST_MOSS -> if (useDark) ForestMossDark else ForestMossLight
        GlassThemeId.CELESTIAL_AURORA -> if (useDark) CelestialAuroraDark else CelestialAuroraLight
    }

    val secondary = when (glassThemeId) {
        GlassThemeId.BOTANICAL -> if (useDark) AuroraTealDark else AuroraTealLight
        GlassThemeId.AURORA_TEAL -> if (useDark) EmeraldPrimaryDark else EmeraldPrimaryLight
        GlassThemeId.SUNLIT_AMBER -> if (useDark) EmeraldPrimaryDark else EmeraldPrimaryLight
        GlassThemeId.ROSE_QUARTZ -> if (useDark) TwilightAmethystDark else TwilightAmethystLight
        GlassThemeId.TWILIGHT_AMETHYST -> if (useDark) AuroraTealDark else AuroraTealLight
        GlassThemeId.OCEANIC_SAPPHIRE -> if (useDark) AuroraTealDark else AuroraTealLight
        GlassThemeId.CRIMSON_MAPLE -> if (useDark) SunlitAmberDark else SunlitAmberLight
        GlassThemeId.MIDNIGHT_CYBER -> if (useDark) CelestialAuroraDark else CelestialAuroraLight
        GlassThemeId.LAVENDER_MIST -> if (useDark) RoseQuartzDark else RoseQuartzLight
        GlassThemeId.SOLAR_OBSIDIAN -> if (useDark) EmeraldPrimaryDark else EmeraldPrimaryLight
        GlassThemeId.FOREST_MOSS -> if (useDark) SunlitAmberDark else SunlitAmberLight
        GlassThemeId.CELESTIAL_AURORA -> if (useDark) LavenderMistDark else LavenderMistLight
    }

    val glassColors = if (useDark) {
        LyserGlassColors(
            isDark = true,
            backgroundBase = DarkBackgroundBase,
            backgroundMist = DarkBackgroundMist,
            meshOrbPrimary = accent.copy(alpha = 0.24f),
            meshOrbSecondary = secondary.copy(alpha = 0.18f),
            glassSurface = DarkGlassSurface,
            glassElevated = DarkGlassElevated,
            glassBorderStart = accent.copy(alpha = 0.38f),
            glassBorderEnd = DarkGlassBorderEnd,
            accentPrimary = accent,
            accentSecondary = secondary,
            coinGold = AmberCoinDark,
            witherCoral = WitherCoralDark,
            textPrimary = DarkTextPrimary,
            textSecondary = DarkTextSecondary
        )
    } else {
        LyserGlassColors(
            isDark = false,
            backgroundBase = LightBackgroundBase,
            backgroundMist = LightBackgroundMist,
            meshOrbPrimary = accent.copy(alpha = 0.18f),
            meshOrbSecondary = AmberCoinLight.copy(alpha = 0.13f),
            glassSurface = LightGlassSurface,
            glassElevated = LightGlassElevated,
            glassBorderStart = LightGlassBorderStart,
            glassBorderEnd = accent.copy(alpha = 0.25f),
            accentPrimary = accent,
            accentSecondary = secondary,
            coinGold = AmberCoinLight,
            witherCoral = WitherCoralLight,
            textPrimary = LightTextPrimary,
            textSecondary = LightTextSecondary
        )
    }

    val materialScheme = if (useDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = Color(0xFF062014),
            primaryContainer = accent.copy(alpha = 0.22f),
            onPrimaryContainer = DarkTextPrimary,
            secondary = secondary,
            onSecondary = Color(0xFF062014),
            tertiary = AmberCoinDark,
            background = DarkBackgroundBase,
            onBackground = DarkTextPrimary,
            surface = Color(0xFF102219),
            onSurface = DarkTextPrimary,
            surfaceVariant = Color(0xFF173024),
            onSurfaceVariant = DarkTextSecondary,
            error = WitherCoralDark,
            outline = accent.copy(alpha = 0.35f)
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            primaryContainer = accent.copy(alpha = 0.15f),
            onPrimaryContainer = LightTextPrimary,
            secondary = secondary,
            onSecondary = Color.White,
            tertiary = AmberCoinLight,
            background = LightBackgroundBase,
            onBackground = LightTextPrimary,
            surface = Color(0xFFFAFCFA),
            onSurface = LightTextPrimary,
            surfaceVariant = Color(0xFFE6EFE9),
            onSurfaceVariant = LightTextSecondary,
            error = WitherCoralLight,
            outline = accent.copy(alpha = 0.30f)
        )
    }

    CompositionLocalProvider(LocalLyserGlassColors provides glassColors) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = LyserTypography,
            content = content
        )
    }
}
