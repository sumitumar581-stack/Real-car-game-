package com.example.engine

import com.example.data.OwnedVehicleEntity
import com.example.model.GameModeType
import com.example.model.MissionCatalog
import com.example.model.MissionSpec
import com.example.model.VehicleCatalog
import com.example.model.VehicleSpec
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin real-time vehicle physics, AI traffic, pedestrian, weather,
 * and mission engine. Safe to tick on the UI frame loop at 60 FPS with zero allocations
 * in hot paths wherever practical.
 */
class GameEngine {
    // Player Vehicle state
    var carX = 2000f
    var carY = 2000f
    var carAngle = 0f
    var vx = 0f
    var vy = 0f
    var speedUnits = 0f
    var steerVisual = 0f
    var pitchOffset = 0f
    var rollOffset = 0f
    var suspensionBounce = 0f
    var gear = 1                    // -1 = R, 0 = N, 1..6
    var manualTransmission = false
    var rpmNormalized = 0.12f
    var fuel = 100f
    var health = 100f
    var nitro = 100f
    var isDrifting = false
    var driftComboPoints = 0
    var driftBankCooldown = 0f
    var doorOpen = false
    var doorAnim = 0f               // 0..1 smooth swing

    // Lights & signals
    var headlightsOn = true
    var leftIndicator = false
    var rightIndicator = false
    var indicatorBlinkPhase = 0f

    // Player On-Foot Character state
    var isOnFoot = false
    var footX = 2000f
    var footY = 2055f
    var footAngle = 0f
    var footWalkPhase = 0f

    // World Time & Environment
    var simTime = 0f
    var timeOfDayHour = 18.2f
    var autoTimeCycle = true
    var weather = WeatherType.CLEAR
    var graphicsQuality = GraphicsQuality.HIGH
    var cameraMode = CameraMode.ISOMETRIC_3D
    var manualWaypointX: Float? = null
    var manualWaypointY: Float? = null

    // Active Vehicle Config
    var activeSpec: VehicleSpec = VehicleCatalog.get("desi_swift_gt")
    var activeEntity: OwnedVehicleEntity = OwnedVehicleEntity(
        vehicleId = "desi_swift_gt",
        owned = true,
        paintHex = 0xFFFF5E1A,
    )

    // World Entity Pools
    val aiTraffic = mutableListOf<AiVehicle>()
    val rivals = mutableListOf<RivalRacer>()
    val pedestrians = mutableListOf<Pedestrian>()
    val skidMarks = ArrayDeque<SkidMark>(160)
    val particles = mutableListOf<Particle>()
    val rainDrops = FloatArray(140 * 3) // x, y, len normalized

    // Mission & Tracking
    var activeMission: MissionSpec = MissionCatalog.get("mode_free_roam")
    var missionState = MissionRunState()
    val discoveredSessionLandmarks = mutableSetOf("marine_skyline")
    private var distanceAccumKm = 0f
    private var toastText = ""
    private var toastPositive = true
    private var toastTimer = 0f
    private var frameCounter = 0L
    private var fpsTimer = 0f
    private var fpsFrames = 0
    private var currentFps = 60
    private var lastCrashSoundTime = 0f
    private var enginePeakSpeed = 0

    // Callbacks fired cleanly on main thread
    var onStatsFlush: ((distKm: Float, topSpeed: Int, bestDrift: Int, rupees: Long, landmarkId: String?) -> Unit)? = null
    var onMissionFinished: ((mission: MissionSpec, timeSec: Float, score: Int, won: Boolean) -> Unit)? = null
    var onSoundEvent: ((String, Float) -> Unit)? = null // "crash", "shift", "chime"
    var onWearSave: ((vehicleId: String, fuel: Float, health: Float) -> Unit)? = null

    private var statsFlushTimer = 0f
    private var prevRearLx = 0f
    private var prevRearLy = 0f
    private var prevRearRx = 0f
    private var prevRearRy = 0f
    private var hasPrevSkid = false

    init {
        initRain()
        spawnTrafficAndPedestrians()
    }

    private fun initRain() {
        for (i in 0 until 140) {
            rainDrops[i * 3] = Random.nextFloat()
            rainDrops[i * 3 + 1] = Random.nextFloat()
            rainDrops[i * 3 + 2] = 0.025f + Random.nextFloat() * 0.035f
        }
    }

    fun applyVehicle(spec: VehicleSpec, entity: OwnedVehicleEntity) {
        activeSpec = spec
        activeEntity = entity
        fuel = entity.fuel.coerceIn(5f, 100f)
        health = entity.health.coerceIn(10f, 100f)
    }

