package com.justneel.pickleballtally

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.LinearGradient
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.tooling.preview.Preview
import com.justneel.pickleballtally.ui.theme.errorDark
import com.justneel.pickleballtally.ui.theme.primaryContainerDark
import com.justneel.pickleballtally.ui.theme.secondaryContainerDark
import com.justneel.pickleballtally.ui.theme.tertiaryContainerDark
import kotlin.math.cos
import kotlin.math.sin
import kotlin.text.equals

//@WearPreviewDevices
@Preview(
    widthDp = 200, heightDp = 200
)
@Composable
fun HeartRateZonePreview() {
    HeartRateZoneUI(
        HeartState(
            supportsHeartRate = true,
            currentHeartRate = 130,
        ),
        dimMode = false,
    )
}

private val totalSweep = 80f

private val activeZoneStrokeWidth = 24f
private val inActiveZoneStrokeWidth = 16f
private val angleBetweenZones = 8f
private val angleBetweenZoneAndHeart = 8f
private val anglePerZone = (totalSweep - (HeartState.NUM_ZONES - 1) * angleBetweenZones) / HeartState.NUM_ZONES

fun getZoneColor(zoneNum: Int) : Color {
    return when (zoneNum) {
        -1 -> errorDark
        0 -> Color(0xFF409db0)
        1 -> Color(0xFF01af50)
        2 -> Color(0xFFffd966)
        3 -> Color(0xFFff5050)

        else -> throw IllegalArgumentException()
    }
}
fun getZoneBrush(zoneNum: Int, active: Boolean): Brush {
    if (!active) {
        return SolidColor(Color(0xFF2d3130))
    }
    return SolidColor(getZoneColor(zoneNum))
}

@Composable
fun HeartRateZoneUI(state: HeartState, dimMode: Boolean) {
    if (!state.supportsHeartRate) {
        return
    }

    val infiniteTransition = rememberInfiniteTransition()

    val heartScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = .9f,
        animationSpec = infiniteRepeatable(
            animation = tween(300, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "heartScale"
    )
    val heartIcon = rememberVectorPainter(image = Icons.Filled.Favorite)
    Canvas(modifier = Modifier.fillMaxSize()) {

        inset(horizontal = activeZoneStrokeWidth / 2 + 4f, activeZoneStrokeWidth / 2 + 4f) {
            DrawZones(state)

            if (state.registeredForEvents) {
                val zoneIndex = state.getActiveZone()
                val zone = state.zones[zoneIndex]
                val circleRadius = size.minDimension / 2f

                var circleOffset = Offset(x = size.minDimension / 2, y = size.minDimension / 2)

                val zoneStartAngle = when (zoneIndex) {
                    0 -> anglePerZone * 2 + angleBetweenZones * 1.5
                    1 -> anglePerZone + angleBetweenZones / 2.0
                    2 -> angleBetweenZones / 2.0
                    3 -> anglePerZone + angleBetweenZones * 1.5
                    else -> throw IllegalArgumentException()
                }

                val anglePerBeat = anglePerZone / (zone.last - zone.first).toFloat()
                val angleOffset = anglePerBeat * (state.currentHeartRate - zone.first)

                val finalAngle =
                    if (zoneIndex < 2) zoneStartAngle - angleOffset else zoneStartAngle + angleOffset

                val yDirection = if (zoneIndex < 2) 1 else -1
                circleOffset =
                    circleOffset.copy(y = (circleOffset.y + (sin(Math.toRadians(finalAngle)) * circleRadius * yDirection)).toFloat())

                circleOffset =
                    circleOffset.copy(x = (circleOffset.x - cos(Math.toRadians(finalAngle)) * (circleRadius)).toFloat())

                drawCircle(
                    brush = SolidColor(Color.Black),
                    radius = activeZoneStrokeWidth / 2,
                    center = circleOffset,
                )
                drawCircle(
                    brush = SolidColor(Color.White),
                    radius = activeZoneStrokeWidth / 2 - 4f,
                    center = circleOffset,
                )

                var heartCenter = Offset(circleRadius, circleRadius)
                val heartAngle =
                    anglePerZone * 2 + angleBetweenZones * 1.5 + angleBetweenZoneAndHeart
                heartCenter = heartCenter.copy(
                    y = (heartCenter.y - sin(Math.toRadians(heartAngle)) * circleRadius).toFloat(),
                    x = (heartCenter.x - cos(Math.toRadians(heartAngle)) * circleRadius).toFloat()
                )
                val heartSize = if (dimMode) 24f else 24f * heartScale

                val heartOffset = heartCenter.copy(
                    x = heartCenter.x - heartSize / 2,
                    y = heartCenter.y - heartSize / 2
                )

                translate(left = heartOffset.x, top = heartOffset.y) {
                    with(heartIcon) {
                        draw(
                            Size(heartSize, heartSize),
                            colorFilter = ColorFilter.tint(getZoneColor(state.getActiveZone()))
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.DrawZones(state: HeartState) {
    val activeZoneNum = state.getActiveZone()
    val beginningMiddleAngle = 180f

    var isZoneActive = activeZoneNum.equals(2)
    drawArc(
        brush = getZoneBrush(2, isZoneActive),
        startAngle = beginningMiddleAngle + angleBetweenZones / 2,
        sweepAngle = anglePerZone,
        useCenter = false,
        style = Stroke(
            if (isZoneActive) activeZoneStrokeWidth else inActiveZoneStrokeWidth,
            cap = StrokeCap.Round
        ),
    )

    isZoneActive = activeZoneNum.equals(3)
    drawArc(
        brush = getZoneBrush(3, isZoneActive),
        startAngle = beginningMiddleAngle + angleBetweenZones / 2 + anglePerZone + angleBetweenZones,
        sweepAngle = anglePerZone,
        useCenter = false,
        style = Stroke(
            if (isZoneActive) activeZoneStrokeWidth else inActiveZoneStrokeWidth,
            cap = StrokeCap.Round
        ),
    )

    isZoneActive = activeZoneNum.equals(1)
    drawArc(
        brush = getZoneBrush(1, isZoneActive),
        startAngle = beginningMiddleAngle - angleBetweenZones / 2,
        sweepAngle = -anglePerZone,
        useCenter = false,
        style = Stroke(
            if (isZoneActive) activeZoneStrokeWidth else inActiveZoneStrokeWidth,
            cap = StrokeCap.Round
        ),
    )

    isZoneActive = activeZoneNum.equals(0)
    drawArc(
        brush = getZoneBrush(0, isZoneActive),
        startAngle = beginningMiddleAngle - angleBetweenZones / 2 - anglePerZone - angleBetweenZones,
        sweepAngle = -anglePerZone,
        useCenter = false,
        style = Stroke(
            if (isZoneActive) activeZoneStrokeWidth else inActiveZoneStrokeWidth,
            cap = StrokeCap.Round
        ),
    )
}
