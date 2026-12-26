package com.sc.app

import com.sc.app.ui.model.pluralRecipes
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Согласование слова «рецепт» в строке результата проверки авторской базы.
 *
 * Тест держит две зоны риска: последняя цифра (1 / 2 / 5) и исключение 11–14,
 * которое всегда «много», сколько бы ни было на конце.
 */
class RecipeCountsTest {

    @Test
    fun noun_follows_last_digit() {
        assertEquals("рецепт", pluralRecipes(1))
        assertEquals("рецепта", pluralRecipes(2))
        assertEquals("рецепта", pluralRecipes(3))
        assertEquals("рецепта", pluralRecipes(4))
        assertEquals("рецептов", pluralRecipes(5))
        assertEquals("рецептов", pluralRecipes(0))
        assertEquals("рецепта", pluralRecipes(22))
        assertEquals("рецепт", pluralRecipes(101))
    }

    @Test
    fun noun_treats_teens_as_many() {
        // 11..14 — «рецептов», хотя на конце 1..4.
        assertEquals("рецептов", pluralRecipes(11))
        assertEquals("рецептов", pluralRecipes(12))
        assertEquals("рецептов", pluralRecipes(13))
        assertEquals("рецептов", pluralRecipes(14))
        assertEquals("рецептов", pluralRecipes(111))
        assertEquals("рецептов", pluralRecipes(112))
    }
}
