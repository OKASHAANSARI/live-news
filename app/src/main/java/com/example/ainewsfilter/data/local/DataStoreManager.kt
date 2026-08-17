package com.example.ainewsfilter.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ai_news_filter_prefs")

@Singleton
class DataStoreManager @Inject constructor(private val context: Context) {

    companion object {
        private val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        private val KEY_SELECTED_INTERESTS = stringSetPreferencesKey("selected_interests")
        private val KEY_DARK_MODE = stringPreferencesKey("dark_mode") // "light", "dark", "system"
        private val KEY_NOTIFICATION_ENABLED = booleanPreferencesKey("notification_enabled")
        private val KEY_DIGEST_ENABLED = booleanPreferencesKey("digest_enabled")
    }

    val isOnboardingCompleted: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_ONBOARDING_COMPLETED] ?: false
    }

    val selectedInterests: Flow<Set<String>> = context.dataStore.data.map { preferences ->
        preferences[KEY_SELECTED_INTERESTS] ?: emptySet()
    }

    val darkMode: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_DARK_MODE] ?: "system"
    }

    val isNotificationEnabled: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_NOTIFICATION_ENABLED] ?: true
    }

    val isDigestEnabled: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_DIGEST_ENABLED] ?: true
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun setSelectedInterests(interests: Set<String>) {
        context.dataStore.edit { preferences ->
            preferences[KEY_SELECTED_INTERESTS] = interests
        }
    }

    suspend fun setDarkMode(mode: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_DARK_MODE] = mode
        }
    }

    suspend fun setNotificationEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_NOTIFICATION_ENABLED] = enabled
        }
    }

    suspend fun setDigestEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_DIGEST_ENABLED] = enabled
        }
    }
}
