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
 * Five text roles, in descending order of size: Название → Название экрана →
 * Название предмета → Подпись предмета → Служебный мелкий.
 *
 * Sizes are the *base* values, in sp. Every role also carries a line-height
 * ratio so a role scales as a single unit.
 */
enum class TextRole(
    val baseSize: Float,
    val lineHeightRatio: Float,
    val weight: FontWeight,
) {
    /** Название — the biggest caption on a screen, e.g. the section heading. */
    Heading(baseSize = 30f, lineHeightRatio = 1.35f, weight = FontWeight.SemiBold),

    /** Название экрана — the text in the top app bar. */
    ScreenTitle(baseSize = 24f, lineHeightRatio = 1.27f, weight = FontWeight.Bold),

    /** Название предмета — a row title, e.g. a recipe name. */
    ItemTitle(baseSize = 21f, lineHeightRatio = 1.43f, weight = FontWeight.Bold),

    /** Подпись предмета — the secondary line under an item title. */
    ItemSubtitle(baseSize = 18f, lineHeightRatio = 1.33f, weight = FontWeight.SemiBold),

    /** Служебный мелкий — captions, hints, counters. */
    Caption(baseSize = 14f, lineHeightRatio = 1.4f, weight = FontWeight.SemiBold),
}

/**
 * Steps offered by the three-position text size control: −15 %, 0, +15 %.
 * [label] is what the option buttons show.
 */
enum class TextScaleStep(val multiplier: Float, val label: String) {
    Small(0.85f, "−15"),
    Default(1.0f, "Норм"),
    Large(1.15f, "+15")
}

/**
 * Rounds a scaled role size to a whole sp, so the app never shows fractional
 * text sizes (e.g. 30 * 1.15 = 34.5 -> 34).
 */
private fun Float.roundedSp(): Float = kotlin.math.round(this)

/**
 * Resolves a [TextRole] + scale multiplier into a concrete [TextStyle].
 * Multiplying around the base size keeps the three size steps in one place.
 */
@Immutable
data class AppTextStyles(
    private val multiplier: Float = 1.0f,
) {
    fun style(role: TextRole): TextStyle {
        // Whole sp only: a fractional size would show up in the demo caption and
        // looks sloppy next to the clean sp scale.
        val size = (role.baseSize * multiplier).roundedSp()
        return TextStyle(
            fontFamily = OnestFamily,
            // Each role carries its own weight.
            fontWeight = role.weight,
            fontSize = size.sp,
            lineHeight = (size * role.lineHeightRatio).roundedSp().sp,
        )
    }

    val heading: TextStyle get() = style(TextRole.Heading)
    val screenTitle: TextStyle get() = style(TextRole.ScreenTitle)
    val itemTitle: TextStyle get() = style(TextRole.ItemTitle)
    val itemSubtitle: TextStyle get() = style(TextRole.ItemSubtitle)
    val caption: TextStyle get() = style(TextRole.Caption)
}

/** Ambient text styles, provided by [SkTheme]. */
val LocalAppTextStyles = compositionLocalOf { AppTextStyles() }

/** Shorthand for `LocalAppTextStyles.current`. */
object SkText {
    val heading: TextStyle
        @Composable @ReadOnlyComposable get() = LocalAppTextStyles.current.heading

    val screenTitle: TextStyle
        @Composable @ReadOnlyComposable get() = LocalAppTextStyles.current.screenTitle

    val itemTitle: TextStyle
        @Composable @ReadOnlyComposable get() = LocalAppTextStyles.current.itemTitle

    val itemSubtitle: TextStyle
        @Composable @ReadOnlyComposable get() = LocalAppTextStyles.current.itemSubtitle

    val caption: TextStyle
        @Composable @ReadOnlyComposable get() = LocalAppTextStyles.current.caption
}

/**
 * Applies the roles on top of the Material 3 type scale, so built-in
 * components (buttons, text fields, top app bar) follow the same multiplier.
 */
@Composable
internal fun scaledTypography(step: TextScaleStep): androidx.compose.material3.Typography {
    val styles = AppTextStyles(step.multiplier)
    return AppTypography.copy(
        headlineSmall = AppTypography.headlineSmall.copy(
            fontFamily = styles.screenTitle.fontFamily,
            fontSize = styles.screenTitle.fontSize,
            lineHeight = styles.screenTitle.lineHeight,
        ),
        titleMedium = AppTypography.titleMedium.copy(
            fontFamily = styles.heading.fontFamily,
            fontSize = styles.heading.fontSize,
            lineHeight = styles.heading.lineHeight,
        ),
        bodyMedium = AppTypography.bodyMedium.copy(
            fontFamily = styles.itemSubtitle.fontFamily,
            fontSize = styles.itemSubtitle.fontSize,
            lineHeight = styles.itemSubtitle.lineHeight,
        ),
        labelLarge = AppTypography.labelLarge.copy(
            fontFamily = styles.itemSubtitle.fontFamily,
            fontSize = styles.itemSubtitle.fontSize,
            lineHeight = styles.itemSubtitle.lineHeight,
        ),
        labelMedium = AppTypography.labelMedium.copy(
            fontFamily = styles.caption.fontFamily,
            fontSize = styles.caption.fontSize,
            lineHeight = styles.caption.lineHeight,
        ),
        labelSmall = AppTypography.labelSmall.copy(
            fontFamily = styles.caption.fontFamily,
            fontSize = styles.caption.fontSize,
            lineHeight = styles.caption.lineHeight,
        ),
    )
}

/** Re-provides text styles when the scale step changes, without a nested theme. */
@Composable
internal fun ProvideTextStyles(step: TextScaleStep, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalAppTextStyles provides AppTextStyles(step.multiplier),
        content = content,
    )
}