    fun startMission(mission: MissionSpec, alreadyDiscovered: Set<String> = emptySet()) {
        activeMission = mission
        discoveredSessionLandmarks.addAll(alreadyDiscovered)
        isOnFoot = false
        doorOpen = false
        doorAnim = 0f
        carX = mission.startX
        carY = mission.startY
        carAngle = mission.startAngle
        vx = 0f
        vy = 0f
        speedUnits = 0f
        gear = 1
        nitro = 100f
        driftComboPoints = 0
        driftBankCooldown = 0f
        hasPrevSkid = false
        rivals.clear()
        manualWaypointX = null
        manualWaypointY = null

        val isOpen = mission.mode == GameModeType.FREE_ROAM
        missionState = MissionRunState(
            missionId = mission.id,
            title = mission.title,
            objective = when (mission.mode) {
                GameModeType.FREE_ROAM -> "Explore all 14 districts freely"
                GameModeType.STREET_RACE -> "Beat 3 rivals through ${mission.checkpoints.size} checkpoints"
                GameModeType.HIGHWAY_RUN -> "Hit near-misses & reach Airport Exit"
                GameModeType.PARKING -> "Park cleanly inside VIP Bay #4"
                GameModeType.TIME_TRIAL -> "Clear Sahyadri Ghat before time runs out"
                GameModeType.DELIVERY -> "Deliver cargo across ${mission.checkpoints.size} drops"
                GameModeType.TAXI -> "Pick up & drop off passenger safely"
                GameModeType.EXPLORATION -> "Discover ${mission.targetScore} landmarks"
                GameModeType.DRIFT_CHALLENGE -> "Score ${mission.targetScore} drift pts!"
            },
            timeRemaining = mission.timeLimitSeconds,
            totalCheckpoints = mission.checkpoints.size,
            targetScore = mission.targetScore,
            active = !isOpen,
        )

        if (mission.mode == GameModeType.STREET_RACE) {
            val rivalColors = listOf(0xFFE63946, 0xFF00D4FF, 0xFF10B981)
            val rivalNames = listOf("Kabir", "Riya", "Vikram")
            for (i in 0 until 3) {
                rivals.add(
                    RivalRacer(
                        id = i,
                        name = rivalNames[i],
                        x = mission.startX - (i + 1) * 75f,
                        y = mission.startY + (if (i % 2 == 0) -30f else 30f),
                        angle = mission.startAngle,
                        speed = 190f + i * 16f,
                        checkpointIndex = 0,
                        colorHex = rivalColors[i],
                    ),
                )
            }
        }
        aiTraffic.forEach { it.nearMissAwarded = false }
        showToast(if (isOpen) "Welcome to Bharat Drive!" else "Mission Started: ${mission.title}", true)
    }

    fun teleportTo(x: Float, y: Float, angle: Float = 0f, label: String = "") {
        isOnFoot = false
        doorOpen = false
        carX = x.coerceIn(120f, WorldMap.WORLD_SIZE - 120f)
        carY = y.coerceIn(120f, WorldMap.WORLD_SIZE - 120f)
        carAngle = angle
        vx = 0f
        vy = 0f
        speedUnits = 0f
        hasPrevSkid = false
        if (label.isNotEmpty()) {
            showToast("Arrived at $label", true)
        }
    }

    fun shiftGearUp() {
        if (gear < 6) {
            gear++
            onSoundEvent?.invoke("shift", 1f)
        }
    }

    fun shiftGearDown() {
        if (gear > -1) {
            gear--
            onSoundEvent?.invoke("shift", 1f)
        }
    }

    fun toggleOnFoot() {
        if (isOnFoot) {
            val d = hypot(footX - carX, footY - carY)
            if (d < 120f) {
                isOnFoot = false
                doorOpen = false
                showToast("Entered ${activeSpec.name}", true)
            } else {
                showToast("Move closer to your car!", false)
            }
        } else {
            if (speedUnits > 85f) {
                showToast("Slow down before exiting!", false)
                return
            }
            isOnFoot = true
            doorOpen = true
            val nx = carX - sin(carAngle) * (activeSpec.widthUnits * 0.95f + 22f)
            val ny = carY + cos(carAngle) * (activeSpec.widthUnits * 0.95f + 22f)
            footX = nx.coerceIn(80f, WorldMap.WORLD_SIZE - 80f)
            footY = ny.coerceIn(80f, WorldMap.WORLD_SIZE - 80f)
            footAngle = carAngle
            vx *= 0.2f
            vy *= 0.2f
            showToast("Walking Mode — Approach Bay or Car", true)
        }
    }

    fun toggleDoor() {
        doorOpen = !doorOpen
        onSoundEvent?.invoke("shift", 0.5f)
        showToast(if (doorOpen) "Door Opened" else "Door Closed", true)
    }

    fun showToast(msg: String, positive: Boolean = true) {
        toastText = msg
        toastPositive = positive
        toastTimer = 2.6f
    }

