package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.RaceAudio
import com.example.data.CarSpec
import com.example.data.GameMode
import com.example.data.GamePreferencesRepository
import com.example.data.GameScreen
import com.example.data.PersistedProgress
import com.example.data.SteeringMode
import com.example.data.TrackId
import com.example.data.carById
import com.example.data.trackById
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GamePreferencesRepository(application)
    val audio = RaceAudio()

    val progress: StateFlow<PersistedProgress> = repository.progressFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PersistedProgress(),
        )

    private val _currentScreen = MutableStateFlow(GameScreen.HOME)
    val currentScreen: StateFlow<GameScreen> = _currentScreen.asStateFlow()

    private val _raceSessionId = MutableStateFlow(0)
    val raceSessionId: StateFlow<Int> = _raceSessionId.asStateFlow()

    private val _showSettingsSheet = MutableStateFlow(false)
    val showSettingsSheet: StateFlow<Boolean> = _showSettingsSheet.asStateFlow()

    private val _garageFeedback = MutableStateFlow<String?>(null)
    val garageFeedback: StateFlow<String?> = _garageFeedback.asStateFlow()

    init {
        viewModelScope.launch {
            progress.collect { p ->
                audio.enabled = p.soundEnabled
            }
        }
    }

    fun startRace() {
        _raceSessionId.value += 1
        _currentScreen.value = GameScreen.RACE
    }

    fun openGarage() {
        _garageFeedback.value = null
        _currentScreen.value = GameScreen.GARAGE
    }

    fun goHome() {
        _currentScreen.value = GameScreen.HOME
    }

    fun openSettingsSheet() {
        _showSettingsSheet.value = true
    }

    fun closeSettingsSheet() {
        _showSettingsSheet.value = false
    }

    fun selectTrack(trackId: TrackId) {
        viewModelScope.launch { repository.selectTrack(trackId) }
    }

    fun selectMode(mode: GameMode) {
        viewModelScope.launch { repository.selectMode(mode) }
    }

    fun toggleSound() {
        viewModelScope.launch {
            val next = !progress.value.soundEnabled
            audio.enabled = next
            repository.setSoundEnabled(next)
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            audio.enabled = enabled
            repository.setSoundEnabled(enabled)
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setHapticsEnabled(enabled) }
    }

    fun setSteeringMode(mode: SteeringMode) {
        viewModelScope.launch { repository.setSteeringMode(mode) }
    }

    fun selectOrUnlockCar(car: CarSpec, onNotEnoughCoins: () -> Unit) {
        viewModelScope.launch {
            val current = progress.value
            if (car.id in current.unlockedCarIds) {
                repository.selectCar(car.id)
                _garageFeedback.value = null
            } else {
                val ok = repository.unlockCar(car)
                if (!ok) {
                    onNotEnoughCoins()
                    _garageFeedback.value = "Need ${car.costCoins - current.coins} more coins"
                } else {
                    _garageFeedback.value = "${car.name} unlocked"
                }
            }
        }
    }

    fun clearGarageFeedback() {
        _garageFeedback.value = null
    }

    fun recordRunCompleted(score: Int, distanceMeters: Int, coinsEarned: Int) {
        val snap = progress.value
        viewModelScope.launch {
            repository.recordRaceResult(
                score = score,
                distanceMeters = distanceMeters,
                coinsEarned = coinsEarned,
                trackId = snap.selectedTrackId,
                mode = snap.selectedMode,
                carId = snap.selectedCarId,
            )
        }
    }

    fun selectedCarSpec(): CarSpec = carById(progress.value.selectedCarId)
    fun selectedTrackPalette() = trackById(progress.value.selectedTrackId)
}
