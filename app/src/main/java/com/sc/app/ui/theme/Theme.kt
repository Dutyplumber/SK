package com.sc.app.ui.theme

import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.LocalRippleThemeConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

private val LightColorScheme = lightColorScheme(
    primary = md_theme_light_primary,
    onPrimary = md_theme_light_onPrimary,
    primaryContainer = md_theme_light_primaryContainer,
    onPrimaryContainer = md_theme_light_onPrimaryContainer,
    secondary = md_theme_light_secondary,
    onSecondary = md_theme_light_onSecondary,
    secondaryContainer = md_theme_light_secondaryContainer,
    onSecondaryContainer = md_theme_light_onSecondaryContainer,
    tertiary = md_theme_light_tertiary,
    onTertiary = md_theme_light_onTertiary,
    tertiaryContainer = md_theme_light_tertiaryContainer,
    onTertiaryContainer = md_theme_light_onTertiaryContainer,
    error = md_theme_light_error,
    onError = md_theme_light_onError,
    errorContainer = md_theme_light_errorContainer,
    onErrorContainer = md_theme_light_onErrorContainer,
    background = md_theme_light_background,
    onBackground = md_theme_light_onBackground,
    surface = md_theme_light_surface,
    onSurface = md_theme_light_onSurface,
    surfaceVariant = md_theme_light_surfaceVariant,
    onSurfaceVariant = md_theme_light_onSurfaceVariant,
    outline = md_theme_light_outline,
    outlineVariant = md_theme_light_outlineVariant,
    scrim = md_theme_light_scrim,
    inverseSurface = md_theme_light_inverseSurface,
    inverseOnSurface = md_theme_light_inverseOnSurface,
    inversePrimary = md_theme_light_inversePrimary,
    surfaceTint = md_theme_light_surfaceTint,
    surfaceBright = md_theme_light_surfaceBright,
    surfaceDim = md_theme_light_surfaceDim,
)

/**
 * Тема Material 3 для SC.
 *
 * Приложение только светлое: тёмная схема удалена, поэтому переключателя темы
 * нигде нет. Динамический цвет тоже выключен — серая палитра фиксированная.
 *
 * [textScale] умножает текстовые роли приложения — см. [TextRole].
 *
 * Ряби нет нигде: нажатие показывается тем, что поверхность вдавливается, —
 * высота падает, а заливка становится белой, см. [ScCard].
 * [ScRipple] равен `null` — так material3 отключает рябь для всего, что ниже
 * темы.
 */
@Composable
fun ScTheme(
    textScale: TextScaleStep = TextScaleStep.Default,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = scaledTypography(textScale),
        shapes = AppShapes,
    ) {
        CompositionLocalProvider(
            LocalRippleConfiguration provides ScRipple,
            LocalRippleThemeConfiguration provides ScRippleTheme,
        ) {
            ProvideTextStyles(textScale, content)
        }
    }
}
