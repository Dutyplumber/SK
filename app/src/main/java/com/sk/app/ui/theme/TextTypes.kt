package com.sk.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * The four text roles used across the app.
 *
 * Sizes are the *base* values, in sp. Every role also carries a line-height
 * ratio so a role scales as a single unit.
 */
enum class TextRole(
    val baseSize: Float,
    val lineHeightRatio: Float
) {
    /** Screen title, e.g. the text in the top app bar. */
    ScreenTitle(baseSize = 33f, lineHeightRatio = 1.27f),

    /** Section heading inside a screen. */
    Heading(baseSize = 24f, lineHeightRatio = 1.35f),

    /** Regular reading text. */
    Body(baseSize = 21f, lineHeightRatio = 1.43f),

    /** Small secondary text: captions, hints, counters. */
    Caption(baseSize = 18f, lineHeightRatio = 1.33f)
}

/**
 * Steps offered by the three-position text size control. 1.0 is the default;
 * the app can persist the selected step's ordinal.
 */
enum class TextScaleStep(val multiplier: Float) {
    Small(0.9f),
    Default(1.0f),
    Large(1.2f)
}

/**
 * Resolves a [TextRole] + scale multiplier into a concrete [TextStyle].
 * Multiplying around the base size keeps the three size steps in one place.
 */
@Immutable
data class AppTextStyles(
    private val multiplier: Float = 1.0f
) {
    fun style(role: TextRole): TextStyle {
        val size = role.baseSize * multiplier
        return TextStyle(
            fontFamily = NunitoFamily,
            // Every role is semi-bold: the milky palette is low-contrast, and
            // weight is what gives the type its presence here.
            fontWeight = FontWeight.SemiBold,
            fontSize = size.sp,
            lineHeight = (size * role.lineHeightRatio).sp
        )
    }

    val screenTitle: TextStyle get() = style(TextRole.ScreenTitle)
    val heading: TextStyle get() = style(TextRole.Heading)
    val body: TextStyle get() = style(TextRole.Body)
    val caption: TextStyle get() = style(TextRole.Caption)
}

/** Ambient text styles, provided by [SkTheme]. */
val LocalAppTextStyles = compositionLocalOf { AppTextStyles() }

/**
 * Shorthand for `LocalAppTextStyles.current`: call sites read `SkText.body`
 * instead of reaching into `MaterialTheme.typography`.
 */
object SkText {
    val screenTitle: TextStyle
        @Composable @ReadOnlyComposable get() = LocalAppTextStyles.current.screenTitle

    val heading: TextStyle
        @Composable @ReadOnlyComposable get() = LocalAppTextStyles.current.heading

    val body: TextStyle
        @Composable @ReadOnlyComposable get() = LocalAppTextStyles.current.body

    val caption: TextStyle
        @Composable @ReadOnlyComposable get() = LocalAppTextStyles.current.caption
}

/**
 * Applies the four roles on top of the Material 3 type scale, so built-in
 * components (buttons, text fields, top app bar) follow the same multiplier.
 */
@Composable
internal fun scaledTypography(step: TextScaleStep): androidx.compose.material3.Typography {
    val styles = AppTextStyles(step.multiplier)
    return AppTypography.copy(
        headlineSmall = AppTypography.headlineSmall.copy(
            fontFamily = styles.screenTitle.fontFamily,
            fontSize = styles.screenTitle.fontSize,
            lineHeight = styles.screenTitle.lineHeight
        ),
        titleMedium = AppTypography.titleMedium.copy(
            fontFamily = styles.heading.fontFamily,
            fontSize = styles.heading.fontSize,
            lineHeight = styles.heading.lineHeight
        ),
        bodyMedium = AppTypography.bodyMedium.copy(
            fontFamily = styles.body.fontFamily,
            fontSize = styles.body.fontSize,
            lineHeight = styles.body.lineHeight
        ),
        labelSmall = AppTypography.labelSmall.copy(
            fontFamily = styles.caption.fontFamily,
            fontSize = styles.caption.fontSize,
            lineHeight = styles.caption.lineHeight
        )
    )
}

/** Re-provides text styles when the scale step changes, without a nested theme. */
@Composable
internal fun ProvideTextStyles(step: TextScaleStep, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalAppTextStyles provides AppTextStyles(step.multiplier),
        content = content
    )
}
