package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameSettingsEntity
import com.example.engine.GameEngine
import com.example.engine.HudSnapshot
import com.example.engine.Landmark
import com.example.engine.PlayerInputs
import com.example.engine.WorldRenderer.render
import com.example.ui.AppScreen
import com.example.ui.theme.BrakeCrimson
import com.example.ui.theme.CardBorderSubtle
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SaffronBright
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun GameScreen(
    engine: GameEngine,
    hud: HudSnapshot,
    settings: GameSettingsEntity,
    isPaused: Boolean,
    showFullMap: Boolean,
    onStep: (Float, PlayerInputs) -> Unit,
    onCycleCamera: () -> Unit,
    onToggleHeadlights: () -> Unit,
    onToggleLeftBlink: () -> Unit,
    onToggleRightBlink: () -> Unit,
    onTogglePause: () -> Unit,
    onToggleFullMap: (Boolean) -> Unit,
    onOpenGarage: () -> Unit,
    onOpenSettings: () -> Unit,
    onRefuel: () -> Unit,
    onRestartMission: () -> Unit,
    onExitToMenu: () -> Unit,
    onSetWaypoint: (Float, Float, String) -> Unit,
    onFastTravel: (Landmark) -> Unit,
) {
    BackHandler {
        if (showFullMap) onToggleFullMap(false) else onTogglePause()
    }

    // Real-time multi-touch driving inputs held in local Compose state for zero-latency response
    var wheelSteer by remember { mutableFloatStateOf(0f) }
    var btnLeft by remember { mutableStateOf(false) }
    var btnRight by remember { mutableStateOf(false) }
    var gasPressed by remember { mutableStateOf(false) }
    var brakePressed by remember { mutableStateOf(false) }
    var driftPressed by remember { mutableStateOf(false) }
    var nitroPressed by remember { mutableStateOf(false) }
    var hornPressed by remember { mutableStateOf(false) }

    val combinedSteer = if (settings.steeringMode == "WHEEL") {
        wheelSteer
    } else {
        (if (btnRight) 1f else 0f) - (if (btnLeft) 1f else 0f)
    }

    val currentInputs = PlayerInputs(
        steer = combinedSteer,
        throttle = if (gasPressed) 1f else 0f,
        brake = if (brakePressed) 1f else 0f,
        handbrake = driftPressed,
        nitro = nitroPressed,
        horn = hornPressed,
    )

    // 60 FPS Game Loop
    LaunchedEffect(isPaused, showFullMap) {
        if (isPaused || showFullMap) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) 0.016f else ((frameNanos - lastNanos) / 1_000_000_000f)
                lastNanos = frameNanos
                val steerNow = if (settings.steeringMode == "WHEEL") {
                    wheelSteer
                } else {
                    (if (btnRight) 1f else 0f) - (if (btnLeft) 1f else 0f)
                }
                onStep(
                    dt,
                    PlayerInputs(
                        steer = steerNow,
                        throttle = if (gasPressed) 1f else 0f,
                        brake = if (brakePressed) 1f else 0f,
                        handbrake = driftPressed,
                        nitro = nitroPressed,
                        horn = hornPressed,
                    ),
                )
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianNight)) {
        // === LIVE 60 FPS MULTI-CAMERA 3D CANVAS ===
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Observe frameTick so Compose redraws smoothly each simulation frame
            if (hud.frameTick >= 0L) {
                render(engine, currentInputs)
            }
        }

        // === HUD OVERLAY ===
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            // TOP LEFT: Mini-map + Location + Time
            Column(
                modifier = Modifier.align(Alignment.TopStart),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MiniMapWidget(
                    engine = engine,
                    frameTick = hud.frameTick,
                    waypointX = hud.waypointX,
                    waypointY = hud.waypointY,
                    onClick = { onToggleFullMap(true) },
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ObsidianNight.copy(alpha = 0.80f),
                    border = BorderStroke(1.dp, CardBorderSubtle),
                ) {
                    val hr = hud.timeOfDayHour.toInt()
                    val min = ((hud.timeOfDayHour - hr) * 60f).toInt()
                    Text(
                        text = "${hud.nearLandmarkName} • ${String.format("%02d:%02d", hr, min)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanElectric,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // TOP CENTER: Active Mission Banner & Drift/Event Toasts
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 114.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (hud.mission.active) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianNight.copy(alpha = 0.84f),
                        border = BorderStroke(1.dp, SaffronPrimary),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(hud.mission.objective, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (hud.mission.timeRemaining > 0f) {
                                    Text(
                                        text = "${hud.mission.timeRemaining.toInt()}s",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (hud.mission.timeRemaining < 15f) BrakeCrimson else SaffronBright,
                                    )
                                }
                                if (hud.mission.totalCheckpoints > 0) {
                                    Text(
                                        text = "CP ${hud.mission.checkpointIndex + 1}/${hud.mission.totalCheckpoints}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CyanElectric,
                                    )
                                }
                            }
                        }
                    }
                }
                if (hud.isDrifting && hud.currentDriftPoints > 0) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SaffronPrimary.copy(alpha = 0.9f),
                    ) {
                        Text(
                            text = "DRIFT  +${hud.currentDriftPoints}",
                            style = MaterialTheme.typography.labelLarge,
                            color = ObsidianNight,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                } else if (hud.toastMessage.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianNight.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, if (hud.toastIsPositive) SignalEmerald else BrakeCrimson),
                    ) {
                        Text(
                            text = hud.toastMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hud.toastIsPositive) SignalEmerald else BrakeCrimson,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            // TOP RIGHT: Camera, Lights, Horn, Pause, FPS
            Column(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GunmetalSurface.copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, CardBorderSubtle),
                    ) {
                        IconButton(onClick = onCycleCamera, modifier = Modifier.testTag("hud_camera_button")) {
                            Icon(Icons.Filled.Videocam, contentDescription = stringResource(R.string.cd_camera_switch), tint = CyanElectric)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GunmetalSurface.copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, if (hud.headlightsOn) SaffronPrimary else CardBorderSubtle),
                    ) {
                        IconButton(onClick = onToggleHeadlights, modifier = Modifier.testTag("hud_lights_button")) {
                            Icon(Icons.Filled.Lightbulb, contentDescription = stringResource(R.string.cd_headlights), tint = if (hud.headlightsOn) SaffronBright else TextSecondary)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GunmetalSurface.copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, CardBorderSubtle),
                    ) {
                        IconButton(onClick = onTogglePause, modifier = Modifier.testTag("hud_pause_button")) {
                            Icon(Icons.Filled.Pause, contentDescription = stringResource(R.string.cd_pause), tint = TextPrimary)
                        }
                    }
                }
                // Secondary strip: Indicators + Camera Label + FPS
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (hud.leftIndicator) SaffronPrimary.copy(alpha = 0.9f) else GunmetalSurface.copy(alpha = 0.78f),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onToggleLeftBlink() },
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                            Text("◄", color = if (hud.leftIndicator) ObsidianNight else TextPrimary)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (hud.rightIndicator) SaffronPrimary.copy(alpha = 0.9f) else GunmetalSurface.copy(alpha = 0.78f),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onToggleRightBlink() },
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                            Text("►", color = if (hud.rightIndicator) ObsidianNight else TextPrimary)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ObsidianNight.copy(alpha = 0.75f),
                    ) {
                        Text(
                            text = "${hud.cameraMode.label} • ${hud.fpsEstimate} FPS",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            // CONTEXTUAL INTERACTIVE PROMPTS (Garage / Petrol / Enter-Exit Car / Door)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 114.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (hud.nearGarage) {
                    Button(
                        onClick = onOpenGarage,
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = ObsidianNight),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp).testTag("hud_enter_garage_button"),
                    ) {
                        Icon(Icons.Filled.Build, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("GARAGE", style = MaterialTheme.typography.labelLarge)
                    }
                }
                if (hud.nearPetrol) {
                    Button(
                        onClick = onRefuel,
                        colors = ButtonDefaults.buttonColors(containerColor = SignalEmerald, contentColor = ObsidianNight),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp).testTag("hud_refuel_button"),
                    ) {
                        Icon(Icons.Filled.LocalGasStation, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("REFUEL", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = GunmetalSurface.copy(alpha = 0.84f),
                    border = BorderStroke(1.dp, CyanElectric),
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { engine.toggleOnFoot() }
                        .testTag("hud_exit_enter_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            if (hud.isOnFoot) Icons.Filled.DirectionsCar else Icons.Filled.DirectionsWalk,
                            contentDescription = "Exit or enter vehicle",
                            tint = CyanElectric,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(if (hud.isOnFoot) "DRIVE" else "WALK", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    }
                }
                if (!hud.isOnFoot) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = GunmetalSurface.copy(alpha = 0.84f),
                        border = BorderStroke(1.dp, if (hud.doorOpen) SaffronPrimary else CardBorderSubtle),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { engine.toggleDoor() }
                            .testTag("hud_door_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Filled.MeetingRoom, "Toggle car door", tint = SaffronBright, modifier = Modifier.size(18.dp))
                            Text("DOOR", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                    }
                }
            }

            // BOTTOM LEFT: Steering Wheel OR Buttons + Horn
            Column(
                modifier = Modifier.align(Alignment.BottomStart),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HoldControlButton(
                    label = "HORN",
                    accent = Color(0xFFFFC107),
                    tag = "hud_horn_button",
                    modifier = Modifier.width(86.dp).height(48.dp),
                    onPressChanged = { hornPressed = it },
                )
                if (settings.steeringMode == "WHEEL") {
                    SteeringWheelControl(onSteerChanged = { wheelSteer = it })
                } else {
                    SteeringButtonsControl(
                        onLeftChanged = { btnLeft = it },
                        onRightChanged = { btnRight = it },
                    )
                }
            }

            // BOTTOM CENTER: Digital Speedometer, RPM Bar, Gear, Fuel, Nitro, Health
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianNight.copy(alpha = 0.84f),
                border = BorderStroke(1.dp, CardBorderSubtle),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 4.dp),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${hud.speedKmh}",
                            style = MaterialTheme.typography.displayMedium.copy(fontSize = 30.sp),
                            color = if (hud.speedKmh > 180) SaffronBright else TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Column {
                            Text(
                                text = when (hud.gear) {
                                    -1 -> "R"
                                    0 -> "N"
                                    else -> "G${hud.gear}"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = CyanElectric,
                            )
                            Text("KM/H", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                    // RPM Bar
                    LinearProgressIndicator(
                        progress = { hud.rpmNormalized },
                        color = if (hud.rpmNormalized > 0.84f) BrakeCrimson else SaffronPrimary,
                        trackColor = GunmetalSurface,
                        modifier = Modifier.width(120.dp).height(5.dp).clip(RoundedCornerShape(3.dp)),
                    )
                    Spacer(Modifier.height(4.dp))
                    // Fuel / Nitro / HP mini-bars
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniGauge("F", hud.fuel / 100f, SignalEmerald)
                        MiniGauge("N", hud.nitro / 100f, CyanElectric)
                        MiniGauge("H", hud.health / 100f, if (hud.health < 35f) BrakeCrimson else SaffronBright)
                    }
                    if (settings.transmission == "MANUAL" && !hud.isOnFoot) {
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = GunmetalSurface,
                                modifier = Modifier.clickable { engine.shiftGearDown() }.height(48.dp).width(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("-", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = GunmetalSurface,
                                modifier = Modifier.clickable { engine.shiftGearUp() }.height(48.dp).width(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("+", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                }
                            }
                        }
                    }
                }
            }

            // BOTTOM RIGHT: Nitro, Handbrake/Drift, Brake/Rev, Gas
            Column(
                modifier = Modifier.align(Alignment.BottomEnd),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HoldControlButton(
                        label = "NOS",
                        accent = CyanElectric,
                        tag = "hud_nitro_button",
                        modifier = Modifier.width(64.dp).height(48.dp),
                        onPressChanged = { nitroPressed = it },
                    )
                    HoldControlButton(
                        label = "DRIFT",
                        accent = SaffronPrimary,
                        tag = "hud_drift_button",
                        modifier = Modifier.width(68.dp).height(48.dp),
                        onPressChanged = { driftPressed = it },
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HoldControlButton(
                        label = "BRK",
                        accent = BrakeCrimson,
                        tag = "hud_brake_button",
                        modifier = Modifier.width(62.dp).height(76.dp),
                        onPressChanged = { brakePressed = it },
                    )
                    HoldControlButton(
                        label = "GAS",
                        accent = SignalEmerald,
                        tag = "hud_gas_button",
                        modifier = Modifier.width(72.dp).height(94.dp),
                        onPressChanged = { gasPressed = it },
                    )
                }
            }
        }

        // === FULL INTERACTIVE MAP OVERLAY ===
        if (showFullMap) {
            FullMapOverlay(
                engine = engine,
                onClose = { onToggleFullMap(false) },
                onSetWaypoint = onSetWaypoint,
                onFastTravel = onFastTravel,
            )
        }

        // === MISSION COMPLETED / FAILED MODAL ===
        if (hud.mission.completed || hud.mission.failed) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianNight.copy(alpha = 0.8f)),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = GunmetalSurface,
                    border = BorderStroke(2.dp, if (hud.mission.completed) SignalEmerald else BrakeCrimson),
                    modifier = Modifier.padding(24.dp).fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = if (hud.mission.completed) "MISSION COMPLETE!" else "MISSION FAILED",
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (hud.mission.completed) SignalEmerald else BrakeCrimson,
                        )
                        Text(hud.mission.statusMessage, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = onRestartMission,
                                modifier = Modifier.weight(1f).height(50.dp),
                            ) {
                                Text("RETRY", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            }
                            Button(
                                onClick = onExitToMenu,
                                colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = ObsidianNight),
                                modifier = Modifier.weight(1f).height(50.dp),
                            ) {
                                Text("MENU", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        // === PAUSE OVERLAY ===
        if (isPaused && !showFullMap) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianNight.copy(alpha = 0.82f)),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = GunmetalSurface,
                    border = BorderStroke(1.dp, CardBorderSubtle),
                    modifier = Modifier.padding(28.dp).fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(stringResource(R.string.hud_pause), style = MaterialTheme.typography.headlineMedium, color = SaffronBright)
                        Button(
                            onClick = onTogglePause,
                            colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = ObsidianNight),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pause_resume_button"),
                        ) {
                            Text(stringResource(R.string.hud_resume), style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onOpenGarage,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text("GARAGE", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        }
                        OutlinedButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text("SETTINGS", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        }
                        OutlinedButton(
                            onClick = onRestartMission,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text(stringResource(R.string.hud_restart), style = MaterialTheme.typography.labelLarge, color = CyanElectric)
                        }
                        OutlinedButton(
                            onClick = onExitToMenu,
                            border = BorderStroke(1.dp, BrakeCrimson),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text(stringResource(R.string.hud_main_menu), style = MaterialTheme.typography.labelLarge, color = BrakeCrimson)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniGauge(label: String, progress: Float, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = color)
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            color = color,
            trackColor = GunmetalSurface,
            modifier = Modifier.width(26.dp).height(5.dp).clip(RoundedCornerShape(3.dp)),
        )
    }
}
