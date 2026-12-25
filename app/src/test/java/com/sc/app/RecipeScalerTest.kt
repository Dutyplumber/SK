package com.sc.app

import com.sc.app.ui.model.Ingredient
import com.sc.app.ui.model.RecipeState
import com.sc.app.ui.model.amountLabel
import com.sc.app.ui.model.filterAmountInput
import com.sc.app.ui.model.formatAmount
import com.sc.app.ui.model.scaleFactorFor
import com.sc.app.ui.model.scaledAmount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Экран рецепта пересчитывает граммовки от одного отредактированного
 * ингредиента — правила здесь чисто арифметические, поэтому они проверяются
 * тут, а не на устройстве.
 */
class RecipeScalerTest {

    @Test
    fun scale_factor_is_the_new_amount_over_the_old_one() {
        // 250 г муки → 400 г: всё остальное растёт в 1,6 раза.
        assertEquals(1.6, scaleFactorFor(250.0, 400.0), 1e-9)
    }

    @Test
    fun scale_factor_is_one_for_a_non_positive_amount() {
        // Не настоящий вес — рецепт не должен меняться.
        assertEquals(1.0, scaleFactorFor(250.0, 0.0), 1e-9)
        assertEquals(1.0, scaleFactorFor(250.0, -5.0), 1e-9)
    }

    @Test
    fun all_ingredients_are_recalculated_with_the_same_factor() {
        val scale = scaleFactorFor(250.0, 400.0) // 1.6

        assertEquals(800.0, Ingredient("Молоко", 500.0, "мл").scaledAmount(scale), 1e-9)
        assertEquals(400.0, Ingredient("Мука", 250.0, "г").scaledAmount(scale), 1e-9)
    }

    @Test
    fun amount_is_formatted_without_a_decimal_part_when_it_is_whole() {
        assertEquals("250", formatAmount(250.0))
        assertEquals("400", formatAmount(400.0))
    }

    @Test
    fun amount_is_formatted_with_a_decimal_comma() {
        assertEquals("1,5", formatAmount(1.5))
        // Пересчитанные граммовки держат только один знак после запятой:
        // 1/3 -> 0,3.
        assertEquals("0,3", formatAmount(1.0 / 3.0))
    }

    @Test
    fun recalculated_amount_keeps_one_decimal_only() {
        // 2 шт × 1,6 = 3,2 -> 3 (штуки целые), 250 г × 1,6 = 400 г.
        assertEquals(400.0, Ingredient("Мука", 250.0, "г").scaledAmount(1.6), 1e-9)
        // 100 г × 1,234 = 123,4 — а не 123,456789.
        assertEquals(123.4, Ingredient("Щепотка", 100.0, "г").scaledAmount(1.234), 1e-9)
    }

    @Test
    fun amount_label_pairs_the_amount_with_its_unit() {
        assertEquals("500 мл", Ingredient("Молоко", 500.0, "мл").amountLabel())
        assertEquals("800 мл", Ingredient("Молоко", 500.0, "мл").amountLabel(1.6))
    }

    @Test
    fun piece_counts_are_rounded_to_whole_pieces() {
        // 2 шт × 1,6 = 3,2 — 3,2 яйца в рецепте быть не может.
        assertEquals("3 шт", Ingredient("Яйцо", 2.0, "шт").amountLabel(1.6))
    }

    @Test
    fun weights_keep_their_fraction() {
        assertEquals("400 г", Ingredient("Мука", 250.0, "г").amountLabel(1.6))
    }

    @Test
    fun state_is_clean_until_something_is_changed() {
        assertFalse(RecipeState().hasChanges)
        assertFalse(RecipeState().isScaled)
    }

    @Test
    fun scaling_marks_the_recipe_as_recalculated() {
        val state = RecipeState(scale = 1.6, editedIndex = 1)

        assertTrue(state.hasChanges)
        assertTrue(state.isScaled)
        assertEquals(1, state.editedIndex)
    }

    @Test
    fun a_ticked_checkbox_alone_makes_the_state_dirty_but_not_scaled() {
        val state = RecipeState(checked = setOf(0))

        assertTrue(state.hasChanges)
        assertFalse(state.isScaled)
    }

    @Test
    fun amount_field_accepts_digits_and_one_decimal_digit() {
        assertEquals("25", filterAmountInput("2", "25"))
        assertEquals("25,5", filterAmountInput("25,5", "25,5"))
        assertEquals("25.5", filterAmountInput("25.5", "25.5"))
    }

    @Test
    fun amount_field_rejects_a_second_decimal_digit() {
        // 25,55 — это больше одного знака, который оставляет пересчёт.
        assertEquals("25,5", filterAmountInput("25,5", "25,55"))
    }

    @Test
    fun amount_field_rejects_more_than_four_digits() {
        assertEquals("1234", filterAmountInput("1234", "12345"))
    }

    @Test
    fun amount_field_rejects_a_sign() {
        // Отрицательная граммовка — не вес: правка отклоняется целиком.
        assertEquals("25", filterAmountInput("25", "-25"))
    }

    @Test
    fun amount_field_rejects_letters_and_a_leading_separator() {
        assertEquals("25", filterAmountInput("25", "2a5a"))
        assertEquals("", filterAmountInput("", ",5"))
    }
}
