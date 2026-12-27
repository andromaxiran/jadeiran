package com.example.engine

import com.example.data.CarBodyType
import com.example.data.CarCatalog
import com.example.data.CarSpec
import com.example.data.GameMode
import com.example.data.IranEnvironment
import com.example.data.local.CarStateEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.random.Random

data class TrafficEntity(
    var id: Int,
    var laneIndex: Int, // 0..3 -> x = -5.25, -1.75, +1.75, +5.25
    var x: Float,
    var z: Float,       // relative to player z=0 (negative is ahead!)
    var speed: Float,   // m/s (negative if oncoming)
    var specIndex: Int, // index into traffic visual presets
    var paintHex: Long,
    var halfW: Float,
    var halfL: Float,
    var wheelAngle: Float = 0f,
    var overtakenAwarded: Boolean = false,
)

data class PickupEntity(
    var id: Int,
    var laneIndex: Int,
    var x: Float,
    var z: Float,
    var isNitro: Boolean,
    var collected: Boolean = false,
)

enum class HazardType {
    POTHOLE,
    ROADWORK_SIGN,
    CROSSING_PEDESTRIAN,
}

data class HazardEntity(
    var id: Int,
    var type: HazardType,
    var laneIndex: Int,
    var x: Float,
    var z: Float,
    var halfW: Float,
    var halfL: Float,
    var dirSign: Float = 1f, // used by crossing pedestrians (+1 -> right, -1 -> left)
    var speed: Float = 2.6f,
    var outfitIndex: Int = 0,
    var walkPhase: Float = 0f,
    var hit: Boolean = false,
)

enum class SkyObjectType {
    BIRD_FLOCK,
    AIRPLANE,
}

data class SkyObjectEntity(
    var id: Int,
    var type: SkyObjectType,
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vz: Float,
    var flapPhase: Float = 0f,
    var scale: Float = 1f,
)

enum class GamePhase {
    IDLE,
    RUNNING,
    PAUSED,
    GAME_OVER,
    TIME_UP,
}

data class HudSnapshot(
    val phase: GamePhase = GamePhase.IDLE,
    val speedKmh: Int = 0,
    val score: Int = 0,
    val coins: Int = 0,
    val distanceMeters: Int = 0,
    val overtakes: Int = 0,
    val combo: Int = 0,
    val nitro: Float = 1f, // 0..1
    val nitroActive: Boolean = false,
    val timeLeftSec: Int? = null,
    val maxSpeedKmh: Int = 0,
    val popupText: String? = null,
    val popupIsPenalty: Boolean = false,
    val popupToken: Int = 0,
    val wrongWayBonus: Boolean = false,
    val hornFlash: Boolean = false,
    val slopePercent: Int = 0,
)

data class TrafficPreset(
    val bodyType: CarBodyType,
    val width: Float,
    val length: Float,
    val height: Float,
)

class GameSimulation {
    companion object {
        val LANE_XS = floatArrayOf(-5.25f, -1.75f, 1.75f, 5.25f)
        val TRAFFIC_PRESETS = listOf(
            TrafficPreset(CarBodyType.PRIDE_131, 1.66f, 3.92f, 1.38f),
            TrafficPreset(CarBodyType.PEUGEOT_206, 1.72f, 3.84f, 1.40f),
            TrafficPreset(CarBodyType.PEUGEOT_405, 1.78f, 4.38f, 1.41f),
            TrafficPreset(CarBodyType.SAMAND_LX, 1.80f, 4.46f, 1.46f),
            TrafficPreset(CarBodyType.NEYSAAN_PICKUP, 1.82f, 4.60f, 1.72f),
        )
        private val TRAFFIC_COLORS = longArrayOf(
            0xFFF0F2F5, // White Pride
            0xFFEAB308, // Iranian Yellow Taxi!
            0xFFB6C0CC, // Silver
            0xFF39424E, // Graphite
            0xFF1E4C8F, // Dark Blue
            0xFF9E2130, // Crimson
        )
    }

    private val _hud = MutableStateFlow(HudSnapshot())
    val hud: StateFlow<HudSnapshot> = _hud.asStateFlow()