    fun spawnTrafficAndPedestrians() {
        aiTraffic.clear()
        val palette = listOf(
            0xFFE2E8F0, 0xFFEF4444, 0xFF3B82F6, 0xFF10B981,
            0xFFF97316, 0xFF8B5CF6, 0xFF64748B, 0xFF14B8A6,
        )
        val types = listOf(
            TrafficType.CAR, TrafficType.CAR, TrafficType.AUTO_RICKSHAW,
            TrafficType.AUTO_RICKSHAW, TrafficType.MOTORCYCLE, TrafficType.BUS,
            TrafficType.TRUCK, TrafficType.POLICE,
        )

        var id = 0
        for (i in 0 until 28) {
            val type = types[i % types.size]
            val horizontal = i % 2 == 0
            val road = if (horizontal) {
                WorldMap.roadYs[i % WorldMap.roadYs.size]
            } else {
                WorldMap.roadXs[i % WorldMap.roadXs.size]
            }
            val dir = if ((i / 2) % 2 == 0) 1f else -1f
            // India drives on the LEFT side!
            val laneOffset = if (horizontal) (if (dir > 0f) 24f else -24f) else (if (dir > 0f) -24f else 24f)
            val laneCoord = road + laneOffset
            val along = 350f + ((i * 317) % 3200)
            val color = when (type) {
                TrafficType.AUTO_RICKSHAW -> 0xFFFFCC00
                TrafficType.BUS -> 0xFFDC2626
                TrafficType.TRUCK -> 0xFFF59E0B
                TrafficType.POLICE -> 0xFFF1F5F9
                else -> palette[i % palette.size]
            }
            aiTraffic.add(
                AiVehicle(
                    id = id++,
                    x = if (horizontal) along else laneCoord,
                    y = if (horizontal) laneCoord else along,
                    angle = if (horizontal) (if (dir > 0f) 0f else PI.toFloat()) else (if (dir > 0f) (PI / 2).toFloat() else (-PI / 2).toFloat()),
                    speed = type.cruiseSpeed * (0.85f + Random.nextFloat() * 0.25f),
                    horizontal = horizontal,
                    dirSign = dir,
                    laneCoord = laneCoord,
                    type = type,
                    colorHex = color,
                ),
            )
        }

        pedestrians.clear()
        val shirtColors = listOf(0xFFFF8A00, 0xFFEC4899, 0xFF38BDF8, 0xFFFACC15, 0xFFA3E635, 0xFFF8FAFC)
        for (p in 0 until 26) {
            val baseLm = WorldMap.landmarks[p % 8]
            val angle = Random.nextFloat() * 2f * PI.toFloat()
            val px = (baseLm.x + cos(angle) * (95f + Random.nextFloat() * 140f)).coerceIn(200f, 3800f)
            val py = (baseLm.y + sin(angle) * (95f + Random.nextFloat() * 140f)).coerceIn(200f, 3800f)
            pedestrians.add(
                Pedestrian(
                    x = px,
                    y = py,
                    vx = (Random.nextFloat() - 0.5f) * 32f,
                    vy = (Random.nextFloat() - 0.5f) * 32f,
                    phase = Random.nextFloat() * 6.28f,
                    shirtHex = shirtColors[p % shirtColors.size],
                ),
            )
        }
    }

    fun step(rawDt: Float, inputs: PlayerInputs, steerSensitivity: Float): HudSnapshot {
        val dt = rawDt.coerceIn(0.001f, 0.045f)
        simTime += dt
        frameCounter++
        fpsFrames++
        fpsTimer += dt
        if (fpsTimer >= 0.5f) {
            currentFps = (fpsFrames / fpsTimer).toInt().coerceIn(15, 120)
            fpsFrames = 0
            fpsTimer = 0f
        }

        if (autoTimeCycle) {
            timeOfDayHour = (timeOfDayHour + dt * 0.045f) % 24f // 1 full day every ~9 min
        }
        // Auto-turn on headlights at night/rain/fog
        if (timeOfDayHour >= 19.0f || timeOfDayHour <= 6.2f) {
            if (!headlightsOn && simTime < 0.2f) headlightsOn = true
        }
        indicatorBlinkPhase = (indicatorBlinkPhase + dt * 2.4f) % 2f
        if (toastTimer > 0f) toastTimer -= dt
        doorAnim += ((if (doorOpen) 1f else 0f) - doorAnim) * (dt * 7f).coerceAtMost(1f)

        if (isOnFoot) {
            stepOnFoot(dt, inputs)
        } else {
            stepVehicle(dt, inputs, steerSensitivity)
        }

        stepTraffic(dt)
        stepPedestrians(dt)
        stepRivals(dt)
        stepParticles(dt)
        stepRain(dt)
        stepMissionAndWorld(dt)

        // Periodic Room stat persistence flush
        statsFlushTimer += dt
        if (statsFlushTimer >= 3.5f) {
            statsFlushTimer = 0f
            if (distanceAccumKm > 0.005f || enginePeakSpeed > 0) {
                onStatsFlush?.invoke(distanceAccumKm, enginePeakSpeed, driftComboPoints, 0L, null)
                distanceAccumKm = 0f
                enginePeakSpeed = 0
            }
            onWearSave?.invoke(activeSpec.id, fuel, health)
        }

        val activeX = if (isOnFoot) footX else carX
        val activeY = if (isOnFoot) footY else carY
        val nearLm = WorldMap.nearestLandmark(activeX, activeY)
        val nearGarage = WorldMap.landmarks.any {
            it.kind == LandmarkKind.GARAGE && hypot(it.x - activeX, it.y - activeY) < it.radius + 15f
        }
        val nearPetrol = WorldMap.landmarks.any {
            it.kind == LandmarkKind.PETROL_PUMP && hypot(it.x - activeX, it.y - activeY) < it.radius + 10f
        }

        val speedKmh = (speedUnits * 0.44f).toInt().coerceAtLeast(0)
        if (speedKmh > enginePeakSpeed) enginePeakSpeed = speedKmh

        val (wpX, wpY) = computeActiveWaypoint()

        return HudSnapshot(
            speedKmh = speedKmh,
            rpmNormalized = rpmNormalized,
            gear = gear,
            fuel = fuel,
            health = health,
            nitro = nitro,
            isDrifting = isDrifting,
            currentDriftPoints = driftComboPoints,
            headlightsOn = headlightsOn,
            leftIndicator = leftIndicator && indicatorBlinkPhase < 1f,
            rightIndicator = rightIndicator && indicatorBlinkPhase < 1f,
            isOnFoot = isOnFoot,
            doorOpen = doorOpen,
            canEnterCar = isOnFoot && hypot(footX - carX, footY - carY) < 120f,
            nearGarage = nearGarage,
            nearPetrol = nearPetrol,
            nearLandmarkName = nearLm?.name ?: "Indian City",
            cameraMode = cameraMode,
            timeOfDayHour = timeOfDayHour,
            weather = weather,
            toastMessage = if (toastTimer > 0f) toastText else "",
            toastIsPositive = toastPositive,
            mission = missionState,
            fpsEstimate = currentFps,
            waypointX = wpX,
            waypointY = wpY,
            frameTick = frameCounter,
        )
    }

