package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.GameMode
import com.example.data.GameScreen
import com.example.data.carById
import com.example.data.trackById
import com.example.ui.components.SettingsRecordsSheet
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RaceScreen
import com.example.ui.theme.ApexDriftTheme
import com.example.ui.theme.CarbonAbyss
import com.example.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            ApexDriftTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = CarbonAbyss,
                ) {
                    ApexDriftApp()
                }
            }
        }
    }
}

@Composable
fun ApexDriftApp(viewModel: GameViewModel = viewModel()) {
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val raceSessionId by viewModel.raceSessionId.collectAsStateWithLifecycle()
    val showSettings by viewModel.showSettingsSheet.collectAsStateWithLifecycle()
    val garageFeedback by viewModel.garageFeedback.collectAsStateWithLifecycle()

    Crossfade(
        targetState = currentScreen,
        animationSpec = tween(220),
        label = "screen_crossfade",
    ) { screen ->
        when (screen) {
            GameScreen.HOME -> HomeScreen(
                progress = progress,
                onPlay = { viewModel.startRace() },
                onOpenGarage = { viewModel.openGarage() },
                onOpenSettings = { viewModel.openSettingsSheet() },
                onToggleSound = { viewModel.toggleSound() },
                onSelectTrack = { viewModel.selectTrack(it) },
                onSelectMode = { viewModel.selectMode(it) },
            )
            GameScreen.GARAGE -> GarageScreen(
                progress = progress,
                feedbackMessage = garageFeedback,
                onBack = { viewModel.goHome() },
                onSelectOrUnlockCar = { car ->
                    viewModel.selectOrUnlockCar(car) {
                        // Feedback state already shown cleanly in UI
                    }
                },
                onClearFeedback = { viewModel.clearGarageFeedback() },
            )
            GameScreen.RACE -> {
                val previousBest = if (progress.selectedMode == GameMode.ENDLESS) {
                    progress.bestScore
                } else {
                    progress.bestTimeAttackScore
                }
                RaceScreen(
                    sessionId = raceSessionId,
                    car = carById(progress.selectedCarId),
                    track = trackById(progress.selectedTrackId),
                    mode = progress.selectedMode,
                    previousBest = previousBest,
                    steeringMode = progress.steeringMode,
                    hapticsEnabled = progress.hapticsEnabled,
                    audio = viewModel.audio,
                    onRunCompleted = { score, distanceMeters, coinsEarned ->
                        viewModel.recordRunCompleted(score, distanceMeters, coinsEarned)
                    },
                    onRestart = { viewModel.startRace() },
                    onOpenGarage = { viewModel.openGarage() },
                    onExitHome = { viewModel.goHome() },
                )
            }
        }
    }

    if (showSettings) {
        SettingsRecordsSheet(
            progress = progress,
            onDismiss = { viewModel.closeSettingsSheet() },
            onToggleSound = { viewModel.setSoundEnabled(it) },
            onToggleHaptics = { viewModel.setHapticsEnabled(it) },
            onSelectSteering = { viewModel.setSteeringMode(it) },
        )
    }
}
