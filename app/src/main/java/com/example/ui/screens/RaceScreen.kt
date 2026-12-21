package com.example.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.audio.RaceAudio
import com.example.data.CarSpec
import com.example.data.GameMode
import com.example.data.SteeringMode
import com.example.data.TrackPalette
import com.example.game.GameOverReason
import com.example.game.RaceEngine
import com.example.game.RaceEvent
import com.example.game.RaceHudSnapshot
import com.example.game.RacePhase
import com.example.game.RaceWorldState
import com.example.ui.canvas.RaceCanvas
import com.example.ui.theme.ApexAmber
import com.example.ui.theme.ApexCoral
import com.example.ui.theme.AsphaltCard
import com.example.ui.theme.AsphaltOutline
import com.example.ui.theme.AsphaltSurface
import com.example.ui.theme.CarbonAbyss
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.ShieldEmerald
import com.example.ui.theme.TitaniumMuted
import com.example.ui.theme.TitaniumWhite
import kotlinx.coroutines.isActive

@Composable
fun RaceScreen(
    sessionId: Int,
    car: CarSpec,
    track: TrackPalette,
    mode: GameMode,
    previousBest: Int,
    steeringMode: SteeringMode,
    hapticsEnabled: Boolean,
    audio: RaceAudio,
    onRunCompleted: (score: Int, distanceMeters: Int, coinsEarned: Int) -> Unit,
    onRestart: () -> Unit,
    onOpenGarage: () -> Unit,
    onExitHome: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val focusRequester = remember { FocusRequester() }

    val engine = remember(sessionId) { RaceEngine() }
    val world = remember(sessionId) {
        RaceWorldState(
            car = car,
            track = track,
            mode = mode,
            previousBest = previousBest,
        ).also { engine.seedWorld(it) }
    }

    var frameTick by remember(sessionId) { mutableLongStateOf(0L) }
    var hud by remember(sessionId) { mutableStateOf(world.toHudSnapshot()) }
    var resultSaved by remember(sessionId) { mutableStateOf(false) }

    var leftPressed by remember(sessionId) { mutableStateOf(false) }
    var rightPressed by remember(sessionId) { mutableStateOf(false) }
    var wheelSteerInput by remember(sessionId) { mutableFloatStateOf(0f) }
    var nitroHeld by remember(sessionId) { mutableStateOf(false) }

    val effectiveSteerInput = when {
        kotlin.math.abs(wheelSteerInput) > 0.01f -> wheelSteerInput
        leftPressed && !rightPressed -> -1f
        rightPressed && !leftPressed -> 1f
        else -> 0f
    }

    // Sync controller inputs cleanly into world physics state
    LaunchedEffect(effectiveSteerInput, nitroHeld) {
        world.steerButtonInput = effectiveSteerInput
        world.nitroButtonHeld = nitroHeld
    }

    // Request keyboard focus for hardware keys / emulator preview
    LaunchedEffect(sessionId) {
        runCatching { focusRequester.requestFocus() }
    }

    // Hardware back pauses active race or returns home on Game Over
    BackHandler {
        when (world.phase) {
            RacePhase.RACING, RacePhase.COUNTDOWN -> {
                world.phase = RacePhase.PAUSED
                hud = world.toHudSnapshot()
            }
            RacePhase.PAUSED -> onExitHome()
            RacePhase.GAME_OVER -> onExitHome()
        }
    }

    // Auto-pause when app goes to background
    DisposableEffect(lifecycleOwner, world) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE && world.phase == RacePhase.RACING) {
                world.phase = RacePhase.PAUSED
                hud = world.toHudSnapshot()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Optional Accelerometer tilt steering
    DisposableEffect(steeringMode, sessionId) {
        if (steeringMode != SteeringMode.TILT) {
            world.tiltInput = 0f
            return@DisposableEffect onDispose {}
        }
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensorManager == null || accelerometer == null) {
            return@DisposableEffect onDispose {}
        }
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                // Tilt left gives positive X; invert so tilting right steers right
                val raw = (-event.values[0] / 4.2f).coerceIn(-1f, 1f)
                world.tiltInput = if (kotlin.math.abs(raw) < 0.08f) 0f else raw
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_GAME)
        onDispose {
            sensorManager.unregisterListener(listener)
            world.tiltInput = 0f
        }
    }

    // 60fps Game Loop
    LaunchedEffect(sessionId) {
        var lastFrameNs = 0L
        var uiThrottle = 0
        while (isActive) {
            withFrameNanos { nowNs ->
                val dt = if (lastFrameNs == 0L) 0.016f else (nowNs - lastFrameNs) / 1_000_000_000f
                lastFrameNs = nowNs

                engine.step(world, dt) { event ->
                    audio.play(event)
                    if (hapticsEnabled) {
                        when (event) {
                            RaceEvent.CRASH, RaceEvent.SHIELD_BREAK ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            RaceEvent.NEAR_MISS, RaceEvent.BOOST_PAD, RaceEvent.CHECKPOINT ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            else -> Unit
                        }
                    }
                }

                frameTick++
                uiThrottle++
                // Update Compose HUD snapshot smoothly (~30Hz or immediately on phase changes)
                if (uiThrottle >= 2 || world.phase != hud.phase) {
                    uiThrottle = 0
                    val nextHud = world.toHudSnapshot()
                    hud = nextHud
                    if (nextHud.phase == RacePhase.GAME_OVER && !resultSaved) {
                        resultSaved = true
                        val totalCoins = nextHud.coinsRun + (nextHud.score / 250)
                        onRunCompleted(nextHud.score, nextHud.distanceMeters, totalCoins)
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CarbonAbyss)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                val isDown = keyEvent.type == KeyEventType.KeyDown
                val isUp = keyEvent.type == KeyEventType.KeyUp
                when (keyEvent.key) {
                    Key.DirectionLeft, Key.A -> {
                        if (isDown) leftPressed = true
                        if (isUp) leftPressed = false
                        true
                    }
                    Key.DirectionRight, Key.D -> {
                        if (isDown) rightPressed = true
                        if (isUp) rightPressed = false
                        true
                    }
                    Key.Spacebar, Key.DirectionUp, Key.W -> {
                        if (isDown) nitroHeld = true
                        if (isUp) nitroHeld = false
                        true
                    }
                    Key.P, Key.Escape -> {
                        if (isDown && world.phase == RacePhase.RACING) {
                            world.phase = RacePhase.PAUSED
                            hud = world.toHudSnapshot()
                        } else if (isDown && world.phase == RacePhase.PAUSED) {
                            world.phase = RacePhase.RACING
                            hud = world.toHudSnapshot()
                        }
                        true
                    }
                    Key.R -> {
                        if (isDown && world.phase == RacePhase.GAME_OVER) onRestart()
                        true
                    }
                    else -> false
                }
            },
    ) {
        // 1. Live 60fps Highway Canvas
        RaceCanvas(
            world = world,
            frameTick = frameTick,
            modifier = Modifier
                .fillMaxSize()
                // Smooth drag-to-steer directly across the entire road!
                .pointerInput(sessionId) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (world.phase == RacePhase.RACING) {
                            val roadHalfW = (size.width * 0.42f).coerceAtMost(310f * density)
                            val initialOffset = ((down.position.x - size.width * 0.5f) / roadHalfW)
                                .coerceIn(-0.92f, 0.92f)
                            world.dragTargetX = initialOffset
                        }
                        try {
                            do {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull()
                                if (change != null && change.pressed && world.phase == RacePhase.RACING) {
                                    val roadHalfW = (size.width * 0.42f).coerceAtMost(310f * density)
                                    val normX = ((change.position.x - size.width * 0.5f) / roadHalfW)
                                        .coerceIn(-0.92f, 0.92f)
                                    world.dragTargetX = normX
                                }
                            } while (event.changes.any { it.pressed })
                        } finally {
                            world.dragTargetX = null
                        }
                    }
                },
        )

        // 2. Active HUD Overlay
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Telemetry Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                // Score & Combo
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CarbonAbyss.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, AsphaltOutline.copy(alpha = 0.75f)),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                            Text(
                                text = "%,d".format(hud.score),
                                style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                                color = TitaniumWhite,
                            )
                            Text(
                                text = "${hud.distanceMeters}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = TitaniumMuted,
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = hud.comboMultiplier > 1,
                        enter = scaleIn() + fadeIn(),
                        exit = fadeOut(),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ApexAmber.copy(alpha = 0.24f),
                            border = BorderStroke(1.dp, ApexAmber),
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)) {
                                Text(
                                    text = "COMBO x${hud.comboMultiplier}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexAmber,
                                    fontWeight = FontWeight.Bold,
                                )
                                Box(
                                    modifier = Modifier
                                        .width(72.dp)
                                        .height(3.dp)
                                        .background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(2.dp)),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(hud.comboProgress)
                                            .height(3.dp)
                                            .background(ApexAmber, RoundedCornerShape(2.dp)),
                                    )
                                }
                            }
                        }
                    }
                }

                // Center Speedometer / Time Attack Timer
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CarbonAbyss.copy(alpha = 0.72f),
                    border = BorderStroke(
                        1.dp,
                        if (hud.nitroActive) NitroCyan else if (mode == GameMode.TIME_ATTACK && hud.timeRemainingSec < 10f) DangerCrimson else AsphaltOutline.copy(alpha = 0.75f),
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (mode == GameMode.TIME_ATTACK) {
                            Text(
                                text = "%.1fs".format(hud.timeRemainingSec),
                                style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                                color = if (hud.timeRemainingSec < 10f) DangerCrimson else ShieldEmerald,
                            )
                            Text(
                                text = "${hud.speedKmh} ${stringResource(R.string.label_speed_unit)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hud.nitroActive) NitroCyan else TitaniumMuted,
                            )
                        } else {
                            Text(
                                text = "${hud.speedKmh}",
                                style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp),
                                color = if (hud.nitroActive) NitroCyan else TitaniumWhite,
                            )
                            Text(
                                text = stringResource(R.string.label_speed_unit),
                                style = MaterialTheme.typography.labelSmall,
                                color = TitaniumMuted,
                            )
                        }
                    }
                }

                // Right: Armor, Coins, Pause button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        // Armor pips + Shield badge
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            if (hud.hasShield) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = stringResource(R.string.cd_armor_pip),
                                    tint = ShieldEmerald,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            repeat(hud.maxArmor) { idx ->
                                Box(
                                    modifier = Modifier
                                        .width(14.dp)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(
                                            when {
                                                idx < hud.armor && hud.armor == 1 -> DangerCrimson
                                                idx < hud.armor -> ApexCoral
                                                else -> AsphaltOutline.copy(alpha = 0.5f)
                                            }
                                        ),
                                )
                            }
                        }
                        // Coins counter
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stars,
                                contentDescription = null,
                                tint = ApexAmber,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "${hud.coinsRun}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TitaniumWhite,
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = CarbonAbyss.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, AsphaltOutline),
                    ) {
                        IconButton(
                            onClick = {
                                if (world.phase == RacePhase.RACING || world.phase == RacePhase.COUNTDOWN) {
                                    world.phase = RacePhase.PAUSED
                                    hud = world.toHudSnapshot()
                                }
                            },
                            modifier = Modifier.testTag("race_pause_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Pause,
                                contentDescription = stringResource(R.string.action_pause),
                                tint = TitaniumWhite,
                            )
                        }
                    }
                }
            }

            // Bottom Action Controls (only visible during countdown/racing)
            if (hud.phase == RacePhase.COUNTDOWN || hud.phase == RacePhase.RACING) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (hud.phase == RacePhase.COUNTDOWN) {
                        Text(
                            text = stringResource(R.string.hint_controls),
                            style = MaterialTheme.typography.labelSmall,
                            color = TitaniumWhite.copy(alpha = 0.85f),
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .background(CarbonAbyss.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        // Large Circular Left/Right Steering Controller
                        CircularSteerPad(
                            steerValue = effectiveSteerInput,
                            onSteerChange = { wheelSteerInput = it },
                            modifier = Modifier.testTag("circular_steer_pad"),
                        )

                        // Circular Glowing Nitro Gauge Button
                        NitroHoldButton(
                            nitroFraction = hud.nitro,
                            active = hud.nitroActive,
                            onPressChange = { nitroHeld = it },
                            modifier = Modifier.testTag("nitro_button"),
                        )
                    }
                }
            }
        }

        // 3. Countdown Overlay (3 - 2 - 1 - GO!)
        AnimatedVisibility(
            visible = hud.phase == RacePhase.COUNTDOWN,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            val label = if (hud.countdownNumber > 0) "${hud.countdownNumber}" else "GO!"
            val tint = if (hud.countdownNumber > 0) ApexAmber else ShieldEmerald
            Surface(
                shape = CircleShape,
                color = CarbonAbyss.copy(alpha = 0.72f),
                border = BorderStroke(3.dp, tint),
                modifier = Modifier.size(128.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = if (hud.countdownNumber > 0) 56.sp else 40.sp,
                            fontStyle = FontStyle.Italic,
                        ),
                        color = tint,
                    )
                }
            }
        }

        // 4. Pause Overlay
        AnimatedVisibility(
            visible = hud.phase == RacePhase.PAUSED,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CarbonAbyss.copy(alpha = 0.76f)),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp)
                        .widthIn(max = 380.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = AsphaltSurface,
                    border = BorderStroke(1.dp, AsphaltOutline),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.label_paused),
                            style = MaterialTheme.typography.headlineLarge,
                            color = TitaniumWhite,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = {
                                world.phase = RacePhase.RACING
                                hud = world.toHudSnapshot()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("pause_resume_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ApexCoral),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.action_resume), style = MaterialTheme.typography.titleMedium)
                        }
                        OutlinedButton(
                            onClick = onRestart,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("pause_restart_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, AsphaltOutline),
                        ) {
                            Icon(Icons.Rounded.Refresh, null, tint = TitaniumWhite)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.action_restart), style = MaterialTheme.typography.titleMedium, color = TitaniumWhite)
                        }
                        OutlinedButton(
                            onClick = onExitHome,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("pause_home_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, AsphaltOutline),
                        ) {
                            Icon(Icons.Rounded.Home, null, tint = TitaniumMuted)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.action_home), style = MaterialTheme.typography.titleMedium, color = TitaniumMuted)
                        }
                    }
                }
            }
        }

        // 5. Game Over Summary Overlay
        AnimatedVisibility(
            visible = hud.phase == RacePhase.GAME_OVER,
            enter = fadeIn() + scaleIn(initialScale = 0.9f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
            exit = fadeOut(),
        ) {
            GameOverCard(
                hud = hud,
                onRestart = onRestart,
                onGarage = onOpenGarage,
                onHome = onExitHome,
            )
        }
    }
}