    private fun stepOnFoot(dt: Float, inputs: PlayerInputs) {
        val walkSpeed = if (inputs.nitro) 160f else 98f
        footAngle += inputs.steer * 2.8f * dt
        val forward = inputs.throttle - inputs.brake
        if (abs(forward) > 0.05f) {
            val nx = footX + cos(footAngle) * forward * walkSpeed * dt
            val ny = footY + sin(footAngle) * forward * walkSpeed * dt
            if (!collidesBuilding(nx, ny, 12f)) {
                footX = nx.coerceIn(50f, WorldMap.WORLD_SIZE - 50f)
                footY = ny.coerceIn(50f, WorldMap.WORLD_SIZE - 50f)
            }
            footWalkPhase += dt * (if (inputs.nitro) 12f else 8f)
            distanceAccumKm += (abs(forward) * walkSpeed * dt) / 1000f
        }
        speedUnits = abs(forward) * walkSpeed * 0.25f
        rpmNormalized = 0.08f
        isDrifting = false
    }

    private fun stepVehicle(dt: Float, inputs: PlayerInputs, steerSensitivity: Float) {
        val engMult = 1f + (activeEntity.engineLevel - 1) * 0.11f
        val brkMult = 1f + (activeEntity.brakeLevel - 1) * 0.13f
        val suspMult = 1f + (activeEntity.suspensionLevel - 1) * 0.08f
        val handMult = 1f + (activeEntity.handlingLevel - 1) * 0.09f
        val dmgFactor = 0.65f + (health / 100f) * 0.35f
        val fuelFactor = if (fuel > 0.5f) 1f else 0.32f
        val wetGrip = when (weather) {
            WeatherType.RAIN -> 0.72f
            WeatherType.FOG -> 0.92f
            else -> 1f
        }

        val maxSpeedUnits = (activeSpec.topSpeedKmh / 0.44f) * engMult * dmgFactor * fuelFactor
        val baseAccel = (260f + activeSpec.acceleration * 4.2f) * engMult * dmgFactor * fuelFactor
        val brakePower = (360f + activeSpec.braking * 5.0f) * brkMult
        val nitroActive = inputs.nitro && nitro > 2f && inputs.throttle > 0.1f

        val fx = cos(carAngle)
        val fy = sin(carAngle)
        val rx = -fy
        val ry = fx

        val fwdSpeed = vx * fx + vy * fy
        val latSpeed = vx * rx + vy * ry

        // Steering smoothly scales with speed
        steerVisual += (inputs.steer - steerVisual) * (dt * 9f).coerceAtMost(1f)
        val speedRatio = (abs(fwdSpeed) / 150f).coerceIn(0f, 1.2f)
        val turnRate = (1.65f + activeSpec.handling * 0.015f) * handMult * steerSensitivity
        val dirSign = if (fwdSpeed >= -12f) 1f else -1f
        carAngle += steerVisual * turnRate * speedRatio.coerceAtMost(1f) * dirSign * dt

        // Acceleration / Reverse / Braking
        var targetAccel = 0f
        if (manualTransmission) {
            if (gear == -1) {
                if (inputs.throttle > 0f) targetAccel = -baseAccel * 0.65f * inputs.throttle
                if (inputs.brake > 0f) targetAccel = brakePower * inputs.brake * (if (fwdSpeed < 0f) 1f else 0f)
            } else if (gear > 0) {
                val gearCap = maxSpeedUnits * (gear / 6f + 0.16f).coerceAtMost(1f)
                val throttleBoost = if (fwdSpeed < gearCap) 1f else 0.05f
                targetAccel = baseAccel * inputs.throttle * throttleBoost
                if (inputs.brake > 0f) targetAccel -= brakePower * inputs.brake
            } else {
                // Neutral
                if (inputs.brake > 0f && abs(fwdSpeed) > 2f) {
                    targetAccel = -kotlin.math.sign(fwdSpeed) * brakePower * inputs.brake
                }
            }
        } else {
            if (inputs.throttle > 0f) {
                targetAccel += baseAccel * inputs.throttle
                if (fwdSpeed >= -10f) {
                    val autoGear = ((fwdSpeed / maxSpeedUnits.coerceAtLeast(10f)) * 6f).toInt().coerceIn(1, 6)
                    if (autoGear != gear && gear > 0) {
                        gear = autoGear
                        onSoundEvent?.invoke("shift", 0.5f)
                    } else if (gear <= 0) {
                        gear = 1
                    }
                }
            }
            if (inputs.brake > 0f) {
                if (fwdSpeed > 22f) {
                    targetAccel -= brakePower * inputs.brake
                } else {
                    gear = -1
                    targetAccel -= baseAccel * 0.58f * inputs.brake
                }
            }
        }

        // Nitro Boost
        var nitroBonus = 0f
        if (nitroActive) {
            nitroBonus = baseAccel * (activeSpec.nitroPower - 0.65f)
            nitro = (nitro - dt * 26f).coerceAtLeast(0f)
            spawnExhaustFlame()
        } else {
            nitro = (nitro + dt * (if (isDrifting) 16f else 6.5f)).coerceAtMost(100f)
        }

        val newFwd = (fwdSpeed + (targetAccel + nitroBonus) * dt)
            .coerceIn(-maxSpeedUnits * 0.36f, maxSpeedUnits * (if (nitroActive) 1.24f else 1f))

        // Lateral tire friction & drifting
        val gripBase = if (inputs.handbrake) {
            0.9f / activeSpec.driftFactor
        } else {
            (4.6f + activeSpec.handling * 0.04f) * wetGrip * suspMult
        }
        val lateralDamping = (1f - gripBase * dt).coerceIn(0.05f, 0.96f)
        var newLat = latSpeed * lateralDamping

        if (inputs.handbrake) {
            newLat += steerVisual * 42f * dt * activeSpec.driftFactor
        }

        // Natural drag / rolling resistance
        val drag = if (inputs.throttle < 0.05f && inputs.brake < 0.05f) {
            0.985f
        } else {
            0.996f
        }
        val finalFwd = if (inputs.handbrake && abs(newFwd) > 40f) newFwd * 0.990f else newFwd * drag

        vx = fx * finalFwd + rx * newLat
        vy = fy * finalFwd + ry * newLat

        // Suspension pitch/roll visuals
        val targetPitch = ((targetAccel + nitroBonus) / 600f).coerceIn(-1f, 1f)
        val targetRoll = (steerVisual * speedRatio * 0.9f).coerceIn(-1f, 1f)
        pitchOffset += (targetPitch - pitchOffset) * (dt * 7f).coerceAtMost(1f)
        rollOffset += (targetRoll - rollOffset) * (dt * 7f).coerceAtMost(1f)
        suspensionBounce *= 0.90f

        // Move & check collisions
        val nextX = (carX + vx * dt).coerceIn(48f, WorldMap.WORLD_SIZE - 48f)
        val nextY = (carY + vy * dt).coerceIn(48f, WorldMap.WORLD_SIZE - 48f)

        val carRadius = activeSpec.widthUnits * 0.62f
        if (!collidesBuilding(nextX, nextY, carRadius)) {
            val stepDist = hypot(nextX - carX, nextY - carY)
            distanceAccumKm += stepDist / 1000f
            carX = nextX
            carY = nextY
        } else {
            val impact = hypot(vx, vy)
            if (impact > 95f) {
                applyCollisionDamage(impact * 0.025f, carX, carY)
            }
            vx *= -0.35f
            vy *= -0.35f
            suspensionBounce = 1f
        }

        speedUnits = hypot(vx, vy)

        // Fuel consumption
        if (inputs.throttle > 0.1f) {
            fuel = (fuel - (activeSpec.fuelBurnRate / 60f) * dt * (0.4f + inputs.throttle * 0.8f)).coerceAtLeast(0f)
        }

        // RPM meter simulation
        val speedNorm = (speedUnits / maxSpeedUnits.coerceAtLeast(10f)).coerceIn(0f, 1f)
        val gearBase = if (gear <= 0) speedNorm * 0.7f else ((speedNorm * 6f) % 1f)
        rpmNormalized = (0.14f + gearBase * 0.76f + inputs.throttle * 0.14f).coerceIn(0.12f, 1.0f)

        // Drift detection, skid marks, smoke & points
        val slip = abs(newLat)
        isDrifting = speedUnits > 110f && (slip > 48f || (inputs.handbrake && abs(steerVisual) > 0.18f))
        if (isDrifting) {
            val gained = ((slip * 0.12f + speedUnits * 0.03f) * dt * 25f).toInt().coerceAtLeast(1)
            driftComboPoints += gained
            driftBankCooldown = 1.4f
            addSkidAndSmoke()
        } else {
            hasPrevSkid = false
            if (driftBankCooldown > 0f) {
                driftBankCooldown -= dt
                if (driftBankCooldown <= 0f && driftComboPoints >= 60) {
                    val cashBonus = (driftComboPoints * 4L).coerceAtMost(8_000L)
                    onStatsFlush?.invoke(0f, 0, driftComboPoints, cashBonus, null)
                    if (activeMission.mode == GameModeType.DRIFT_CHALLENGE) {
                        missionState = missionState.copy(score = missionState.score + driftComboPoints)
                    }
                    showToast("DRIFT +$driftComboPoints pts (+₹$cashBonus)", true)
                    onSoundEvent?.invoke("chime", 720f)
                    driftComboPoints = 0
                } else if (driftBankCooldown <= 0f) {
                    driftComboPoints = 0
                }
            }
        }
    }

