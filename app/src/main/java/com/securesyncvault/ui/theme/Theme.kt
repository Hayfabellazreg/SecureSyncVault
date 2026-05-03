package com.securesyncvault.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// ─── Color Palette ────────────────────────────────────────────────────────────

object VaultColors {
    val Primary = Color(0xFF00D4AA)          // Teal accent
    val PrimaryVariant = Color(0xFF00A887)
    val Secondary = Color(0xFF6C63FF)        // Purple accent
    val Background = Color(0xFF0D1117)       // Deep dark
    val Surface = Color(0xFF161B22)          // Card surface
    val SurfaceVariant = Color(0xFF1C2333)   // Elevated surface
    val Error = Color(0xFFFF4757)
    val Warning = Color(0xFFFFB347)
    val Success = Color(0xFF00D4AA)
    val OnBackground = Color(0xFFE6EDF3)
    val OnSurface = Color(0xFFCDD9E5)
    val OnSurfaceVariant = Color(0xFF8B949E)
    val Divider = Color(0xFF30363D)

    // Strength Colors
    val StrengthVeryWeak = Color(0xFFFF4757)
    val StrengthWeak = Color(0xFFFF6B35)
    val StrengthFair = Color(0xFFFFB347)
    val StrengthStrong = Color(0xFF00D4AA)
    val StrengthVeryStrong = Color(0xFF6C63FF)
}

private val DarkColorScheme = darkColorScheme(
    primary = VaultColors.Primary,
    onPrimary = Color(0xFF003828),
    primaryContainer = Color(0xFF005140),
    onPrimaryContainer = Color(0xFF9EF2D9),
    secondary = VaultColors.Secondary,
    onSecondary = Color(0xFF1A1060),
    secondaryContainer = Color(0xFF302880),
    onSecondaryContainer = Color(0xFFCCC4FF),
    background = VaultColors.Background,
    onBackground = VaultColors.OnBackground,
    surface = VaultColors.Surface,
    onSurface = VaultColors.OnSurface,
    surfaceVariant = VaultColors.SurfaceVariant,
    onSurfaceVariant = VaultColors.OnSurfaceVariant,
    error = VaultColors.Error,
    onError = Color(0xFF690014),
    outline = VaultColors.Divider
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF006B54),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF9EF2D9),
    onPrimaryContainer = Color(0xFF002117),
    secondary = Color(0xFF4B40A0),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5DEFF),
    onSecondaryContainer = Color(0xFF150060),
    background = Color(0xFFF6F8FA),
    onBackground = Color(0xFF0D1117),
    surface = Color.White,
    onSurface = Color(0xFF161B22),
    surfaceVariant = Color(0xFFEEF2F7),
    onSurfaceVariant = Color(0xFF57606A),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    outline = Color(0xFFD0D7DE)
)

@Composable
fun SecureSyncVaultTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = VaultTypography,
        content = content
    )
}
