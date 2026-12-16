package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.SparkBadgePeach
import com.example.ui.theme.SparkInk
import com.example.ui.theme.SparkMeterGreen
import com.example.ui.theme.SparkMeterOrange
import com.example.ui.theme.SparkMeterRed
import com.example.ui.theme.SparkMeterYellow
import com.example.ui.theme.SparkOutline
import kotlin.math.roundToInt

/**
 * Gradient safety meter from green to red with a dynamically positioned
 * peach callout badge and pointer arrow driven by real AI assessment results.
 */
@Composable
fun ResultMeter(
    position: Float,
    badgeLabel: String,
    hasResult: Boolean,
    modifier: Modifier = Modifier
) {
    val targetPos = if (hasResult) position.coerceIn(0.08f, 0.92f) else 0.14f
    val animatedPos by animateFloatAsState(
        targetValue = targetPos,
        animationSpec = tween(durationMillis = 350),
        label = "meterPosition"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = if (hasResult) {
                    "Message check meter result: $badgeLabel"
                } else {
                    "Message check meter ready"
                }
            }
            .testTag("result_meter")
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }
            val badgeMaxWidthPx = with(density) { 150.dp.toPx() }
            val markerCenterX = widthPx * animatedPos
            val badgeX = (markerCenterX - badgeMaxWidthPx / 2f)
                .coerceIn(0f, (widthPx - badgeMaxWidthPx).coerceAtLeast(0f))

            Column(modifier = Modifier.fillMaxWidth()) {
                // Peach speech bubble badge above the bar
                Box(
                    modifier = Modifier
                        .offset { IntOffset(badgeX.roundToInt(), 0) }
                        .widthIn(min = 96.dp, max = 156.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(SparkBadgePeach)
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = badgeLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = Color(0xFF2B1C0B),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            )
                        }
                        // Downward triangle pointer
                        Canvas(modifier = Modifier.size(width = 14.dp, height = 7.dp)) {
                            val path = Path().apply {
                                moveTo(0f, 0f)
                                lineTo(size.width, 0f)
                                lineTo(size.width / 2f, size.height)
                                close()
                            }
                            drawPath(path = path, color = SparkBadgePeach)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Gradient bar + directional pointer arrow
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        SparkMeterGreen,
                                        SparkMeterYellow,
                                        SparkMeterOrange,
                                        SparkMeterRed
                                    )
                                )
                            )
                    )

                    val arrowOffsetPx = (markerCenterX - with(density) { 14.dp.toPx() })
                        .coerceIn(0f, (widthPx - with(density) { 28.dp.toPx() }).coerceAtLeast(0f))

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = SparkOutline,
                        modifier = Modifier
                            .offset { IntOffset(arrowOffsetPx.roundToInt(), 0) }
                            .size(26.dp)
                    )
                }
            }
        }
    }
}
