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
 * Настройки приложения, хранятся в Preferences DataStore.
 *
 * Пока только шаг размера текста. Чтение — холодный [Flow], так что интерфейс
 * сам следует за сохранённым значением; запись — suspend-функция.
 */
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sc_settings",
)

class SettingsRepository(private val context: Context) {

    private val textScaleKey = stringPreferencesKey("text_scale_step")

    /**
     * Документ, в который пользователь последний раз выгружал базу, в виде
     * непрозрачной строки URI. Хранится, чтобы следующая выгрузка могла писать
     * прямо в тот же файл, не показывая системный пикер заново.
     */
    private val exportUriKey = stringPreferencesKey("export_uri")

    /** Момент последней успешной выгрузки, epoch millis. */
    private val lastExportAtKey = longPreferencesKey("last_export_at")

    /**
     * Id рецепта, который пользователь открывал последним (название рецепта — см.
     * [com.sc.app.ui.model.Recipe.id]). Кнопка «Рецепт» на стартовом экране
     * открывает его не спрашивая, так что выбор должен пережить перезапуск.
     */
    private val lastRecipeIdKey = stringPreferencesKey("last_recipe_id")

    /** Сохранённый шаг размера текста; иначе [TextScaleStep.Default]. */
    val textScale: Flow<TextScaleStep> = context.dataStore.data.map { prefs ->
        val stored = prefs[textScaleKey]
        TextScaleStep.entries.firstOrNull { it.name == stored } ?: TextScaleStep.Default
    }

    /** URI документа для выгрузки или null, если ещё ничего не выгружали. */
    val exportUri: Flow<String?> = context.dataStore.data.map { prefs -> prefs[exportUriKey] }

    /** Когда базу в последний раз выгружали, в epoch millis; 0 = никогда. */
    val lastExportAt: Flow<Long> = context.dataStore.data.map { prefs -> prefs[lastExportAtKey] ?: 0L }

    /** Название последнего открытого рецепта или null, если ещё никакого не открывали. */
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

    /** Запоминает (или забывает, если null) рецепт, открытый последним. */
    suspend fun setLastRecipeId(recipeId: String?) {
        context.dataStore.edit { prefs ->
            if (recipeId == null) prefs.remove(lastRecipeIdKey) else prefs[lastRecipeIdKey] = recipeId
        }
    }
}