    @Volatile var phase: GamePhase = GamePhase.IDLE
    @Volatile var env: IranEnvironment = IranEnvironment.TEHRAN_HEMMAT
    @Volatile var mode: GameMode = GameMode.ONE_WAY
    @Volatile var playerSpec: CarSpec = CarCatalog.cars.first()
    @Volatile var playerCarState: CarStateEntity = CarStateEntity(carId = "pride_131", unlocked = true)

    // Inputs
    @Volatile var steerInput: Float = 0f // -1 (left) .. +1 (right)
    @Volatile var throttlePressed: Boolean = false
    @Volatile var brakePressed: Boolean = false
    @Volatile var nitroPressed: Boolean = false

    // Live 3D transform state (read by renderer)
    @Volatile var playerX: Float = 1.75f
    @Volatile var playerRoll: Float = 0f // tilt radians
    @Volatile var playerYaw: Float = 0f
    @Volatile var playerPitchRad: Float = 0f // road slope pitch (+ uphill nose-up, - downhill nose-down)
    @Volatile var playerBounceY: Float = 0f  // suspension hop from potholes/hazards
    @Volatile var slopePercent: Int = 0
    @Volatile var playerSpeedMs: Float = 0f // meters/second
    @Volatile var wheelSpin: Float = 0f
    @Volatile var roadScrollZ: Float = 0f
    @Volatile var cameraShake: Float = 0f
    @Volatile var worldTime: Float = 0f
    @Volatile var nitroActive: Boolean = false
    @Volatile var distanceFloatNow: Float = 0f
    @Volatile var distanceMetersExact: Double = 0.0

    private var playerBounceVel = 0f
    private var scoreFloat = 0f
    private var distanceFloat = 0f
    private var coinsRun = 0
    private var overtakesRun = 0
    private var combo = 0
    private var comboTimer = 0f
    private var nitroAmount = 1f
    private var maxSpeedKmh = 0
    private var timeLeft = 90f
    private var popupText: String? = null
    private var popupIsPenalty = false
    private var popupTimer = 0f
    private var popupToken = 0
    private var spawnTimer = 0.6f
    private var pickupTimer = 1.4f
    private var hazardTimer = 2.0f
    private var hazardCycle = 0
    private var skyTimer = 9.0f
    private var skyCycle = 0
    private var nextId = 1
    private var hudEmitAccum = 0f
    private val rng = Random(System.currentTimeMillis())

    val traffic = ArrayList<TrafficEntity>(24)
    val pickups = ArrayList<PickupEntity>(16)
    val hazards = ArrayList<HazardEntity>(12)
    val skyObjects = ArrayList<SkyObjectEntity>(6)

    // Sound / haptic callbacks
    var onCoin: (() -> Unit)? = null
    var onNitroPickup: (() -> Unit)? = null
    var onOvertake: (() -> Unit)? = null
    var onCrash: (() -> Unit)? = null
    var onFinish: ((score: Int, coins: Int, distance: Int, overtakes: Int, maxSpeed: Int) -> Unit)? = null

    private var effectiveMaxMs = 48f
    private var effectiveAccel = 18f
    private var effectiveHandling = 8.2f
    private var effectiveNitroDrain = 0.28f

