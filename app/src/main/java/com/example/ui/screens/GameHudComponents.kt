package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.engine.GameEngine
import com.example.engine.Landmark
import com.example.engine.LandmarkKind
import com.example.engine.WorldMap
import com.example.ui.theme.CardBorderSubtle
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Multi-touch friendly hold-button used for Gas, Brake, Handbrake, Nitro, Horn, and Steer L/R.
 */
@Composable
fun HoldControlButton(
    label: String,
    accent: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onPressChanged: (Boolean) -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (pressed) accent.copy(alpha = 0.85f) else GunmetalSurface.copy(alpha = 0.80f),
        border = BorderStroke(if (pressed) 2.5.dp else 1.5.dp, if (pressed) Color.White else accent),
        modifier = modifier
            .testTag(tag)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        onPressChanged(true)
                        try {
                            awaitRelease()
                        } finally {
                            pressed = false
                            onPressChanged(false)
                        }
                    },
                )
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (pressed) ObsidianNight else TextPrimary,
            )
        }
    }
}

@Composable
fun SteeringWheelControl(
    onSteerChanged: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var angleDeg by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .size(126.dp)
            .semantics { contentDescription = "Steering wheel control" }
            .testTag("steering_wheel_control")
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        angleDeg = 0f
                        onSteerChanged(0f)
                    },
                    onDragCancel = {
                        angleDeg = 0f
                        onSteerChanged(0f)
                    },
                ) { change, dragAmount ->
                    change.consume()
                    angleDeg = (angleDeg + dragAmount.x * 0.95f).coerceIn(-110f, 110f)
                    onSteerChanged((angleDeg / 100f).coerceIn(-1f, 1f))
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            val r = size.minDimension * 0.42f
            drawCircle(Color(0xBB0B0E14), r + 8f, c)
            rotate(degrees = angleDeg, pivot = c) {
                drawCircle(Color(0xFF1F2735), r, c, style = Stroke(width = 18f))
                drawCircle(Color(0xFF475569), r, c, style = Stroke(width = 2.5f))
                // Top saffron marker
                drawRect(SaffronPrimary, Offset(c.x - 4f, c.y - r - 8f), Size(8f, 16f))
                // Spokes
                drawLine(Color(0xFF283244), Offset(c.x - r, c.y), Offset(c.x + r, c.y), strokeWidth = 14f, cap = StrokeCap.Round)
                drawLine(Color(0xFF283244), Offset(c.x, c.y), Offset(c.x, c.y + r), strokeWidth = 14f, cap = StrokeCap.Round)
                drawCircle(ObsidianNight, r * 0.28f, c)
                drawCircle(SaffronPrimary, r * 0.10f, c)
            }
        }
    }
}

@Composable
fun SteeringButtonsControl(
    onLeftChanged: (Boolean) -> Unit,
    onRightChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        var leftPressed by remember { mutableStateOf(false) }
        var rightPressed by remember { mutableStateOf(false) }

        Surface(
            shape = CircleShape,
            color = if (leftPressed) SaffronPrimary else GunmetalSurface.copy(alpha = 0.82f),
            border = BorderStroke(1.5.dp, if (leftPressed) Color.White else SaffronPrimary),
            modifier = Modifier
                .size(64.dp)
                .testTag("steer_left_button")
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            leftPressed = true
                            onLeftChanged(true)
                            try { awaitRelease() } finally {
                                leftPressed = false
                                onLeftChanged(false)
                            }
                        },
                    )
                },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Steer left", tint = if (leftPressed) ObsidianNight else TextPrimary, modifier = Modifier.size(34.dp))
            }
        }

        Surface(
            shape = CircleShape,
            color = if (rightPressed) SaffronPrimary else GunmetalSurface.copy(alpha = 0.82f),
            border = BorderStroke(1.5.dp, if (rightPressed) Color.White else SaffronPrimary),
            modifier = Modifier
                .size(64.dp)
                .testTag("steer_right_button")
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            rightPressed = true
                            onRightChanged(true)
                            try { awaitRelease() } finally {
                                rightPressed = false
                                onRightChanged(false)
                            }
                        },
                    )
                },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Steer right", tint = if (rightPressed) ObsidianNight else TextPrimary, modifier = Modifier.size(34.dp))
            }
        }
    }
}

