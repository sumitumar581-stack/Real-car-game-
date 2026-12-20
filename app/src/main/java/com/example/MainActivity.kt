package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AppScreen
import com.example.ui.GameViewModel
import com.example.ui.screens.GameScreen
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MissionsScreen
import com.example.ui.screens.OpenWorldSelectScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VehiclesScreen
import com.example.ui.theme.BharatDriveTheme

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BharatDriveTheme {
                val screen by viewModel.screen.collectAsStateWithLifecycle()
                val profile by viewModel.profile.collectAsStateWithLifecycle()
                val vehicles by viewModel.vehicles.collectAsStateWithLifecycle()
                val missionProgress by viewModel.missionProgress.collectAsStateWithLifecycle()
                val settings by viewModel.settings.collectAsStateWithLifecycle()
                val hud by viewModel.hud.collectAsStateWithLifecycle()
                val feedback by viewModel.bannerFeedback.collectAsStateWithLifecycle()
                val isPaused by viewModel.isPaused.collectAsStateWithLifecycle()
                val showFullMap by viewModel.showFullMap.collectAsStateWithLifecycle()

                when (screen) {
                    AppScreen.Home -> HomeScreen(
                        profile = profile,
                        canClaimDaily = viewModel.canClaimDaily(),
                        feedbackMessage = feedback,
                        onPlay = { viewModel.playOpenWorld() },
                        onNavigate = { target -> viewModel.navigate(target) },
                        onClaimDaily = { viewModel.claimDailyReward() },
                        onDismissFeedback = { viewModel.clearFeedback() },
                    )

                    AppScreen.OpenWorldSelect -> OpenWorldSelectScreen(
                        discoveredCsv = profile.discoveredLandmarksCsv,
                        onBack = { viewModel.navigateBack() },
                        onSpawnAt = { landmark -> viewModel.playOpenWorld(landmark) },
                    )

                    AppScreen.Garage -> GarageScreen(
                        profile = profile,
                        vehicles = vehicles,
                        feedbackMessage = feedback,
                        onBack = { viewModel.navigateBack() },
                        onPaint = { vid, hex -> viewModel.applyPaint(vid, hex) },
                        onWheel = { vid, style -> viewModel.applyWheel(vid, style) },
                        onSpoiler = { vid, style -> viewModel.applySpoiler(vid, style) },
                        onInterior = { vid, hex -> viewModel.applyInterior(vid, hex) },
                        onUpgrade = { vid, part -> viewModel.upgradePart(vid, part) },
                        onRepairRefuel = { vid -> viewModel.repairAndRefuelInGarage(vid) },
                        onSell = { vid -> viewModel.sellVehicle(vid) },
                        onSelect = { vid -> viewModel.selectVehicle(vid) },
                        onDismissFeedback = { viewModel.clearFeedback() },
                        upgradeCostFn = { lvl -> viewModel.repo.upgradeCostFor(lvl) },
                    )

                    AppScreen.Vehicles -> VehiclesScreen(
                        profile = profile,
                        vehicles = vehicles,
                        feedbackMessage = feedback,
                        onBack = { viewModel.navigateBack() },
                        onBuy = { vid -> viewModel.buyVehicle(vid) },
                        onSelect = { vid -> viewModel.selectVehicle(vid) },
                        onDriveNow = { viewModel.playOpenWorld() },
                        onDismissFeedback = { viewModel.clearFeedback() },
                    )

                    AppScreen.Missions -> MissionsScreen(
                        progressList = missionProgress,
                        onBack = { viewModel.navigateBack() },
                        onLaunch = { mission -> viewModel.launchMission(mission) },
                    )

                    AppScreen.Settings -> SettingsScreen(
                        settings = settings,
                        onBack = { viewModel.navigateBack() },
                        onUpdate = { transform -> viewModel.updateSettings(transform) },
                    )

                    AppScreen.Profile -> ProfileScreen(
                        profile = profile,
                        canClaimDaily = viewModel.canClaimDaily(),
                        feedbackMessage = feedback,
                        onBack = { viewModel.navigateBack() },
                        onSaveName = { name -> viewModel.updateDriverName(name) },
                        onClaimDaily = { viewModel.claimDailyReward() },
                        onDismissFeedback = { viewModel.clearFeedback() },
                    )

                    AppScreen.Playing -> GameScreen(
                        engine = viewModel.engine,
                        hud = hud,
                        settings = settings,
                        isPaused = isPaused,
                        showFullMap = showFullMap,
                        onStep = { dt, inputs -> viewModel.stepSimulation(dt, inputs) },
                        onCycleCamera = { viewModel.cycleCamera() },
                        onToggleHeadlights = { viewModel.toggleHeadlights() },
                        onToggleLeftBlink = { viewModel.toggleLeftIndicator() },
                        onToggleRightBlink = { viewModel.toggleRightIndicator() },
                        onTogglePause = { viewModel.setPaused(!isPaused) },
                        onToggleFullMap = { show -> viewModel.setShowFullMap(show) },
                        onOpenGarage = { viewModel.navigate(AppScreen.Garage, fromGame = true) },
                        onOpenSettings = { viewModel.navigate(AppScreen.Settings, fromGame = true) },
                        onRefuel = { viewModel.refuelAtPump() },
                        onRestartMission = { viewModel.restartActiveMission() },
                        onExitToMenu = { viewModel.navigate(AppScreen.Home) },
                        onSetWaypoint = { x, y, label -> viewModel.setWaypoint(x, y, label) },
                        onFastTravel = { lm -> viewModel.fastTravel(lm) },
                    )
                }
            }
        }
    }
}
