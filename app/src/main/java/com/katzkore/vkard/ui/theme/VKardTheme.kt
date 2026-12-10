package com.katzkore.vkard.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import com.katzkore.vkard.domain.model.AppThemeMode
import com.katzkore.vkard.domain.model.CardFontStyle

private val VKardDarkScheme = darkColorScheme(
    primary = Color(0xFF22D3EE),
    onPrimary = Color(0xFF06202A),
    primaryContainer = Color(0xFF163547),
    onPrimaryContainer = Color(0xFFA5F3FC),
    secondary = Color(0xFFA78BFA),
    onSecondary = Color(0xFF1E1144),
    secondaryContainer = Color(0xFF2D225A),
    onSecondaryContainer = Color(0xFFEDE9FE),
    tertiary = Color(0xFF34D399),
    background = Color(0xFF090D1A),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF101629),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1A223A),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF334155)
)

private val VKardLightScheme = lightColorScheme(
    primary = Color(0xFF0E7490),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCFFAFE),
    onPrimaryContainer = Color(0xFF083344),
    secondary = Color(0xFF6D28D9),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF2E1065),
    tertiary = Color(0xFF059669),
    background = Color(0xFFF4F7FB),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE6ECF5),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1)
)

/**
 * Resolves Compose [FontFamily] from the user's selected [CardFontStyle].
 */
fun CardFontStyle.toFontFamily(): FontFamily {
    return when (this) {
        CardFontStyle.SANS -> FontFamily.SansSerif
        CardFontStyle.SERIF -> FontFamily.Serif
        CardFontStyle.MONO -> FontFamily.Monospace
        CardFontStyle.ROUNDED -> FontFamily.SansSerif
    }
}

/**
 * Material 3 theme wrapper honoring [appThemeMode] and optional dynamic Android 12+ colors.
 */
@Composable
fun VKardTheme(
    appThemeMode: AppThemeMode,
    dynamicColors: Boolean,
    content: @Composable () -> Unit
) {
    val isDark = when (appThemeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val colorScheme = if (dynamicColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (isDark) {
            dynamicDarkColorScheme(context)
        } else {
            dynamicLightColorScheme(context)
        }
    } else {
        if (isDark) {
            VKardDarkScheme
        } else {
            VKardLightScheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
