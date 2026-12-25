package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.toPersianDigits
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltStroke
import com.example.ui.theme.BrakeRed
import com.example.ui.theme.Firoozeh
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.cos
import kotlin.math.sin

/**
 * Sporty analog needle speedometer dial with glowing arc, Persian numerals,
 * redline zone, smooth spring-damped needle, and crisp digital speed readout.
 */
@Composable
fun AnalogSpeedometer(
    speedKmh: Int,
    nitroActive: Boolean,
    modifier: Modifier = Modifier,
    diameter: Dp = 114.dp,
    maxSpeedKmh: Int = 260,
) {
    val clampedSpeed = speedKmh.coerceIn(0, maxSpeedKmh).toFloat()
    val animatedSpeed by animateFloatAsState(
        targetValue = clampedSpeed,
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "speedometer_needle",
    )

    val textMeasurer = rememberTextMeasurer()
    val labelBaseStyle = TextStyle(
        fontFamily = MaterialTheme.typography.labelSmall.fontFamily,
        fontSize = 8.5.sp,
        fontWeight = FontWeight.Bold,
    )

    val startAngle = 140f
    val sweepTotal = 260f

    Box(
        modifier = modifier
            .size(diameter)
            .testTag("analog_speedometer"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val side = size.minDimension
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val radius = side * 0.47f

            // Translucent dark glass dial background
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xE8162133),
                        AsphaltDeep.copy(alpha = 0.90f),
                    ),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )

            // Outer bezel ring (glows cyan during Nitro or red at redline)
            val bezelColor = when {
                nitroActive -> Firoozeh
                animatedSpeed >= 200f -> BrakeRed.copy(alpha = 0.85f)
                else -> AsphaltStroke.copy(alpha = 0.95f)
            }
            drawCircle(
                color = bezelColor,
                radius = radius,
                center = center,
                style = Stroke(width = if (nitroActive) 3.dp.toPx() else 2.dp.toPx()),
            )

            val arcStroke = 4.dp.toPx()
            val arcRadius = radius - 6.dp.toPx()
            val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)

            // Dim background track arc
            drawArc(
                color = Color.White.copy(alpha = 0.10f),
                startAngle = startAngle,
                sweepAngle = sweepTotal,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = arcStroke, cap = StrokeCap.Round),
            )

            // Redline arc hint (200..260 km/h)
            val redlineFraction = 200f / maxSpeedKmh.toFloat()
            drawArc(
                color = BrakeRed.copy(alpha = 0.45f),
                startAngle = startAngle + sweepTotal * redlineFraction,
                sweepAngle = sweepTotal * (1f - redlineFraction),
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = arcStroke, cap = StrokeCap.Round),
            )

            // Active progress glow arc
            val progressFrac = (animatedSpeed / maxSpeedKmh.toFloat()).coerceIn(0f, 1f)
            if (progressFrac > 0.005f) {
                val activeColor = when {
                    nitroActive -> Firoozeh
                    animatedSpeed >= 200f -> BrakeRed
                    animatedSpeed >= 130f -> SaffronGold
                    else -> Firoozeh
                }
                drawArc(
                    color = activeColor,
                    startAngle = startAngle,
                    sweepAngle = sweepTotal * progressFrac,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = arcStroke, cap = StrokeCap.Round),
                )
            }

            // Tick marks (every 10 km/h minor, every 20 km/h major) + Persian numerals every 40 km/h
            val tickOuterR = arcRadius - 4.dp.toPx()
            for (v in 0..maxSpeedKmh step 10) {
                val isMajor = v % 20 == 0
                val isLabel = v % 40 == 0
                val frac = v.toFloat() / maxSpeedKmh.toFloat()
                val deg = startAngle + sweepTotal * frac
                val rad = Math.toRadians(deg.toDouble()).toFloat()
                val cosA = cos(rad)
                val sinA = sin(rad)

                val tickLen = if (isMajor) 6.5.dp.toPx() else 3.5.dp.toPx()
                val tickInnerR = tickOuterR - tickLen
                val tickColor = when {
                    v >= 200 -> BrakeRed
                    isMajor -> TextPrimary.copy(alpha = 0.92f)
                    else -> TextSecondary.copy(alpha = 0.45f)
                }

                drawLine(
                    color = tickColor,
                    start = Offset(center.x + cosA * tickInnerR, center.y + sinA * tickInnerR),
                    end = Offset(center.x + cosA * tickOuterR, center.y + sinA * tickOuterR),
                    strokeWidth = if (isMajor) 1.7.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round,
                )

                if (isLabel) {
                    val textR = tickInnerR - 8.5.dp.toPx()
                    val labelLayout = textMeasurer.measure(
                        text = v.toPersianDigits(),
                        style = labelBaseStyle.copy(
                            color = if (v >= 200) BrakeRed else TextPrimary.copy(alpha = 0.85f),
                        ),
                    )
                    val tx = center.x + cosA * textR - labelLayout.size.width * 0.5f
                    val ty = center.y + sinA * textR - labelLayout.size.height * 0.5f
                    drawText(
                        textLayoutResult = labelLayout,
                        topLeft = Offset(tx, ty),
                    )
                }
            }

            // Analog needle
            val needleDeg = startAngle + sweepTotal * progressFrac
            val needleRad = Math.toRadians(needleDeg.toDouble()).toFloat()
            val nCos = cos(needleRad)
            val nSin = sin(needleRad)
            val needleLen = radius * 0.67f
            val tailLen = radius * 0.16f
            val needleTip = Offset(center.x + nCos * needleLen, center.y + nSin * needleLen)
            val needleTail = Offset(center.x - nCos * tailLen, center.y - nSin * tailLen)
            val needleColor = if (nitroActive) Firoozeh else Color(0xFFFF4D5A)

            // Subtle needle glow shadow
            drawLine(
                color = needleColor.copy(alpha = 0.35f),
                start = needleTail,
                end = needleTip,
                strokeWidth = 5.5.dp.toPx(),
                cap = StrokeCap.Round,
            )
            // Main needle body
            drawLine(
                color = needleColor,
                start = needleTail,
                end = needleTip,
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Round,
            )
            // Crisp bright needle core
            drawLine(
                color = Color.White.copy(alpha = 0.85f),
                start = center,
                end = Offset(center.x + nCos * needleLen * 0.88f, center.y + nSin * needleLen * 0.88f),
                strokeWidth = 1.dp.toPx(),
                cap = StrokeCap.Round,
            )

            // Center metallic pin cap
            drawCircle(color = AsphaltStroke, radius = 6.5.dp.toPx(), center = center)
            drawCircle(color = if (nitroActive) Firoozeh else SaffronGold, radius = 4.dp.toPx(), center = center)
            drawCircle(color = AsphaltDeep, radius = 1.8.dp.toPx(), center = center)
        }

        // Crisp Persian digital speed readout nestled in the bottom gap of the dial
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 11.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy((-3).dp),
        ) {
            Text(
                text = speedKmh.toPersianDigits(),
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (nitroActive) Firoozeh else if (speedKmh >= 200) BrakeRed else TextPrimary,
                lineHeight = 16.sp,
            )
            Text(
                text = "کیلومتر",
                fontSize = 7.5.sp,
                color = TextSecondary,
                lineHeight = 9.sp,
            )
        }
    }
}
