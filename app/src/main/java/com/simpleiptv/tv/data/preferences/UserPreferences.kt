package com.simpleiptv.tv.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "simple_iptv_prefs")

data class LastPlayback(
    val channelId: Long,
    val playlistId: Long,
    val channelName: String,
    val channelUrl: String,
    val channelGroup: String,
    val channelLogo: String?,
    val playlistName: String,
    val positionMs: Long
)

class UserPreferences(private val context: Context) {

    private object Keys {
        val AUDIO_NORM_ENABLED = booleanPreferencesKey("audio_norm_enabled")
        val LAST_CHANNEL_ID = longPreferencesKey("last_channel_id")
        val LAST_PLAYLIST_ID = longPreferencesKey("last_playlist_id")
        val LAST_CHANNEL_NAME = stringPreferencesKey("last_channel_name")
        val LAST_CHANNEL_URL = stringPreferencesKey("last_channel_url")
        val LAST_CHANNEL_GROUP = stringPreferencesKey("last_channel_group")
        val LAST_CHANNEL_LOGO = stringPreferencesKey("last_channel_logo")
        val LAST_PLAYLIST_NAME = stringPreferencesKey("last_playlist_name")
        val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
        val LAST_OPENED_PLAYLIST_ID = longPreferencesKey("last_opened_playlist_id")
    }

    val audioNormalizationEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.AUDIO_NORM_ENABLED] ?: true
    }

    val lastOpenedPlaylistId: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[Keys.LAST_OPENED_PLAYLIST_ID]
    }

    val lastPlayback: Flow<LastPlayback?> = context.dataStore.data.map { prefs ->
        val channelId = prefs[Keys.LAST_CHANNEL_ID] ?: return@map null
        val url = prefs[Keys.LAST_CHANNEL_URL] ?: return@map null
        val name = prefs[Keys.LAST_CHANNEL_NAME] ?: return@map null
        LastPlayback(
            channelId = channelId,
            playlistId = prefs[Keys.LAST_PLAYLIST_ID] ?: 0L,
            channelName = name,
            channelUrl = url,
            channelGroup = prefs[Keys.LAST_CHANNEL_GROUP] ?: "Sin categoría",
            channelLogo = prefs[Keys.LAST_CHANNEL_LOGO],
            playlistName = prefs[Keys.LAST_PLAYLIST_NAME] ?: "Lista local",
            positionMs = prefs[Keys.LAST_POSITION_MS] ?: 0L
        )
    }

    suspend fun setAudioNormalizationEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUDIO_NORM_ENABLED] = enabled
        }
    }

    suspend fun saveLastPlayback(playback: LastPlayback) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_CHANNEL_ID] = playback.channelId
            prefs[Keys.LAST_PLAYLIST_ID] = playback.playlistId
            prefs[Keys.LAST_CHANNEL_NAME] = playback.channelName
            prefs[Keys.LAST_CHANNEL_URL] = playback.channelUrl
            prefs[Keys.LAST_CHANNEL_GROUP] = playback.channelGroup
            if (playback.channelLogo != null) {
                prefs[Keys.LAST_CHANNEL_LOGO] = playback.channelLogo
            } else {
                prefs.remove(Keys.LAST_CHANNEL_LOGO)
            }
            prefs[Keys.LAST_PLAYLIST_NAME] = playback.playlistName
            prefs[Keys.LAST_POSITION_MS] = playback.positionMs
        }
    }

    suspend fun updateLastPosition(positionMs: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_POSITION_MS] = positionMs
        }
    }

    suspend fun saveLastOpenedPlaylistId(playlistId: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_OPENED_PLAYLIST_ID] = playlistId
        }
    }
}
