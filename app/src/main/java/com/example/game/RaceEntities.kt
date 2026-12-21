package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.data.CarSpec
import com.example.data.GameMode
import com.example.data.TrackPalette

enum class TrafficType {
    SEDAN,
    SPORT,
    SUV,
    TRUCK,
}

enum class PickupType {
    COIN,
    NITRO,
    SHIELD,
}

enum class RacePhase {
    COUNTDOWN,
    RACING,
    PAUSED,
    GAME_OVER,
}

enum class GameOverReason {
    WRECKED,
    TIME_UP,
}

enum class RaceEvent {
    COUNTDOWN_TICK,
    COUNTDOWN_GO,
    COIN,
    NITRO_PICKUP,
    SHIELD_PICKUP,
    SHIELD_BREAK,
    BOOST_PAD,
    NEAR_MISS,
    CHECKPOINT,
    CRASH,
    GAME_OVER,
    NITRO_ENGAGE,
}

/**
 * Coordinates in normalized road space:
 * x in [-1.0 .. 1.0] across the paved road width (-1 = left edge, +1 = right edge).
 * y in [0.0 .. 1.0] vertically down the screen (0 = top horizon, 1 = bottom edge).
 */
data class TrafficCar(
    val id: Long,
    var laneIndex: Int,
    var targetLaneIndex: Int,
    var x: Float,
    var y: Float,
    var speedFactor: Float, // relative to world scroll speed (e.g., 0.32..0.58)
    val type: TrafficType,
    val primaryColor: Color,
    val secondaryColor: Color,
    val halfWidthNorm: Float, // fraction of road half-width
    val halfHeightNorm: Float, // fraction of screen height
    var blinkerTimer: Float = 0f,
    var laneShiftCooldown: Float = 0f,
    var nearMissed: Boolean = false,
)

data class RoadPickup(
    val id: Long,
    var x: Float,
    var y: Float,
    val type: PickupType,
    var spinPhase: Float = 0f,
)

data class BoostPad(
    val id: Long,
    val laneIndex: Int,
    val x: Float,
    var y: Float,
    var triggered: Boolean = false,
)

data class RoadHazard(
    val id: Long,
    val x: Float,
    var y: Float,
    var hit: Boolean = false,
)

data class Particle(
    var x: Float, // road norm x
    var y: Float, // screen norm y
    var vx: Float,
    var vy: Float,
    var life: Float,
    var maxLife: Float,
    var sizePx: Float,
    val color: Color,
    val additiveGlow: Boolean = false,
)

data class SkidMark(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    var alpha: Float,
    val curveAtStart: Float,
)

data class FloatingPopup(
    val id: Long,
    var x: Float,
    var y: Float,
    val text: String,
    val color: Color,
    var life: Float,
    val maxLife: Float,
    val scale: Float = 1f,
)

data class SceneryProp(
    var y: Float,
    val side: Int, // -1 left, +1 right
    val kind: Int, // 0 tree/palm, 1 lamp, 2 sign/billboard
    val offsetExtra: Float, // extra distance past guardrail
    val scale: Float,
)

data class RainDrop(
    var x: Float,
    var y: Float,
    var speed: Float,
    var length: Float,
)

data class RaceHudSnapshot(
    val phase: RacePhase = RacePhase.COUNTDOWN,
    val countdownNumber: Int = 3,
    val score: Int = 0,
    val bestScore: Int = 0,
    val isNewBest: Boolean = false,
    val distanceMeters: Int = 0,
    val speedKmh: Int = 0,
    val topSpeedKmh: Int = 0,
    val armor: Int = 3,
    val maxArmor: Int = 3,
    val hasShield: Boolean = false,
    val nitro: Float = 0.65f,
    val nitroActive: Boolean = false,
    val coinsRun: Int = 0,
    val nearMissCount: Int = 0,
    val comboMultiplier: Int = 1,
    val comboProgress: Float = 0f,
    val timeRemainingSec: Float = 60f,
    val checkpointNumber: Int = 1,
    val gameOverReason: GameOverReason = GameOverReason.WRECKED,
)

