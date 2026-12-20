package com.example.engine

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import com.example.model.GameModeType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

object WorldRenderer {

    fun DrawScope.render(engine: GameEngine, inputs: PlayerInputs) {
        when (engine.cameraMode) {
            CameraMode.ISOMETRIC_3D -> renderIsometricWorld(engine, inputs)
            CameraMode.CHASE_3D -> renderPerspectiveRoad(engine, inputs, cockpit = false)
            CameraMode.COCKPIT_FP -> renderPerspectiveRoad(engine, inputs, cockpit = true)
        }
        renderWeatherAndNightOverlay(engine)
    }

    private fun DrawScope.renderIsometricWorld(engine: GameEngine, inputs: PlayerInputs) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f

        val speedZoom = 1f - ((engine.speedUnits / 950f).coerceIn(0f, 0.28f))
        val zoom = (min(w, h) / 680f).coerceIn(0.65f, 1.35f) * speedZoom

        val camX = if (engine.isOnFoot) engine.footX else engine.carX + cos(engine.carAngle) * (engine.speedUnits * 0.14f)
        val camY = if (engine.isOnFoot) engine.footY else engine.carY + sin(engine.carAngle) * (engine.speedUnits * 0.14f)

        val halfViewW = (w * 0.5f) / zoom + 220f
        val halfViewH = (h * 0.5f) / zoom + 220f
        val nightFactor = computeNightFactor(engine.timeOfDayHour)
        val groundColor = blendColor(Color(0xFF213128), Color(0xFF101916), nightFactor * 0.65f)
        drawRect(groundColor)

