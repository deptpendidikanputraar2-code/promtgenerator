package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ConnectivityMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.syncPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "promptforge_sync_prefs"
)

data class UserSyncPreferences(
    val connectivityMode: ConnectivityMode = ConnectivityMode.HYBRID_SYNC,
    val darkTheme: Boolean = true,
    val defaultRestEndpoint: String = "https://jsonplaceholder.typicode.com/posts/1"
)

class SyncPreferencesRepository(context: Context) {
    private val dataStore = context.applicationContext.syncPrefsDataStore

    private object Keys {
        val CONNECTIVITY_MODE = stringPreferencesKey("connectivity_mode")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val DEFAULT_REST_ENDPOINT = stringPreferencesKey("default_rest_endpoint")
    }

    val preferencesFlow: Flow<UserSyncPreferences> = dataStore.data.map { prefs ->
        UserSyncPreferences(
            connectivityMode = ConnectivityMode.fromRaw(
                prefs[Keys.CONNECTIVITY_MODE] ?: ConnectivityMode.HYBRID_SYNC.name
            ),
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            defaultRestEndpoint = prefs[Keys.DEFAULT_REST_ENDPOINT]
                ?: "https://jsonplaceholder.typicode.com/posts/1"
        )
    }

    suspend fun setConnectivityMode(mode: ConnectivityMode) {
        dataStore.edit { prefs ->
            prefs[Keys.CONNECTIVITY_MODE] = mode.name
        }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.DARK_THEME] = enabled
        }
    }

    suspend fun setDefaultRestEndpoint(url: String) {
        dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_REST_ENDPOINT] = url.trim().take(500)
        }
    }
}
