package com.sk.app.ui.theme

import androidx.compose.material3.ExperimentalMaterial3Api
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
 * Material 3 theme for SK.
 *
 * The app is light-only: the dark scheme was removed, so there is no theme
 * switch anywhere. Dynamic colour is off as well — the greyscale palette is
 * fixed.
 *
 * [textScale] multiplies the app text roles — see [TextRole].
 *
 * Ripples are switched off app-wide. A press is shown by pressing the surface
 * down instead: the elevation drops and the fill turns white — see [SkCard].
 * [SkRipple] (transparent colour) and [SkRippleTheme] are both needed, because
 * a ripple falls back to the content colour when its own colour is unspecified.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkTheme(
    textScale: TextScaleStep = TextScaleStep.Default,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = scaledTypography(textScale),
        shapes = AppShapes,
    ) {
        CompositionLocalProvider(
            LocalRippleConfiguration provides SkRipple,
            LocalRippleThemeConfiguration provides SkRippleTheme,
        ) {
            ProvideTextStyles(textScale, content)
        }
    }
}