    private fun collidesBuilding(x: Float, y: Float, radius: Float): Boolean {
        for (b in WorldMap.buildings) {
            if (!b.collidable) continue
            val halfW = b.w * 0.5f + radius
            val halfH = b.h * 0.5f + radius
            if (abs(x - b.x) < halfW && abs(y - b.y) < halfH) return true
        }
        return false
    }

    private fun applyCollisionDamage(amount: Float, px: Float, py: Float) {
        health = (health - amount).coerceAtLeast(8f)
        if (simTime - lastCrashSoundTime > 0.35f) {
            lastCrashSoundTime = simTime
            onSoundEvent?.invoke("crash", (amount / 10f).coerceIn(0.3f, 1f))
        }
        // Sparks
        val count = if (graphicsQuality == GraphicsQuality.LOW) 4 else 9
        for (i in 0 until count) {
            val a = Random.nextFloat() * 6.28f
            val s = 60f + Random.nextFloat() * 140f
            spawnParticle(px, py, cos(a) * s, sin(a) * s, 0.38f, 4f, 0xFFFFB703)
        }
    }

    private fun addSkidAndSmoke() {
        val fx = cos(carAngle)
        val fy = sin(carAngle)
        val rx = -fy
        val ry = fx
        val back = activeSpec.lengthUnits * 0.36f
        val side = activeSpec.widthUnits * 0.42f
        val rlx = carX - fx * back - rx * side
        val rly = carY - fy * back - ry * side
        val rrx = carX - fx * back + rx * side
        val rry = carY - fy * back + ry * side

        if (hasPrevSkid) {
            if (skidMarks.size >= 150) skidMarks.removeFirst()
            skidMarks.addLast(SkidMark(prevRearLx, prevRearLy, rlx, rly, 0.48f))
            if (skidMarks.size >= 150) skidMarks.removeFirst()
            skidMarks.addLast(SkidMark(prevRearRx, prevRearRy, rrx, rry, 0.48f))
        }
        prevRearLx = rlx
        prevRearLy = rly
        prevRearRx = rrx
        prevRearRy = rry
        hasPrevSkid = true

        if (particles.size < graphicsQuality.maxParticles) {
            spawnParticle(rlx, rly, (Random.nextFloat() - 0.5f) * 35f, (Random.nextFloat() - 0.5f) * 35f, 0.55f, 11f, 0xFFD6DCE5)
            spawnParticle(rrx, rry, (Random.nextFloat() - 0.5f) * 35f, (Random.nextFloat() - 0.5f) * 35f, 0.55f, 11f, 0xFFD6DCE5)
        }
    }

