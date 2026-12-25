package com.sk.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sk.app.ui.theme.TextScaleStep
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Persistent app settings, stored with Preferences DataStore.
 *
 * Currently only the text size step. Reading is a cold [Flow] so the UI
 * follows the stored value automatically; writing is a suspend function.
 */
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sk_settings",
)

class SettingsRepository(private val context: Context) {

    private val textScaleKey = stringPreferencesKey("text_scale_step")

    /** Stored text size step; falls back to [TextScaleStep.Default]. */
    val textScale: Flow<TextScaleStep> = context.dataStore.data.map { prefs ->
        val stored = prefs[textScaleKey]
        TextScaleStep.entries.firstOrNull { it.name == stored } ?: TextScaleStep.Default
    }

    suspend fun setTextScale(step: TextScaleStep) {
        context.dataStore.edit { prefs ->
            prefs[textScaleKey] = step.name
        }
    }
}
