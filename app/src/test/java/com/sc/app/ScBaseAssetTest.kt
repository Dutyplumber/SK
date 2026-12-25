package com.sc.app

import com.sc.app.data.RecipeCsv
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Checks the recipe base that ships inside the APK (`assets/sc_base.csv`).
 *
 * The asset is the file the user starts from and the reference for the format,
 * so it has to stay readable by [RecipeCsv.decode] — a broken asset would only
 * show up at runtime as "ничего не найдено" on a fresh install.
 *
 * JVM test, so the asset is read from the source tree rather than through an
 * Android `AssetManager`.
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
        // The number of ingredients is the asset's own business — it is a demo
        // recipe and the list may grow; what matters is that it parses and has
        // at least one ingredient.
        assertTrue(demo.ingredients.isNotEmpty())
        assertTrue(demo.description.isNotBlank())
    }

    @Test
    fun asset_does_not_repeat_the_recipe_fields() {
        val rows = asset.readText()
            .removePrefix("\uFEFF")
            .split("\r\n")
            .filter { it.isNotBlank() }

        // Ingredient rows carry no title/category/description — they inherit
        // them from the row above (see RecipeCsv.decode).
        rows.drop(2).forEach { row ->
            assertTrue("ingredient row repeats the recipe fields: $row", row.startsWith(",,"))
        }
        // So the description column is filled in exactly one of the rows: the
        // first one, which is the only one that starts with the recipe title.
        // The title itself is the asset's business (it changes with the demo),
        // so take it from the parsed file instead of hard-coding it.
        val title = RecipeCsv.decode(asset.readText()).single().title
        assertEquals(1, rows.drop(1).count { it.startsWith("$title,") })
    }
}
