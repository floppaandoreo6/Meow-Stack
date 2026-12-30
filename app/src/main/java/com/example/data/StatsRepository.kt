package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.gameDataStore: DataStore<Preferences> by preferencesDataStore(name = "meow_stack_prefs")

class StatsRepository(private val context: Context) {

    private object Keys {
        val BEST_STACK = intPreferencesKey("best_stack")
        val BEST_GOOF = intPreferencesKey("best_goof")
        val BEST_ZEN = intPreferencesKey("best_zen")
        val BEST_BENGAL = intPreferencesKey("best_bengal")
        val MAX_HEIGHT = intPreferencesKey("max_height")
        val TOTAL_STACKED = intPreferencesKey("total_stacked")
        val DISCOVERED = stringSetPreferencesKey("discovered_ids")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    }

    val statsFlow: Flow<SavedStats> = context.gameDataStore.data.map { prefs ->
        SavedStats(
            bestStack = prefs[Keys.BEST_STACK] ?: 0,
            bestGoof = prefs[Keys.BEST_GOOF] ?: 0,
            bestZen = prefs[Keys.BEST_ZEN] ?: 0,
            bestBengal = prefs[Keys.BEST_BENGAL] ?: 0,
            maxHeightMeters = prefs[Keys.MAX_HEIGHT] ?: 0,
            totalStacked = prefs[Keys.TOTAL_STACKED] ?: 0,
            discoveredIds = prefs[Keys.DISCOVERED] ?: emptySet(),
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true
        )
    }

    suspend fun recordRunResult(
        mode: GameMode,
        score: Int,
        heightMeters: Int,
        stackedCount: Int
    ): Boolean {
        var isNewBest = false
        context.gameDataStore.edit { prefs ->
            val key = when (mode) {
                GameMode.STACK -> Keys.BEST_STACK
                GameMode.GOOF -> Keys.BEST_GOOF
                GameMode.ZEN -> Keys.BEST_ZEN
                GameMode.BENGAL -> Keys.BEST_BENGAL
            }
            val prevBest = prefs[key] ?: 0
            if (score > prevBest) {
                prefs[key] = score
                isNewBest = true
            }
            val prevMaxH = prefs[Keys.MAX_HEIGHT] ?: 0
            if (heightMeters > prevMaxH) {
                prefs[Keys.MAX_HEIGHT] = heightMeters
            }
            prefs[Keys.TOTAL_STACKED] = (prefs[Keys.TOTAL_STACKED] ?: 0) + stackedCount
        }
        return isNewBest
    }

    suspend fun markDiscovered(kindId: String) {
        context.gameDataStore.edit { prefs ->
            val current = prefs[Keys.DISCOVERED] ?: emptySet()
            if (kindId !in current) {
                prefs[Keys.DISCOVERED] = current + kindId
            }
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.gameDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.gameDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }
}