    fun startRun(
        spec: CarSpec,
        state: CarStateEntity,
        environment: IranEnvironment,
        gameMode: GameMode,
    ) {
        playerSpec = spec
        playerCarState = state
        env = environment
        mode = gameMode

        val speedBonus = 1f + state.speedLevel * 0.085f
        val accelBonus = 1f + state.engineLevel * 0.11f
        val handlingBonus = 1f + state.handlingLevel * 0.10f
        val nitroBonus = 1f - state.nitroLevel * 0.12f

        effectiveMaxMs = (spec.maxKmh / 3.6f) * speedBonus
        effectiveAccel = (11f + spec.baseAccel * 12f) * accelBonus
        effectiveHandling = (7.2f + spec.baseHandling * 4.4f) * handlingBonus
        effectiveNitroDrain = (0.34f - spec.baseNitro * 0.08f) * nitroBonus

        playerX = if (mode.isTwoWay) 1.75f else 1.75f
        playerRoll = 0f
        playerYaw = 0f
        playerPitchRad = 0f
        playerBounceY = 0f
        playerBounceVel = 0f
        slopePercent = 0
        playerSpeedMs = 18f
        wheelSpin = 0f
        roadScrollZ = 0f
        cameraShake = 0f
        nitroActive = false

        scoreFloat = 0f
        distanceFloat = 0f
        distanceFloatNow = 0f
        distanceMetersExact = 0.0
        coinsRun = 0
        overtakesRun = 0
        combo = 0
        comboTimer = 0f
        nitroAmount = 1f
        maxSpeedKmh = (playerSpeedMs * 3.6f).toInt()
        timeLeft = mode.timeLimitSec?.toFloat() ?: 0f
        popupText = null
        popupIsPenalty = false
        popupTimer = 0f
        spawnTimer = 0.45f
        pickupTimer = 1.2f
        hazardTimer = 1.8f
        hazardCycle = 0
        skyTimer = 8.5f
        skyCycle = 0

        synchronized(traffic) { traffic.clear() }
        synchronized(pickups) { pickups.clear() }
        synchronized(hazards) { hazards.clear() }
        synchronized(skyObjects) {
            skyObjects.clear()
            // Start with a graceful flock of birds gliding across the sky so the atmosphere feels alive immediately
            skyObjects.add(
                SkyObjectEntity(
                    id = nextId++,
                    type = SkyObjectType.BIRD_FLOCK,
                    x = -26f,
                    y = 24f,
                    z = -112f,
                    vx = 9.5f,
                    vz = 1.5f,
                    flapPhase = rng.nextFloat() * 6.28f,
                    scale = 1.0f,
                )
            )
        }

        // Pre-seed a few cars, coins, and visible hazards ahead so gameplay feels rich immediately
        spawnTrafficCar(-75f)
        spawnTrafficCar(-125f)
        spawnPickupRow(-55f)
        spawnHazardAt(-68f, HazardType.POTHOLE)
        spawnHazardAt(-118f, HazardType.ROADWORK_SIGN)
        spawnHazardAt(-168f, HazardType.CROSSING_PEDESTRIAN)

        phase = GamePhase.RUNNING
        emitHud(force = true)
    }

    fun pause() {
        if (phase == GamePhase.RUNNING) {
            phase = GamePhase.PAUSED
            emitHud(force = true)
        }
    }

    fun resume() {
        if (phase == GamePhase.PAUSED) {
            phase = GamePhase.RUNNING
            emitHud(force = true)
        }
    }

    fun stopToIdle() {
        phase = GamePhase.IDLE
        steerInput = 0f
        throttlePressed = false
        brakePressed = false
        nitroPressed = false
        emitHud(force = true)
    }