@Composable
private fun CircularSteerPad(
    steerValue: Float,
    onSteerChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val steerLeftDesc = stringResource(R.string.action_steer_left)
    val steerRightDesc = stringResource(R.string.action_steer_right)
    val smoothSteer by animateFloatAsState(
        targetValue = steerValue.coerceIn(-1f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "steer_knob",
    )
    val leftActive = steerValue < -0.08f
    val rightActive = steerValue > 0.08f

    Box(
        modifier = modifier
            .size(134.dp)
            .clip(CircleShape)
            .semantics { contentDescription = "$steerLeftDesc / $steerRightDesc" }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val pointerId = down.id
                    val radius = size.width * 0.5f
                    val computeSteer = { x: Float ->
                        val norm = ((x - radius) / (radius * 0.68f)).coerceIn(-1f, 1f)
                        when {
                            kotlin.math.abs(norm) < 0.14f -> if (x < radius) -0.7f else 0.7f
                            else -> norm
                        }
                    }
                    onSteerChange(computeSteer(down.position.x))
                    down.consume()
                    try {
                        do {
                            val event = awaitPointerEvent()
                            val activePointer = event.changes.firstOrNull { it.id == pointerId }
                            if (activePointer != null && activePointer.pressed) {
                                onSteerChange(computeSteer(activePointer.position.x))
                                activePointer.consume()
                            }
                        } while (activePointer != null && activePointer.pressed)
                    } finally {
                        onSteerChange(0f)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val center = Offset(w * 0.5f, h * 0.5f)
            val outerR = size.minDimension * 0.5f
            val rimStroke = 3.5.dp.toPx()

            // Main circular base
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AsphaltCard.copy(alpha = 0.78f),
                        CarbonAbyss.copy(alpha = 0.84f),
                    ),
                    center = center,
                    radius = outerR,
                ),
                radius = outerR - rimStroke * 0.5f,
            )

            // Active glowing side highlight fill
            if (leftActive) {
                drawArc(
                    color = ApexCoral.copy(alpha = 0.32f),
                    startAngle = 90f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(rimStroke, rimStroke),
                    size = Size(w - rimStroke * 2f, h - rimStroke * 2f),
                )
            } else if (rightActive) {
                drawArc(
                    color = ApexCoral.copy(alpha = 0.32f),
                    startAngle = -90f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(rimStroke, rimStroke),
                    size = Size(w - rimStroke * 2f, h - rimStroke * 2f),
                )
            }

            // Outer rim base
            drawCircle(
                color = AsphaltOutline.copy(alpha = 0.9f),
                radius = outerR - rimStroke * 0.5f,
                style = Stroke(width = rimStroke),
            )

            // Active left/right illuminated arc on the outer rim
            if (leftActive) {
                drawArc(
                    color = ApexCoral,
                    startAngle = 115f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(rimStroke * 0.5f, rimStroke * 0.5f),
                    size = Size(w - rimStroke, h - rimStroke),
                    style = Stroke(width = rimStroke * 1.45f, cap = StrokeCap.Round),
                )
            } else if (rightActive) {
                drawArc(
                    color = ApexCoral,
                    startAngle = -65f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(rimStroke * 0.5f, rimStroke * 0.5f),
                    size = Size(w - rimStroke, h - rimStroke),
                    style = Stroke(width = rimStroke * 1.45f, cap = StrokeCap.Round),
                )
            }

            // Horizontal track rail inside the circle
            val railHalf = outerR * 0.54f
            drawLine(
                color = AsphaltOutline.copy(alpha = 0.65f),
                start = Offset(center.x - railHalf, center.y),
                end = Offset(center.x + railHalf, center.y),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round,
            )

            // Vertical subtle center divider tick
            drawLine(
                color = TitaniumMuted.copy(alpha = 0.35f),
                start = Offset(center.x, center.y - outerR * 0.68f),
                end = Offset(center.x, center.y + outerR * 0.68f),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round,
            )

            // Sliding thumb knob inside circle
            val knobX = center.x + smoothSteer * outerR * 0.38f
            val knobR = 19.dp.toPx()
            val knobActive = kotlin.math.abs(smoothSteer) > 0.08f
            drawCircle(
                color = if (knobActive) ApexCoral else AsphaltSurface,
                radius = knobR,
                center = Offset(knobX, center.y),
            )
            drawCircle(
                color = if (knobActive) TitaniumWhite else AsphaltOutline,
                radius = knobR,
                center = Offset(knobX, center.y),
                style = Stroke(width = 2.dp.toPx()),
            )
            drawCircle(
                color = if (knobActive) TitaniumWhite.copy(alpha = 0.9f) else TitaniumMuted.copy(alpha = 0.7f),
                radius = 5.dp.toPx(),
                center = Offset(knobX, center.y),
            )
        }

        // Bold Left & Right directional arrows inside the circle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = steerLeftDesc,
                tint = if (leftActive) TitaniumWhite else TitaniumWhite.copy(alpha = 0.78f),
                modifier = Modifier
                    .size(36.dp)
                    .testTag("steer_left_button"),
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = steerRightDesc,
                tint = if (rightActive) TitaniumWhite else TitaniumWhite.copy(alpha = 0.78f),
                modifier = Modifier
                    .size(36.dp)
                    .testTag("steer_right_button"),
            )
        }
    }
}

