package com.example.engine

enum class CameraMode(val label: String) {
    ISOMETRIC_3D("3RD PERSON"),
    CHASE_3D("CHASE 3D"),
    COCKPIT_FP("COCKPIT"),
}

enum class WeatherType(val label: String) {
    CLEAR("Clear"),
    CLOUDY("Cloudy"),
    RAIN("Rain"),
    FOG("Fog"),
}

enum class GraphicsQuality(val label: String, val maxTraffic: Int, val maxParticles: Int, val drawShadows: Boolean, val drawReflections: Boolean) {
    LOW("Low", 10, 28, false, false),
    MEDIUM("Medium", 16, 55, true, false),
    HIGH("High", 22, 85, true, true),
    ULTRA("Ultra", 28, 120, true, true),
}

enum class TrafficType(val length: Float, val width: Float, val cruiseSpeed: Float) {
    CAR(58f, 30f, 155f),
    AUTO_RICKSHAW(44f, 26f, 105f),
    BUS(108f, 38f, 118f),
    TRUCK(116f, 40f, 108f),
    MOTORCYCLE(36f, 16f, 175f),
    POLICE(60f, 31f, 168f),
}

data class AiVehicle(
    val id: Int,
    var x: Float,
    var y: Float,
    var angle: Float,
    var speed: Float,
    val horizontal: Boolean,
    val dirSign: Float,           // +1 or -1 along axis
    val laneCoord: Float,
    val type: TrafficType,
    val colorHex: Long,
    var nearMissAwarded: Boolean = false,
    var brakeOn: Boolean = false,
)

data class RivalRacer(
    val id: Int,
    val name: String,
    var x: Float,
    var y: Float,
    var angle: Float,
    var speed: Float,
    var checkpointIndex: Int,
    val colorHex: Long,
    var finished: Boolean = false,
)

data class Pedestrian(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var phase: Float,
    val shirtHex: Long,
)

data class SkidMark(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val alpha: Float,
)

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    var maxLife: Float,
    var size: Float,
    val colorHex: Long,
)

data class PlayerInputs(
    val steer: Float = 0f,          // -1..+1
    val throttle: Float = 0f,       // 0..1
    val brake: Float = 0f,          // 0..1
    val handbrake: Boolean = false,
    val nitro: Boolean = false,
    val horn: Boolean = false,
)

data class MissionRunState(
    val missionId: String? = null,
    val title: String = "Free Roam",
    val objective: String = "Explore all 14 districts freely",
    val timeRemaining: Float = 0f,
    val elapsedTime: Float = 0f,
    val checkpointIndex: Int = 0,
    val totalCheckpoints: Int = 0,
    val score: Int = 0,
    val targetScore: Int = 0,
    val nearMissCount: Int = 0,
    val active: Boolean = false,
    val completed: Boolean = false,
    val failed: Boolean = false,
    val statusMessage: String = "",
    val rewardEarned: Long = 0L,
    val racePosition: Int = 1,
)

data class HudSnapshot(
    val speedKmh: Int = 0,
    val rpmNormalized: Float = 0.1f,
    val gear: Int = 1,              // -1=R, 0=N, 1..6
    val fuel: Float = 100f,
    val health: Float = 100f,
    val nitro: Float = 100f,
    val isDrifting: Boolean = false,
    val currentDriftPoints: Int = 0,
    val headlightsOn: Boolean = true,
    val leftIndicator: Boolean = false,
    val rightIndicator: Boolean = false,
    val isOnFoot: Boolean = false,
    val doorOpen: Boolean = false,
    val canEnterCar: Boolean = true,
    val nearGarage: Boolean = false,
    val nearPetrol: Boolean = false,
    val nearLandmarkName: String = "Bazaar Chowk",
    val cameraMode: CameraMode = CameraMode.ISOMETRIC_3D,
    val timeOfDayHour: Float = 18.2f,
    val weather: WeatherType = WeatherType.CLEAR,
    val toastMessage: String = "",
    val toastIsPositive: Boolean = true,
    val mission: MissionRunState = MissionRunState(),
    val fpsEstimate: Int = 60,
    val waypointX: Float? = null,
    val waypointY: Float? = null,
    val frameTick: Long = 0L,
)
