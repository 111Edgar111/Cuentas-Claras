package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cuentas_claras_prefs"
)

data class SyncMetadataPrefs(
    val autoSyncEnabled: Boolean = true,
    val lastSyncedAtIso: String? = null,
    val lastSyncLocalMillis: Long? = null,
    val syncedUserId: String? = null,
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HAS_SEEDED_SAMPLES = booleanPreferencesKey("has_seeded_samples")
        val AUTO_SYNC_ENABLED = booleanPreferencesKey("auto_sync_enabled")
        val LAST_SYNCED_AT_ISO = stringPreferencesKey("last_synced_at_iso")
        val LAST_SYNC_LOCAL_MILLIS = longPreferencesKey("last_sync_local_millis")
        val SYNCED_USER_ID = stringPreferencesKey("synced_user_id")
    }

    val themeMode: Flow<AppThemeMode> = context.userPreferencesDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE]
        raw?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() } ?: AppThemeMode.SYSTEM
    }

    val syncMetadata: Flow<SyncMetadataPrefs> = context.userPreferencesDataStore.data.map { prefs ->
        SyncMetadataPrefs(
            autoSyncEnabled = prefs[Keys.AUTO_SYNC_ENABLED] ?: true,
            lastSyncedAtIso = prefs[Keys.LAST_SYNCED_AT_ISO],
            lastSyncLocalMillis = prefs[Keys.LAST_SYNC_LOCAL_MILLIS],
            syncedUserId = prefs[Keys.SYNCED_USER_ID],
        )
    }

    suspend fun getSyncMetadataOnce(): SyncMetadataPrefs = syncMetadata.first()

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setAutoSyncEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.AUTO_SYNC_ENABLED] = enabled
        }
    }

    suspend fun updateSyncCheckpoint(
        userId: String,
        serverHighWaterIso: String?,
        localCompletedMillis: Long,
    ) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.SYNCED_USER_ID] = userId
            if (!serverHighWaterIso.isNullOrBlank()) {
                prefs[Keys.LAST_SYNCED_AT_ISO] = serverHighWaterIso
            }
            prefs[Keys.LAST_SYNC_LOCAL_MILLIS] = localCompletedMillis
        }
    }

    suspend fun clearSyncCheckpoint() {
        context.userPreferencesDataStore.edit { prefs ->
            prefs.remove(Keys.LAST_SYNCED_AT_ISO)
            prefs.remove(Keys.LAST_SYNC_LOCAL_MILLIS)
            prefs.remove(Keys.SYNCED_USER_ID)
        }
    }

    suspend fun hasSeededSamples(): Boolean {
        return context.userPreferencesDataStore.data.first()[Keys.HAS_SEEDED_SAMPLES] ?: false
    }

    suspend fun markSamplesSeeded() {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.HAS_SEEDED_SAMPLES] = true
        }
    }
}