    fun triggerHornPopup() {
        showPopup("بیپ بیپ!")
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        worldTime += dt

        if (phase != GamePhase.RUNNING) {
            cameraShake = (cameraShake - dt * 2.5f).coerceAtLeast(0f)
            return
        }

        updateSkyObjects(dt)

        // Handle Time Attack timer
        if (mode.timeLimitSec != null) {
            timeLeft -= dt
            if (timeLeft <= 0f) {
                timeLeft = 0f
                finishRun(GamePhase.TIME_UP)
                return
            }
        }

        // Nitro activation
        val canNitro = nitroPressed && nitroAmount > 0.05f
        nitroActive = canNitro
        if (nitroActive) {
            nitroAmount = (nitroAmount - dt * effectiveNitroDrain).coerceAtLeast(0f)
        } else {
            nitroAmount = (nitroAmount + dt * 0.045f).coerceAtMost(1f)
        }

        // Slope gravity feel (uphill slightly resists acceleration, downhill gently boosts speed)
        val liveSlope = RoadProfile.slopeAt(distanceMetersExact, 0f, env)
        val targetPitch = RoadProfile.pitchRadAt(distanceMetersExact, 0f, env)
        playerPitchRad += (targetPitch - playerPitchRad) * (dt * 7.5f).coerceAtMost(1f)
        slopePercent = (liveSlope * 100f).toInt()
        val slopeGravity = -liveSlope * 14f // m/s^2 push along hill

        // Longitudinal speed physics
        val cruiseTarget = effectiveMaxMs * 0.56f
        val topTarget = effectiveMaxMs * (if (nitroActive) 1.24f else 1.0f)
        when {
            brakePressed -> playerSpeedMs -= dt * 36f
            throttlePressed || nitroActive -> {
                val boostAccel = if (nitroActive) effectiveAccel * 1.95f else effectiveAccel
                playerSpeedMs += dt * boostAccel
            }
            else -> {
                // Smooth auto-cruise so players can focus on weaving with one hand if desired
                if (playerSpeedMs < cruiseTarget) {
                    playerSpeedMs += dt * (effectiveAccel * 0.6f)
                } else {
                    playerSpeedMs -= dt * 5.2f
                }
            }
        }
        playerSpeedMs = (playerSpeedMs + slopeGravity * dt).coerceIn(8.5f, topTarget)

        // Damped spring suspension bounce (triggered by potholes, barricades, pedestrians)
        if (playerBounceY > 0.0005f || playerBounceVel != 0f) {
            playerBounceVel -= 18.5f * dt
            playerBounceY += playerBounceVel * dt
            if (playerBounceY <= 0f) {
                playerBounceY = 0f
                playerBounceVel = if (playerBounceVel < -1.1f) -playerBounceVel * 0.28f else 0f
            }
        }

        val kmh = (playerSpeedMs * 3.6f).toInt()
        if (kmh > maxSpeedKmh) maxSpeedKmh = kmh

        // Lateral steering & body roll
        val speedTurnFactor = (0.65f + (playerSpeedMs / effectiveMaxMs) * 0.5f).coerceAtMost(1.2f)
        val dx = steerInput * effectiveHandling * speedTurnFactor * dt
        playerX = (playerX + dx).coerceIn(-6.1f, 6.1f)
        val targetRoll = -steerInput * 0.068f
        playerRoll += (targetRoll - playerRoll) * (dt * 10f).coerceAtMost(1f)
        val targetYaw = -steerInput * 0.095f
        playerYaw += (targetYaw - playerYaw) * (dt * 12f).coerceAtMost(1f)

        // Advance road & wheel spin
        val dz = playerSpeedMs * dt
        distanceMetersExact += dz.toDouble()
        distanceFloat = distanceMetersExact.toFloat()
        distanceFloatNow = distanceFloat
        roadScrollZ = (distanceMetersExact % WorldMeshFactory.SEGMENT_LEN.toDouble()).toFloat()
        wheelSpin += dz / 0.34f

        // Wrong way bonus (oncoming left lanes in Two-Way mode)
        val wrongWay = mode.isTwoWay && playerX < -0.2f && playerSpeedMs > 22f
        val scoreRate = playerSpeedMs * 0.48f * mode.scoreMultiplier * (if (wrongWay) 1.85f else 1f) * (if (nitroActive) 1.4f else 1f)
        scoreFloat += scoreRate * dt

        // Update combo decay
        if (comboTimer > 0f) {
            comboTimer -= dt
            if (comboTimer <= 0f) combo = 0
        }
        if (popupTimer > 0f) {
            popupTimer -= dt
            if (popupTimer <= 0f) popupText = null
        }
        cameraShake = if (nitroActive) 0.045f else (cameraShake - dt * 2.4f).coerceAtLeast(0f)

        // Spawn traffic
        spawnTimer -= dt
        if (spawnTimer <= 0f) {
            spawnTrafficCar(-185f)
            val density = (1.35f - (playerSpeedMs / 75f) * 0.45f).coerceIn(0.62f, 1.3f)
            spawnTimer = density * (0.72f + rng.nextFloat() * 0.55f)
        }

        // Spawn pickups (coins / nitro cans)
        pickupTimer -= dt
        if (pickupTimer <= 0f) {
            spawnPickupRow(-160f)
            pickupTimer = 1.6f + rng.nextFloat() * 1.4f
        }

        // Spawn road hazards (potholes, roadwork signs, crossing pedestrians)
        hazardTimer -= dt
        if (hazardTimer <= 0f) {
            val type = when (hazardCycle % 3) {
                0 -> HazardType.POTHOLE
                1 -> HazardType.ROADWORK_SIGN
                else -> HazardType.CROSSING_PEDESTRIAN
            }
            hazardCycle++
            spawnHazardAt(-175f, type)
            hazardTimer = 2.0f + rng.nextFloat() * 1.3f
        }

        val pHalfW = playerSpec.width * 0.45f
        val pHalfL = playerSpec.length * 0.45f

        // Update traffic & check collisions / close overtakes
        synchronized(traffic) {
            val iter = traffic.iterator()
            while (iter.hasNext()) {
                val car = iter.next()
                car.z += (playerSpeedMs - car.speed) * dt
                car.wheelAngle += (if (car.speed >= 0) car.speed else -car.speed) * dt / 0.34f

                val overlapX = abs(playerX - car.x) < (pHalfW + car.halfW - 0.14f)
                val overlapZ = abs(car.z) < (pHalfL + car.halfL - 0.25f)

                if (overlapX && overlapZ) {
                    if (mode == GameMode.FREE_RIDE) {
                        // Bounce smoothly in Free Ride mode
                        playerX += if (playerX < car.x) -1.2f else 1.2f
                        playerX = playerX.coerceIn(-6.1f, 6.1f)
                        playerSpeedMs *= 0.65f
                        cameraShake = 0.22f
                        car.z = 25f
                        onCrash?.invoke()
                    } else {
                        cameraShake = 0.45f
                        onCrash?.invoke()
                        finishRun(GamePhase.GAME_OVER)
                        return
                    }
                } else if (!car.overtakenAwarded && car.z > pHalfL + 0.5f && playerSpeedMs > 24f) {
                    val latDist = abs(playerX - car.x)
                    if (latDist < (pHalfW + car.halfW + 1.35f)) {
                        car.overtakenAwarded = true
                        overtakesRun++
                        combo = (combo + 1).coerceAtMost(8)
                        comboTimer = 3.2f
                        val bonus = 120 * combo
                        scoreFloat += bonus
                        coinsRun += 10 + combo * 2
                        nitroAmount = (nitroAmount + 0.12f).coerceAtMost(1f)
                        showPopup(
                            if (combo >= 3) "لایی‌کشی! x${combo}  +${bonus}" else "سبقت نزدیک! +${bonus}"
                        )
                        onOvertake?.invoke()
                    }
                }

                if (car.z > 32f || car.z < -230f) {
                    iter.remove()
                }
            }
        }

        // Update pickups
        synchronized(pickups) {
            val iter = pickups.iterator()
            while (iter.hasNext()) {
                val p = iter.next()
                p.z += playerSpeedMs * dt
                if (!p.collected && abs(playerX - p.x) < (pHalfW + 0.85f) && abs(p.z) < (pHalfL + 0.85f)) {
                    p.collected = true
                    if (p.isNitro) {
                        nitroAmount = (nitroAmount + 0.42f).coerceAtMost(1f)
                        showPopup("نیترو پر شد!")
                        onNitroPickup?.invoke()
                    } else {
                        coinsRun += 15
                        scoreFloat += 40f
                        onCoin?.invoke()
                    }
                }
                if (p.collected || p.z > 24f) {
                    iter.remove()
                }
            }
        }

        // Update hazards (potholes, roadwork signs, crossing pedestrians) & deduct points on collision
        synchronized(hazards) {
            val iter = hazards.iterator()
            while (iter.hasNext()) {
                val h = iter.next()
                h.z += playerSpeedMs * dt
                if (h.type == HazardType.CROSSING_PEDESTRIAN) {
                    h.x += h.dirSign * h.speed * dt
                    h.walkPhase += dt * h.speed * 5.5f
                    if (h.x > 7.6f) {
                        h.x = 7.6f
                        h.dirSign = -1f
                    } else if (h.x < -7.6f) {
                        h.x = -7.6f
                        h.dirSign = 1f
                    }
                }

                if (!h.hit) {
                    val overlapX = abs(playerX - h.x) < (pHalfW + h.halfW)
                    val overlapZ = abs(h.z) < (pHalfL + h.halfL)
                    if (overlapX && overlapZ) {
                        h.hit = true
                        combo = 0
                        comboTimer = 0f
                        when (h.type) {
                            HazardType.POTHOLE -> {
                                scoreFloat = (scoreFloat - 150f).coerceAtLeast(0f)
                                playerSpeedMs = (playerSpeedMs * 0.90f).coerceAtLeast(8.5f)
                                playerBounceVel = 2.5f
                                cameraShake = 0.24f
                                showPopup("چاله! -150 امتیاز", isPenalty = true)
                            }
                            HazardType.ROADWORK_SIGN -> {
                                scoreFloat = (scoreFloat - 250f).coerceAtLeast(0f)
                                playerSpeedMs = (playerSpeedMs * 0.78f).coerceAtLeast(8.5f)
                                playerBounceVel = 3.2f
                                cameraShake = 0.34f
                                showPopup("تابلو تعمیرات! -250 امتیاز", isPenalty = true)
                            }
                            HazardType.CROSSING_PEDESTRIAN -> {
                                scoreFloat = (scoreFloat - 400f).coerceAtLeast(0f)
                                playerSpeedMs = (playerSpeedMs * 0.72f).coerceAtLeast(8.5f)
                                playerBounceVel = 2.1f
                                cameraShake = 0.38f
                                // Nudge pedestrian gently out of the way after hit
                                h.x += if (h.x >= playerX) 2.2f else -2.2f
                                showPopup("برخورد با عابر! -400 امتیاز", isPenalty = true)
                            }
                        }
                        onCrash?.invoke()
                    }
                }

                if (h.z > 26f || h.z < -230f) {
                    iter.remove()
                }
            }
        }

        hudEmitAccum += dt
        if (hudEmitAccum >= 0.05f) {
            hudEmitAccum = 0f
            emitHud(wrongWayBonus = wrongWay)
        }
    }

