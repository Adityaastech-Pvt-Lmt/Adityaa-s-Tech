package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.gameDataStore: DataStore<Preferences> by preferencesDataStore(name = "apex_drift_prefs")

class GamePreferencesRepository(private val context: Context) {

    private object Keys {
        val COINS = intPreferencesKey("coins")
        val BEST_SCORE = intPreferencesKey("best_score")
        val BEST_TIME_ATTACK = intPreferencesKey("best_time_attack")
        val UNLOCKED_CARS = stringSetPreferencesKey("unlocked_cars")
        val SELECTED_CAR = stringPreferencesKey("selected_car")
        val SELECTED_TRACK = stringPreferencesKey("selected_track")
        val SELECTED_MODE = stringPreferencesKey("selected_mode")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val STEERING_MODE = stringPreferencesKey("steering_mode")
        val RECORDS = stringPreferencesKey("records")
    }

    val progressFlow: Flow<PersistedProgress> = context.gameDataStore.data.map { prefs ->
        val trackRaw = prefs[Keys.SELECTED_TRACK] ?: TrackId.COASTAL.id
        val track = TrackId.entries.firstOrNull { it.id == trackRaw } ?: TrackId.COASTAL
        val modeRaw = prefs[Keys.SELECTED_MODE] ?: GameMode.ENDLESS.id
        val mode = GameMode.entries.firstOrNull { it.id == modeRaw } ?: GameMode.ENDLESS
        val steeringRaw = prefs[Keys.STEERING_MODE] ?: SteeringMode.TOUCH_DRAG.id
        val steering = SteeringMode.entries.firstOrNull { it.id == steeringRaw } ?: SteeringMode.TOUCH_DRAG
        val unlocked = (prefs[Keys.UNLOCKED_CARS] ?: emptySet()) + "viper_gt"
        val selectedCar = prefs[Keys.SELECTED_CAR]?.takeIf { it in unlocked } ?: "viper_gt"

        PersistedProgress(
            coins = prefs[Keys.COINS] ?: 150,
            bestScore = prefs[Keys.BEST_SCORE] ?: 0,
            bestTimeAttackScore = prefs[Keys.BEST_TIME_ATTACK] ?: 0,
            unlockedCarIds = unlocked,
            selectedCarId = selectedCar,
            selectedTrackId = track,
            selectedMode = mode,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            steeringMode = steering,
            records = decodeRecords(prefs[Keys.RECORDS].orEmpty()),
        )
    }

    suspend fun selectTrack(trackId: TrackId) {
        context.gameDataStore.edit { it[Keys.SELECTED_TRACK] = trackId.id }
    }

    suspend fun selectMode(mode: GameMode) {
        context.gameDataStore.edit { it[Keys.SELECTED_MODE] = mode.id }
    }

    suspend fun selectCar(carId: String) {
        context.gameDataStore.edit { it[Keys.SELECTED_CAR] = carId }
    }

    suspend fun unlockCar(car: CarSpec): Boolean {
        var unlockedSuccess = false
        context.gameDataStore.edit { prefs ->
            val currentCoins = prefs[Keys.COINS] ?: 150
            val currentUnlocked = (prefs[Keys.UNLOCKED_CARS] ?: emptySet()) + "viper_gt"
            if (car.id in currentUnlocked) {
                prefs[Keys.SELECTED_CAR] = car.id
                unlockedSuccess = true
            } else if (currentCoins >= car.costCoins) {
                prefs[Keys.COINS] = currentCoins - car.costCoins
                prefs[Keys.UNLOCKED_CARS] = currentUnlocked + car.id
                prefs[Keys.SELECTED_CAR] = car.id
                unlockedSuccess = true
            }
        }
        return unlockedSuccess
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.gameDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.gameDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setSteeringMode(mode: SteeringMode) {
        context.gameDataStore.edit { it[Keys.STEERING_MODE] = mode.id }
    }

    suspend fun recordRaceResult(
        score: Int,
        distanceMeters: Int,
        coinsEarned: Int,
        trackId: TrackId,
        mode: GameMode,
        carId: String,
    ) {
        context.gameDataStore.edit { prefs ->
            val currentCoins = prefs[Keys.COINS] ?: 150
            prefs[Keys.COINS] = currentCoins + coinsEarned.coerceAtLeast(0)

            if (mode == GameMode.ENDLESS) {
                val prevBest = prefs[Keys.BEST_SCORE] ?: 0
                if (score > prevBest) prefs[Keys.BEST_SCORE] = score
            } else {
                val prevBest = prefs[Keys.BEST_TIME_ATTACK] ?: 0
                if (score > prevBest) prefs[Keys.BEST_TIME_ATTACK] = score
            }

            if (score > 0) {
                val existing = decodeRecords(prefs[Keys.RECORDS].orEmpty())
                val updated = (existing + RunRecord(
                    score = score,
                    distanceMeters = distanceMeters,
                    trackId = trackId.id,
                    modeId = mode.id,
                    carId = carId,
                    timestampMs = System.currentTimeMillis(),
                )).sortedByDescending { it.score }.take(6)
                prefs[Keys.RECORDS] = encodeRecords(updated)
            }
        }
    }

    private fun encodeRecords(records: List<RunRecord>): String =
        records.joinToString(separator = ";") { r ->
            "${r.score},${r.distanceMeters},${r.trackId},${r.modeId},${r.carId},${r.timestampMs}"
        }

    private fun decodeRecords(raw: String): List<RunRecord> {
        if (raw.isBlank()) return emptyList()
        return raw.split(";").mapNotNull { entry ->
            val parts = entry.split(",")
            if (parts.size < 6) return@mapNotNull null
            val score = parts[0].toIntOrNull() ?: return@mapNotNull null
            val dist = parts[1].toIntOrNull() ?: return@mapNotNull null
            val ts = parts[5].toLongOrNull() ?: return@mapNotNull null
            RunRecord(
                score = score,
                distanceMeters = dist,
                trackId = parts[2],
                modeId = parts[3],
                carId = parts[4],
                timestampMs = ts,
            )
        }.sortedByDescending { it.score }
    }
}
