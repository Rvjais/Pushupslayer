package com.example.pushupsslayer.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.pushupsslayer.domain.pose.LandmarkType
import com.example.pushupsslayer.domain.pose.PoseFrame
import com.example.pushupsslayer.ui.theme.ArenaColors
import kotlin.math.roundToInt

@Composable
fun ArenaCard(
    modifier: Modifier = Modifier,
    containerColor: Color = ArenaColors.Card,
    borderColor: Color = ArenaColors.Border,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content,
        )
    }
}

@Composable
fun PrimaryArenaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = ArenaColors.Primary,
            contentColor = ArenaColors.TextPrimary,
            disabledContainerColor = ArenaColors.Elevated,
            disabledContentColor = ArenaColors.TextMuted,
        ),
        contentPadding = PaddingValues(horizontal = 20.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
fun SecondaryArenaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ArenaColors.Border),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = ArenaColors.Elevated,
            contentColor = ArenaColors.TextPrimary,
        ),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
fun StatusBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold,
        )
    }
}

/**
 * Fiery Moving Battle Bar matching the esports HUD concept:
 * crimson left energy vs amber-orange right energy with a glowing spark clash orb.
 */
@Composable
fun MovingBattleBar(
    myLabel: String,
    myScore: Int,
    opponentLabel: String,
    opponentScore: Int,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val total = myScore + opponentScore
    val targetFraction = if (total <= 0) 0.5f else (myScore.toFloat() / total.toFloat()).coerceIn(0.10f, 0.90f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 180),
        label = "battle_bar_fraction",
    )
    var barWidthPx by remember { mutableIntStateOf(0) }
    val orbSizePx = with(LocalDensity.current) { 18.dp.toPx() }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "$myLabel: $myScore",
                style = MaterialTheme.typography.labelSmall,
                color = ArenaColors.TextPrimary,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "$opponentLabel: $opponentScore",
                style = MaterialTheme.typography.labelSmall,
                color = ArenaColors.Secondary,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .onSizeChanged { barWidthPx = it.width },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(ArenaColors.Elevated)
                    .border(1.dp, ArenaColors.BorderCrimson, RoundedCornerShape(5.dp)),
            ) {
                Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedFraction)
                            .fillMaxHeight()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(ArenaColors.PrimaryDeep, ArenaColors.Primary, ArenaColors.Secondary),
                                ),
                            ),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(ArenaColors.EmberGold.copy(alpha = 0.7f), ArenaColors.Card),
                                ),
                            ),
                    )
                }
            }

            if (barWidthPx > 0) {
                val offsetX = (barWidthPx * animatedFraction - orbSizePx / 2f)
                    .roundToInt()
                    .coerceIn(0, (barWidthPx - orbSizePx.roundToInt()).coerceAtLeast(0))
                Box(
                    modifier = Modifier
                        .offset { IntOffset(offsetX, 0) }
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color.White, ArenaColors.EmberGold, ArenaColors.Primary),
                            ),
                        )
                        .border(1.5.dp, Color.White.copy(alpha = 0.9f), CircleShape),
                )
            }
        }
    }
}

/**
 * Draws glowing crimson skeleton lines + bright white/red joint nodes
 * matching the live camera overlay in the IRON ARENA visual direction.
 *
 * Uses the same FILL_CENTER scale + center-crop transform as PreviewView so
 * landmarks lock onto the rendered camera image regardless of viewport aspect ratio.
 */
@Composable
fun PoseOverlayCanvas(
    poseFrame: PoseFrame?,
    isPositiveForm: Boolean,
    modifier: Modifier = Modifier,
) {
    val lineColor = if (isPositiveForm) ArenaColors.Primary else ArenaColors.Warning
    val glowColor = if (isPositiveForm) ArenaColors.Secondary else ArenaColors.Warning
    Canvas(modifier = modifier) {
        val frame = poseFrame ?: return@Canvas
        val landmarks = frame.landmarks
        val imgW = frame.imageWidth.coerceAtLeast(1).toFloat()
        val imgH = frame.imageHeight.coerceAtLeast(1).toFloat()
        val scale = maxOf(size.width / imgW, size.height / imgH)
        val scaledW = imgW * scale
        val scaledH = imgH * scale
        val offsetX = (scaledW - size.width) / 2f
        val offsetY = (scaledH - size.height) / 2f

        fun mapPoint(x: Float, y: Float): Offset = Offset(
            x = x * scaledW - offsetX,
            y = y * scaledH - offsetY,
        )

        val connections = listOf(
            LandmarkType.LEFT_SHOULDER to LandmarkType.LEFT_ELBOW,
            LandmarkType.LEFT_ELBOW to LandmarkType.LEFT_WRIST,
            LandmarkType.RIGHT_SHOULDER to LandmarkType.RIGHT_ELBOW,
            LandmarkType.RIGHT_ELBOW to LandmarkType.RIGHT_WRIST,
            LandmarkType.LEFT_SHOULDER to LandmarkType.RIGHT_SHOULDER,
            LandmarkType.LEFT_SHOULDER to LandmarkType.LEFT_HIP,
            LandmarkType.RIGHT_SHOULDER to LandmarkType.RIGHT_HIP,
            LandmarkType.LEFT_HIP to LandmarkType.RIGHT_HIP,
            LandmarkType.LEFT_HIP to LandmarkType.LEFT_KNEE,
            LandmarkType.LEFT_KNEE to LandmarkType.LEFT_ANKLE,
            LandmarkType.RIGHT_HIP to LandmarkType.RIGHT_KNEE,
            LandmarkType.RIGHT_KNEE to LandmarkType.RIGHT_ANKLE,
        )

        connections.forEach { (startType, endType) ->
            val a = landmarks[startType]
            val b = landmarks[endType]
            if (a != null && b != null && a.confidence >= 0.28f && b.confidence >= 0.28f) {
                val p1 = mapPoint(a.x, a.y)
                val p2 = mapPoint(b.x, b.y)
                drawLine(
                    color = glowColor.copy(alpha = 0.35f),
                    start = p1,
                    end = p2,
                    strokeWidth = 12f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = lineColor,
                    start = p1,
                    end = p2,
                    strokeWidth = 5f,
                    cap = StrokeCap.Round,
                )
            }
        }

        landmarks.values.forEach { lm ->
            if (lm.confidence >= 0.28f) {
                val center = mapPoint(lm.x, lm.y)
                drawCircle(
                    color = lineColor.copy(alpha = 0.45f),
                    radius = 12f,
                    center = center,
                )
                drawCircle(
                    color = Color.White,
                    radius = 6f,
                    center = center,
                )
            }
        }
    }
}
