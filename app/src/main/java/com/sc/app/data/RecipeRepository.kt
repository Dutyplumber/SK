package com.sc.app.data

import android.content.Context
import com.sc.app.ui.model.Recipe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The recipe base: a single CSV file kept inside the app's private folder.
 *
 * Layout: `filesDir/sc_base/sc_base.csv`. On the very first run the file does
 * not exist yet, so it is copied from `assets/sc_base.csv` (header + one demo
 * recipe). After that the app owns the file and the user moves it out/in
 * through the system file picker — see [export] and [import].
 *
 * Parsing and disk work run on [Dispatchers.IO]: the file may be a user's own,
 * potentially a few hundred recipes long.
 */
class RecipeRepository(private val context: Context) {

    private val folder: File get() = File(context.filesDir, FOLDER)
    private val file: File get() = File(folder, FILE_NAME)

    private val _recipes = MutableStateFlow<List<Recipe>>(emptyList())

    /** Current base content; empty until the first [load]. */
    val recipes: StateFlow<List<Recipe>> = _recipes.asStateFlow()

    /** Reads the base into [recipes], creating the file from the asset if needed. */
    suspend fun load() = withContext(Dispatchers.IO) {
        if (!file.exists()) copyAsset()
        _recipes.value = readFile()
    }

    /**
     * Current base as CSV text — what "Выгрузить базу" writes to the file the
     * user picked. Re-read from disk so the exported file is exactly the base.
     */
    suspend fun export(): String = withContext(Dispatchers.IO) {
        if (!file.exists()) copyAsset()
        file.readText()
    }

    /**
     * Merges [csv] into the base and reports what changed.
     *
     * Not a replacement: recipes the file does not mention stay in the base
     * untouched (see [mergeRecipes]); recipes it does mention are added, or
     * updated when their content differs. The file is only written when the
     * text parses, so a broken pick leaves the existing base intact; the
     * failure is returned as an [Result.failure] carrying a
     * [RecipeCsv.FormatException] with a ready-to-show message.
     */
    suspend fun import(csv: String): Result<MergeResult> = withContext(Dispatchers.IO) {
        runCatching {
            val incoming = RecipeCsv.decode(csv)
            val merged = mergeRecipes(current = _recipes.value, incoming = incoming)
            folder.mkdirs()
            file.writeText(RecipeCsv.encode(merged.recipes))
            _recipes.value = merged.recipes
            merged
        }
    }

    /**
     * Removes the recipe with [recipeId] (its title) from the base and rewrites
     * the file, so the deletion survives an export, an import and a restart.
     *
     * Returns true when a recipe was actually removed: an id that is no longer
     * in the base is a no-op and leaves the file alone.
     */
    suspend fun delete(recipeId: String): Boolean = withContext(Dispatchers.IO) {
        val current = _recipes.value
        val remaining = current.filterNot { it.id == recipeId }
        if (remaining.size == current.size) return@withContext false
        folder.mkdirs()
        file.writeText(RecipeCsv.encode(remaining))
        _recipes.value = remaining
        true
    }

    /**
     * Adds a new recipe to the base and rewrites the file right away — so it
     * survives an export, an import and a restart.
     *
     * A recipe whose id (its title) is already taken is not added: the base is
     * keyed by the title, so saving would silently overwrite another recipe.
     * The caller gets `false` instead and can tell the user.
     */
    suspend fun add(recipe: Recipe): Boolean = withContext(Dispatchers.IO) {
        val current = _recipes.value
        if (current.any { it.id == recipe.id }) return@withContext false
        val updated = current + recipe
        folder.mkdirs()
        file.writeText(RecipeCsv.encode(updated))
        _recipes.value = updated
        true
    }

    private fun readFile(): List<Recipe> = runCatching {
        RecipeCsv.decode(file.readText())
    }.getOrDefault(emptyList())

    private fun copyAsset() {
        folder.mkdirs()
        context.assets.open(ASSET_NAME).use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        }
    }

    private companion object {
        const val FOLDER = "sc_base"
        const val FILE_NAME = "sc_base.csv"
        const val ASSET_NAME = "sc_base.csv"
    }
}
