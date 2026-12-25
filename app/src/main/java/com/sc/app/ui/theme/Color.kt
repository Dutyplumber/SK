package com.sc.app.ui.theme

import androidx.compose.ui.graphics.Color

// Brand: pure greyscale. No hue anywhere — every colour is R == G == B.
//
// The screen is a vertical gradient: near-white at the top, grey at the bottom.
// UI elements sit *on* that gradient as raised surfaces, so the theme's
// `surface` roles are the "raised" tone and `background` is the gradient's
// midpoint.
//
// `error` is the one exception — an error has to read as an error, so it stays
// a muted red.

// Light scheme -----------------------------------------------------------------

val md_theme_light_primary = Color(0xFF6E6E6E)
val md_theme_light_onPrimary = Color(0xFFFFFFFF)
val md_theme_light_primaryContainer = Color(0xFFE0E0E0)
val md_theme_light_onPrimaryContainer = Color(0xFF333333)
val md_theme_light_secondary = Color(0xFF7A7A7A)
val md_theme_light_onSecondary = Color(0xFFFFFFFF)
val md_theme_light_secondaryContainer = Color(0xFFE6E6E6)
val md_theme_light_onSecondaryContainer = Color(0xFF3A3A3A)
val md_theme_light_tertiary = Color(0xFF868686)
val md_theme_light_onTertiary = Color(0xFFFFFFFF)
val md_theme_light_tertiaryContainer = Color(0xFFECECEC)
val md_theme_light_onTertiaryContainer = Color(0xFF404040)
val md_theme_light_error = Color(0xFFB4675F)
val md_theme_light_onError = Color(0xFFFFFFFF)
val md_theme_light_errorContainer = Color(0xFFF8E4E2)
val md_theme_light_onErrorContainer = Color(0xFF5A3632)
// surface is only a hair lighter than the page: cards sit on the gradient and
// separate from it through the shadow alone.
val md_theme_light_background = Color(0xFFDCDCDC)
val md_theme_light_onBackground = Color(0xFF1F1F1F)
val md_theme_light_surface = Color(0xFFE9E9E9)
val md_theme_light_onSurface = Color(0xFF1F1F1F)
val md_theme_light_surfaceVariant = Color(0xFFE0E0E0)
val md_theme_light_onSurfaceVariant = Color(0xFF5A5A5A)
val md_theme_light_outline = Color(0xFF8E8E8E)
val md_theme_light_outlineVariant = Color(0xFFCFCFCF)
val md_theme_light_scrim = Color(0xFF1F1F1F)
val md_theme_light_inverseSurface = Color(0xFF2E2E2E)
val md_theme_light_inverseOnSurface = Color(0xFFF2F2F2)
val md_theme_light_inversePrimary = Color(0xFFC8C8C8)
val md_theme_light_surfaceTint = Color(0xFF1F1F1F)
val md_theme_light_surfaceBright = Color(0xFFF7F7F7)
val md_theme_light_surfaceDim = Color(0xFFE2E2E2)

// Backdrop gradient stops — the only non-role colours in the app.

/** Top of the light gradient: almost white. */
val ScGradientTopLight = Color(0xFFEDEDED)

/** Bottom of the light gradient: a clear mid-grey. */
val ScGradientBottomLight = Color(0xFFA3A3A3)

/** Input field fill — near-white, distinctly lighter than the grey card. */
val ScInputBackground = Color(0xFFFFFFFF)

/**
 * Press / selection tint: pure white. Used both for the ripple of a pressed
 * element and as the container of a selected chip or option button, so the
 * lightest tone in the app always means "the user's current choice".
 *
 * The name is historical — the tint used to be a warm terracotta.
 */
val ScPressedPeach = Color(0xFFFFFFFF)

/**
 * Floating «Сброс» button on the recipe screen.
 *
 * A muted brick — the one deliberate spot of colour in an otherwise grey app.
 * It is a destructive action that floats above the page, so it has to be
 * findable at a glance; a grey circle would disappear among the cards.
 */
val ScFabContainer = Color(0xFFB57A63)

