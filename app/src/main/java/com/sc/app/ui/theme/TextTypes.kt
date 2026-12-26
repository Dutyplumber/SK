package com.sc.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Четыре текстовые роли, по убыванию размера: Название экрана →
 * Название предмета → Подпись предмета → Служебный мелкий.
 *
 * Размеры — *базовые* значения, в sp. У каждой роли есть ещё коэффициент
 * межстрочного интервала, чтобы роль масштабировалась как единое целое.
 */
enum class TextRole(
    // Подпись роли — только для документации/списка ролей, в UI не выводится.
    @Suppress("unused")
    val label: String,
    val baseSize: Float,
    val lineHeightRatio: Float,
    val weight: FontWeight,
    // Межбуквенный интервал роли, в sp, в дополнение к базовому
    // [ScTextTracking]. Поменять только эту роль (например, чтобы
    // заголовок был плотнее) — править это поле.
    val tracking: Float,
) {
    /** Название экрана — текст в верхней панели приложения. */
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

    /** Название предмета — заголовок строки, например название рецепта. */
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

    /** Подпись предмета — вторая строка под заголовком элемента. */
    Main(
        label = "Основной",
        baseSize = 22f,
        lineHeightRatio = 1.1f,
        weight = FontWeight.SemiBold,
        tracking = 0f,
    ),

    /** Служебный мелкий — подписи, подсказки, счётчики. */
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
 * Ступени трёхпозиционного переключателя размера текста: −15 %, 0, +15 %.
 *
 * [label] — подпись (для документации/списка; в UI боляше не выводится — кнопки
 * показывают глиф [com.sc.app.R.drawable.sc_ic_format_size] разного [iconSize]).
 * [iconSize] — размер глифа на кнопке этой ступени (dp): сама иконка и есть
 * «увеличивающаяся буква» — маленькая / средняя / большая.
 */
enum class TextScaleStep(val multiplier: Float, val label: String, val iconSize: Dp) {
    Small(0.85f, "−15", 18.dp),
    Default(1.0f, "Норм", 24.dp),
    Large(1.15f, "+15", 30.dp)
}

/**
 * Округляет масштабированный размер роли до целого sp, чтобы приложение никогда
 * не показывало дробных размеров текста (например, 30 * 1.15 = 34.5 -> 34).
 */
private fun Float.roundedSp(): Float = kotlin.math.round(this)

/**
 * Превращает [TextRole] + множитель масштаба в конкретный [TextStyle].
 * Умножение вокруг базового размера держит три ступени размера в одном месте.
 */
@Immutable
data class AppTextStyles(
    private val multiplier: Float = 1.0f,
) {
    fun style(role: TextRole): TextStyle {
        // Только целые sp: дробный размер вылезал бы в подписи демо и
        // смотрелся неаккуратно рядом с ровной шкалой sp.
        val size = (role.baseSize * multiplier).roundedSp()
        return TextStyle(
            fontFamily = WixMadeforFamily,
            // У каждой роли своё начертание.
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

/** Текстовые стили окружения, предоставляются [ScTheme]. */
val LocalAppTextStyles = compositionLocalOf { AppTextStyles() }

/** Сокращение для `LocalAppTextStyles.current`. */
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
 * Накладывает роли поверх шкалы шрифтов Material 3, чтобы встроенные
 * компоненты (кнопки, поля ввода, верхняя панель) следовали тому же множителю.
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

/** Перепредоставляет текстовые стили при смене ступени масштаба, без вложенной темы. */
@Composable
internal fun ProvideTextStyles(step: TextScaleStep, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalAppTextStyles provides AppTextStyles(step.multiplier),
        content = content,
    )
}
