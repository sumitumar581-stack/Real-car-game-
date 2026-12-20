package com.example.engine

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.engine.WorldRenderer.drawCarBody
import com.example.model.VehicleSpec

@Composable
fun GarageCarPreview(
    spec: VehicleSpec,
    paintHex: Long,
    wheelStyle: Int,
    spoilerStyle: Int,
    interiorHex: Long,
    headlightsOn: Boolean = true,
    doorOpen: Boolean = false,
    autoSpinAngle: Float = -25f,
    modifier: Modifier = Modifier,
) {
    var userAngle by remember { mutableFloatStateOf(autoSpinAngle) }

    Canvas(
        modifier = modifier
            .semantics { contentDescription = "Interactive vehicle turntable preview for ${spec.name}" }
            .testTag("garage_turntable_canvas")
            .pointerInput(Unit) {
                detectHorizontalDragGestures { _, dragAmount ->
                    userAngle = (userAngle + dragAmount * 0.5f) % 360f
                }
            },
    ) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.55f
        val turntableRx = (size.width * 0.36f).coerceAtMost(210f)
        val turntableRy = (size.height * 0.22f).coerceAtMost(78f)

        // Moody spotlight & glowing studio turntable ring
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(paintHex).copy(alpha = 0.25f), Color(0x5500D4FF), Color.Transparent),
                center = Offset(cx, cy + 16f),
                radius = turntableRx * 1.15f,
            ),
            topLeft = Offset(cx - turntableRx, cy - turntableRy + 16f),
            size = Size(turntableRx * 2f, turntableRy * 2f),
        )
        drawOval(
            color = Color(0x99FFFFFF),
            topLeft = Offset(cx - turntableRx, cy - turntableRy + 16f),
            size = Size(turntableRx * 2f, turntableRy * 2f),
            style = Stroke(width = 3f),
        )
        drawRoundRect(
            color = Color(interiorHex).copy(alpha = 0.65f),
            topLeft = Offset(cx - 56f, cy - turntableRy - 8f),
            size = Size(112f, 10f),
            cornerRadius = CornerRadius(5f),
        )

        // Scale up vehicle nicely for showcase
        val scale = (minOf(size.width, size.height) / 108f).coerceIn(1.8f, 3.2f)
        drawCarBody(
            x = cx,
            y = cy - 4f,
            angle = Math.toRadians(userAngle.toDouble()).toFloat(),
            length = spec.lengthUnits * scale,
            width = spec.widthUnits * scale,
            paint = Color(paintHex),
            bodyStyle = spec.bodyStyle,
            spoilerStyle = spoilerStyle,
            wheelStyle = wheelStyle,
            headlights = headlightsOn,
            brake = false,
            leftBlink = false,
            rightBlink = false,
            doorAnim = if (doorOpen) 1f else 0f,
            drawShadow = true,
            nightFactor = 0.65f,
            isThreeWheeler = spec.isThreeWheeler,
            roll = 0f,
        )
    }
}