    private fun spawnExhaustFlame() {
        if (particles.size >= graphicsQuality.maxParticles) return
        val fx = cos(carAngle)
        val fy = sin(carAngle)
        val ex = carX - fx * (activeSpec.lengthUnits * 0.52f)
        val ey = carY - fy * (activeSpec.lengthUnits * 0.52f)
        spawnParticle(
            ex, ey,
            -fx * (110f + Random.nextFloat() * 70f) + (Random.nextFloat() - 0.5f) * 28f,
            -fy * (110f + Random.nextFloat() * 70f) + (Random.nextFloat() - 0.5f) * 28f,
            0.22f, 8.5f, if (Random.nextBoolean()) 0xFF00D4FF else 0xFFFF8A00,
        )
    }

    private fun spawnParticle(x: Float, y: Float, vx: Float, vy: Float, life: Float, size: Float, colorHex: Long) {
        if (particles.size >= graphicsQuality.maxParticles) return
        particles.add(Particle(x, y, vx, vy, life, life, size, colorHex))
    }

    private fun stepTraffic(dt: Float) {
        val activeCount = min(aiTraffic.size, graphicsQuality.maxTraffic)
        for (i in 0 until activeCount) {
            val tv = aiTraffic[i]
            var blocked = false

            // Respect traffic lights at intersections
            for (inter in WorldMap.intersections) {
                val distAlong = if (tv.horizontal) (inter.x - tv.x) * tv.dirSign else (inter.y - tv.y) * tv.dirSign
                val distPerp = if (tv.horizontal) abs(tv.y - inter.y) else abs(tv.x - inter.x)
                if (distPerp < 55f && distAlong in 55f..145f) {
                    val light = WorldMap.signalState(inter, simTime, tv.horizontal)
                    if (light == 0) {
                        blocked = true
                        break
                    }
                }
            }

            // Avoid rear-ending player
            if (!blocked && !isOnFoot) {
                val dx = carX - tv.x
                val dy = carY - tv.y
                val dist = hypot(dx, dy)
                if (dist < 130f) {
                    val along = if (tv.horizontal) dx * tv.dirSign else dy * tv.dirSign
                    val perp = if (tv.horizontal) abs(dy) else abs(dx)
                    if (along in 20f..120f && perp < 38f) blocked = true
                }
            }

            tv.brakeOn = blocked
            val targetSpeed = if (blocked) 0f else tv.type.cruiseSpeed
            tv.speed += (targetSpeed - tv.speed) * (dt * (if (blocked) 5f else 1.8f)).coerceAtMost(1f)

            if (tv.horizontal) {
                tv.x += tv.speed * tv.dirSign * dt
                if (tv.x > WorldMap.WORLD_SIZE - 140f) tv.x = 160f
                if (tv.x < 140f) tv.x = WorldMap.WORLD_SIZE - 160f
            } else {
                tv.y += tv.speed * tv.dirSign * dt
                if (tv.y > WorldMap.WORLD_SIZE - 140f) tv.y = 260f
                if (tv.y < 240f) tv.y = WorldMap.WORLD_SIZE - 160f
            }

            // Collision & Near-miss detection with player car
            if (!isOnFoot) {
                val d = hypot(carX - tv.x, carY - tv.y)
                val hitDist = (activeSpec.widthUnits + tv.type.width) * 0.62f
                if (d < hitDist) {
                    val pushAngle = atan2(carY - tv.y, carX - tv.x)
                    val push = (hitDist - d + 4f)
                    carX = (carX + cos(pushAngle) * push).coerceIn(48f, WorldMap.WORLD_SIZE - 48f)
                    carY = (carY + sin(pushAngle) * push).coerceIn(48f, WorldMap.WORLD_SIZE - 48f)
                    val relSpeed = speedUnits + tv.speed * 0.4f
                    vx = vx * 0.45f + cos(pushAngle) * 110f
                    vy = vy * 0.45f + sin(pushAngle) * 110f
                    if (relSpeed > 90f) applyCollisionDamage(relSpeed * 0.02f, (carX + tv.x) * 0.5f, (carY + tv.y) * 0.5f)
                } else if (d < hitDist + 52f && speedUnits > 210f && !tv.nearMissAwarded) {
                    tv.nearMissAwarded = true
                    onStatsFlush?.invoke(0f, 0, 0, 500L, null)
                    if (activeMission.mode == GameModeType.HIGHWAY_RUN) {
                        missionState = missionState.copy(
                            nearMissCount = missionState.nearMissCount + 1,
                            score = missionState.score + 250,
                        )
                    }
                    showToast("NEAR MISS! +₹500", true)
                    onSoundEvent?.invoke("chime", 980f)
                } else if (d > 260f) {
                    tv.nearMissAwarded = false
                }
            }
        }
    }

