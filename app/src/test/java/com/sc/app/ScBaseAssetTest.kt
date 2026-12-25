package com.sc.app

import com.sc.app.data.RecipeCsv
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
    fun asset_is_a_valid_base_with_one_demo_recipe() {
        val recipes = RecipeCsv.decode(asset.readText())

        assertEquals(1, recipes.size)
        val demo = recipes.single()
        assertTrue(demo.title.isNotBlank())
        assertEquals("Завтраки", demo.category)
        // Сколько ингредиентов — дело самого ассета: это демо-рецепт,
        // и список может расти; важно, что он разбирается и в нём есть
        // хотя бы один ингредиент.
        assertTrue(demo.ingredients.isNotEmpty())
        assertTrue(demo.description.isNotBlank())
    }

    @Test
    fun asset_does_not_repeat_the_recipe_fields() {
        val rows = asset.readText()
            .removePrefix("\uFEFF")
            .split("\r\n")
            .filter { it.isNotBlank() }

        // Строки ингредиентов не несут название/категорию/описание — они
        // наследуют их от строки выше (см. RecipeCsv.decode).
        rows.drop(2).forEach { row ->
            assertTrue("ingredient row repeats the recipe fields: $row", row.startsWith(",,"))
        }
        // Значит, колонка описания заполнена ровно в одной строке: в первой,
        // единственной, что начинается с названия рецепта. Само название —
        // дело ассета (оно меняется вместе с демо), поэтому берём его из
        // разобранного файла, а не хардкодим.
        val title = RecipeCsv.decode(asset.readText()).single().title
        assertEquals(1, rows.drop(1).count { it.startsWith("$title,") })
    }
}