@Composable
fun MiniMapWidget(
    engine: GameEngine,
    frameTick: Long,
    waypointX: Float?,
    waypointY: Float?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianNight.copy(alpha = 0.86f),
        border = BorderStroke(1.5.dp, CardBorderSubtle),
        modifier = modifier
            .size(104.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("hud_minimap_button"),
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            val scale = size.minDimension / WorldMap.WORLD_SIZE
            // Background tick dependency keeps minimap live
            if (frameTick >= 0L) {
                for (r in WorldMap.roadLines) {
                    if (r.horizontal) {
                        drawLine(
                            color = Color(0xFF475569),
                            start = Offset(r.start * scale, r.pos * scale),
                            end = Offset(r.end * scale, r.pos * scale),
                            strokeWidth = if (r.isHighway) 4f else 2.5f,
                        )
                    } else {
                        drawLine(
                            color = Color(0xFF475569),
                            start = Offset(r.pos * scale, r.start * scale),
                            end = Offset(r.pos * scale, r.end * scale),
                            strokeWidth = 2.5f,
                        )
                    }
                }
                // Landmarks
                for (lm in WorldMap.landmarks) {
                    val dotC = when (lm.kind) {
                        LandmarkKind.GARAGE -> SaffronPrimary
                        LandmarkKind.PETROL_PUMP -> SignalEmerald
                        else -> Color(0x6694A3B8)
                    }
                    drawCircle(dotC, if (lm.isInteractive) 4f else 2.2f, Offset(lm.x * scale, lm.y * scale))
                }
                // Active traffic dots
                for (tv in engine.aiTraffic) {
                    drawCircle(Color(0x99FFFFFF), 1.6f, Offset(tv.x * scale, tv.y * scale))
                }
                // Active Waypoint
                if (waypointX != null && waypointY != null) {
                    drawCircle(SaffronPrimary, 5.5f, Offset(waypointX * scale, waypointY * scale))
                    drawCircle(Color.White, 2.5f, Offset(waypointX * scale, waypointY * scale))
                }
                // Player marker
                val px = (if (engine.isOnFoot) engine.footX else engine.carX) * scale
                val py = (if (engine.isOnFoot) engine.footY else engine.carY) * scale
                drawCircle(CyanElectric, 4.5f, Offset(px, py))
                drawCircle(Color.White, 2f, Offset(px, py))
            }
        }
    }
}

@Composable
fun FullMapOverlay(
    engine: GameEngine,
    onClose: () -> Unit,
    onSetWaypoint: (Float, Float, String) -> Unit,
    onFastTravel: (Landmark) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight.copy(alpha = 0.96f))
            .padding(16.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("INDIAN CITY MAP & GPS", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                IconButton(onClick = onClose, modifier = Modifier.testTag("full_map_close_button")) {
                    Icon(Icons.Filled.Close, contentDescription = "Close map", tint = TextPrimary)
                }
            }

            // Large Interactive Map Overview
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF0E1621),
                border = BorderStroke(1.dp, CardBorderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    val scaleX = size.width / WorldMap.WORLD_SIZE
                    val scaleY = size.height / WorldMap.WORLD_SIZE
                    for (z in WorldMap.zones) {
                        drawRect(Color(z.colorHex).copy(alpha = 0.5f), Offset(z.x * scaleX, z.y * scaleY), Size(z.w * scaleX, z.h * scaleY))
                    }
                    for (r in WorldMap.roadLines) {
                        if (r.horizontal) {
                            drawLine(Color(0xFF64748B), Offset(r.start * scaleX, r.pos * scaleY), Offset(r.end * scaleX, r.pos * scaleY), if (r.isHighway) 8f else 4f)
                        } else {
                            drawLine(Color(0xFF64748B), Offset(r.pos * scaleX, r.start * scaleY), Offset(r.pos * scaleX, r.end * scaleY), 4f)
                        }
                    }
                    for (lm in WorldMap.landmarks) {
                        val c = when (lm.kind) {
                            LandmarkKind.GARAGE -> SaffronPrimary
                            LandmarkKind.PETROL_PUMP -> SignalEmerald
                            else -> CyanElectric
                        }
                        drawCircle(c, if (lm.isInteractive) 7f else 5f, Offset(lm.x * scaleX, lm.y * scaleY))
                    }
                    drawCircle(Color.White, 7f, Offset(engine.carX * scaleX, engine.carY * scaleY))
                    drawCircle(CyanElectric, 4.5f, Offset(engine.carX * scaleX, engine.carY * scaleY))
                }
            }

            Spacer(Modifier.height(10.dp))
            Text("SELECT DESTINATION TO SET GPS OR FAST TRAVEL", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Spacer(Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(WorldMap.landmarks, key = { it.id }) { lm ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GunmetalSurface,
                        border = BorderStroke(1.dp, CardBorderSubtle),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = when (lm.kind) {
                                    LandmarkKind.GARAGE -> SaffronPrimary
                                    LandmarkKind.PETROL_PUMP -> SignalEmerald
                                    else -> CyanElectric
                                },
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(lm.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(lm.subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            OutlinedButton(
                                onClick = {
                                    onSetWaypoint(lm.x, lm.y, lm.name)
                                    onClose()
                                },
                                border = BorderStroke(1.dp, CyanElectric),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Icon(Icons.Filled.Navigation, null, tint = CyanElectric, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Button(
                                onClick = { onFastTravel(lm) },
                                colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = ObsidianNight),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text("GO", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}