    private fun stepPedestrians(dt: Float) {
        val count = if (graphicsQuality == GraphicsQuality.LOW) 10 else pedestrians.size
        for (i in 0 until count) {
            val p = pedestrians[i]
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.phase += dt * 6f
            if (p.x < 160f || p.x > 3840f || WorldMap.isOnRoad(p.x, p.y, 6f)) p.vx = -p.vx
            if (p.y < 160f || p.y > 3840f || WorldMap.isOnRoad(p.x, p.y, 6f)) p.vy = -p.vy
        }
    }

    private fun stepRivals(dt: Float) {
        val cps = activeMission.checkpoints
        if (cps.isEmpty() || !missionState.active || missionState.completed || missionState.failed) return
        for (r in rivals) {
            if (r.finished) continue
            val target = cps[r.checkpointIndex.coerceAtMost(cps.lastIndex)]
            val dx = target.x - r.x
            val dy = target.y - r.y
            val dist = hypot(dx, dy)
            val desired = atan2(dy, dx)
            r.angle = desired
            r.x += cos(desired) * r.speed * dt
            r.y += sin(desired) * r.speed * dt
            if (dist < target.radius) {
                if (r.checkpointIndex + 1 >= cps.size) {
                    r.finished = true
                } else {
                    r.checkpointIndex++
                }
            }
        }
    }

