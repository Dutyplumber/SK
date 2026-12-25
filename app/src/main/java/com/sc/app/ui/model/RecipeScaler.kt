package com.sc.app.ui.model

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Рецепт в том виде, в каком его показывает экран деталей: базовые граммовки плюс
 * правки пользователя.
 *
 * Обратно в базу отсюда ничего не пишется — состояние экрана умирает вместе с
 * его записью в back stack, а это ровно и значит «пересчёт нужен только при
 * просмотре».
 *
 *  - [scale] — множитель для граммовок всех ингредиентов; 1.0, пока пользователь
 *    не правил ни одного (потом это новая граммовка ингредиента, делённая на его
 *    базовую);
 *  - [editedIndex] — ингредиент, для которого пользователь ввёл граммовку — та
 *    строка, где показывается карандаш;
 *  - [checked] — индексы ингредиентов, которые пользователь отметил.
 */
data class RecipeState(
    val scale: Double = 1.0,
    val editedIndex: Int? = null,
    val checked: Set<Int> = emptySet(),
) {
    /** Истина, когда пользователь что-то изменил — это откатит кнопка «Сброс». */
    val hasChanges: Boolean get() = scale != 1.0 || checked.isNotEmpty()

    /**
     * Истина, когда граммовки пересчитаны — от этого зависит пометка «(пересчитан)»
     * и карандаш. Диалог, подтверждённый с тем же числом, — вовсе не изменение,
     * поэтому один [editedIndex] экран не зажигает.
     */
    val isScaled: Boolean get() = scale != 1.0
}

/**
 * Пересчитанная граммовка одного ингредиента: его базовая граммовка умножить на
 * множитель рецепта, с округлением до одного знака после запятой — рецепту никогда
 * не нужно 137,84 г.
 */
fun Ingredient.scaledAmount(scale: Double): Double =
    roundToOneDecimal(amount * scale)

/** Округляет до одного знака после запятой: 3.14159 -> 3.1, 2.0 -> 2.0. */
fun roundToOneDecimal(value: Double): Double =
    kotlin.math.round(value * 10.0) / 10.0

/**
 * Множитель, который делает один ингредиент весом [newAmount] вместо [amount].
 *
 * Весь рецепт пересчитывается от одного ингредиента — как формула хлеба: «муки не
 * 250 г, а 400 г» пропорционально пересчитывает всё остальное. Нулевой или
 * отрицательный ввод — невалидный вес, и множитель остаётся 1.
 */
fun scaleFactorFor(amount: Double, newAmount: Double): Double =
    if (newAmount <= 0.0) 1.0 else abs(newAmount) / amount

/**
 * Сколько цифр принимает поле граммовки всего: "1234".
 */
const val AmountMaxDigits = 4

/**
 * Что пользователь ввёл в поле граммовки — принято или отклонено.
 *
 * Правила — те же, что соблюдает рецепт:
 *
 *  - только цифры, без знака — отрицательная граммовка не вес;
 *  - не больше [AmountMaxDigits] цифр, так что 12345 не наберётся вообще;
 *  - не больше одного разделителя (точки или запятой) и не больше одной цифры
 *    после него;
 *  - первый символ не может быть разделителем, а вот последний — можно: "5,"
 *    это нормальное промежуточное состояние при наборе "5,5".
 *
 * Возвращает текст, который надо положить в поле — вызыватель заменяет им своё
 * состояние, так что отклонённые нажатия просто не происходят.
 */
fun filterAmountInput(current: String, proposed: String): String {
    // Знак в граммовке не бывает никогда: отклоняем всю правку целиком, а не молча
    // выкидываем минус (иначе "-5" превратилось бы в "5").
    if (proposed.any { it == '-' || it == '+' }) return current

    val normalised = proposed.replace(',', '.')
    if (normalised.count { it == '.' } > 1) return current
    if (normalised.any { !it.isDigit() && it != '.' }) return current

    val digits = normalised.count { it.isDigit() }
    if (digits > AmountMaxDigits) return current

    val dot = normalised.indexOf('.')
    if (dot >= 0 && normalised.length - dot - 1 > 1) return current
    if (normalised.startsWith(".")) return current

    return proposed
}

/**
 * Форматирует граммовку так, как её показывает экран: "250", "1,5", "0,3".
 *
 * Максимум один знак после запятой — та же точность, что даёт пересчёт.
 */
fun formatAmount(amount: Double): String =
    if (amount == amount.toLong().toDouble()) {
        amount.toLong().toString()
    } else {
        String.format(java.util.Locale.US, "%.1f", amount)
            .trimEnd('0')
            .trimEnd('.')
            .replace('.', ',')
    }

/**
 * Единицы, которые считают штуками: рецепт не может требовать 3,2 яйца, так что
 * пересчитанное количество таких единиц округляется до целого.
 */
private const val UnitPieces = "шт"

/**
 * "250 г" — граммовка плюс единица, как читается строка рецепта.
 *
 * Штуки округляются: 2 шт × 1.6 остаётся 3 шт, а не 3,2 шт.
 */
fun Ingredient.amountLabel(scale: Double = 1.0): String {
    val amount = scaledAmount(scale)
    val shown = if (unit == UnitPieces) amount.roundToInt().toDouble() else amount
    return "${formatAmount(shown)} $unit"
}
