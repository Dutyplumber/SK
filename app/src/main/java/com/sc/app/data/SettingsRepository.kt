package com.sc.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sc.app.ui.theme.TextScaleStep
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Persistent app settings, stored with Preferences DataStore.
 *
 * Currently only the text size step. Reading is a cold [Flow] so the UI
 * follows the stored value automatically; writing is a suspend function.
 */
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sc_settings",
)

class SettingsRepository(private val context: Context) {

    private val textScaleKey = stringPreferencesKey("text_scale_step")

    /**
     * The document the user last exported the base into, as an opaque URI
     * string. Kept so the next export can write the same file directly, without
     * showing the system picker again.
     */
    private val exportUriKey = stringPreferencesKey("export_uri")

    /** Moment of the last successful export, epoch millis. */
    private val lastExportAtKey = longPreferencesKey("last_export_at")

    /**
     * Id of the recipe the user opened last (the recipe's title — see
     * [com.sc.app.ui.model.Recipe.id]). The start screen's «Рецепт» button
     * opens it without asking, so the choice has to survive restarts.
     */
    private val lastRecipeIdKey = stringPreferencesKey("last_recipe_id")

    /** Stored text size step; falls back to [TextScaleStep.Default]. */
    val textScale: Flow<TextScaleStep> = context.dataStore.data.map { prefs ->
        val stored = prefs[textScaleKey]
        TextScaleStep.entries.firstOrNull { it.name == stored } ?: TextScaleStep.Default
    }

    /** URI of the export document, or null when nothing was exported yet. */
    val exportUri: Flow<String?> = context.dataStore.data.map { prefs -> prefs[exportUriKey] }

    /** When the base was last written out, in epoch millis; 0 = never. */
    val lastExportAt: Flow<Long> = context.dataStore.data.map { prefs -> prefs[lastExportAtKey] ?: 0L }

    /** Title of the recipe opened last, or null when none was opened yet. */
    val lastRecipeId: Flow<String?> = context.dataStore.data.map { prefs -> prefs[lastRecipeIdKey] }

    suspend fun setTextScale(step: TextScaleStep) {
        context.dataStore.edit { prefs ->
            prefs[textScaleKey] = step.name
        }
    }

    suspend fun setExportUri(uri: String?) {
        context.dataStore.edit { prefs ->
            if (uri == null) prefs.remove(exportUriKey) else prefs[exportUriKey] = uri
        }
    }

    suspend fun setLastExportAt(millis: Long) {
        context.dataStore.edit { prefs ->
            prefs[lastExportAtKey] = millis
        }
    }

    /** Remembers (or forgets, with null) the recipe the user opened last. */
    suspend fun setLastRecipeId(recipeId: String?) {
        context.dataStore.edit { prefs ->
            if (recipeId == null) prefs.remove(lastRecipeIdKey) else prefs[lastRecipeIdKey] = recipeId
        }
    }
}
