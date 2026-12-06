package com.ipn.upiicsa.upiramp.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.userPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "upi_ramp_prefs")

class UserPreferences(private val context: Context) {

    companion object {
        val FILTER_STATUS_KEY = stringPreferencesKey("filter_status")
        val HIGH_CONTRAST_KEY = booleanPreferencesKey("high_contrast_mode")
        const val FILTER_ALL = "TODAS"
    }

    val selectedFilterFlow: Flow<String> = context.userPrefsDataStore.data.map { prefs ->
        prefs[FILTER_STATUS_KEY] ?: FILTER_ALL
    }

    val highContrastFlow: Flow<Boolean> = context.userPrefsDataStore.data.map { prefs ->
        prefs[HIGH_CONTRAST_KEY] ?: false
    }

    suspend fun saveFilter(status: String) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[FILTER_STATUS_KEY] = status
        }
    }

    suspend fun saveHighContrast(enabled: Boolean) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[HIGH_CONTRAST_KEY] = enabled
        }
    }
}