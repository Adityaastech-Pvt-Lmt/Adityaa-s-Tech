package com.example.data

import androidx.compose.ui.graphics.Color

enum class GameScreen {
    HOME,
    RACE,
    GARAGE,
}

enum class GameMode(val id: String, val label: String) {
    ENDLESS("endless", "ENDLESS"),
    TIME_ATTACK("time_attack", "TIME ATTACK"),
}

enum class SteeringMode(val id: String) {
    TOUCH_DRAG("touch_drag"),
    TILT("tilt"),
}

enum class CarBodyStyle {
    GT_COUPE,
    WEDGE_RS,
    AERO_PROTOTYPE,
    HYPER_X,
}

data class CarSpec(
    val id: String,
    val name: String,
    val classLabel: String,
    val costCoins: Int,
    val primaryColor: Color,
    val secondaryColor: Color,
    val stripeColor: Color,
    val accentGlow: Color,
    val bodyStyle: CarBodyStyle,
    val topSpeedStat: Int,      // 1..100 for bar
    val handlingStat: Int,      // 1..100 for bar
    val nitroStat: Int,         // 1..100 for bar
    val speedMultiplier: Float, // affects base & max speed
    val handlingMultiplier: Float, // affects lateral steering velocity
    val nitroCapacityMultiplier: Float,
)

val CarCatalog: List<CarSpec> = listOf(
    CarSpec(
        id = "viper_gt",
        name = "VIPER GT",
        classLabel = "GT CLASS",
        costCoins = 0,
        primaryColor = Color(0xFFFF432E),
        secondaryColor = Color(0xFF1F2733),
        stripeColor = Color(0xFFF3F6FB),
        accentGlow = Color(0xFFFF7A59),
        bodyStyle = CarBodyStyle.GT_COUPE,
        topSpeedStat = 72,
        handlingStat = 74,
        nitroStat = 68,
        speedMultiplier = 1.00f,
        handlingMultiplier = 1.00f,
        nitroCapacityMultiplier = 1.00f,
    ),
    CarSpec(
        id = "solaris_rs",
        name = "SOLARIS RS",
        classLabel = "TRACK SPEC",
        costCoins = 450,
        primaryColor = Color(0xFFFFB020),
        secondaryColor = Color(0xFF1B1F27),
        stripeColor = Color(0xFF0E131B),
        accentGlow = Color(0xFFFFD86B),
        bodyStyle = CarBodyStyle.WEDGE_RS,
        topSpeedStat = 82,
        handlingStat = 78,
        nitroStat = 76,
        speedMultiplier = 1.08f,
        handlingMultiplier = 1.06f,
        nitroCapacityMultiplier = 1.12f,
    ),
    CarSpec(
        id = "cobalt_aero",
        name = "COBALT AERO",
        classLabel = "PROTOTYPE",
        costCoins = 950,
        primaryColor = Color(0xFF00C2FF),
        secondaryColor = Color(0xFF102032),
        stripeColor = Color(0xFFE9F8FF),
        accentGlow = Color(0xFF5CF2FF),
        bodyStyle = CarBodyStyle.AERO_PROTOTYPE,
        topSpeedStat = 88,
        handlingStat = 94,
        nitroStat = 84,
        speedMultiplier = 1.13f,
        handlingMultiplier = 1.20f,
        nitroCapacityMultiplier = 1.22f,
    ),
    CarSpec(
        id = "phantom_x",
        name = "PHANTOM X",
        classLabel = "HYPER",
        costCoins = 1800,
        primaryColor = Color(0xFFF1F5FB),
        secondaryColor = Color(0xFF161D29),
        stripeColor = Color(0xFFFF4D2D),
        accentGlow = Color(0xFF00E5FF),
        bodyStyle = CarBodyStyle.HYPER_X,
        topSpeedStat = 98,
        handlingStat = 92,
        nitroStat = 98,
        speedMultiplier = 1.20f,
        handlingMultiplier = 1.18f,
        nitroCapacityMultiplier = 1.38f,
    ),
)

enum class TrackId(val id: String) {
    COASTAL("coastal"),
    ALPINE("alpine"),
    TOKYO("tokyo"),
}

