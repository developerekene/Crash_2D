package com.devekene.crash.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.crashDataStore: DataStore<Preferences> by preferencesDataStore(name = "crash_arcade_prefs")

data class PlayerCareerStats(
    val bestScore: Int = 0,
    val bestTimeSeconds: Float = 0f,
    val totalRuns: Int = 0,
    val bestNearMisses: Int = 0,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true
)

class GameStatsRepository(private val context: Context) {

    private object Keys {
        val BEST_SCORE = intPreferencesKey("best_score")
        val BEST_TIME_SECONDS = floatPreferencesKey("best_time_seconds")
        val TOTAL_RUNS = intPreferencesKey("total_runs")
        val BEST_NEAR_MISSES = intPreferencesKey("best_near_misses")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    }

    val statsFlow: Flow<PlayerCareerStats> = context.crashDataStore.data.map { prefs ->
        PlayerCareerStats(
            bestScore = prefs[Keys.BEST_SCORE] ?: 0,
            bestTimeSeconds = prefs[Keys.BEST_TIME_SECONDS] ?: 0f,
            totalRuns = prefs[Keys.TOTAL_RUNS] ?: 0,
            bestNearMisses = prefs[Keys.BEST_NEAR_MISSES] ?: 0,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true
        )
    }

    suspend fun recordRunResult(score: Int, timeSeconds: Float, nearMisses: Int) {
        context.crashDataStore.edit { prefs ->
            val currentBest = prefs[Keys.BEST_SCORE] ?: 0
            if (score > currentBest) {
                prefs[Keys.BEST_SCORE] = score
            }
            val currentBestTime = prefs[Keys.BEST_TIME_SECONDS] ?: 0f
            if (timeSeconds > currentBestTime) {
                prefs[Keys.BEST_TIME_SECONDS] = timeSeconds
            }
            val currentBestNearMiss = prefs[Keys.BEST_NEAR_MISSES] ?: 0
            if (nearMisses > currentBestNearMiss) {
                prefs[Keys.BEST_NEAR_MISSES] = nearMisses
            }
            prefs[Keys.TOTAL_RUNS] = (prefs[Keys.TOTAL_RUNS] ?: 0) + 1
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.crashDataStore.edit { prefs ->
            prefs[Keys.SOUND_ENABLED] = enabled
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.crashDataStore.edit { prefs ->
            prefs[Keys.HAPTICS_ENABLED] = enabled
        }
    }
}
