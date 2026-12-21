package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.data.GameMode
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

class RaceEngine {

    private val trafficPalettes = listOf(
        Color(0xFF4C6B9B) to Color(0xFF23324B),
        Color(0xFFCBD5E1) to Color(0xFF475569),
        Color(0xFF3E8E7E) to Color(0xFF1D4039),
        Color(0xFFD97706) to Color(0xFF5A3408),
        Color(0xFF7B61FF) to Color(0xFF2C2359),
        Color(0xFFDC4C64) to Color(0xFF581D27),
        Color(0xFF64748B) to Color(0xFF262E3B),
    )

    fun seedWorld(world: RaceWorldState) {
        world.scenery.clear()
        for (i in 0..19) {
            val y = i / 20f
            val sideLeft = SceneryProp(
                y = y,
                side = -1,
                kind = if (i % 3 == 0) 1 else 0,
                offsetExtra = if (i % 3 == 0) 0.08f else 0.28f + Random.nextFloat() * 0.45f,
                scale = 0.8f + Random.nextFloat() * 0.45f,
            )
            val sideRight = SceneryProp(
                y = y,
                side = 1,
                kind = if (i % 3 == 0) 1 else 0,
                offsetExtra = if (i % 3 == 0) 0.08f else 0.28f + Random.nextFloat() * 0.45f,
                scale = 0.8f + Random.nextFloat() * 0.45f,
            )
            world.scenery.add(sideLeft)
            world.scenery.add(sideRight)
        }

        if (world.track.hasRain) {
            world.rainDrops.clear()
            for (i in 0..42) {
                world.rainDrops.add(
                    RainDrop(
                        x = Random.nextFloat(),
                        y = Random.nextFloat(),
                        speed = 1.6f + Random.nextFloat() * 1.1f,
                        length = 0.03f + Random.nextFloat() * 0.035f,
                    )
                )
            }
        }

        // Put a couple ambient traffic cars ahead so road feels alive right at countdown
        spawnTrafficCar(world, initialY = 0.12f, preferredLane = 0)
        spawnTrafficCar(world, initialY = 0.34f, preferredLane = 3)
        // Inviting starter coin line
        val laneX = world.laneCenter(2)
        for (k in 0..2) {
            world.pickups.add(
                RoadPickup(
                    id = world.nextEntityId++,
                    x = laneX,
                    y = 0.36f - k * 0.085f,
                    type = PickupType.COIN,
                    spinPhase = k * 0.7f,
                )
            )
        }
    }

