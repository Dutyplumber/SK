package com.sc.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Четыре текстовые роли, по убыванию размера: Название экрана →
 * Название предмета → Подпись предмета → Служебный мелкий.
 *
 * Sizes are the *base* values, in sp. Every role also carries a line-height
 * ratio so a role scales as a single unit.
 */
enum class TextRole(
    val label: String,
    val baseSize: Float,
    val lineHeightRatio: Float,
    val weight: FontWeight,
    // Межбуквенный интервал роли, в sp, в дополнение к базовому
    // [ScTextTracking]. Поменять только эту роль (например, чтобы
    // заголовок был плотнее) — править это поле.
    val tracking: Float,
) {
    /** Название экрана — the text in the top app bar. */
    ScreenTitle(
        label = "Название экрана",
        baseSize = 24f,
        lineHeightRatio = 1.27f,
        weight = FontWeight.ExtraBold,
        tracking = 0f,
    ),

    /** Название рецепта — карточка заголовка рецепта на «Рецепте». */
    RecipeTitle(
        label = "Название рецепта",
        baseSize = 26f,
        lineHeightRatio = 1f,
        weight = FontWeight.ExtraBold,
        tracking = -1f,
    ),

    /** Название предмета — a row title, e.g. a recipe name. */
    ListPositions(
        label = "Позиции",
        baseSize = 23f,
        lineHeightRatio = 1.1f,
        weight = FontWeight.Bold,
        tracking = 0f,
    ),

    /** Кнопки — кнопки диалогов и действий; параметры как у «Позиций». */
    Buttons(
        label = "Кнопки",
        baseSize = 22f,
        lineHeightRatio = 1.1f,
        weight = FontWeight.ExtraBold,
        tracking = 0f,
    ),

    /** Подпись предмета — the secondary line under an item title. */
    Main(
        label = "Основной",
        baseSize = 22f,
        lineHeightRatio = 1.1f,
        weight = FontWeight.SemiBold,
        tracking = 0f,
    ),

    /** Служебный мелкий — captions, hints, counters. */
    Caption(
        label = "Служебный мелкий",
        baseSize = 16f,
        lineHeightRatio = 1.4f,
        weight = FontWeight.SemiBold,
        tracking = 0f,
    ),
}

/**
 * Базовый межбуквенный интервал шрифта (в sp) — править здесь, чтобы
 * сдвинуть сразу все роли. Складывается с [TextRole.tracking].
 *
 * 0 — без вмешательства; отрицательный — плотнее, положительный — воздушнее.
 */
const val ScTextTracking: Float = 0f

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
            fontFamily = WixMadeforFamily,
            // Each role carries its own weight.
            fontWeight = role.weight,
            fontSize = size.sp,
            lineHeight = (size * role.lineHeightRatio).roundedSp().sp,
            // Межбуквенный интервал: базовый для шрифта + поправка роли.
            letterSpacing = (ScTextTracking + role.tracking).sp,
        )
    }

    val screenTitle: TextStyle get() = style(TextRole.ScreenTitle)
    val recipeTitle: TextStyle get() = style(TextRole.RecipeTitle)
    val listPositions: TextStyle get() = style(TextRole.ListPositions)
    val buttons: TextStyle get() = style(TextRole.Buttons)
    val main: TextStyle get() = style(TextRole.Main)
    val caption: TextStyle get() = style(TextRole.Caption)
}

/** Ambient text styles, provided by [ScTheme]. */
val LocalAppTextStyles = compositionLocalOf { AppTextStyles() }

/** Shorthand for `LocalAppTextStyles.current`. */
object ScText {
    val screenTitle: TextStyle
        @Composable @ReadOnlyComposable get() = LocalAppTextStyles.current.screenTitle

    val recipeTitle: TextStyle
        @Composable @ReadOnlyComposable get() = LocalAppTextStyles.current.recipeTitle

    val listPositions: TextStyle
        @Composable @ReadOnlyComposable get() = LocalAppTextStyles.current.listPositions

    val buttons: TextStyle
        @Composable @ReadOnlyComposable get() = LocalAppTextStyles.current.buttons

    val main: TextStyle
        @Composable @ReadOnlyComposable get() = LocalAppTextStyles.current.main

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
            fontFamily = styles.screenTitle.fontFamily,
            fontSize = styles.screenTitle.fontSize,
            lineHeight = styles.screenTitle.lineHeight,
        ),
        bodyMedium = AppTypography.bodyMedium.copy(
            fontFamily = styles.main.fontFamily,
            fontSize = styles.main.fontSize,
            lineHeight = styles.main.lineHeight,
        ),
        labelLarge = AppTypography.labelLarge.copy(
            fontFamily = styles.main.fontFamily,
            fontSize = styles.main.fontSize,
            lineHeight = styles.main.lineHeight,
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