@Composable
private fun NitroHoldButton(
    nitroFraction: Float,
    active: Boolean,
    onPressChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val smoothFill by animateFloatAsState(nitroFraction, label = "nitro_gauge")
    val ringColor = if (active) Color.White else if (nitroFraction > 0.15f) NitroCyan else TitaniumMuted

    Box(
        modifier = modifier
            .size(82.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onPressChange(true)
                    try {
                        do {
                            val event = awaitPointerEvent()
                        } while (event.changes.any { it.pressed })
                    } finally {
                        onPressChange(false)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeW = 6.dp.toPx()
            val inset = strokeW * 0.5f
            drawCircle(
                color = CarbonAbyss.copy(alpha = 0.72f),
                radius = size.minDimension * 0.5f - inset,
            )
            drawArc(
                color = AsphaltOutline.copy(alpha = 0.65f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - strokeW, size.height - strokeW),
                style = Stroke(width = strokeW, cap = StrokeCap.Round),
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * smoothFill.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - strokeW, size.height - strokeW),
                style = Stroke(width = strokeW, cap = StrokeCap.Round),
            )
            if (active) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(NitroCyan.copy(alpha = 0.55f), Color.Transparent),
                    ),
                    radius = size.minDimension * 0.5f,
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = stringResource(R.string.action_nitro),
                tint = ringColor,
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = stringResource(R.string.action_nitro),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = ringColor,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun GameOverCard(
    hud: RaceHudSnapshot,
    onRestart: () -> Unit,
    onGarage: () -> Unit,
    onHome: () -> Unit,
) {
    val totalCoins = hud.coinsRun + (hud.score / 250)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CarbonAbyss.copy(alpha = 0.80f)),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 420.dp),
            shape = RoundedCornerShape(24.dp),
            color = AsphaltSurface,
            border = BorderStroke(1.dp, if (hud.isNewBest) ApexAmber else AsphaltOutline),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (hud.gameOverReason == GameOverReason.TIME_UP) stringResource(R.string.label_time_up)
                        else stringResource(R.string.label_wrecked),
                        style = MaterialTheme.typography.headlineLarge,
                        color = if (hud.gameOverReason == GameOverReason.TIME_UP) ApexAmber else ApexCoral,
                    )
                    if (hud.isNewBest) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ApexAmber.copy(alpha = 0.24f),
                            border = BorderStroke(1.dp, ApexAmber),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.EmojiEvents, null, tint = ApexAmber, modifier = Modifier.size(14.dp))
                                Text(
                                    text = stringResource(R.string.label_new_best),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexAmber,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                // Final Score Hero
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.label_score),
                        style = MaterialTheme.typography.labelSmall,
                        color = TitaniumMuted,
                    )
                    Text(
                        text = "%,d".format(hud.score),
                        style = MaterialTheme.typography.displayMedium.copy(fontSize = 42.sp),
                        color = TitaniumWhite,
                    )
                }

                // 2x2 Stats Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ResultStatTile(stringResource(R.string.label_distance), "${hud.distanceMeters}m", TitaniumWhite, Modifier.weight(1f))
                    ResultStatTile(stringResource(R.string.label_top_speed), "${hud.topSpeedKmh} km/h", NitroCyan, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ResultStatTile(stringResource(R.string.label_near_misses), "${hud.nearMissCount}", ShieldEmerald, Modifier.weight(1f))
                    ResultStatTile(stringResource(R.string.label_coins_earned), "+$totalCoins", ApexAmber, Modifier.weight(1f))
                }

                // Actions
                Button(
                    onClick = onRestart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("game_over_restart_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ApexCoral),
                ) {
                    Icon(Icons.Rounded.Refresh, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_race_again), style = MaterialTheme.typography.titleMedium)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onGarage,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("game_over_garage_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AsphaltOutline),
                    ) {
                        Icon(Icons.Rounded.DirectionsCar, null, tint = TitaniumWhite, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_garage), style = MaterialTheme.typography.labelLarge, color = TitaniumWhite)
                    }
                    OutlinedButton(
                        onClick = onHome,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("game_over_home_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AsphaltOutline),
                    ) {
                        Icon(Icons.Rounded.Home, null, tint = TitaniumMuted, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_home), style = MaterialTheme.typography.labelLarge, color = TitaniumMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultStatTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = AsphaltCard,
        border = BorderStroke(1.dp, AsphaltOutline.copy(alpha = 0.7f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = value, style = MaterialTheme.typography.titleMedium, color = valueColor)
        }
    }
}