    fun step(world: RaceWorldState, rawDt: Float, onEvent: (RaceEvent) -> Unit) {
        val dt = rawDt.coerceIn(0f, 0.05f)
        world.frameCounter++

        if (world.phase == RacePhase.PAUSED || world.phase == RacePhase.GAME_OVER) {
            updateParticlesOnly(world, dt * 0.6f)
            return
        }

        if (world.hitstopTimer > 0f) {
            world.hitstopTimer = (world.hitstopTimer - dt).coerceAtLeast(0f)
            world.shakeIntensity = (world.shakeIntensity - dt * 2.5f).coerceAtLeast(0f)
            return
        }

        // Decay juice effects
        world.shakeIntensity = (world.shakeIntensity - dt * 4.5f).coerceAtLeast(0f)
        world.flashAlpha = (world.flashAlpha - dt * 2.8f).coerceAtLeast(0f)
        if (world.invulnerableTimer > 0f) {
            world.invulnerableTimer = (world.invulnerableTimer - dt).coerceAtLeast(0f)
        }

        if (world.phase == RacePhase.COUNTDOWN) {
            world.countdownTimer -= dt
            // Gently rev camera and idle road lights slightly
            world.speed = 0.14f
            world.roadScroll += world.speed * dt * 0.8f
            world.speedLinePhase += dt * 4f
            val currentInt = when {
                world.countdownTimer > 1.75f -> 3
                world.countdownTimer > 0.90f -> 2
                world.countdownTimer > 0.15f -> 1
                else -> 0
            }
            if (currentInt != world.lastCountdownInt) {
                world.lastCountdownInt = currentInt
                if (currentInt > 0) onEvent(RaceEvent.COUNTDOWN_TICK)
                else onEvent(RaceEvent.COUNTDOWN_GO)
            }
            if (world.countdownTimer <= 0f) {
                world.phase = RacePhase.RACING
                world.speed = 0.56f * world.car.speedMultiplier
            }
            return
        }

        // === Active Racing ===
        world.roadTime += dt
        val difficulty = (world.distanceMetersFloat / 3200f).coerceIn(0f, 1f)

        // Smooth dynamic road curvature
        world.curveShiftTimer -= dt
        if (world.curveShiftTimer <= 0f) {
            world.curveShiftTimer = 3.6f + Random.nextFloat() * 4.2f
            world.curveTarget = (Random.nextFloat() * 2f - 1f) * (0.35f + difficulty * 0.45f)
        }
        val wave = sin(world.roadTime * 0.48f) * 0.16f
        world.currentCurve += ((world.curveTarget + wave) - world.currentCurve) * (dt * 0.85f).coerceAtMost(1f)

        // Nitro activation
        val wasNitroActive = world.nitroActive
        val canUseNitro = world.nitro > 0.04f || (wasNitroActive && world.nitro > 0.005f)
        world.nitroActive = world.nitroButtonHeld && canUseNitro
        if (world.nitroActive && !wasNitroActive) {
            onEvent(RaceEvent.NITRO_ENGAGE)
        }
        if (world.nitroActive) {
            val drainRate = 0.30f / world.car.nitroCapacityMultiplier
            world.nitro = (world.nitro - drainRate * dt).coerceAtLeast(0f)
        } else {
            // Subtle passive recharge at high speed
            world.nitro = (world.nitro + 0.022f * dt * world.car.nitroCapacityMultiplier).coerceAtMost(1f)
        }

        if (world.boostPadTimer > 0f) {
            world.boostPadTimer = (world.boostPadTimer - dt).coerceAtLeast(0f)
        }

        // Speed calculation
        val baseCruise = (0.72f + difficulty * 0.44f) * world.car.speedMultiplier
        val boostBonus = when {
            world.boostPadTimer > 0f -> 0.42f
            world.nitroActive -> 0.36f
            else -> 0f
        }
        val desiredSpeed = (baseCruise + boostBonus).coerceAtMost(1.56f * world.car.speedMultiplier)
        val accelRate = if (desiredSpeed > world.speed) 1.45f else 1.85f
        world.speed += (desiredSpeed - world.speed) * (dt * accelRate).coerceAtMost(1f)
        world.maxSpeed = 1.56f * world.car.speedMultiplier

        val speedKmh = (world.speed * 265f).toInt()
        if (speedKmh > world.topSpeedKmh) world.topSpeedKmh = speedKmh

        // Advance road, distance, score
        world.roadScroll += world.speed * dt * 2.1f
        world.gantryScroll += world.speed * dt * 0.35f
        val metersDelta = world.speed * dt * 88f
        world.distanceMetersFloat += metersDelta
        world.speedLinePhase += dt * (3f + world.speed * 6f)

        val scoreRate = world.speed * 68f * (1 + (world.comboMultiplier - 1) * 0.25f)
        world.scoreFloat += scoreRate * dt

        // Combo decay
        if (world.comboMultiplier > 1) {
            world.comboTimer -= dt
            if (world.comboTimer <= 0f) {
                world.comboMultiplier = 1
                world.comboTimer = 0f
            }
        }

        // Time attack mode logic
        if (world.mode == GameMode.TIME_ATTACK) {
            world.timeRemaining -= dt
            if (world.distanceMetersFloat >= world.nextCheckpointMeters) {
                world.checkpointNumber++
                world.nextCheckpointMeters += 650
                world.timeRemaining += 14f
                world.scoreFloat += 400f
                world.flashColor = Color(0xFF2EE59D)
                world.flashAlpha = 0.24f
                spawnPopup(world, 0f, 0.34f, "CHECKPOINT +14s", Color(0xFF2EE59D), 1.25f)
                onEvent(RaceEvent.CHECKPOINT)
            }
            if (world.timeRemaining <= 0f) {
                world.timeRemaining = 0f
                triggerGameOver(world, GameOverReason.TIME_UP, onEvent)
                return
            }
        }

        // Player horizontal steering
        val steerResponse = 10.5f * world.car.handlingMultiplier
        val maxLateralSpeed = 2.35f * world.car.handlingMultiplier
        val dragTarget = world.dragTargetX
        val targetVx = when {
            dragTarget != null -> {
                val delta = dragTarget - world.playerX
                (delta * 10.5f).coerceIn(-maxLateralSpeed, maxLateralSpeed)
            }
            abs(world.steerButtonInput) > 0.01f -> world.steerButtonInput * maxLateralSpeed * 0.88f
            abs(world.tiltInput) > 0.04f -> world.tiltInput * maxLateralSpeed
            else -> 0f
        }
        world.playerVx += (targetVx - world.playerVx) * (dt * steerResponse).coerceAtMost(1f)
        // Slight centrifugal drift pull from curving road
        val driftPull = world.currentCurve * world.speed * 0.09f
        world.playerX += (world.playerVx - driftPull) * dt

        // Keep inside paved shoulders (with gentle rumble bounce)
        val limitX = 0.86f
        if (world.playerX < -limitX) {
            world.playerX = -limitX
            world.playerVx = abs(world.playerVx) * 0.15f
            if (world.speed > 0.5f) emitEdgeSparks(world, -0.94f)
        } else if (world.playerX > limitX) {
            world.playerX = limitX
            world.playerVx = -abs(world.playerVx) * 0.15f
            if (world.speed > 0.5f) emitEdgeSparks(world, 0.94f)
        }

        // Visual steer angle
        val desiredAngle = (world.playerVx / maxLateralSpeed).coerceIn(-1f, 1f)
        world.playerSteerAngle += (desiredAngle - world.playerSteerAngle) * (dt * 12f).coerceAtMost(1f)

        // Skid marks when carving hard or nitro launching
        if (abs(world.playerVx) > 1.15f || world.boostPadTimer > 0f) {
            val prevX = world.previousSkidX
            if (prevX != null) {
                val tireOffset = 0.075f
                val alpha = if (abs(world.playerVx) > 1.35f) 0.42f else 0.25f
                world.skidMarks.add(
                    SkidMark(prevX - tireOffset, world.playerY + 0.045f, world.playerX - tireOffset, world.playerY + 0.05f, alpha, world.currentCurve)
                )
                world.skidMarks.add(
                    SkidMark(prevX + tireOffset, world.playerY + 0.045f, world.playerX + tireOffset, world.playerY + 0.05f, alpha, world.currentCurve)
                )
            }
            world.previousSkidX = world.playerX
        } else {
            world.previousSkidX = null
        }

        // Exhaust / nitro particles
        if (world.nitroActive || world.boostPadTimer > 0f || world.frameCounter % 3 == 0) {
            emitExhaustParticles(world)
        }

        // Scroll scenery
        for (prop in world.scenery) {
            prop.y += world.speed * dt * 1.15f
            if (prop.y > 1.15f) {
                prop.y -= 1.25f
            }
        }

        // Scroll rain
        if (world.track.hasRain) {
            for (drop in world.rainDrops) {
                drop.y += drop.speed * dt * (0.8f + world.speed * 0.45f)
                drop.x += world.currentCurve * dt * 0.1f
                if (drop.y > 1.1f) {
                    drop.y = -0.05f
                    drop.x = Random.nextFloat()
                }
            }
        }

        // Scroll skid marks
        val dySkid = world.speed * dt
        for (i in world.skidMarks.indices) {
            val sm = world.skidMarks[i]
            world.skidMarks[i] = sm.copy(
                y1 = sm.y1 + dySkid,
                y2 = sm.y2 + dySkid,
                alpha = sm.alpha - dt * 0.22f,
            )
        }
        world.skidMarks.removeAll { it.alpha <= 0.02f || it.y1 > 1.2f }
        if (world.skidMarks.size > 90) {
            world.skidMarks.subList(0, world.skidMarks.size - 90).clear()
        }

        // Spawning logic
        world.trafficSpawnTimer -= dt
        if (world.trafficSpawnTimer <= 0f) {
            spawnTrafficCar(world)
            val baseInterval = 1.02f - difficulty * 0.42f
            world.trafficSpawnTimer = (baseInterval * (0.78f + Random.nextFloat() * 0.46f)).coerceAtLeast(0.42f)
        }

        world.pickupSpawnTimer -= dt
        if (world.pickupSpawnTimer <= 0f) {
            spawnPickupCluster(world)
            world.pickupSpawnTimer = 2.1f + Random.nextFloat() * 1.6f
        }

        world.boostPadSpawnTimer -= dt
        if (world.boostPadSpawnTimer <= 0f) {
            val lane = Random.nextInt(world.laneCount)
            world.boostPads.add(
                BoostPad(world.nextEntityId++, lane, world.laneCenter(lane), -0.14f)
            )
            world.boostPadSpawnTimer = 6.5f + Random.nextFloat() * 4.5f
        }

        if (world.distanceMetersFloat > 240f) {
            world.hazardSpawnTimer -= dt
            if (world.hazardSpawnTimer <= 0f) {
                val lane = Random.nextInt(world.laneCount)
                val x = world.laneCenter(lane)
                val blocked = world.traffic.any { it.y < 0.05f && abs(it.x - x) < 0.35f }
                if (!blocked) {
                    world.hazards.add(RoadHazard(world.nextEntityId++, x, -0.08f))
                }
                world.hazardSpawnTimer = (7.2f - difficulty * 2.2f + Random.nextFloat() * 3.0f).coerceAtLeast(3.8f)
            }
        }

        // Update Boost Pads
        updateBoostPads(world, dt, onEvent)
        // Update Pickups
        updatePickups(world, dt, onEvent)
        // Update Hazards
        updateHazards(world, dt, onEvent)
        // Update Traffic AI & collisions
        updateTraffic(world, dt, onEvent)
        // Update Particles & Popups
        updateParticlesOnly(world, dt)
    }

