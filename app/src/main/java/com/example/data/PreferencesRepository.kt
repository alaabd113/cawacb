package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.example.domain.Observation
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.EngineSettings
import com.example.domain.RenderQuality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.cosmosDataStore by preferencesDataStore(name = "cosmos_ix_prefs")

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val DETAIL_MAPS = booleanPreferencesKey("detail_maps")
        val QUALITY = stringPreferencesKey("render_quality")
        val EXPOSURE = floatPreferencesKey("exposure")
        val BLOOM = booleanPreferencesKey("hdr_bloom")
        val ORBITS = booleanPreferencesKey("show_orbits")
        val LABELS = booleanPreferencesKey("show_labels")
        val CONSTELLATIONS = booleanPreferencesKey("show_constellations")
        val ASTEROIDS = booleanPreferencesKey("show_asteroids")
        val AURORAS = booleanPreferencesKey("show_auroras")
        val DUST = booleanPreferencesKey("show_dust")
        val NIGHTS = stringSetPreferencesKey("saved_observations")
        val CLOUDS = booleanPreferencesKey("show_clouds")
        val TRUE_SCALE = booleanPreferencesKey("true_scale")
        val GRID = booleanPreferencesKey("space_grid")
        val CITY_ID = stringPreferencesKey("selected_city")
    }

    val savedNights: Flow<List<Observation>> = context.cosmosDataStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map { prefs -> prefs[Keys.NIGHTS].orEmpty().mapNotNull { Observation.parse(it) }.sortedBy { it.epoch } }

    suspend fun toggleNight(item: Observation) {
        context.cosmosDataStore.edit { prefs ->
            val set = prefs[Keys.NIGHTS].orEmpty()
            prefs[Keys.NIGHTS] = if (item.key in set) set - item.key else set + item.key
        }
    }

    val savedSettings: Flow<Pair<EngineSettings, String>> = context.cosmosDataStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map { prefs ->
            val qualityName = prefs[Keys.QUALITY] ?: RenderQuality.ULTRA_8K.name
            val quality = runCatching { RenderQuality.valueOf(qualityName) }.getOrDefault(RenderQuality.ULTRA_8K)
            val settings = EngineSettings(
                quality = quality,
                liveClouds = prefs[Keys.CLOUDS] ?: true,
                trueScale = prefs[Keys.TRUE_SCALE] ?: false,
                spacetimeGrid = prefs[Keys.GRID] ?: false,
                detailMaps = prefs[Keys.DETAIL_MAPS] ?: false,
                exposure = prefs[Keys.EXPOSURE] ?: 1.08f,
                hdrBloom = prefs[Keys.BLOOM] ?: true,
                orbits = prefs[Keys.ORBITS] ?: true,
                labels = prefs[Keys.LABELS] ?: true,
                constellations = prefs[Keys.CONSTELLATIONS] ?: true,
                asteroidBelt = prefs[Keys.ASTEROIDS] ?: true,
                auroras = prefs[Keys.AURORAS] ?: true,
                cosmicDust = prefs[Keys.DUST] ?: true
            )
            val cityId = prefs[Keys.CITY_ID] ?: "beirut"
            settings to cityId
        }

    suspend fun saveSettings(settings: EngineSettings, cityId: String) {
        context.cosmosDataStore.edit { prefs ->
            prefs[Keys.CLOUDS] = settings.liveClouds
            prefs[Keys.TRUE_SCALE] = settings.trueScale
            prefs[Keys.GRID] = settings.spacetimeGrid
            prefs[Keys.DETAIL_MAPS] = settings.detailMaps
            prefs[Keys.QUALITY] = settings.quality.name
            prefs[Keys.EXPOSURE] = settings.exposure
            prefs[Keys.BLOOM] = settings.hdrBloom
            prefs[Keys.ORBITS] = settings.orbits
            prefs[Keys.LABELS] = settings.labels
            prefs[Keys.CONSTELLATIONS] = settings.constellations
            prefs[Keys.ASTEROIDS] = settings.asteroidBelt
            prefs[Keys.AURORAS] = settings.auroras
            prefs[Keys.DUST] = settings.cosmicDust
            prefs[Keys.CITY_ID] = cityId
        }
    }
}