    private fun stepParticles(dt: Float) {
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life -= dt
            if (p.life <= 0f) {
                it.remove()
            } else {
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.vx *= 0.94f
                p.vy *= 0.94f
                p.size += dt * 8f
            }
        }
    }

    private fun stepRain(dt: Float) {
        if (weather != WeatherType.RAIN) return
        for (i in 0 until 140) {
            rainDrops[i * 3] -= dt * 0.25f
            rainDrops[i * 3 + 1] += dt * 1.45f
            if (rainDrops[i * 3 + 1] > 1f) {
                rainDrops[i * 3 + 1] -= 1f
                rainDrops[i * 3] = Random.nextFloat()
            }
            if (rainDrops[i * 3] < 0f) rainDrops[i * 3] += 1f
        }
    }

    private fun stepMissionAndWorld(dt: Float) {
        // Landmark discovery anywhere in open world
        val activeX = if (isOnFoot) footX else carX
        val activeY = if (isOnFoot) footY else carY
        for (lm in WorldMap.landmarks) {
            if (hypot(lm.x - activeX, lm.y - activeY) < lm.radius * 0.85f) {
                if (discoveredSessionLandmarks.add(lm.id)) {
                    showToast("DISCOVERED: ${lm.name}! (+₹5,000)", true)
                    onSoundEvent?.invoke("chime", 1040f)
                    onStatsFlush?.invoke(0f, 0, 0, 0L, lm.id)
                }
            }
        }

        if (!missionState.active || missionState.completed || missionState.failed) return

        val newElapsed = missionState.elapsedTime + dt
        val newRemaining = if (activeMission.timeLimitSeconds > 0f) {
            (missionState.timeRemaining - dt).coerceAtLeast(0f)
        } else 0f

        if (activeMission.timeLimitSeconds > 0f && newRemaining <= 0f) {
            missionState = missionState.copy(
                elapsedTime = newElapsed,
                timeRemaining = 0f,
                failed = true,
                active = false,
                statusMessage = "Time's Up! Try again.",
            )
            onMissionFinished?.invoke(activeMission, newElapsed, missionState.score, false)
            return
        }

        missionState = missionState.copy(elapsedTime = newElapsed, timeRemaining = newRemaining)

        when (activeMission.mode) {
            GameModeType.STREET_RACE,
            GameModeType.TIME_TRIAL,
            GameModeType.DELIVERY,
            GameModeType.TAXI,
            GameModeType.HIGHWAY_RUN,
            -> {
                val cps = activeMission.checkpoints
                if (cps.isNotEmpty()) {
                    val idx = missionState.checkpointIndex
                    val cp = cps[idx]
                    val dist = hypot(carX - cp.x, carY - cp.y)
                    if (activeMission.mode == GameModeType.STREET_RACE) {
                        val ahead = rivals.count {
                            it.finished || it.checkpointIndex > idx || (it.checkpointIndex == idx && hypot(it.x - cp.x, it.y - cp.y) < dist)
                        }
                        missionState = missionState.copy(racePosition = ahead + 1)
                    }
                    if (dist < cp.radius) {
                        onSoundEvent?.invoke("chime", 880f)
                        if (idx + 1 >= cps.size) {
                            completeActiveMission(newElapsed, missionState.score + 500)
                        } else {
                            val next = cps[idx + 1]
                            missionState = missionState.copy(
                                checkpointIndex = idx + 1,
                                objective = "Head to ${next.label} (${idx + 2}/${cps.size})",
                            )
                            showToast("Checkpoint! → ${next.label}", true)
                        }
                    }
                }
            }
            GameModeType.PARKING -> {
                val cp = activeMission.checkpoints.firstOrNull() ?: return
                val dist = hypot(carX - cp.x, carY - cp.y)
                if (dist < cp.radius && speedUnits < 32f) {
                    completeActiveMission(newElapsed, 1000)
                } else if (dist < cp.radius + 40f) {
                    missionState = missionState.copy(objective = "Stop cleanly inside VIP Bay #4!")
                }
            }
            GameModeType.EXPLORATION -> {
                val found = discoveredSessionLandmarks.size
                missionState = missionState.copy(
                    score = found,
                    objective = "Discover landmarks ($found / ${activeMission.targetScore})",
                )
                if (found >= activeMission.targetScore) {
                    completeActiveMission(newElapsed, found * 200)
                }
            }
            GameModeType.DRIFT_CHALLENGE -> {
                val liveScore = missionState.score + driftComboPoints
                missionState = missionState.copy(
                    objective = "Drift Score: $liveScore / ${activeMission.targetScore}",
                )
                if (liveScore >= activeMission.targetScore) {
                    completeActiveMission(newElapsed, liveScore)
                }
            }
            GameModeType.FREE_ROAM -> Unit
        }
    }

    private fun completeActiveMission(elapsed: Float, finalScore: Int) {
        val posBonus = if (activeMission.mode == GameModeType.STREET_RACE && missionState.racePosition == 1) 15_000L else 0L
        val totalReward = activeMission.rewardRupees + posBonus
        missionState = missionState.copy(
            active = false,
            completed = true,
            score = finalScore,
            rewardEarned = totalReward,
            statusMessage = "Completed! Earned ₹${totalReward}",
        )
        onSoundEvent?.invoke("chime", 1180f)
        onMissionFinished?.invoke(activeMission, elapsed, finalScore, true)
    }

    private fun computeActiveWaypoint(): Pair<Float?, Float?> {
        if (missionState.active && activeMission.checkpoints.isNotEmpty()) {
            val cp = activeMission.checkpoints[missionState.checkpointIndex.coerceAtMost(activeMission.checkpoints.lastIndex)]
            return cp.x to cp.y
        }
        return manualWaypointX to manualWaypointY
    }
}