        withTransform({
            translate(left = cx, top = cy)
            scale(scaleX = zoom, scaleY = zoom, pivot = Offset.Zero)
            translate(left = -camX, top = -camY)
        }) {
            // 1. Biome zones
            for (z in WorldMap.zones) {
                if (z.x + z.w < camX - halfViewW || z.x > camX + halfViewW || z.y + z.h < camY - halfViewH || z.y > camY + halfViewH) continue
                val baseC = Color(z.colorHex)
                drawRect(
                    color = blendColor(baseC, Color(0xFF0A121C), nightFactor * 0.55f),
                    topLeft = Offset(z.x, z.y),
                    size = Size(z.w, z.h),
                )
                if (z.label == "ARABIAN BAY") {
                    // Gentle water shimmer lines
                    val waveShift = (engine.simTime * 22f) % 80f
                    for (wy in 60 until z.h.toInt() step 80) {
                        drawLine(
                            color = Color(0x334FC3F7),
                            start = Offset(40f + waveShift, wy.toFloat()),
                            end = Offset(140f + waveShift, wy.toFloat()),
                            strokeWidth = 4f,
                        )
                    }
                } else if (z.label == "RUNWAY 09 / 27") {
                    for (rx in 2880..3800 step 95) {
                        drawRect(
                            color = Color(0xFFE2E8F0),
                            topLeft = Offset(rx.toFloat(), z.y + z.h * 0.5f - 6f),
                            size = Size(48f, 12f),
                        )
                    }
                }
            }

            // 2. Road Network with sidewalks, lane markings & highway dividers
            val roadColor = blendColor(Color(0xFF2B303A), Color(0xFF191D24), nightFactor * 0.5f)
            val wetSheen = if (engine.weather == WeatherType.RAIN) Color(0x1E67E8F9) else Color.Transparent
            val curbColor = blendColor(Color(0xFF5A6270), Color(0xFF333944), nightFactor * 0.5f)

            for (r in WorldMap.roadLines) {
                if (r.horizontal) {
                    if (abs(r.pos - camY) > halfViewH + r.halfWidth) continue
                    // Curbs
                    drawRect(curbColor, Offset(r.start, r.pos - r.halfWidth - 9f), Size(r.end - r.start, r.halfWidth * 2 + 18f))
                    drawRect(roadColor, Offset(r.start, r.pos - r.halfWidth), Size(r.end - r.start, r.halfWidth * 2))
                    if (engine.weather == WeatherType.RAIN) {
                        drawRect(wetSheen, Offset(r.start, r.pos - r.halfWidth), Size(r.end - r.start, r.halfWidth * 2))
                    }
                    // Lane dashes
                    val startX = maxOf(r.start, camX - halfViewW)
                    val endX = minOf(r.end, camX + halfViewW)
                    val firstDash = ((startX / 72f).toInt() * 72f)
                    if (r.isHighway) {
                        drawLine(Color(0xFFFFB703), Offset(startX, r.pos - 4f), Offset(endX, r.pos - 4f), strokeWidth = 3f)
                        drawLine(Color(0xFFFFB703), Offset(startX, r.pos + 4f), Offset(endX, r.pos + 4f), strokeWidth = 3f)
                    }
                    var dx = firstDash
                    while (dx < endX) {
                        if (r.isHighway) {
                            drawLine(Color(0xAAFFFFFF), Offset(dx, r.pos - 44f), Offset(dx + 34f, r.pos - 44f), strokeWidth = 3f)
                            drawLine(Color(0xAAFFFFFF), Offset(dx, r.pos + 44f), Offset(dx + 34f, r.pos + 44f), strokeWidth = 3f)
                        } else {
                            drawLine(Color(0xBBFDE68A), Offset(dx, r.pos), Offset(dx + 30f, r.pos), strokeWidth = 3.5f)
                        }
                        dx += 72f
                    }
                } else {
                    if (abs(r.pos - camX) > halfViewW + r.halfWidth) continue
                    drawRect(curbColor, Offset(r.pos - r.halfWidth - 9f, r.start), Size(r.halfWidth * 2 + 18f, r.end - r.start))
                    drawRect(roadColor, Offset(r.pos - r.halfWidth, r.start), Size(r.halfWidth * 2, r.end - r.start))
                    if (engine.weather == WeatherType.RAIN) {
                        drawRect(wetSheen, Offset(r.pos - r.halfWidth, r.start), Size(r.halfWidth * 2, r.end - r.start))
                    }
                    val startY = maxOf(r.start, camY - halfViewH)
                    val endY = minOf(r.end, camY + halfViewH)
                    var dy = ((startY / 72f).toInt() * 72f)
                    while (dy < endY) {
                        drawLine(Color(0xBBFDE68A), Offset(r.pos, dy), Offset(r.pos, dy + 30f), strokeWidth = 3.5f)
                        dy += 72f
                    }
                }
            }

            // 3. Interactive Landmark Ground Pads (Garage & Petrol Stations)
            val pulse = 0.65f + 0.35f * sin(engine.simTime * 4f)
            for (lm in WorldMap.landmarks) {
                if (abs(lm.x - camX) > halfViewW || abs(lm.y - camY) > halfViewH) continue
                if (lm.kind == LandmarkKind.GARAGE) {
                    drawCircle(Color(0xFFFF8A00).copy(alpha = 0.22f * pulse), radius = 78f, center = Offset(lm.x, lm.y))
                    drawCircle(Color(0xFFFF8A00).copy(alpha = 0.85f), radius = 70f, center = Offset(lm.x, lm.y), style = Stroke(4f))
                } else if (lm.kind == LandmarkKind.PETROL_PUMP) {
                    drawCircle(Color(0xFF00E676).copy(alpha = 0.20f * pulse), radius = 72f, center = Offset(lm.x, lm.y))
                    drawCircle(Color(0xFF00E676).copy(alpha = 0.85f), radius = 64f, center = Offset(lm.x, lm.y), style = Stroke(4f))
                }
            }

            // 4. Mission Checkpoints & Parking Bay
            if (engine.missionState.active && engine.activeMission.checkpoints.isNotEmpty()) {
                val idx = engine.missionState.checkpointIndex.coerceAtMost(engine.activeMission.checkpoints.lastIndex)
                val cp = engine.activeMission.checkpoints[idx]
                val cpColor = if (engine.activeMission.mode == GameModeType.PARKING) Color(0xFF00E676) else Color(0xFFFF8A00)
                drawCircle(cpColor.copy(alpha = 0.24f * pulse), radius = cp.radius, center = Offset(cp.x, cp.y))
                drawCircle(cpColor, radius = cp.radius * (0.82f + 0.14f * pulse), center = Offset(cp.x, cp.y), style = Stroke(6f))
                if (engine.activeMission.mode == GameModeType.PARKING) {
                    drawRoundRect(
                        color = Color(0xFF00E676),
                        topLeft = Offset(cp.x - 42f, cp.y - 24f),
                        size = Size(84f, 48f),
                        cornerRadius = CornerRadius(6f),
                        style = Stroke(5f),
                    )
                }
            }

            // 5. Tire Skid Marks
            for (s in engine.skidMarks) {
                if (abs(s.x1 - camX) > halfViewW || abs(s.y1 - camY) > halfViewH) continue
                drawLine(Color(0xFF0D0F12).copy(alpha = s.alpha), Offset(s.x1, s.y1), Offset(s.x2, s.y2), strokeWidth = 5f)
            }

            // 6. Traffic Signals at Intersections
            for (inter in WorldMap.intersections) {
                if (abs(inter.x - camX) > halfViewW || abs(inter.y - camY) > halfViewH) continue
                val hState = WorldMap.signalState(inter, engine.simTime, true)
                val vState = WorldMap.signalState(inter, engine.simTime, false)
                val hColor = signalColor(hState)
                val vColor = signalColor(vState)
                drawCircle(hColor, 9f, Offset(inter.x + 76f, inter.y - 76f))
                drawCircle(hColor.copy(alpha = 0.35f), 17f, Offset(inter.x + 76f, inter.y - 76f))
                drawCircle(vColor, 9f, Offset(inter.x - 76f, inter.y + 76f))
                drawCircle(vColor.copy(alpha = 0.35f), 17f, Offset(inter.x - 76f, inter.y + 76f))
            }

            // 7. Pedestrians
            val pedCount = if (engine.graphicsQuality == GraphicsQuality.LOW) 10 else engine.pedestrians.size
            for (i in 0 until pedCount) {
                val p = engine.pedestrians[i]
                if (abs(p.x - camX) > halfViewW || abs(p.y - camY) > halfViewH) continue
                drawCircle(Color(0x55000000), 8f, Offset(p.x + 2f, p.y + 3f))
                drawCircle(Color(p.shirtHex), 7f, Offset(p.x, p.y))
                drawCircle(Color(0xFFEBC3A2), 4.2f, Offset(p.x, p.y - 1f))
            }

            // 8. AI Traffic Vehicles
            val trafficCount = min(engine.aiTraffic.size, engine.graphicsQuality.maxTraffic)
            for (i in 0 until trafficCount) {
                val tv = engine.aiTraffic[i]
                if (abs(tv.x - camX) > halfViewW || abs(tv.y - camY) > halfViewH) continue
                drawAiVehicle(tv, nightFactor, engine.simTime, engine.graphicsQuality.drawShadows)
            }

            // 9. Street Race Rivals
            for (r in engine.rivals) {
                if (abs(r.x - camX) > halfViewW || abs(r.y - camY) > halfViewH) continue
                drawCarBody(
                    x = r.x, y = r.y, angle = r.angle,
                    length = 64f, width = 33f,
                    paint = Color(r.colorHex),
                    bodyStyle = "coupe",
                    spoilerStyle = 2,
                    wheelStyle = 2,
                    headlights = true,
                    brake = false,
                    leftBlink = false,
                    rightBlink = false,
                    doorAnim = 0f,
                    drawShadow = engine.graphicsQuality.drawShadows,
                    nightFactor = nightFactor,
                    isThreeWheeler = false,
                    roll = 0f,
                )
            }

            // 10. Player Vehicle
            drawCarBody(
                x = engine.carX,
                y = engine.carY,
                angle = engine.carAngle,
                length = engine.activeSpec.lengthUnits,
                width = engine.activeSpec.widthUnits,
                paint = Color(engine.activeEntity.paintHex),
                bodyStyle = engine.activeSpec.bodyStyle,
                spoilerStyle = engine.activeEntity.spoilerStyle,
                wheelStyle = engine.activeEntity.wheelStyle,
                headlights = engine.headlightsOn,
                brake = inputs.brake > 0.1f || inputs.handbrake,
                leftBlink = engine.leftIndicator && engine.indicatorBlinkPhase < 1f,
                rightBlink = engine.rightIndicator && engine.indicatorBlinkPhase < 1f,
                doorAnim = engine.doorAnim,
                drawShadow = engine.graphicsQuality.drawShadows,
                nightFactor = nightFactor,
                isThreeWheeler = engine.activeSpec.isThreeWheeler,
                roll = engine.rollOffset,
            )

            // 11. On-Foot Third-Person Character
            if (engine.isOnFoot) {
                rotate(degrees = Math.toDegrees(engine.footAngle.toDouble()).toFloat(), pivot = Offset(engine.footX, engine.footY)) {
                    val stride = sin(engine.footWalkPhase) * 6f
                    drawCircle(Color(0x66000000), 12f, Offset(engine.footX + 3f, engine.footY + 4f))
                    // Shoes
                    drawCircle(Color(0xFF1F2937), 4.5f, Offset(engine.footX + stride, engine.footY - 7f))
                    drawCircle(Color(0xFF1F2937), 4.5f, Offset(engine.footX - stride, engine.footY + 7f))
                    // Jacket torso
                    drawRoundRect(Color(0xFFFF8A00), Offset(engine.footX - 8f, engine.footY - 11f), Size(16f, 22f), CornerRadius(6f))
                    // Head
                    drawCircle(Color(0xFFE0AC69), 6.5f, Offset(engine.footX + 2f, engine.footY))
                    // Hair
                    drawCircle(Color(0xFF1A1412), 5f, Offset(engine.footX - 1f, engine.footY))
                }
            }

            // 12. Particles (Smoke, Sparks, Nitro Flames)
            for (p in engine.particles) {
                if (abs(p.x - camX) > halfViewW || abs(p.y - camY) > halfViewH) continue
                val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                drawCircle(Color(p.colorHex).copy(alpha = alpha * 0.85f), radius = p.size, center = Offset(p.x, p.y))
            }

            // 13. Trees
            for (t in WorldMap.trees) {
                if (abs(t.x - camX) > halfViewW || abs(t.y - camY) > halfViewH) continue
                if (engine.graphicsQuality.drawShadows) {
                    drawCircle(Color(0x44000000), t.radius * 1.05f, Offset(t.x + 8f, t.y + 9f))
                }
                drawCircle(blendColor(Color(t.colorHex), Color(0xFF0A1D13), nightFactor * 0.5f), t.radius, Offset(t.x, t.y))
                drawCircle(Color(0x33A7F3D0), t.radius * 0.55f, Offset(t.x - 4f, t.y - 4f))
            }

            // 14. 3D Parallax Extruded Buildings!
            for (b in WorldMap.buildings) {
                if (abs(b.x - camX) > halfViewW + b.w || abs(b.y - camY) > halfViewH + b.h) continue
                drawExtrudedBuilding(b, camX, camY, nightFactor, engine.graphicsQuality.drawShadows)
            }

            // 15. Direction Chevron pointing toward Active Mission / Waypoint
            val targetX = if (engine.missionState.active && engine.activeMission.checkpoints.isNotEmpty()) {
                engine.activeMission.checkpoints[engine.missionState.checkpointIndex.coerceAtMost(engine.activeMission.checkpoints.lastIndex)].x
            } else engine.manualWaypointX
            val targetY = if (engine.missionState.active && engine.activeMission.checkpoints.isNotEmpty()) {
                engine.activeMission.checkpoints[engine.missionState.checkpointIndex.coerceAtMost(engine.activeMission.checkpoints.lastIndex)].y
            } else engine.manualWaypointY

            if (targetX != null && targetY != null) {
                val px = if (engine.isOnFoot) engine.footX else engine.carX
                val py = if (engine.isOnFoot) engine.footY else engine.carY
                if (hypot(targetX - px, targetY - py) > 120f) {
                    val dir = atan2(targetY - py, targetX - px)
                    val ax = px + cos(dir) * 86f
                    val ay = py + sin(dir) * 86f
                    rotate(degrees = Math.toDegrees(dir.toDouble()).toFloat(), pivot = Offset(ax, ay)) {
                        val tri = Path().apply {
                            moveTo(ax + 18f, ay)
                            lineTo(ax - 10f, ay - 12f)
                            lineTo(ax - 4f, ay)
                            lineTo(ax - 10f, ay + 12f)
                            close()
                        }
                        drawPath(tri, Color(0xFFFF8A00))
                        drawPath(tri, Color(0xFFFFFFFF), style = Stroke(2f))
                    }
                }
            }
        }
    }

    private fun DrawScope.drawExtrudedBuilding(
        b: WorldBuilding,
        camX: Float,
        camY: Float,
        nightFactor: Float,
        drawShadow: Boolean,
    ) {
        val left = b.x - b.w * 0.5f
        val top = b.y - b.h * 0.5f
        val parallaxScale = 0.0020f * b.height
        val offX = (b.x - camX) * parallaxScale
        val offY = (b.y - camY) * parallaxScale
        val rLeft = left + offX
        val rTop = top + offY

        if (drawShadow) {
            drawRect(
                color = Color(0x4A000000),
                topLeft = Offset(left + b.height * 0.28f, top + b.height * 0.30f),
                size = Size(b.w, b.h),
            )
        }

        val wallColor = blendColor(Color(b.colorHex), Color(0xFF0E1420), nightFactor * 0.45f)
        val sideDark = blendColor(wallColor, Color.Black, 0.28f)
        val roofColor = blendColor(Color(b.roofHex), Color(0xFF0B1018), nightFactor * 0.4f)
        val accent = Color(b.accentHex)

        // Side faces linking base rect to roof rect
        val pathTop = Path().apply {
            moveTo(left, top)
            lineTo(left + b.w, top)
            lineTo(rLeft + b.w, rTop)
            lineTo(rLeft, rTop)
            close()
        }
        drawPath(pathTop, sideDark)

        val pathBottom = Path().apply {
            moveTo(left, top + b.h)
            lineTo(left + b.w, top + b.h)
            lineTo(rLeft + b.w, rTop + b.h)
            lineTo(rLeft, rTop + b.h)
            close()
        }
        drawPath(pathBottom, wallColor)

        val pathLeft = Path().apply {
            moveTo(left, top)
            lineTo(left, top + b.h)
            lineTo(rLeft, rTop + b.h)
            lineTo(rLeft, rTop)
            close()
        }
        drawPath(pathLeft, sideDark)

        val pathRight = Path().apply {
            moveTo(left + b.w, top)
            lineTo(left + b.w, top + b.h)
            lineTo(rLeft + b.w, rTop + b.h)
            lineTo(rLeft + b.w, rTop)
            close()
        }
        drawPath(pathRight, wallColor)

        // Roof deck
        drawRect(roofColor, Offset(rLeft, rTop), Size(b.w, b.h))

        // Architectural detail by kind
        when (b.kind) {
            BuildingKind.SKYSCRAPER -> {
                val glowAlpha = 0.25f + nightFactor * 0.65f
                drawRect(accent.copy(alpha = glowAlpha), Offset(rLeft + 4f, rTop + 4f), Size(b.w - 8f, b.h - 8f), style = Stroke(3.5f))
                // Rooftop HVAC & Helipad mark
                drawRect(Color(0xFF283548), Offset(rLeft + 14f, rTop + 14f), Size(b.w * 0.3f, b.h * 0.28f))
                if (nightFactor > 0.3f) {
                    drawCircle(Color(0xFFFF3B30), 4.5f, Offset(rLeft + b.w - 14f, rTop + 14f))
                }
            }
            BuildingKind.HOSPITAL -> {
                val hcX = rLeft + b.w * 0.5f
                val hcY = rTop + b.h * 0.5f
                drawCircle(Color(0xFFFFFFFF), 22f, Offset(hcX, hcY), style = Stroke(3.5f))
                drawRect(Color(0xFFFF3B30), Offset(hcX - 12f, hcY - 4f), Size(24f, 8f))
                drawRect(Color(0xFFFF3B30), Offset(hcX - 4f, hcY - 12f), Size(8f, 24f))
            }
            BuildingKind.GARAGE_BAY -> {
                drawRect(Color(0xFFFF8A00), Offset(rLeft + 3f, rTop + 3f), Size(b.w - 6f, 8f))
            }
            BuildingKind.PETROL_CANOPY -> {
                drawRect(Color(0xFFFFC107), Offset(rLeft, rTop + b.h - 8f), Size(b.w, 8f))
                drawRect(Color(0xFFFF3B30), Offset(rLeft, rTop), Size(b.w, 8f))
            }
            BuildingKind.POLICE_STATION -> {
                drawRect(Color(0xFF38BDF8), Offset(rLeft + 8f, rTop + 6f), Size(b.w * 0.42f, 6f))
                drawRect(Color(0xFFFF3B30), Offset(rLeft + b.w * 0.5f, rTop + 6f), Size(b.w * 0.42f, 6f))
            }
            BuildingKind.BAZAAR_STALL -> {
                // Striped Indian awning
                drawRect(accent.copy(alpha = 0.85f), Offset(rLeft + 4f, rTop + b.h - 14f), Size(b.w - 8f, 10f))
            }
            BuildingKind.PARKED_AIRCRAFT -> {
                drawRect(Color(0xFFCBD5E1), Offset(rLeft + b.w * 0.35f, rTop - 42f), Size(24f, b.h + 84f))
                drawRect(accent, Offset(rLeft + 6f, rTop + 8f), Size(18f, b.h - 16f))
            }
            else -> {
                drawRect(accent.copy(alpha = 0.4f), Offset(rLeft + 3f, rTop + 3f), Size(b.w - 6f, b.h - 6f), style = Stroke(2f))
            }
        }

        // Floating crisp rooftop label
        if (b.label.isNotEmpty()) {
            drawContext.canvas.nativeCanvas.apply {
                val paint = android.graphics.Paint().apply {
                    color = android.graphics.Color.WHITE
                    textSize = 15f
                    textAlign = android.graphics.Paint.Align.CENTER
                    isFakeBoldText = true
                    setShadowLayer(4f, 0f, 1f, android.graphics.Color.BLACK)
                }
                drawText(b.label, rLeft + b.w * 0.5f, rTop + b.h * 0.5f + 5f, paint)
            }
        }
    }

    private fun DrawScope.drawAiVehicle(tv: AiVehicle, nightFactor: Float, simTime: Float, drawShadow: Boolean) {
        val color = Color(tv.colorHex)
        val style = when (tv.type) {
            TrafficType.AUTO_RICKSHAW -> "auto"
            TrafficType.BUS -> "bus"
            TrafficType.TRUCK -> "truck"
            TrafficType.MOTORCYCLE -> "bike"
            TrafficType.POLICE -> "police"
            TrafficType.CAR -> "sedan"
        }
        drawCarBody(
            x = tv.x, y = tv.y, angle = tv.angle,
            length = tv.type.length, width = tv.type.width,
            paint = color, bodyStyle = style, spoilerStyle = 0, wheelStyle = 0,
            headlights = nightFactor > 0.35f, brake = tv.brakeOn,
            leftBlink = false, rightBlink = false, doorAnim = 0f,
            drawShadow = drawShadow, nightFactor = nightFactor,
            isThreeWheeler = tv.type == TrafficType.AUTO_RICKSHAW,
            roll = 0f,
            sirenPhase = if (tv.type == TrafficType.POLICE) simTime else -1f,
        )
    }

    fun DrawScope.drawCarBody(
        x: Float, y: Float, angle: Float,
        length: Float, width: Float,
        paint: Color, bodyStyle: String,
        spoilerStyle: Int, wheelStyle: Int,
        headlights: Boolean, brake: Boolean,
        leftBlink: Boolean, rightBlink: Boolean,
        doorAnim: Float, drawShadow: Boolean,
        nightFactor: Float, isThreeWheeler: Boolean,
        roll: Float, sirenPhase: Float = -1f,
    ) {
        val deg = Math.toDegrees(angle.toDouble()).toFloat()
        rotate(degrees = deg, pivot = Offset(x, y)) {
            val hl = length * 0.5f
            val hw = width * 0.5f

            // Dynamic headlight cones (visible in twilight/night/fog)
            if (headlights) {
                val beamAlpha = 0.14f + nightFactor * 0.28f
                val beamPath = Path().apply {
                    moveTo(x + hl - 4f, y - hw * 0.65f)
                    lineTo(x + hl + 175f, y - hw * 2.5f)
                    lineTo(x + hl + 175f, y + hw * 2.5f)
                    lineTo(x + hl - 4f, y + hw * 0.65f)
                    close()
                }
                drawPath(
                    beamPath,
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xFFFFF3C4).copy(alpha = beamAlpha), Color.Transparent),
                        startX = x + hl,
                        endX = x + hl + 175f,
                    ),
                )
            }

            if (drawShadow) {
                drawRoundRect(
                    color = Color(0x66000000),
                    topLeft = Offset(x - hl + 4f, y - hw + 5f + roll * 4f),
                    size = Size(length, width),
                    cornerRadius = CornerRadius(10f),
                )
            }

            // Animated Doors swinging out
            if (doorAnim > 0.05f) {
                val doorSwing = doorAnim * 48f
                rotate(degrees = -doorSwing, pivot = Offset(x + hl * 0.2f, y - hw)) {
                    drawRect(paint, Offset(x - hl * 0.35f, y - hw - 3f), Size(length * 0.32f, 4f))
                }
                rotate(degrees = doorSwing, pivot = Offset(x + hl * 0.2f, y + hw)) {
                    drawRect(paint, Offset(x - hl * 0.35f, y + hw - 1f), Size(length * 0.32f, 4f))
                }
            }

            // Wheels
            val wheelColor = if (wheelStyle == 4) Color(0xFF00D4FF) else Color(0xFF111318)
            val wr = 6f
            if (!isThreeWheeler) {
                drawRoundRect(wheelColor, Offset(x + hl * 0.45f, y - hw - 3f), Size(14f, wr), CornerRadius(2f))
                drawRoundRect(wheelColor, Offset(x + hl * 0.45f, y + hw - 3f), Size(14f, wr), CornerRadius(2f))
            } else {
                drawRoundRect(wheelColor, Offset(x + hl * 0.58f, y - 3f), Size(11f, 6f), CornerRadius(2f))
            }
            drawRoundRect(wheelColor, Offset(x - hl * 0.72f, y - hw - 3f), Size(14f, wr), CornerRadius(2f))
            drawRoundRect(wheelColor, Offset(x - hl * 0.72f, y + hw - 3f), Size(14f, wr), CornerRadius(2f))

            // Main chassis
            drawRoundRect(
                color = paint,
                topLeft = Offset(x - hl, y - hw),
                size = Size(length, width),
                cornerRadius = CornerRadius(if (bodyStyle == "bus" || bodyStyle == "truck") 5f else 10f),
            )
            drawRoundRect(
                color = Color(0x44FFFFFF),
                topLeft = Offset(x - hl, y - hw),
                size = Size(length, width),
                cornerRadius = CornerRadius(if (bodyStyle == "bus" || bodyStyle == "truck") 5f else 10f),
                style = Stroke(1.5f),
            )

            // Cabin / Roof / Body style details
            when (bodyStyle) {
                "auto" -> {
                    // Iconic Green lower + Yellow canopy top
                    drawRoundRect(Color(0xFF0F7D3E), Offset(x - hl, y - hw), Size(length, width), CornerRadius(9f))
                    drawRoundRect(Color(0xFFFFCC00), Offset(x - hl + 2f, y - hw + 2f), Size(length * 0.78f, width - 4f), CornerRadius(8f))
                }
                "truck" -> {
                    drawRect(Color(0xFF7C2D12), Offset(x - hl + 3f, y - hw + 3f), Size(length * 0.7f, width - 6f))
                    drawRect(Color(0xFF22C55E), Offset(x + hl * 0.48f, y - hw + 3f), Size(length * 0.24f, width - 6f))
                }
                "bus" -> {
                    drawRoundRect(Color(0xFFB91C1C), Offset(x - hl + 2f, y - hw + 2f), Size(length - 4f, width - 4f), CornerRadius(4f))
                    drawRect(Color(0xFF1E293B), Offset(x + hl - 14f, y - hw + 4f), Size(10f, width - 8f))
                }
                "pickup" -> {
                    drawRect(Color(0xFF181F2C), Offset(x - hl + 4f, y - hw + 4f), Size(length * 0.36f, width - 8f))
                    drawRoundRect(Color(0xFF0F172A), Offset(x - 2f, y - hw + 5f), Size(length * 0.28f, width - 10f), CornerRadius(4f))
                }
                "bike" -> {
                    drawRoundRect(Color(0xFF0F172A), Offset(x - hl * 0.5f, y - 5f), Size(length * 0.5f, 10f), CornerRadius(4f))
                    drawCircle(Color(0xFFFF8A00), 5.5f, Offset(x - 2f, y))
                }
                else -> {
                    // Windshield & cabin glass
                    drawRoundRect(
                        color = Color(0xFF0F172A),
                        topLeft = Offset(x - hl * 0.45f, y - hw + 4.5f),
                        size = Size(length * 0.56f, width - 9f),
                        cornerRadius = CornerRadius(6f),
                    )
                    // Painted roof panel
                    val roofLen = if (bodyStyle == "suv" || bodyStyle == "luxury") length * 0.42f else length * 0.28f
                    drawRoundRect(
                        color = blendColor(paint, Color.White, 0.08f),
                        topLeft = Offset(x - hl * 0.28f, y - hw + 6.5f),
                        size = Size(roofLen, width - 13f),
                        cornerRadius = CornerRadius(4f),
                    )
                    // Racing stripe on sports / supercar
                    if (bodyStyle == "super" || bodyStyle == "coupe") {
                        drawRect(Color(0x55FFFFFF), Offset(x + hl * 0.28f, y - 2f), Size(hl * 0.65f, 4f))
                    }
                }
            }

            // Custom Spoiler
            if (spoilerStyle > 0 && bodyStyle != "auto") {
                val wingW = width + (if (spoilerStyle == 2) 6f else -2f)
                val wingColor = if (spoilerStyle == 2) Color(0xFF111827) else blendColor(paint, Color.Black, 0.35f)
                drawRect(wingColor, Offset(x - hl - 2f, y - wingW * 0.5f), Size(6f, wingW))
            }

            // Headlight bulbs
            if (headlights) {
                drawCircle(Color(0xFFFFF8DC), 3.6f, Offset(x + hl - 2f, y - hw + 5f))
                drawCircle(Color(0xFFFFF8DC), 3.6f, Offset(x + hl - 2f, y + hw - 5f))
            }
            // Brake lights
            if (brake) {
                drawRect(Color(0xFFFF2D20), Offset(x - hl, y - hw + 4f), Size(4f, 8f))
                drawRect(Color(0xFFFF2D20), Offset(x - hl, y + hw - 12f), Size(4f, 8f))
                drawCircle(Color(0x88FF2D20), 14f, Offset(x - hl - 2f, y - hw + 7f))
                drawCircle(Color(0x88FF2D20), 14f, Offset(x - hl - 2f, y + hw - 7f))
            }
            // Indicators
            if (leftBlink) {
                drawCircle(Color(0xFFFFA500), 4.5f, Offset(x + hl - 2f, y - hw + 2f))
                drawCircle(Color(0xFFFFA500), 4.5f, Offset(x - hl + 2f, y - hw + 2f))
            }
            if (rightBlink) {
                drawCircle(Color(0xFFFFA500), 4.5f, Offset(x + hl - 2f, y + hw - 2f))
                drawCircle(Color(0xFFFFA500), 4.5f, Offset(x - hl + 2f, y + hw - 2f))
            }

            // Flashing Police Siren Lightbar
            if (sirenPhase >= 0f) {
                val redBright = (sirenPhase * 6f) % 2f < 1f
                drawRect(if (redBright) Color(0xFFFF3B30) else Color(0xFF6B1D1B), Offset(x - 4f, y - 9f), Size(6f, 9f))
                drawRect(if (!redBright) Color(0xFF00B4FF) else Color(0xFF0F3B5C), Offset(x - 4f, y), Size(6f, 9f))
                drawCircle(
                    color = if (redBright) Color(0x55FF3B30) else Color(0x5500B4FF),
                    radius = 24f,
                    center = Offset(x, y + if (redBright) -6f else 6f),
                )
            }
        }
    }

    /**
     * Low-angle 3D perspective road & skyline renderer used by BOTH Chase 3D and First-Person Cockpit cameras!
     */
    private fun DrawScope.renderPerspectiveRoad(engine: GameEngine, inputs: PlayerInputs, cockpit: Boolean) {
        val w = size.width
        val h = size.height
        val horizonY = h * (if (cockpit) 0.43f else 0.41f)
        val nightFactor = computeNightFactor(engine.timeOfDayHour)
        val steerShift = engine.steerVisual * w * 0.14f
        val vpX = w * 0.5f - steerShift

        // 1. Sky Dome synced to 24h cycle
        val skyColors = when {
            engine.timeOfDayHour in 5.5f..8.0f -> listOf(Color(0xFF283593), Color(0xFFFF7043), Color(0xFFFFCA28))
            engine.timeOfDayHour in 8.0f..16.5f -> listOf(Color(0xFF1565C0), Color(0xFF42A5F5), Color(0xFFB3E5FC))
            engine.timeOfDayHour in 16.5f..19.5f -> listOf(Color(0xFF1A1F38), Color(0xFFC2410C), Color(0xFFFFB703))
            else -> listOf(Color(0xFF050811), Color(0xFF0E1629), Color(0xFF192742))
        }
        drawRect(Brush.verticalGradient(skyColors, startY = 0f, endY = horizonY), size = Size(w, horizonY + 4f))

        // Sun / Moon disc
        val orbColor = if (nightFactor > 0.55f) Color(0xFFE2E8F0) else Color(0xFFFFE082)
        drawCircle(orbColor.copy(alpha = 0.25f), radius = 64f, center = Offset(w * 0.72f - steerShift * 0.2f, horizonY * 0.48f))
        drawCircle(orbColor, radius = 26f, center = Offset(w * 0.72f - steerShift * 0.2f, horizonY * 0.48f))

        // 2. Distant Indian City Skyline Silhouette
        val buildingCount = 14
        val skylineBase = Color(0xFF0E1522)
        for (i in 0 until buildingCount) {
            val bw = w / buildingCount + 12f
            val bx = (i * (w / buildingCount) - (engine.carAngle * 140f) % (w / buildingCount)) - 12f
            val bh = 38f + ((i * 37) % 92)
            drawRect(skylineBase, Offset(bx, horizonY - bh), Size(bw, bh + 4f))
            // Lit window dots at dusk/night
            if (nightFactor > 0.2f) {
                for (wy in 10 until bh.toInt() - 6 step 14) {
                    drawRect(Color(0x88FFD166), Offset(bx + 8f, horizonY - bh + wy), Size(4f, 5f))
                    drawRect(Color(0x6600D4FF), Offset(bx + bw * 0.55f, horizonY - bh + wy), Size(4f, 5f))
                }
            }
        }

        // 3. Ground Plane
        val groundTop = blendColor(Color(0xFF1F3828), Color(0xFF0B130E), nightFactor * 0.6f)
        drawRect(groundTop, Offset(0f, horizonY), Size(w, h - horizonY))

        // 4. Perspective Asphalt Road Trapezoid
        val roadBottomHalf = w * 0.62f
        val roadTopHalf = w * 0.055f
        val roadPath = Path().apply {
            moveTo(vpX - roadTopHalf, horizonY)
            lineTo(vpX + roadTopHalf, horizonY)
            lineTo(w * 0.5f + roadBottomHalf, h)
            lineTo(w * 0.5f - roadBottomHalf, h)
            close()
        }
        val roadBase = blendColor(Color(0xFF2B313B), Color(0xFF161A22), nightFactor * 0.55f)
        drawPath(roadPath, roadBase)

        // Roadside striped Indian curbs & animated lane dashes
        val travelOffset = (engine.simTime * (engine.speedUnits * 0.016f + 0.1f)) % 1f
        val slices = 12
        for (i in 0 until slices) {
            val t0 = ((i + travelOffset) / slices)
            val t1 = (((i + 0.55f) + travelOffset) / slices).coerceAtMost(1f)
            val p0 = t0 * t0
            val p1 = t1 * t1
            val y0 = horizonY + (h - horizonY) * p0
            val y1 = horizonY + (h - horizonY) * p1
            val cx0 = vpX + (w * 0.5f - vpX) * p0
            val cx1 = vpX + (w * 0.5f - vpX) * p1
            val hw0 = roadTopHalf + (roadBottomHalf - roadTopHalf) * p0
            val hw1 = roadTopHalf + (roadBottomHalf - roadTopHalf) * p1

            // Center dashed divider
            drawLine(
                color = Color(0xDDFFD166),
                start = Offset(cx0, y0),
                end = Offset(cx1, y1),
                strokeWidth = 2f + p1 * 7f,
            )
            // Alternating white/black curbs
            val curbC = if (i % 2 == 0) Color(0xFFE2E8F0) else Color(0xFF1F2937)
            drawLine(curbC, Offset(cx0 - hw0, y0), Offset(cx1 - hw1, y1), strokeWidth = 3f + p1 * 9f)
            drawLine(curbC, Offset(cx0 + hw0, y0), Offset(cx1 + hw1, y1), strokeWidth = 3f + p1 * 9f)

            // Streetlights lining the avenue
            if (i % 2 == 0) {
                val poleH = 12f + p0 * 115f
                drawLine(Color(0xFF475569), Offset(cx0 - hw0 - 12f * p0, y0), Offset(cx0 - hw0 - 12f * p0, y0 - poleH), strokeWidth = 1.5f + p0 * 3f)
                drawLine(Color(0xFF475569), Offset(cx0 + hw0 + 12f * p0, y0), Offset(cx0 + hw0 + 12f * p0, y0 - poleH), strokeWidth = 1.5f + p0 * 3f)
                if (nightFactor > 0.25f) {
                    drawCircle(Color(0xAAFFCF70), 4f + p0 * 9f, Offset(cx0 - hw0 - 6f * p0, y0 - poleH))
                    drawCircle(Color(0xAAFFCF70), 4f + p0 * 9f, Offset(cx0 + hw0 + 6f * p0, y0 - poleH))
                }
            }
        }

        // Perspective traffic cars ahead on screen
        for (i in 0 until 3) {
            val z = ((i * 0.34f + (1f - (engine.simTime * 0.28f) % 1f)) % 1f).coerceIn(0.08f, 0.96f)
            val p = z * z
            val cyCar = horizonY + (h - horizonY) * p * 0.85f
            val lane = if (i % 2 == 0) -0.35f else 0.32f
            val hw = roadTopHalf + (roadBottomHalf - roadTopHalf) * p
            val cxCar = (vpX + (w * 0.5f - vpX) * p) + hw * lane
            val carW = (18f + p * 82f)
            val carH = (11f + p * 44f)
            val cColor = when (i) {
                0 -> Color(0xFFFFCC00) // Auto-rickshaw ahead
                1 -> Color(0xFFDC2626) // Red bus
                else -> Color(0xFF38BDF8)
            }
            drawRoundRect(cColor, Offset(cxCar - carW * 0.5f, cyCar - carH), Size(carW, carH), CornerRadius(6f))
            drawRect(Color(0xFF0F172A), Offset(cxCar - carW * 0.38f, cyCar - carH * 0.85f), Size(carW * 0.76f, carH * 0.35f))
            drawCircle(Color(0xFFFF3B30), (2f + p * 5f), Offset(cxCar - carW * 0.35f, cyCar - carH * 0.25f))
            drawCircle(Color(0xFFFF3B30), (2f + p * 5f), Offset(cxCar + carW * 0.35f, cyCar - carH * 0.25f))
        }

        // Headlight beams cutting forward from player car
        if (engine.headlightsOn) {
            val beamA = 0.08f + nightFactor * 0.22f
            drawRect(
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color(0xFFFFF3C4).copy(alpha = beamA)),
                    startY = horizonY + 25f,
                    endY = h,
                ),
                topLeft = Offset(0f, horizonY + 25f),
                size = Size(w, h - horizonY),
            )
        }

        if (!cockpit) {
            // === CHASE 3D: Detailed Player Vehicle Rear View ===
            val carCx = w * 0.5f + engine.steerVisual * 22f
            val carBottomY = h * 0.86f + sin(engine.simTime * 18f) * (if (engine.speedUnits > 60f) 1.8f else 0.4f)
            val cw = (w * 0.28f).coerceIn(130f, 230f)
            val ch = cw * 0.54f
            val paint = Color(engine.activeEntity.paintHex)

            // Shadow
            drawRoundRect(Color(0x77000000), Offset(carCx - cw * 0.54f, carBottomY - 12f), Size(cw * 1.08f, 24f), CornerRadius(12f))
            // Rear Tires
            drawRoundRect(Color(0xFF0E1117), Offset(carCx - cw * 0.48f, carBottomY - 26f), Size(cw * 0.16f, 32f), CornerRadius(6f))
            drawRoundRect(Color(0xFF0E1117), Offset(carCx + cw * 0.32f, carBottomY - 26f), Size(cw * 0.16f, 32f), CornerRadius(6f))
            // Main Lower Bumper Body
            drawRoundRect(paint, Offset(carCx - cw * 0.5f, carBottomY - ch * 0.72f), Size(cw, ch * 0.65f), CornerRadius(16f))
            // Cabin Glasshouse
            val roofColor = blendColor(paint, Color.Black, 0.15f)
            val cabin = Path().apply {
                moveTo(carCx - cw * 0.42f, carBottomY - ch * 0.68f)
                lineTo(carCx - cw * 0.30f, carBottomY - ch * 1.12f)
                lineTo(carCx + cw * 0.30f, carBottomY - ch * 1.12f)
                lineTo(carCx + cw * 0.42f, carBottomY - ch * 0.68f)
                close()
            }
            drawPath(cabin, roofColor)
            drawRoundRect(Color(0xFF0F172A), Offset(carCx - cw * 0.31f, carBottomY - ch * 1.04f), Size(cw * 0.62f, ch * 0.30f), CornerRadius(8f))

            // Spoiler
            if (engine.activeEntity.spoilerStyle > 0) {
                drawRect(Color(0xFF111827), Offset(carCx - cw * 0.48f, carBottomY - ch * 0.86f), Size(cw * 0.96f, 9f))
            }
            // Rear diffuser & exhaust pipes
            drawRoundRect(Color(0xFF141821), Offset(carCx - cw * 0.36f, carBottomY - ch * 0.24f), Size(cw * 0.72f, ch * 0.18f), CornerRadius(6f))
            if (inputs.nitro && engine.nitro > 2f) {
                drawCircle(Color(0xFF00D4FF), 18f, Offset(carCx - cw * 0.22f, carBottomY - ch * 0.15f))
                drawCircle(Color(0xFFFF8A00), 12f, Offset(carCx - cw * 0.22f, carBottomY - ch * 0.15f))
                drawCircle(Color(0xFF00D4FF), 18f, Offset(carCx + cw * 0.22f, carBottomY - ch * 0.15f))
                drawCircle(Color(0xFFFF8A00), 12f, Offset(carCx + cw * 0.22f, carBottomY - ch * 0.15f))
            }
            // Taillights & Brake Glow
            val tlColor = if (inputs.brake > 0.1f || inputs.handbrake) Color(0xFFFF1A1A) else Color(0xFFAA1E1E)
            drawRoundRect(tlColor, Offset(carCx - cw * 0.46f, carBottomY - ch * 0.56f), Size(cw * 0.22f, 12f), CornerRadius(4f))
            drawRoundRect(tlColor, Offset(carCx + cw * 0.24f, carBottomY - ch * 0.56f), Size(cw * 0.22f, 12f), CornerRadius(4f))
            if (inputs.brake > 0.1f) {
                drawCircle(Color(0x66FF2222), 28f, Offset(carCx - cw * 0.35f, carBottomY - ch * 0.50f))
                drawCircle(Color(0x66FF2222), 28f, Offset(carCx + cw * 0.35f, carBottomY - ch * 0.50f))
            }
        } else {
            // === COCKPIT FIRST-PERSON INTERIOR ===
            // Hood visible beyond windshield
            val hoodPath = Path().apply {
                moveTo(w * 0.16f, h * 0.65f)
                lineTo(w * 0.30f, h * 0.54f)
                lineTo(w * 0.70f, h * 0.54f)
                lineTo(w * 0.84f, h * 0.65f)
                close()
            }
            drawPath(hoodPath, Color(engine.activeEntity.paintHex))

            // Animated windshield wipers when raining
            if (engine.weather == WeatherType.RAIN) {
                val wiperAngle = sin(engine.simTime * 5.2f) * 55f
                rotate(wiperAngle, pivot = Offset(w * 0.34f, h * 0.64f)) {
                    drawLine(Color(0xFF111318), Offset(w * 0.34f, h * 0.64f), Offset(w * 0.34f, h * 0.34f), strokeWidth = 6f, cap = StrokeCap.Round)
                }
                rotate(wiperAngle, pivot = Offset(w * 0.66f, h * 0.64f)) {
                    drawLine(Color(0xFF111318), Offset(w * 0.66f, h * 0.64f), Offset(w * 0.66f, h * 0.34f), strokeWidth = 6f, cap = StrokeCap.Round)
                }
            }

            // A-Pillars
            drawLine(Color(0xFF0E1218), Offset(0f, h * 0.62f), Offset(w * 0.10f, 0f), strokeWidth = 28f)
            drawLine(Color(0xFF0E1218), Offset(w, h * 0.62f), Offset(w * 0.90f, 0f), strokeWidth = 28f)

            // Dashboard matching customized interior color
            val dashColor = Color(engine.activeEntity.interiorHex)
            drawRoundRect(
                color = dashColor,
                topLeft = Offset(0f, h * 0.63f),
                size = Size(w, h * 0.42f),
                cornerRadius = CornerRadius(32f),
            )
            // Rear-view mirror
            drawRoundRect(Color(0xFF111827), Offset(w * 0.42f, h * 0.08f), Size(w * 0.16f, 22f), CornerRadius(6f))
            drawRoundRect(Color(0xFF1E3A5F), Offset(w * 0.43f, h * 0.09f), Size(w * 0.14f, 16f), CornerRadius(4f))

            // Illuminated Gauge Cluster behind steering wheel
            val wheelCx = w * 0.5f
            val wheelCy = h * 0.80f
            drawCircle(Color(0xFF0A0D13), 52f, Offset(wheelCx - 58f, h * 0.72f))
            drawArc(
                color = Color(0xFFFF8A00),
                startAngle = 140f,
                sweepAngle = 260f * engine.rpmNormalized,
                useCenter = false,
                topLeft = Offset(wheelCx - 102f, h * 0.72f - 44f),
                size = Size(88f, 88f),
                style = Stroke(6f, cap = StrokeCap.Round),
            )
            drawCircle(Color(0xFF0A0D13), 52f, Offset(wheelCx + 58f, h * 0.72f))
            drawArc(
                color = Color(0xFF00D4FF),
                startAngle = 140f,
                sweepAngle = 260f * (engine.speedUnits / 680f).coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(wheelCx + 14f, h * 0.72f - 44f),
                size = Size(88f, 88f),
                style = Stroke(6f, cap = StrokeCap.Round),
            )

            // Rotating Cockpit Steering Wheel!
            val wheelRad = min(w, h) * 0.19f
            rotate(degrees = engine.steerVisual * 115f, pivot = Offset(wheelCx, wheelCy)) {
                drawCircle(Color(0xFF171B22), wheelRad, Offset(wheelCx, wheelCy), style = Stroke(22f))
                drawCircle(Color(0xFF2E3747), wheelRad, Offset(wheelCx, wheelCy), style = Stroke(3f))
                // Saffron 12 o'clock marker
                drawRect(Color(0xFFFF8A00), Offset(wheelCx - 5f, wheelCy - wheelRad - 10f), Size(10f, 20f))
                // Spokes
                drawLine(Color(0xFF1E242E), Offset(wheelCx - wheelRad, wheelCy), Offset(wheelCx + wheelRad, wheelCy), strokeWidth = 18f)
                drawLine(Color(0xFF1E242E), Offset(wheelCx, wheelCy), Offset(wheelCx, wheelCy + wheelRad), strokeWidth = 18f)
                drawCircle(Color(0xFF11161F), wheelRad * 0.30f, Offset(wheelCx, wheelCy))
                drawCircle(Color(0xFFFF8A00), wheelRad * 0.08f, Offset(wheelCx, wheelCy))
            }
        }
    }

    private fun DrawScope.renderWeatherAndNightOverlay(engine: GameEngine) {
        val w = size.width
        val h = size.height
        val nightFactor = computeNightFactor(engine.timeOfDayHour)

        // Sunset / Sunrise warm golden wash
        if (engine.timeOfDayHour in 5.8f..7.8f || engine.timeOfDayHour in 17.0f..19.2f) {
            drawRect(Color(0x1AFF8A00))
        }
        // Night tint
        if (nightFactor > 0.1f) {
            val tunnelBoost = if (WorldMap.isInsideTunnel(engine.carX, engine.carY)) 0.25f else 0f
            drawRect(Color(0xFF040711).copy(alpha = (nightFactor * 0.34f + tunnelBoost).coerceAtMost(0.55f)))
        }
        // Cloudy overcast
        if (engine.weather == WeatherType.CLOUDY) {
            drawRect(Color(0x28334155))
        }
        // Atmospheric Fog
        if (engine.weather == WeatherType.FOG) {
            drawRect(
                Brush.verticalGradient(
                    colors = listOf(Color(0x66CBD5E1), Color(0x2294A3B8), Color(0x44CBD5E1)),
                ),
            )
        }
        // Animated Rain Streaks
        if (engine.weather == WeatherType.RAIN) {
            drawRect(Color(0x220F172A))
            val dropCount = if (engine.graphicsQuality == GraphicsQuality.LOW) 45 else 115
            for (i in 0 until dropCount) {
                val rx = engine.rainDrops[i * 3] * w
                val ry = engine.rainDrops[i * 3 + 1] * h
                val len = engine.rainDrops[i * 3 + 2] * h
                drawLine(
                    color = Color(0x77BAE6FD),
                    start = Offset(rx, ry),
                    end = Offset(rx - len * 0.24f, ry + len),
                    strokeWidth = 2f,
                )
            }
        }
    }

    private fun signalColor(state: Int): Color = when (state) {
        2 -> Color(0xFF00E676)
        1 -> Color(0xFFFFC107)
        else -> Color(0xFFFF3B30)
    }

    fun computeNightFactor(hour: Float): Float {
        return when {
            hour in 9f..16.5f -> 0f
            hour in 16.5f..20f -> ((hour - 16.5f) / 3.5f).coerceIn(0f, 1f)
            hour >= 20f || hour <= 5f -> 1f
            else -> (1f - (hour - 5f) / 4f).coerceIn(0f, 1f)
        }
    }

    private fun blendColor(a: Color, b: Color, t: Float): Color {
        val f = t.coerceIn(0f, 1f)
        return Color(
            red = a.red + (b.red - a.red) * f,
            green = a.green + (b.green - a.green) * f,
            blue = a.blue + (b.blue - a.blue) * f,
            alpha = a.alpha + (b.alpha - a.alpha) * f,
        )
    }
}