class RaceWorldState(
    val car: CarSpec,
    val track: TrackPalette,
    val mode: GameMode,
    val previousBest: Int,
) {
    val laneCount = 4
    var phase: RacePhase = RacePhase.COUNTDOWN
    var countdownTimer: Float = 2.65f
    var lastCountdownInt: Int = 4

    // Road motion
    var roadScroll: Float = 0f // continuous phase for dashes/curbs
    var distanceMetersFloat: Float = 0f
    var roadTime: Float = 0f
    var currentCurve: Float = 0f // smooth horizontal bend visual offset
    var curveTarget: Float = 0f
    var curveShiftTimer: Float = 4f

    // Player physics
    var playerX: Float = 0.25f // slightly right of center in lane 2
    val playerY: Float = 0.80f
    var playerVx: Float = 0f
    var playerSteerAngle: Float = 0f // visual tilt -1..1
    var speed: Float = 0f // normalized screen-heights per second
    var targetCruiseSpeed: Float = 0.68f
    var maxSpeed: Float = 1.48f
    var isBraking: Boolean = false

    // Nitro & Powerups
    var nitro: Float = 0.65f
    var nitroActive: Boolean = false
    var boostPadTimer: Float = 0f
    var hasShield: Boolean = false
    var armor: Int = 3
    val maxArmor: Int = 3
    var invulnerableTimer: Float = 0f

    // Scoring & Combos
    var scoreFloat: Float = 0f
    var topSpeedKmh: Int = 0
    var coinsRun: Int = 0
    var nearMissCount: Int = 0
    var comboMultiplier: Int = 1
    var comboTimer: Float = 0f
    val comboMaxDuration: Float = 3.2f

    // Time attack
    var timeRemaining: Float = 55f
    var nextCheckpointMeters: Int = 600
    var checkpointNumber: Int = 1

    // Juice
    var hitstopTimer: Float = 0f
    var shakeIntensity: Float = 0f
    var flashAlpha: Float = 0f
    var flashColor: Color = Color(0xFFFF4D2D)
    var speedLinePhase: Float = 0f
    var gameOverReason: GameOverReason = GameOverReason.WRECKED
    var frameCounter: Int = 0

    // Entities
    var nextEntityId: Long = 1L
    val traffic = mutableListOf<TrafficCar>()
    val pickups = mutableListOf<RoadPickup>()
    val boostPads = mutableListOf<BoostPad>()
    val hazards = mutableListOf<RoadHazard>()
    val particles = mutableListOf<Particle>()
    val skidMarks = mutableListOf<SkidMark>()
    val popups = mutableListOf<FloatingPopup>()
    val scenery = mutableListOf<SceneryProp>()
    val rainDrops = mutableListOf<RainDrop>()

    // Spawn timers
    var trafficSpawnTimer: Float = 0.6f
    var pickupSpawnTimer: Float = 1.0f
    var boostPadSpawnTimer: Float = 5.5f
    var hazardSpawnTimer: Float = 7.0f
    var gantryScroll: Float = 0f

    // Input state
    var steerButtonInput: Float = 0f // -1 left, +1 right
    var dragTargetX: Float? = null
    var tiltInput: Float = 0f // -1..1
    var nitroButtonHeld: Boolean = false
    var previousSkidX: Float? = null

    fun laneCenter(laneIndex: Int): Float {
        val clamped = laneIndex.coerceIn(0, laneCount - 1)
        return -0.75f + clamped * 0.5f
    }

    fun toHudSnapshot(): RaceHudSnapshot {
        val scoreInt = scoreFloat.toInt()
        val displayBest = maxOf(previousBest, scoreInt)
        return RaceHudSnapshot(
            phase = phase,
            countdownNumber = when {
                countdownTimer > 1.75f -> 3
                countdownTimer > 0.90f -> 2
                countdownTimer > 0.15f -> 1
                else -> 0
            },
            score = scoreInt,
            bestScore = displayBest,
            isNewBest = scoreInt > previousBest && previousBest >= 0 && scoreInt > 0,
            distanceMeters = distanceMetersFloat.toInt(),
            speedKmh = (speed * 265f).toInt().coerceIn(0, 420),
            topSpeedKmh = topSpeedKmh,
            armor = armor,
            maxArmor = maxArmor,
            hasShield = hasShield,
            nitro = nitro.coerceIn(0f, 1f),
            nitroActive = nitroActive || boostPadTimer > 0f,
            coinsRun = coinsRun,
            nearMissCount = nearMissCount,
            comboMultiplier = comboMultiplier,
            comboProgress = if (comboMultiplier > 1) (comboTimer / comboMaxDuration).coerceIn(0f, 1f) else 0f,
            timeRemainingSec = timeRemaining.coerceAtLeast(0f),
            checkpointNumber = checkpointNumber,
            gameOverReason = gameOverReason,
        )
    }
}