    private fun finishRun(finalPhase: GamePhase) {
        phase = finalPhase
        val finalScore = scoreFloat.toInt()
        val finalDist = distanceFloat.toInt()
        val distanceCoins = (finalDist / 120)
        val totalCoins = coinsRun + distanceCoins
        coinsRun = totalCoins
        emitHud(force = true)
        onFinish?.invoke(finalScore, totalCoins, finalDist, overtakesRun, maxSpeedKmh)
    }

    private fun spawnTrafficCar(zPos: Float) {
        val lane = rng.nextInt(4)
        val x = LANE_XS[lane]

        // Avoid overlapping an already spawned car in the same lane near zPos
        synchronized(traffic) {
            if (traffic.any { it.laneIndex == lane && abs(it.z - zPos) < 22f }) return
            val presetIdx = rng.nextInt(TRAFFIC_PRESETS.size)
            val preset = TRAFFIC_PRESETS[presetIdx]
            val isOncoming = mode.isTwoWay && lane < 2
            val speed = if (isOncoming) {
                -(16f + rng.nextFloat() * 14f)
            } else {
                12f + lane * 2.5f + rng.nextFloat() * 7f
            }
            val color = if (preset.bodyType == CarBodyType.NEYSAAN_PICKUP) {
                0xFF1452C7
            } else {
                TRAFFIC_COLORS[rng.nextInt(TRAFFIC_COLORS.size)]
            }
            traffic.add(
                TrafficEntity(
                    id = nextId++,
                    laneIndex = lane,
                    x = x,
                    z = zPos,
                    speed = speed,
                    specIndex = presetIdx,
                    paintHex = color,
                    halfW = preset.width * 0.45f,
                    halfL = preset.length * 0.45f,
                )
            )
        }
    }

