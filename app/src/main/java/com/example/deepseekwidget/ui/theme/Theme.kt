package com.example.deepseekwidget.ui.theme

import android.app.Activity
import android.graphics.drawable.ColorDrawable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.deepseekwidget.data.ThemeMode

private val LinenMaterialTypography = Typography(
    displayLarge = LinenCobaltTypography.heroFigure,
    headlineLarge = LinenCobaltTypography.largeTitle,
    headlineMedium = LinenCobaltTypography.sectionHead,
    titleLarge = LinenCobaltTypography.cardTitle,
    titleMedium = LinenCobaltTypography.optionTitle,
    bodyLarge = LinenCobaltTypography.rowLabel,
    bodyMedium = LinenCobaltTypography.body,
    labelLarge = LinenCobaltTypography.action,
    labelMedium = LinenCobaltTypography.countPill,
    labelSmall = LinenCobaltTypography.caption,
)

@Composable
fun resolveDarkTheme(themeMode: ThemeMode): Boolean {
    val systemDark = isSystemInDarkTheme()
    return when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
}

@Composable
fun DeepSeekTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val dark = resolveDarkTheme(themeMode)
    val colors = if (dark) DarkLinenCobaltColors else LightLinenCobaltColors
    val colorScheme = if (dark) {
        darkColorScheme(
            primary = colors.cobalt,
            onPrimary = colors.onCobalt,
            background = colors.paper,
            onBackground = colors.ink,
            surface = colors.card,
            onSurface = colors.ink,
            surfaceVariant = colors.well,
            onSurfaceVariant = colors.secondary,
            outline = colors.hairline,
            error = colors.cobalt,
        )
    } else {
        lightColorScheme(
            primary = colors.cobalt,
            onPrimary = colors.onCobalt,
            background = colors.paper,
            onBackground = colors.ink,
            surface = colors.card,
            onSurface = colors.ink,
            surfaceVariant = colors.well,
            onSurfaceVariant = colors.secondary,
            outline = colors.hairline,
            error = colors.cobalt,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
            window.setBackgroundDrawable(ColorDrawable(colors.paper.toArgb()))
        }
    }

    CompositionLocalProvider(
        LocalLinenColors provides colors,
        LocalDarkTheme provides dark,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LinenMaterialTypography,
            content = content,
        )
    }
}

@Composable
fun DeepSeekWidgetTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val mode = if (darkTheme) ThemeMode.DARK else ThemeMode.LIGHT
    DeepSeekTheme(themeMode = mode, content = content)
}
