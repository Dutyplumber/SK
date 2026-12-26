package com.sc.app

import com.sc.app.data.RecipeCsv
import com.sc.app.ui.model.RecipeCategories
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Проверяет базу рецептов, которая лежит внутри APK (`assets/sc_base.csv`).
 *
 * Ассет — это файл, с которого пользователь начинает, и эталон формата,
 * поэтому он должен оставаться читаемым для [RecipeCsv.decode]: битый ассет
 * всплыл бы только в рантайме как «ничего не найдено» на свежей установке.
 *
 * Тест JVM, поэтому ассет читается из дерева исходников, а не через
 * Android-овский `AssetManager`.
 */
class ScBaseAssetTest {

    private val asset: File = File("src/main/assets/sc_base.csv")

    @Test
    fun asset_exists_and_starts_with_the_header() {
        assertTrue("нет файла ${asset.absolutePath}", asset.exists())

        val text = asset.readText()

        assertTrue(text.startsWith("\uFEFF"))
        assertTrue(text.removePrefix("\uFEFF").startsWith(RecipeCsv.Header + "\r\n"))
    }

    @Test
    fun asset_is_a_valid_base_with_recipes() {
        val recipes = RecipeCsv.decode(asset.readText())

        // Сколько рецептов — дело самого ассета: база наполняется из таблицы
        // и меняется целиком; важно, что файл разбирается и каждый рецепт
        // полный: есть категория из списка, ингредиенты и описание.
        assertTrue(recipes.isNotEmpty())
        recipes.forEach { recipe ->
            assertTrue("пустое название: ${recipe.title}", recipe.title.isNotBlank())
            assertTrue(
                "неизвестная категория «${recipe.category}» у ${recipe.title}",
                recipe.category in RecipeCategories,
            )
            assertTrue("нет ингредиентов: ${recipe.title}", recipe.ingredients.isNotEmpty())
            assertTrue("пустое описание: ${recipe.title}", recipe.description.isNotBlank())
        }
    }

    @Test
    fun asset_does_not_repeat_the_recipe_fields() {
        val rows = asset.readText()
            .removePrefix("\uFEFF")
            .split("\r\n")
            .filter { it.isNotBlank() }

        // Строка с названием открывает новый рецепт (его поля записаны один
        // раз), а строки остальных его ингредиентов начинаются с двух
        // пустых ячеек — они наследуют поля сверху (см. RecipeCsv.decode).
        var recipeRows = 0
        var ingredientRows = 0
        rows.drop(1).forEach { row ->
            if (row.startsWith(",,")) {
                ingredientRows++
            } else {
                recipeRows++
            }
        }

        // Сколько рецептов — дело самого ассета; важно, что строк с полями
        // рецепта ровно столько, сколько рецептов разобрал кодек, а
        // остальные строки — ингредиенты без повторов полей.
        val decoded = RecipeCsv.decode(asset.readText())
        assertEquals(decoded.size, recipeRows)
        assertEquals(decoded.sumOf { it.ingredients.size } - decoded.size, ingredientRows)
    }
}
