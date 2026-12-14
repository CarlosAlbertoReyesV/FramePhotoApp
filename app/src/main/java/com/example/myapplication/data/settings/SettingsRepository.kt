package com.example.myapplication.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.myapplication.model.FrameSettings
import com.example.myapplication.model.PhotoFilter
import com.example.myapplication.model.SlideInterval
import com.example.myapplication.model.TransitionEffect
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "aura_frame_settings")

interface SettingsDataSource {
    val settingsFlow: Flow<FrameSettings>
    suspend fun updateFilter(filter: PhotoFilter)
    suspend fun updateTransition(effect: TransitionEffect)
    suspend fun updateInterval(interval: SlideInterval)
    suspend fun setKenBurns(enabled: Boolean)
    suspend fun setShuffle(enabled: Boolean)
    suspend fun setShowClock(enabled: Boolean)
}

class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>,
) : SettingsDataSource {

    override val settingsFlow: Flow<FrameSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs ->
            FrameSettings(
                filter = PhotoFilter.fromNameOrDefault(prefs[KEY_FILTER]),
                transition = TransitionEffect.fromNameOrDefault(prefs[KEY_TRANSITION]),
                interval = SlideInterval.fromSecondsOrDefault(prefs[KEY_INTERVAL_SECONDS]),
                kenBurnsEnabled = prefs[KEY_KEN_BURNS] ?: true,
                shuffleEnabled = prefs[KEY_SHUFFLE] ?: false,
                showClockOverlay = prefs[KEY_SHOW_CLOCK] ?: true,
            )
        }

    override suspend fun updateFilter(filter: PhotoFilter) {
        dataStore.edit { it[KEY_FILTER] = filter.name }
    }

    override suspend fun updateTransition(effect: TransitionEffect) {
        dataStore.edit { it[KEY_TRANSITION] = effect.name }
    }

    override suspend fun updateInterval(interval: SlideInterval) {
        dataStore.edit { it[KEY_INTERVAL_SECONDS] = interval.seconds }
    }

    override suspend fun setKenBurns(enabled: Boolean) {
        dataStore.edit { it[KEY_KEN_BURNS] = enabled }
    }

    override suspend fun setShuffle(enabled: Boolean) {
        dataStore.edit { it[KEY_SHUFFLE] = enabled }
    }

    override suspend fun setShowClock(enabled: Boolean) {
        dataStore.edit { it[KEY_SHOW_CLOCK] = enabled }
    }

    private companion object {
        val KEY_FILTER = stringPreferencesKey("photo_filter")
        val KEY_TRANSITION = stringPreferencesKey("transition_effect")
        val KEY_INTERVAL_SECONDS = intPreferencesKey("slide_interval_seconds")
        val KEY_KEN_BURNS = booleanPreferencesKey("ken_burns_enabled")
        val KEY_SHUFFLE = booleanPreferencesKey("shuffle_enabled")
        val KEY_SHOW_CLOCK = booleanPreferencesKey("show_clock_overlay")
    }
}
