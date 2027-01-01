package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SafetyAmber
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SpaceGroteskFontFamily
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// Exact colors sampled from the user's compass reference image
val CompassRingGray = Color(0xFF868686)
val CompassNeedleCyan = Color(0xFF2FA6C8)

@Composable
fun MiniCompassDial(
    azimuthDegrees: Float,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    accentColor: Color = CompassNeedleCyan,
) {
    val norm = ((azimuthDegrees % 360f) + 360f).roundToInt() % 360
    val textMeasurer = rememberTextMeasurer()

    val cardinals = remember {
        listOf(
            "N" to 0f,
            "E" to 90f,
            "S" to 180f,
            "W" to 270f,
        )
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val strokeW = r * 0.28f
            val midR = r - strokeW / 2f
            val innerR = r - strokeW

            // Subtle translucent center fill so the cyan needle stays crisp on any background
            drawCircle(
                color = Color.Black.copy(alpha = 0.28f),
                radius = innerR,
                center = center,
            )

            // Thick flat matte gray ring matching reference
            drawCircle(
                color = CompassRingGray,
                radius = midR,
                center = center,
                style = Stroke(width = strokeW),
            )

            // Hairline inner/outer contrast border for sunlight clarity
            drawCircle(
                color = Color.White.copy(alpha = 0.18f),
                radius = r - 0.5f,
                center = center,
                style = Stroke(width = 0.6.dp.toPx()),
            )

            // Sharp elongated cyan triangle needle pointing UP (fixed to camera heading)
            val needleTipY = center.y - innerR + 1.5.dp.toPx()
            val needleBaseY = center.y + innerR * 0.18f
            val needleHalfW = innerR * 0.19f
            val needlePath = Path().apply {
                moveTo(center.x, needleTipY)
                lineTo(center.x - needleHalfW, needleBaseY)
                lineTo(center.x + needleHalfW, needleBaseY)
                close()
            }
            drawPath(path = needlePath, color = accentColor)

            // Subtle upright degree readout tucked below the cyan triangle base
            val degreeText = String.format(Locale.US, "%03d°", norm)
            val degreeStyle = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.155f).sp,
                color = Color.White,
                fontFeatureSettings = "tnum",
            )
            val degreeMeasured = textMeasurer.measure(degreeText, degreeStyle)
            drawText(
                textLayoutResult = degreeMeasured,
                topLeft = Offset(
                    x = center.x - degreeMeasured.size.width / 2f,
                    y = needleBaseY + (innerR - (needleBaseY - center.y) - degreeMeasured.size.height) * 0.42f,
                ),
            )

            // Upright bold white cardinal letters (N, E, S, W) orbiting smoothly along the gray ring
            val letterStyle = TextStyle(
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.145f).sp,
                color = Color.White,
            )
            for ((letter, angleDeg) in cardinals) {
                val rad = (angleDeg - azimuthDegrees) * PI / 180.0
                val lx = center.x + (sin(rad) * midR).toFloat()
                val ly = center.y - (cos(rad) * midR).toFloat()
                val measured = textMeasurer.measure(letter, letterStyle)
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(
                        x = lx - measured.size.width / 2f,
                        y = ly - measured.size.height / 2f,
                    ),
                )
            }
        }
    }
}

@Composable
fun HorizonLevelBar(
    rollDegrees: Float,
    modifier: Modifier = Modifier,
) {
    val clampedRoll = rollDegrees.coerceIn(-45f, 45f)
    val isLevel = abs(clampedRoll) <= 1.8f
    val barColor by animateColorAsState(
        targetValue = if (isLevel) SignalEmerald else SafetyAmber.copy(alpha = 0.85f),
        label = "level_color",
    )

    Canvas(
        modifier = modifier
            .width(148.dp)
            .height(24.dp),
    ) {
        val cy = size.height / 2f
        val cx = size.width / 2f
        val halfGap = 14.dp.toPx()

        drawLine(
            color = Color.White.copy(alpha = 0.55f),
            start = Offset(0f, cy),
            end = Offset(18.dp.toPx(), cy),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Color.White.copy(alpha = 0.55f),
            start = Offset(size.width - 18.dp.toPx(), cy),
            end = Offset(size.width, cy),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round,
        )

        rotate(degrees = -clampedRoll, pivot = Offset(cx, cy)) {
            drawLine(
                color = barColor,
                start = Offset(cx - 46.dp.toPx(), cy),
                end = Offset(cx - halfGap, cy),
                strokeWidth = if (isLevel) 2.2.dp.toPx() else 1.6.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = barColor,
                start = Offset(cx + halfGap, cy),
                end = Offset(cx + 46.dp.toPx(), cy),
                strokeWidth = if (isLevel) 2.2.dp.toPx() else 1.6.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        drawCircle(
            color = barColor,
            radius = if (isLevel) 3.dp.toPx() else 2.2.dp.toPx(),
            center = Offset(cx, cy),
        )
    }
}

@Composable
fun RuleOfThirdsGrid(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val lineColor = Color.White.copy(alpha = 0.24f)
        val stroke = 0.8.dp.toPx()

        drawLine(lineColor, Offset(w / 3f, 0f), Offset(w / 3f, h), stroke)
        drawLine(lineColor, Offset(w * 2f / 3f, 0f), Offset(w * 2f / 3f, h), stroke)

        drawLine(lineColor, Offset(0f, h / 3f), Offset(w, h / 3f), stroke)
        drawLine(lineColor, Offset(0f, h * 2f / 3f), Offset(w, h * 2f / 3f), stroke)

        val cx = w / 2f
        val cy = h / 2f
        val arm = 10.dp.toPx()
        val crossColor = Color.White.copy(alpha = 0.38f)
        drawLine(crossColor, Offset(cx - arm, cy), Offset(cx + arm, cy), 1.dp.toPx())
        drawLine(crossColor, Offset(cx, cy - arm), Offset(cx, cy + arm), 1.dp.toPx())
    }
}
