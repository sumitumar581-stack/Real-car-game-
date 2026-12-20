package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameDatabase
import com.example.data.GameRepository
import com.example.data.GameSettingsEntity
import com.example.data.MissionProgressEntity
import com.example.data.OwnedVehicleEntity
import com.example.data.PlayerProfileEntity
import com.example.engine.CameraMode
import com.example.engine.GameEngine
import com.example.engine.GraphicsQuality
import com.example.engine.HudSnapshot
import com.example.engine.Landmark
import com.example.engine.PlayerInputs
import com.example.engine.SoundEngine
import com.example.engine.WeatherType
import com.example.engine.WorldMap
import com.example.model.MissionCatalog
import com.example.model.MissionSpec
import com.example.model.VehicleCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

sealed class AppScreen {
    data object Home : AppScreen()
    data object Playing : AppScreen()
    data object OpenWorldSelect : AppScreen()
    data object Garage : AppScreen()
    data object Vehicles : AppScreen()
    data object Missions : AppScreen()
    data object Settings : AppScreen()
    data object Profile : AppScreen()
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val db = GameDatabase.getInstance(application)
    val repo = GameRepository(db.gameDao())
    val engine = GameEngine()
    val soundEngine = SoundEngine()

    val profile: StateFlow<PlayerProfileEntity> = repo.profile.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerProfileEntity(),
    )
    val vehicles: StateFlow<List<OwnedVehicleEntity>> = repo.vehicles.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList(),
    )
    val missionProgress: StateFlow<List<MissionProgressEntity>> = repo.missionProgress.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList(),
    )
    val settings: StateFlow<GameSettingsEntity> = repo.settings.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), GameSettingsEntity(),
    )

    private val _screen = MutableStateFlow<AppScreen>(AppScreen.Home)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _hud = MutableStateFlow(HudSnapshot())
    val hud: StateFlow<HudSnapshot> = _hud.asStateFlow()

    private val _bannerFeedback = MutableStateFlow<String?>(null)
    val bannerFeedback: StateFlow<String?> = _bannerFeedback.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _showFullMap = MutableStateFlow(false)
    val showFullMap: StateFlow<Boolean> = _showFullMap.asStateFlow()

    private var returnToGameAfterSubscreen = false

    init {
        soundEngine.start()
        engine.onStatsFlush = { distKm, topSpd, bestDrift, cash, lmId ->
            viewModelScope.launch {
                repo.addDriveStats(distKm, topSpd, bestDrift, cash, lmId)
            }
        }
        engine.onWearSave = { vid, f, h ->
            viewModelScope.launch { repo.saveVehicleWear(vid, f, h) }
        }
        engine.onMissionFinished = { mission, timeSec, score, won ->
            viewModelScope.launch {
                if (won) {
                    val posBonus = if (mission.mode == com.example.model.GameModeType.STREET_RACE && engine.missionState.racePosition == 1) 15_000L else 0L
                    repo.recordMissionComplete(mission.id, mission.rewardRupees + posBonus, mission.rewardXp, timeSec, score)
                }
            }
        }
        engine.onSoundEvent = { evt, intensity ->
            when (evt) {
                "crash" -> soundEngine.triggerCrash(intensity)
                "shift" -> soundEngine.triggerGearShift()
                "chime" -> soundEngine.triggerChime(if (intensity > 50f) intensity else 880f)
            }
        }

        viewModelScope.launch {
            repo.ensureSeeded()
            // Sync initial settings & selected car into engine
            val initSettings = repo.settings.first()
            applySettingsToEngine(initSettings)
            val initProfile = repo.profile.first()
            val initVehicles = repo.vehicles.first()
            val selected = initVehicles.find { it.vehicleId == initProfile.selectedVehicleId }
            if (selected != null) {
                engine.applyVehicle(VehicleCatalog.get(selected.vehicleId), selected)
                soundEngine.engineType = engine.activeSpec.soundType
            }
            engine.discoveredSessionLandmarks.addAll(
                initProfile.discoveredLandmarksCsv.split(",").filter { it.isNotBlank() },
            )
        }

        viewModelScope.launch {
            settings.collect { s -> applySettingsToEngine(s) }
        }
    }

    private fun applySettingsToEngine(s: GameSettingsEntity) {
        engine.manualTransmission = s.transmission == "MANUAL"
        engine.graphicsQuality = runCatching { GraphicsQuality.valueOf(s.graphicsQuality) }.getOrDefault(GraphicsQuality.HIGH)
        engine.weather = runCatching { WeatherType.valueOf(s.weather) }.getOrDefault(WeatherType.CLEAR)
        engine.autoTimeCycle = s.autoTimeCycle
        if (!s.autoTimeCycle) {
            engine.timeOfDayHour = s.timeOfDayHour
        }
        soundEngine.enabled = s.soundEnabled
        soundEngine.masterVolume = s.masterVolume
    }

    fun syncSelectedVehicleIntoEngine() {
        val p = profile.value
        val v = vehicles.value.find { it.vehicleId == p.selectedVehicleId } ?: return
        engine.applyVehicle(VehicleCatalog.get(v.vehicleId), v)
        soundEngine.engineType = engine.activeSpec.soundType
    }

    fun navigate(target: AppScreen, fromGame: Boolean = false) {
        if (fromGame && target != AppScreen.Playing) {
            returnToGameAfterSubscreen = true
            _isPaused.value = true
        } else if (target == AppScreen.Home) {
            returnToGameAfterSubscreen = false
            _isPaused.value = false
            _showFullMap.value = false
        }
        soundEngine.isDriving = target == AppScreen.Playing && !_isPaused.value
        _screen.value = target
    }

    fun navigateBack() {
        if (_showFullMap.value) {
            _showFullMap.value = false
            return
        }
        if (returnToGameAfterSubscreen && _screen.value != AppScreen.Playing && _screen.value != AppScreen.Home) {
            returnToGameAfterSubscreen = false
            syncSelectedVehicleIntoEngine()
            _isPaused.value = false
            soundEngine.isDriving = true
            _screen.value = AppScreen.Playing
            return
        }
        if (_screen.value == AppScreen.Playing) {
            _isPaused.value = !_isPaused.value
            soundEngine.isDriving = !_isPaused.value
            return
        }
        _screen.value = AppScreen.Home
        soundEngine.isDriving = false
    }

    fun playOpenWorld(spawn: Landmark? = null) {
        syncSelectedVehicleIntoEngine()
        val mission = MissionCatalog.get("mode_free_roam")
        val discovered = profile.value.discoveredLandmarksCsv.split(",").filter { it.isNotBlank() }.toSet()
        engine.startMission(mission, discovered)
        if (spawn != null) {
            engine.teleportTo(spawn.x, spawn.y, spawn.spawnAngle, spawn.name)
        }
        _isPaused.value = false
        _showFullMap.value = false
        soundEngine.isDriving = true
        _screen.value = AppScreen.Playing
    }

    fun launchMission(mission: MissionSpec) {
        syncSelectedVehicleIntoEngine()
        val discovered = profile.value.discoveredLandmarksCsv.split(",").filter { it.isNotBlank() }.toSet()
        engine.startMission(mission, discovered)
        _isPaused.value = false
        _showFullMap.value = false
        soundEngine.isDriving = true
        _screen.value = AppScreen.Playing
    }

    fun restartActiveMission() {
        launchMission(engine.activeMission)
    }

    fun setPaused(paused: Boolean) {
        _isPaused.value = paused
        soundEngine.isDriving = !paused && _screen.value == AppScreen.Playing
    }

    fun setShowFullMap(show: Boolean) {
        _showFullMap.value = show
    }

    fun stepSimulation(dt: Float, inputs: PlayerInputs) {
        if (_isPaused.value || _showFullMap.value) return
        val s = settings.value
        val snapshot = engine.step(dt, inputs, s.steeringSensitivity)
        _hud.value = snapshot

        // Feed live audio telemetry
        soundEngine.isDriving = !engine.isOnFoot
        soundEngine.rpmNormalized = snapshot.rpmNormalized
        soundEngine.throttle = inputs.throttle
        soundEngine.driftIntensity = if (snapshot.isDrifting) 0.9f else 0f
        soundEngine.nitroActive = inputs.nitro && snapshot.nitro > 2f && inputs.throttle > 0.1f
        soundEngine.rainIntensity = if (engine.weather == WeatherType.RAIN) 1f else 0f
        soundEngine.hornActive = inputs.horn
    }

    fun cycleCamera() {
        val modes = CameraMode.entries
        val next = modes[(modes.indexOf(engine.cameraMode) + 1) % modes.size]
        engine.cameraMode = next
        engine.showToast("Camera: ${next.label}", true)
    }

    fun toggleHeadlights() {
        engine.headlightsOn = !engine.headlightsOn
        engine.showToast(if (engine.headlightsOn) "Headlights ON" else "Headlights OFF", true)
    }

    fun toggleLeftIndicator() {
        engine.leftIndicator = !engine.leftIndicator
        if (engine.leftIndicator) engine.rightIndicator = false
    }

    fun toggleRightIndicator() {
        engine.rightIndicator = !engine.rightIndicator
        if (engine.rightIndicator) engine.leftIndicator = false
    }

    fun refuelAtPump() {
        viewModelScope.launch {
            val cost = repo.repairAndRefuel(engine.activeSpec.id, refuelOnly = true)
            engine.fuel = 100f
            engine.showToast("Refueled 100% (-₹$cost)", true)
            soundEngine.triggerChime(920f)
        }
    }

    fun repairAndRefuelInGarage(vehicleId: String) {
        viewModelScope.launch {
            val cost = repo.repairAndRefuel(vehicleId, refuelOnly = false)
            if (vehicleId == engine.activeSpec.id) {
                engine.fuel = 100f
                engine.health = 100f
            }
            showFeedback("Restored 100% (-₹$cost)")
            soundEngine.triggerChime(960f)
        }
    }

    fun buyVehicle(vehicleId: String) {
        viewModelScope.launch {
            val ok = repo.buyVehicle(vehicleId)
            if (ok) {
                val spec = VehicleCatalog.get(vehicleId)
                showFeedback("Purchased ${spec.name}!")
                soundEngine.triggerChime(1080f)
            } else {
                showFeedback("Not enough ₹ — complete missions!")
            }
        }
    }

    fun sellVehicle(vehicleId: String) {
        viewModelScope.launch {
            val ok = repo.sellVehicle(vehicleId)
            if (ok) {
                showFeedback("Vehicle sold for 65% refund")
                soundEngine.triggerChime(740f)
            } else {
                showFeedback("Starter vehicles cannot be sold")
            }
        }
    }

    fun selectVehicle(vehicleId: String) {
        viewModelScope.launch {
            repo.selectVehicle(vehicleId)
            val v = vehicles.value.find { it.vehicleId == vehicleId }
            if (v != null) {
                engine.applyVehicle(VehicleCatalog.get(vehicleId), v)
                soundEngine.engineType = engine.activeSpec.soundType
            }
            showFeedback("Selected ${VehicleCatalog.get(vehicleId).name}")
        }
    }

    fun applyPaint(vehicleId: String, hex: Long) {
        viewModelScope.launch {
            val ok = repo.customizeVehicle(vehicleId, paintHex = hex, cost = 1_500L)
            if (ok) {
                if (vehicleId == engine.activeSpec.id) engine.activeEntity = engine.activeEntity.copy(paintHex = hex)
                showFeedback("Paint applied (-₹1,500)")
                soundEngine.triggerChime(880f)
            } else {
                showFeedback("Need ₹1,500 for custom paint")
            }
        }
    }

    fun applyWheel(vehicleId: String, wheelStyle: Int) {
        viewModelScope.launch {
            val ok = repo.customizeVehicle(vehicleId, wheelStyle = wheelStyle, cost = 3_000L)
            if (ok) {
                if (vehicleId == engine.activeSpec.id) engine.activeEntity = engine.activeEntity.copy(wheelStyle = wheelStyle)
                showFeedback("${VehicleCatalog.wheelNames[wheelStyle]} fitted (-₹3,000)")
                soundEngine.triggerChime(860f)
            } else {
                showFeedback("Need ₹3,000 for wheels")
            }
        }
    }

    fun applySpoiler(vehicleId: String, spoilerStyle: Int) {
        viewModelScope.launch {
            val ok = repo.customizeVehicle(vehicleId, spoilerStyle = spoilerStyle, cost = 4_000L)
            if (ok) {
                if (vehicleId == engine.activeSpec.id) engine.activeEntity = engine.activeEntity.copy(spoilerStyle = spoilerStyle)
                showFeedback("${VehicleCatalog.spoilerNames[spoilerStyle]} installed (-₹4,000)")
                soundEngine.triggerChime(900f)
            } else {
                showFeedback("Need ₹4,000 for spoiler")
            }
        }
    }

    fun applyInterior(vehicleId: String, hex: Long) {
        viewModelScope.launch {
            val ok = repo.customizeVehicle(vehicleId, interiorHex = hex, cost = 2_500L)
            if (ok) {
                if (vehicleId == engine.activeSpec.id) engine.activeEntity = engine.activeEntity.copy(interiorHex = hex)
                showFeedback("Interior trimmed (-₹2,500)")
                soundEngine.triggerChime(840f)
            } else {
                showFeedback("Need ₹2,500 for interior")
            }
        }
    }

    fun upgradePart(vehicleId: String, part: String) {
        viewModelScope.launch {
            val ok = repo.upgradePart(vehicleId, part)
            if (ok) {
                val updated = repo.vehicles.first().find { it.vehicleId == vehicleId }
                if (updated != null && vehicleId == engine.activeSpec.id) {
                    engine.activeEntity = updated
                }
                showFeedback("${part.replaceFirstChar { it.uppercase() }} upgraded!")
                soundEngine.triggerChime(1020f)
            } else {
                showFeedback("Max level reached or insufficient ₹")
            }
        }
    }

    fun canClaimDaily(): Boolean {
        val today = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis())
        return profile.value.lastDailyRewardEpochDay < today
    }

    fun claimDailyReward() {
        viewModelScope.launch {
            val reward = repo.claimDailyReward()
            if (reward > 0L) {
                showFeedback("Daily Reward Claimed! +₹$reward")
                soundEngine.triggerChime(1200f)
            } else {
                showFeedback("Already claimed today — come back tomorrow!")
            }
        }
    }

    fun updateSettings(transform: (GameSettingsEntity) -> GameSettingsEntity) {
        viewModelScope.launch { repo.updateSettings(transform) }
    }

    fun updateDriverName(name: String) {
        viewModelScope.launch {
            repo.updateDriverName(name)
            showFeedback("Driver name saved!")
        }
    }

    fun setWaypoint(x: Float, y: Float, label: String) {
        engine.manualWaypointX = x
        engine.manualWaypointY = y
        engine.showToast("GPS Set: $label", true)
    }

    fun fastTravel(lm: Landmark) {
        engine.teleportTo(lm.x, lm.y, lm.spawnAngle, lm.name)
        _showFullMap.value = false
    }

    fun clearFeedback() {
        _bannerFeedback.value = null
    }

    private fun showFeedback(msg: String) {
        _bannerFeedback.value = msg
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.stop()
    }
}

fun formatRupees(amount: Long): String {
    return "₹" + String.format("%,d", amount)
}
