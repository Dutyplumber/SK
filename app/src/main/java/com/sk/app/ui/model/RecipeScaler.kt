package com.sk.app.ui.model

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The recipe as the detail screen shows it: the base amounts plus the user's
 * edits.
 *
 * Nothing here is ever written back to the base — the screen's state dies with
 * its back-stack entry, which is exactly what "пересчёт нужен только при
 * просмотре" means.
 *
 *  - [scale] — the factor applied to every ingredient amount; 1.0 until the
 *    user edits one (then it is that ingredient's new amount over its base one);
 *  - [editedIndex] — the ingredient whose amount the user typed in — the row
 *    that shows the pencil;
 *  - [checked] — indices of the ingredients the user has ticked off.
 */
data class RecipeState(
    val scale: Double = 1.0,
    val editedIndex: Int? = null,
    val checked: Set<Int> = emptySet(),
) {
    /** True when the user changed anything the «Сброс» button can undo. */
    val hasChanges: Boolean get() = scale != 1.0 || checked.isNotEmpty()

    /**
     * True when the amounts were recalculated — drives the «(пересчитан)» note
     * and the pencil. A dialog confirmed with the same amount is no change at
     * all, so [editedIndex] alone does not light the screen up.
     */
    val isScaled: Boolean get() = scale != 1.0
}

/**
 * Recalculated amount of one ingredient: its base amount times the recipe's
 * scale factor, rounded to one decimal — a recipe never needs 137,84 г.
 */
fun Ingredient.scaledAmount(scale: Double): Double =
    roundToOneDecimal(amount * scale)

/** Rounds to one decimal place: 3.14159 -> 3.1, 2.0 -> 2.0. */
fun roundToOneDecimal(value: Double): Double =
    kotlin.math.round(value * 10.0) / 10.0

/**
 * The factor that makes one ingredient weigh [newAmount] instead of [amount].
 *
 * The whole recipe is recalculated from one ingredient — like a bread formula:
 * "the flour is not 250 g but 400 g" rescales everything else proportionally.
 * A zero or negative input is not a valid weight and leaves the scale at 1.
 */
fun scaleFactorFor(amount: Double, newAmount: Double): Double =
    if (newAmount <= 0.0) 1.0 else abs(newAmount) / amount

/**
 * How many digits an amount field accepts in total: "1234".
 */
const val AmountMaxDigits = 4

/**
 * What the user typed into the amount field, accepted or rejected.
 *
 * The rules are the ones a recipe obeys:
 *
 *  - digits only, no sign — a negative amount is not a weight;
 *  - at most [AmountMaxDigits] digits, so 12345 cannot be typed at all;
 *  - at most one separator (a dot or a comma) and at most one digit after it;
 *  - the first character may not be a separator, and neither may the last
 *    character need: "5," is a normal intermediate state while typing "5,5".
 *
 * Returns the text to put in the field — the caller replaces its state with it,
 * so rejected keystrokes simply do not happen.
 */
fun filterAmountInput(current: String, proposed: String): String {
    // A sign is never part of an amount: reject the whole edit rather than
    // silently dropping a minus (otherwise "-5" would turn into "5").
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
 * Formats an amount the way the screen shows it: "250", "1,5", "0,3".
 *
 * One decimal at most — the depth the recalc keeps.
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
 * Units counted in pieces: a recipe cannot call for 3,2 eggs, so a scaled
 * amount of them is rounded to a whole number.
 */
private const val UnitPieces = "шт"

/**
 * "250 г" — amount plus unit, the way a recipe row reads.
 *
 * Piece counts are rounded: 2 шт × 1.6 stays 3 шт, not 3,2 шт.
 */
fun Ingredient.amountLabel(scale: Double = 1.0): String {
    val amount = scaledAmount(scale)
    val shown = if (unit == UnitPieces) amount.roundToInt().toDouble() else amount
    return "${formatAmount(shown)} $unit"
}