    private fun spawnPickupRow(zStart: Float) {
        val lane = rng.nextInt(4)
        val x = LANE_XS[lane]
        val spawnNitro = rng.nextFloat() < 0.22f
        synchronized(pickups) {
            if (spawnNitro) {
                pickups.add(PickupEntity(nextId++, lane, x, zStart, isNitro = true))
            } else {
                val count = 3 + rng.nextInt(3)
                for (i in 0 until count) {
                    pickups.add(PickupEntity(nextId++, lane, x, zStart - i * 4.5f, isNitro = false))
                }
            }
        }
    }

    private fun spawnHazardAt(zPos: Float, type: HazardType) {
        val lane = rng.nextInt(4)
        val laneX = LANE_XS[lane]
        synchronized(hazards) {
            // Keep reasonable spacing between hazards so the road stays fun & dodgeable
            if (hazards.any { abs(it.z - zPos) < 28f }) return
            when (type) {
                HazardType.POTHOLE -> {
                    hazards.add(
                        HazardEntity(
                            id = nextId++,
                            type = type,
                            laneIndex = lane,
                            x = laneX + (rng.nextFloat() - 0.5f) * 0.6f,
                            z = zPos,
                            halfW = 0.92f,
                            halfL = 0.92f,
                        )
                    )
                }
                HazardType.ROADWORK_SIGN -> {
                    hazards.add(
                        HazardEntity(
                            id = nextId++,
                            type = type,
                            laneIndex = lane,
                            x = laneX,
                            z = zPos,
                            halfW = 1.15f,
                            halfL = 0.65f,
                        )
                    )
                }
                HazardType.CROSSING_PEDESTRIAN -> {
                    val startLeft = rng.nextBoolean()
                    hazards.add(
                        HazardEntity(
                            id = nextId++,
                            type = type,
                            laneIndex = lane,
                            x = if (startLeft) -6.8f else 6.8f,
                            z = zPos,
                            halfW = 0.55f,
                            halfL = 0.55f,
                            dirSign = if (startLeft) 1f else -1f,
                            speed = 2.4f + rng.nextFloat() * 1.1f,
                            outfitIndex = rng.nextInt(PedestrianMeshFactory.outfits.size),
                            walkPhase = rng.nextFloat() * 6.28f,
                        )
                    )
                }
            }
        }
    }