data class TrackPalette(
    val trackId: TrackId,
    val name: String,
    val shoulderOuter: Color,
    val shoulderInner: Color,
    val roadBase: Color,
    val roadCenterTint: Color,
    val rumbleA: Color,
    val rumbleB: Color,
    val laneDash: Color,
    val edgeLine: Color,
    val guardrail: Color,
    val accent: Color,
    val fogTint: Color,
    val lampColor: Color,
    val hasRain: Boolean,
    val hasGantries: Boolean,
    val treeTint: Color,
)

val TrackCatalog: List<TrackPalette> = listOf(
    TrackPalette(
        trackId = TrackId.COASTAL,
        name = "COASTAL",
        shoulderOuter = Color(0xFF1A252C),
        shoulderInner = Color(0xFF2B2A26),
        roadBase = Color(0xFF1A1F28),
        roadCenterTint = Color(0xFF252B36),
        rumbleA = Color(0xFFFF4D2D),
        rumbleB = Color(0xFFECEFF4),
        laneDash = Color(0xFFF7BE6D),
        edgeLine = Color(0xFFFFE5B8),
        guardrail = Color(0xFF8C97A8),
        accent = Color(0xFFFF7A45),
        fogTint = Color(0x33FF6B3D),
        lampColor = Color(0xFFFFC272),
        hasRain = false,
        hasGantries = false,
        treeTint = Color(0xFF18362D),
    ),
    TrackPalette(
        trackId = TrackId.ALPINE,
        name = "ALPINE",
        shoulderOuter = Color(0xFF101B22),
        shoulderInner = Color(0xFF222E38),
        roadBase = Color(0xFF171D26),
        roadCenterTint = Color(0xFF212936),
        rumbleA = Color(0xFFFFB020),
        rumbleB = Color(0xFF263040),
        laneDash = Color(0xFFDDE7F5),
        edgeLine = Color(0xFF91A6C2),
        guardrail = Color(0xFF9AAEC4),
        accent = Color(0xFFFFB020),
        fogTint = Color(0x285685A8),
        lampColor = Color(0xFFFFD88A),
        hasRain = false,
        hasGantries = true,
        treeTint = Color(0xFF15342E),
    ),
    TrackPalette(
        trackId = TrackId.TOKYO,
        name = "TOKYO",
        shoulderOuter = Color(0xFF0A111D),
        shoulderInner = Color(0xFF162133),
        roadBase = Color(0xFF111622),
        roadCenterTint = Color(0xFF1B2335),
        rumbleA = Color(0xFF00E5FF),
        rumbleB = Color(0xFFFF3366),
        laneDash = Color(0xFF5CF2FF),
        edgeLine = Color(0xFFFF4F7A),
        guardrail = Color(0xFF5E7190),
        accent = Color(0xFF00E5FF),
        fogTint = Color(0x2E00D4FF),
        lampColor = Color(0xFF6EF5FF),
        hasRain = true,
        hasGantries = true,
        treeTint = Color(0xFF12233A),
    ),
)

data class RunRecord(
    val score: Int,
    val distanceMeters: Int,
    val trackId: String,
    val modeId: String,
    val carId: String,
    val timestampMs: Long,
)

data class PersistedProgress(
    val coins: Int = 150,
    val bestScore: Int = 0,
    val bestTimeAttackScore: Int = 0,
    val unlockedCarIds: Set<String> = setOf("viper_gt"),
    val selectedCarId: String = "viper_gt",
    val selectedTrackId: TrackId = TrackId.COASTAL,
    val selectedMode: GameMode = GameMode.ENDLESS,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val steeringMode: SteeringMode = SteeringMode.TOUCH_DRAG,
    val records: List<RunRecord> = emptyList(),
)

fun carById(id: String): CarSpec = CarCatalog.firstOrNull { it.id == id } ?: CarCatalog.first()
fun trackById(id: TrackId): TrackPalette = TrackCatalog.firstOrNull { it.trackId == id } ?: TrackCatalog.first()
fun trackNameById(id: String): String = TrackCatalog.firstOrNull { it.trackId.id == id }?.name ?: "COASTAL"