    private fun updateBoostPads(world: RaceWorldState, dt: Float, onEvent: (RaceEvent) -> Unit) {
        val playerHalfW = 0.11f
        val playerHalfH = 0.055f
        val iter = world.boostPads.iterator()
        while (iter.hasNext()) {
            val pad = iter.next()
            pad.y += world.speed * dt
            if (!pad.triggered &&
                abs(pad.x - world.playerX) < (0.20f + playerHalfW) &&
                abs(pad.y - world.playerY) < (0.045f + playerHalfH)
            ) {
                pad.triggered = true
                world.boostPadTimer = 1.65f
                world.nitro = (world.nitro + 0.18f).coerceAtMost(1f)
                world.scoreFloat += 100f
                world.shakeIntensity = 0.25f
                spawnPopup(world, pad.x, world.playerY - 0.10f, "TURBO PAD!", Color(0xFF00E5FF), 1.05f)
                emitBurst(world, pad.x, pad.y, Color(0xFF00E5FF), 14, true)
                onEvent(RaceEvent.BOOST_PAD)
            }
            if (pad.y > 1.2f) iter.remove()
        }
    }

    private fun updatePickups(world: RaceWorldState, dt: Float, onEvent: (RaceEvent) -> Unit) {
        val iter = world.pickups.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            p.y += world.speed * dt
            p.spinPhase += dt * 5.2f

            val distX = abs(p.x - world.playerX)
            val distY = abs(p.y - world.playerY)
            // Slight magnet pull for coins
            if (p.type == PickupType.COIN && distY < 0.16f && distX < 0.30f) {
                p.x += (world.playerX - p.x) * (dt * 7.5f).coerceAtMost(1f)
            }

            if (distX < 0.175f && distY < 0.078f) {
                when (p.type) {
                    PickupType.COIN -> {
                        world.coinsRun += 1
                        world.scoreFloat += 25f * world.comboMultiplier
                        emitBurst(world, p.x, p.y, Color(0xFFFFC845), 7, true)
                        onEvent(RaceEvent.COIN)
                    }
                    PickupType.NITRO -> {
                        world.nitro = (world.nitro + 0.38f).coerceAtMost(1f)
                        world.scoreFloat += 60f
                        spawnPopup(world, p.x, p.y - 0.04f, "NITRO +", Color(0xFF00E5FF), 0.95f)
                        emitBurst(world, p.x, p.y, Color(0xFF00E5FF), 12, true)
                        onEvent(RaceEvent.NITRO_PICKUP)
                    }
                    PickupType.SHIELD -> {
                        world.hasShield = true
                        world.scoreFloat += 80f
                        spawnPopup(world, p.x, p.y - 0.04f, "SHIELD READY", Color(0xFF2EE59D), 1.0f)
                        emitBurst(world, p.x, p.y, Color(0xFF2EE59D), 14, true)
                        onEvent(RaceEvent.SHIELD_PICKUP)
                    }
                }
                iter.remove()
                continue
            }

            if (p.y > 1.15f) iter.remove()
        }
    }

    private fun updateHazards(world: RaceWorldState, dt: Float, onEvent: (RaceEvent) -> Unit) {
        val iter = world.hazards.iterator()
        while (iter.hasNext()) {
            val h = iter.next()
            h.y += world.speed * dt
            if (!h.hit && abs(h.x - world.playerX) < 0.14f && abs(h.y - world.playerY) < 0.055f) {
                h.hit = true
                emitBurst(world, h.x, h.y, Color(0xFFFF7A2E), 10, false)
                if (world.invulnerableTimer <= 0f) {
                    if (world.hasShield) {
                        world.hasShield = false
                        world.invulnerableTimer = 1.1f
                        world.flashColor = Color(0xFF2EE59D)
                        world.flashAlpha = 0.28f
                        spawnPopup(world, world.playerX, world.playerY - 0.09f, "DEFLECTED", Color(0xFF2EE59D), 1f)
                        onEvent(RaceEvent.SHIELD_BREAK)
                    } else {
                        // Cones slow you down & shake rather than instant full wreck
                        world.speed *= 0.72f
                        world.comboMultiplier = 1
                        world.shakeIntensity = 0.55f
                        world.flashColor = Color(0xFFFFB020)
                        world.flashAlpha = 0.24f
                        spawnPopup(world, world.playerX, world.playerY - 0.09f, "SLOWED!", Color(0xFFFFB020), 0.95f)
                        onEvent(RaceEvent.CRASH)
                    }
                }
            }
            if (h.y > 1.15f) iter.remove()
        }
    }

    private fun updateTraffic(world: RaceWorldState, dt: Float, onEvent: (RaceEvent) -> Unit) {
        val playerHalfW = 0.105f
        val playerHalfH = 0.052f

        val iter = world.traffic.iterator()
        while (iter.hasNext()) {
            val t = iter.next()
            val relSpeed = (world.speed - world.speed * t.speedFactor).coerceAtLeast(0.24f)
            t.y += relSpeed * dt

            // Gentle AI lane changes ahead of the player (only above mid-screen)
            t.laneShiftCooldown -= dt
            if (t.targetLaneIndex == t.laneIndex && t.y in 0.05f..0.42f && t.laneShiftCooldown <= 0f) {
                t.laneShiftCooldown = 2.6f + Random.nextFloat() * 3.0f
                if (Random.nextFloat() < 0.24f && t.type != TrafficType.TRUCK) {
                    val dir = if (Random.nextBoolean()) 1 else -1
                    val candidateLane = (t.laneIndex + dir).coerceIn(0, world.laneCount - 1)
                    if (candidateLane != t.laneIndex) {
                        val candX = world.laneCenter(candidateLane)
                        val clear = world.traffic.none { other ->
                            other.id != t.id && abs(other.x - candX) < 0.34f && abs(other.y - t.y) < 0.22f
                        }
                        if (clear) {
                            t.targetLaneIndex = candidateLane
                            t.blinkerTimer = 1.4f
                        }
                    }
                }
            }

            if (t.targetLaneIndex != t.laneIndex) {
                val targetX = world.laneCenter(t.targetLaneIndex)
                val diff = targetX - t.x
                t.blinkerTimer = (t.blinkerTimer - dt).coerceAtLeast(0f)
                if (abs(diff) < 0.015f) {
                    t.x = targetX
                    t.laneIndex = t.targetLaneIndex
                } else {
                    t.x += diff.coerceIn(-0.48f * dt, 0.48f * dt) * 1.35f
                }
            }

            // Collision & Near-Miss checks
            val dx = abs(t.x - world.playerX)
            val dy = abs(t.y - world.playerY)
            val hitX = playerHalfW + t.halfWidthNorm * 0.90f
            val hitY = playerHalfH + t.halfHeightNorm * 0.88f

            if (dx < hitX && dy < hitY) {
                handleCarCollision(world, t, onEvent)
                if (world.phase == RacePhase.GAME_OVER) return
            } else if (!t.nearMissed && t.y > world.playerY - 0.03f && t.y < world.playerY + 0.12f) {
                val nearX = hitX + 0.16f
                if (dx < nearX && world.speed > 0.58f && world.invulnerableTimer <= 0f) {
                    t.nearMissed = true
                    world.nearMissCount++
                    world.comboMultiplier = (world.comboMultiplier + 1).coerceAtMost(8)
                    world.comboTimer = world.comboMaxDuration
                    val bonus = 120 * world.comboMultiplier
                    world.scoreFloat += bonus
                    world.nitro = (world.nitro + 0.14f).coerceAtMost(1f)
                    if (world.mode == GameMode.TIME_ATTACK) {
                        world.timeRemaining += 0.6f
                    }
                    val midX = (world.playerX + t.x) * 0.5f
                    val label = if (world.comboMultiplier >= 3) "NEAR MISS x${world.comboMultiplier}" else "NEAR MISS +$bonus"
                    val color = if (world.comboMultiplier >= 4) Color(0xFFFFB020) else Color(0xFF00E5FF)
                    spawnPopup(world, midX, world.playerY - 0.08f, label, color, 0.96f + world.comboMultiplier * 0.04f)
                    emitBurst(world, midX, world.playerY, color, 9, true)
                    onEvent(RaceEvent.NEAR_MISS)
                }
            }

            if (t.y > 1.24f) iter.remove()
        }
    }

    private fun handleCarCollision(world: RaceWorldState, traffic: TrafficCar, onEvent: (RaceEvent) -> Unit) {
        if (world.invulnerableTimer > 0f) return

        val midX = (world.playerX + traffic.x) * 0.5f
        val midY = (world.playerY + traffic.y) * 0.5f
        // Knock player laterally away from car
        val pushDir = if (world.playerX >= traffic.x) 1f else -1f
        world.playerVx = pushDir * 1.4f
        world.playerX = (world.playerX + pushDir * 0.08f).coerceIn(-0.84f, 0.84f)

        emitBurst(world, midX, midY, Color(0xFFFF7A2E), 22, true)
        emitBurst(world, midX, midY, Color(0xFFE2E8F0), 12, false)

        if (world.hasShield) {
            world.hasShield = false
            world.invulnerableTimer = 1.4f
            world.hitstopTimer = 0.06f
            world.shakeIntensity = 0.65f
            world.flashColor = Color(0xFF2EE59D)
            world.flashAlpha = 0.35f
            // Push traffic car sideways cleanly
            traffic.y -= 0.14f
            traffic.x = (traffic.x - pushDir * 0.16f).coerceIn(-0.85f, 0.85f)
            spawnPopup(world, world.playerX, world.playerY - 0.10f, "SHIELD SAVED!", Color(0xFF2EE59D), 1.15f)
            onEvent(RaceEvent.SHIELD_BREAK)
            return
        }

        // Armor damage
        world.armor -= 1
        world.comboMultiplier = 1
        world.comboTimer = 0f
        world.hitstopTimer = 0.085f
        world.shakeIntensity = 1.0f
        world.flashColor = Color(0xFFFF3B5C)
        world.flashAlpha = 0.42f
        world.invulnerableTimer = 1.55f
        world.speed *= 0.62f
        world.nitroActive = false

        if (world.armor <= 0) {
            world.armor = 0
            triggerGameOver(world, GameOverReason.WRECKED, onEvent)
        } else {
            traffic.y = world.playerY - 0.18f
            spawnPopup(world, world.playerX, world.playerY - 0.10f, "IMPACT!", Color(0xFFFF4D2D), 1.15f)
            onEvent(RaceEvent.CRASH)
        }
    }

    private fun triggerGameOver(world: RaceWorldState, reason: GameOverReason, onEvent: (RaceEvent) -> Unit) {
        world.phase = RacePhase.GAME_OVER
        world.gameOverReason = reason
        world.nitroActive = false
        emitBurst(world, world.playerX, world.playerY, Color(0xFFFF4D2D), 28, true)
        onEvent(if (reason == GameOverReason.WRECKED) RaceEvent.CRASH else RaceEvent.GAME_OVER)
    }

    private fun spawnTrafficCar(world: RaceWorldState, initialY: Float = -0.18f, preferredLane: Int? = null) {
        // Ensure at least one lane remains passable around spawn Y
        val occupiedNearTop = world.traffic.filter { it.y < 0.24f }.map { it.targetLaneIndex }.toSet()
        if (occupiedNearTop.size >= world.laneCount - 1 && preferredLane == null) return

        val candidateLanes = (0 until world.laneCount).filter { lane ->
            val laneX = world.laneCenter(lane)
            world.traffic.none { abs(it.x - laneX) < 0.36f && abs(it.y - initialY) < 0.28f }
        }
        if (candidateLanes.isEmpty()) return

        val lane = if (preferredLane != null && preferredLane in candidateLanes) preferredLane
        else candidateLanes[Random.nextInt(candidateLanes.size)]

        val roll = Random.nextFloat()
        val type = when {
            roll < 0.44f -> TrafficType.SEDAN
            roll < 0.70f -> TrafficType.SPORT
            roll < 0.88f -> TrafficType.SUV
            else -> TrafficType.TRUCK
        }
        val (primary, secondary) = trafficPalettes[Random.nextInt(trafficPalettes.size)]
        val halfW = when (type) {
            TrafficType.SPORT -> 0.115f
            TrafficType.SEDAN -> 0.120f
            TrafficType.SUV -> 0.132f
            TrafficType.TRUCK -> 0.145f
        }
        val halfH = when (type) {
            TrafficType.SPORT -> 0.052f
            TrafficType.SEDAN -> 0.056f
            TrafficType.SUV -> 0.062f
            TrafficType.TRUCK -> 0.088f
        }
        val speedFactor = when (type) {
            TrafficType.SPORT -> 0.50f + Random.nextFloat() * 0.14f
            TrafficType.SEDAN -> 0.38f + Random.nextFloat() * 0.14f
            TrafficType.SUV -> 0.33f + Random.nextFloat() * 0.12f
            TrafficType.TRUCK -> 0.25f + Random.nextFloat() * 0.10f
        }

        world.traffic.add(
            TrafficCar(
                id = world.nextEntityId++,
                laneIndex = lane,
                targetLaneIndex = lane,
                x = world.laneCenter(lane),
                y = initialY,
                speedFactor = speedFactor,
                type = type,
                primaryColor = primary,
                secondaryColor = secondary,
                halfWidthNorm = halfW,
                halfHeightNorm = halfH,
                laneShiftCooldown = 2.0f + Random.nextFloat() * 3.0f,
            )
        )
    }

    private fun spawnPickupCluster(world: RaceWorldState) {
        val lane = Random.nextInt(world.laneCount)
        val laneX = world.laneCenter(lane)
        val roll = Random.nextFloat()
        when {
            roll < 0.14f && !world.hasShield -> {
                world.pickups.add(RoadPickup(world.nextEntityId++, laneX, -0.10f, PickupType.SHIELD))
            }
            roll < 0.36f -> {
                world.pickups.add(RoadPickup(world.nextEntityId++, laneX, -0.10f, PickupType.NITRO))
            }
            else -> {
                val count = 3 + Random.nextInt(3)
                for (i in 0 until count) {
                    world.pickups.add(
                        RoadPickup(
                            id = world.nextEntityId++,
                            x = laneX,
                            y = -0.10f - i * 0.075f,
                            type = PickupType.COIN,
                            spinPhase = i * 0.55f,
                        )
                    )
                }
            }
        }
    }

    private fun emitExhaustParticles(world: RaceWorldState) {
        val isBoost = world.nitroActive || world.boostPadTimer > 0f
        val count = if (isBoost) 2 else 1
        for (i in 0 until count) {
            val side = if (i == 0) -0.048f else 0.048f
            val color = if (isBoost) {
                if (Random.nextBoolean()) Color(0xFF00E5FF) else Color(0xFFFFFFFF)
            } else {
                if (Random.nextBoolean()) Color(0xFFFF8A3D) else Color(0xFFFF4D2D)
            }
            world.particles.add(
                Particle(
                    x = world.playerX + side + (Random.nextFloat() - 0.5f) * 0.015f,
                    y = world.playerY + 0.062f,
                    vx = (Random.nextFloat() - 0.5f) * 0.14f,
                    vy = if (isBoost) 0.72f + Random.nextFloat() * 0.25f else 0.34f + Random.nextFloat() * 0.14f,
                    life = if (isBoost) 0.26f else 0.18f,
                    maxLife = if (isBoost) 0.26f else 0.18f,
                    sizePx = if (isBoost) 7f + Random.nextFloat() * 6f else 4f + Random.nextFloat() * 3f,
                    color = color,
                    additiveGlow = true,
                )
            )
        }
    }

    private fun emitEdgeSparks(world: RaceWorldState, edgeX: Float) {
        if (world.frameCounter % 2 != 0) return
        world.particles.add(
            Particle(
                x = edgeX,
                y = world.playerY + (Random.nextFloat() - 0.5f) * 0.04f,
                vx = if (edgeX < 0) 0.45f else -0.45f,
                vy = 0.4f + Random.nextFloat() * 0.3f,
                life = 0.22f,
                maxLife = 0.22f,
                sizePx = 4f + Random.nextFloat() * 3f,
                color = Color(0xFFFFC145),
                additiveGlow = true,
            )
        )
    }

    private fun emitBurst(
        world: RaceWorldState,
        x: Float,
        y: Float,
        color: Color,
        count: Int,
        glow: Boolean,
    ) {
        repeat(count) {
            val angle = Random.nextFloat() * Math.PI.toFloat() * 2f
            val mag = 0.25f + Random.nextFloat() * 0.95f
            world.particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = kotlin.math.cos(angle) * mag,
                    vy = kotlin.math.sin(angle) * mag * 0.6f,
                    life = 0.28f + Random.nextFloat() * 0.28f,
                    maxLife = 0.56f,
                    sizePx = 4f + Random.nextFloat() * 7f,
                    color = color,
                    additiveGlow = glow,
                )
            )
        }
    }

    private fun spawnPopup(
        world: RaceWorldState,
        x: Float,
        y: Float,
        text: String,
        color: Color,
        scale: Float,
    ) {
        world.popups.add(
            FloatingPopup(
                id = world.nextEntityId++,
                x = x.coerceIn(-0.68f, 0.68f),
                y = y,
                text = text,
                color = color,
                life = 0.92f,
                maxLife = 0.92f,
                scale = scale,
            )
        )
    }

    private fun updateParticlesOnly(world: RaceWorldState, dt: Float) {
        val pIter = world.particles.iterator()
        while (pIter.hasNext()) {
            val p = pIter.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.life -= dt
            if (p.life <= 0f) pIter.remove()
        }
        val popIter = world.popups.iterator()
        while (popIter.hasNext()) {
            val pop = popIter.next()
            pop.y -= dt * 0.14f
            pop.life -= dt
            if (pop.life <= 0f) popIter.remove()
        }
    }
}