    private fun updateSkyObjects(dt: Float) {
        skyTimer -= dt
        if (skyTimer <= 0f) {
            spawnSkyObject()
            skyTimer = 10.5f + rng.nextFloat() * 8.5f
        }
        synchronized(skyObjects) {
            val iter = skyObjects.iterator()
            while (iter.hasNext()) {
                val obj = iter.next()
                obj.x += obj.vx * dt
                obj.z += obj.vz * dt
                if (obj.type == SkyObjectType.BIRD_FLOCK) {
                    obj.flapPhase += dt * 7.8f
                } else {
                    obj.flapPhase += dt * 4.2f // blinking aviation strobe phase
                }
                if (abs(obj.x) > 155f || obj.z > 20f || obj.z < -260f) {
                    iter.remove()
                }
            }
        }
    }

    private fun spawnSkyObject() {
        val fromLeft = rng.nextBoolean()
        val isPlane = (skyCycle % 2 == 0)
        skyCycle++
        synchronized(skyObjects) {
            if (skyObjects.size >= 3) return
            if (isPlane) {
                val startX = if (fromLeft) -135f else 135f
                val vx = (if (fromLeft) 1f else -1f) * (16f + rng.nextFloat() * 6f)
                skyObjects.add(
                    SkyObjectEntity(
                        id = nextId++,
                        type = SkyObjectType.AIRPLANE,
                        x = startX,
                        y = 40f + rng.nextFloat() * 14f,
                        z = -155f - rng.nextFloat() * 45f,
                        vx = vx,
                        vz = (rng.nextFloat() - 0.5f) * 2.5f,
                        flapPhase = rng.nextFloat() * 6.28f,
                        scale = 0.92f + rng.nextFloat() * 0.25f,
                    )
                )
            } else {
                val startX = if (fromLeft) -95f else 95f
                val vx = (if (fromLeft) 1f else -1f) * (8.5f + rng.nextFloat() * 4.5f)
                skyObjects.add(
                    SkyObjectEntity(
                        id = nextId++,
                        type = SkyObjectType.BIRD_FLOCK,
                        x = startX,
                        y = 20f + rng.nextFloat() * 14f,
                        z = -105f - rng.nextFloat() * 45f,
                        vx = vx,
                        vz = 1.0f + rng.nextFloat() * 2.0f,
                        flapPhase = rng.nextFloat() * 6.28f,
                        scale = 0.88f + rng.nextFloat() * 0.30f,
                    )
                )
            }
        }
    }

    private fun showPopup(text: String, isPenalty: Boolean = false) {
        popupText = text
        popupIsPenalty = isPenalty
        popupTimer = if (isPenalty) 1.45f else 1.25f
        popupToken++
    }

    private fun emitHud(wrongWayBonus: Boolean = false, force: Boolean = false) {
        val snapshot = HudSnapshot(
            phase = phase,
            speedKmh = (playerSpeedMs * 3.6f).toInt(),
            score = scoreFloat.toInt(),
            coins = coinsRun,
            distanceMeters = distanceFloat.toInt(),
            overtakes = overtakesRun,
            combo = combo,
            nitro = nitroAmount,
            nitroActive = nitroActive,
            timeLeftSec = if (mode.timeLimitSec != null) timeLeft.toInt().coerceAtLeast(0) else null,
            maxSpeedKmh = maxSpeedKmh,
            popupText = popupText,
            popupIsPenalty = popupIsPenalty,
            popupToken = popupToken,
            wrongWayBonus = wrongWayBonus,
            slopePercent = slopePercent,
        )
        if (force || snapshot != _hud.value) {
            _hud.value = snapshot
        }
    }
}
