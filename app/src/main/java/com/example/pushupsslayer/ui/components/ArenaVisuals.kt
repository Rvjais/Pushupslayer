package com.example.pushupsslayer.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LinearGradient
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pushupsslayer.R
import com.example.pushupsslayer.domain.model.BadgeTier
import com.example.pushupsslayer.domain.model.MainDestination
import com.example.pushupsslayer.ui.theme.ArenaColors
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

enum class RpgButtonVariant {
    CRIMSON,
    GOLD,
    IRON,
    EMERALD,
    LOCKED,
}

fun chamferedShape(cutDp: Dp = 14.dp): Shape = GenericShape { size, _ ->
    val cut = (size.minDimension * 0.16f).coerceAtMost(cutDp.value * 3f)
    moveTo(cut, 0f)
    lineTo(size.width - cut, 0f)
    lineTo(size.width, cut)
    lineTo(size.width, size.height - cut)
    lineTo(size.width - cut, size.height)
    lineTo(cut, size.height)
    lineTo(0f, size.height - cut)
    lineTo(0f, cut)
    close()
}

fun lavaSlabShape(cutXDp: Dp = 16.dp): Shape = GenericShape { size, _ ->
    val cutX = (cutXDp.value * 2.6f).coerceAtMost(size.width * 0.18f)
    val cutY = size.height * 0.24f
    moveTo(cutX, 0f)
    lineTo(size.width - cutX, 0f)
    lineTo(size.width, cutY)
    lineTo(size.width, size.height - cutY)
    lineTo(size.width - cutX, size.height)
    lineTo(cutX, size.height)
    lineTo(0f, size.height - cutY)
    lineTo(0f, cutY)
    close()
}

fun octagonMedallionShape(): Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(w * 0.29f, 0f)
    lineTo(w * 0.71f, 0f)
    lineTo(w, h * 0.29f)
    lineTo(w, h * 0.71f)
    lineTo(w * 0.71f, h)
    lineTo(w * 0.29f, h)
    lineTo(0f, h * 0.71f)
    lineTo(0f, h * 0.29f)
    close()
}

@Composable
fun ArenaForgeBackdrop(
    showCitadelSilhouette: Boolean = false,
    showEmbers: Boolean = true,
    reducedMotion: Boolean = false,
    modifier: Modifier = Modifier,
    backgroundLayer: (@Composable BoxScope.() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val drift = if (showEmbers && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "ember_drift")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "ember_phase",
        ).value
    } else {
        0f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ArenaColors.Background),
    ) {
        if (backgroundLayer != null) {
            backgroundLayer()
        } else {
            Image(
                painter = painterResource(id = R.drawable.bg_arena_citadel),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = if (showCitadelSilhouette) {
                                listOf(
                                    ArenaColors.Background.copy(alpha = 0.56f),
                                    ArenaColors.Background.copy(alpha = 0.36f),
                                    ArenaColors.Background.copy(alpha = 0.72f),
                                )
                            } else {
                                listOf(
                                    ArenaColors.Background.copy(alpha = 0.72f),
                                    ArenaColors.Background.copy(alpha = 0.60f),
                                    ArenaColors.Background.copy(alpha = 0.80f),
                                )
                            },
                        ),
                    ),
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Top molten crimson radial underglow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ArenaColors.Primary.copy(alpha = if (showCitadelSilhouette) 0.24f else 0.16f),
                            ArenaColors.Secondary.copy(alpha = if (showCitadelSilhouette) 0.08f else 0.04f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.08f),
                        radius = size.width * 0.96f,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.08f),
                    radius = size.width * 0.96f,
                )

                // Bottom orange ember underglow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ArenaColors.Secondary.copy(alpha = 0.14f),
                            ArenaColors.Primary.copy(alpha = 0.06f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.96f),
                        radius = size.width * 0.84f,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.96f),
                    radius = size.width * 0.84f,
                )

                if (showEmbers) {
                    val emberSeeds = listOf(
                        Triple(0.10f, 0.28f, 4.2f),
                        Triple(0.22f, 0.78f, 3.0f),
                        Triple(0.31f, 0.16f, 3.5f),
                        Triple(0.44f, 0.86f, 4.6f),
                        Triple(0.58f, 0.64f, 2.8f),
                        Triple(0.66f, 0.21f, 3.8f),
                        Triple(0.77f, 0.72f, 4.0f),
                        Triple(0.88f, 0.35f, 3.2f),
                        Triple(0.92f, 0.83f, 4.4f),
                        Triple(0.16f, 0.58f, 3.1f),
                    )
                    emberSeeds.forEachIndexed { idx, (fx, fy, r) ->
                        val animatedY = (fy - drift + (idx * 0.11f)) % 1f
                        val swayX = fx + sin((drift * 6.28f + idx).toDouble()).toFloat() * 0.015f
                        val pos = Offset(size.width * swayX, size.height * animatedY)
                        val color = when (idx % 3) {
                            0 -> Color(0xFFFEF08A)
                            1 -> ArenaColors.Secondary
                            else -> ArenaColors.Primary
                        }
                        drawCircle(
                            color = color.copy(alpha = 0.52f),
                            radius = r,
                            center = pos,
                        )
                    }
                }
            }
        }
        content()
    }
}

private data class VolcanicHotspot(
    val x: Float,
    val y: Float,
    val radiusFraction: Float,
    val phase: Float,
)

private data class VolcanicEmber(
    val x0: Float,
    val y0: Float,
    val speed: Int,
    val sizeDp: Float,
    val swayAmp: Float,
    val swayFreq: Int,
    val phase: Float,
    val hue: Color,
)

private data class VolcanicSmoke(
    val x0: Float,
    val y0: Float,
    val radiusFraction: Float,
    val driftX: Float,
    val phase: Float,
    val alpha: Float,
)

private val DEFAULT_VOLCANIC_HOTSPOTS = listOf(
    VolcanicHotspot(0.50f, 0.35f, 0.08f, 0.0f), // Helmet visor
    VolcanicHotspot(0.49f, 0.42f, 0.06f, 1.2f), // Chest emblem
    VolcanicHotspot(0.21f, 0.62f, 0.14f, 0.6f), // Flaming sword blade
    VolcanicHotspot(0.24f, 0.49f, 0.14f, 2.1f), // Left lava waterfall
    VolcanicHotspot(0.78f, 0.45f, 0.14f, 3.4f), // Right lava waterfall
    VolcanicHotspot(0.77f, 0.22f, 0.13f, 4.5f), // Volcano peak
    VolcanicHotspot(0.78f, 0.65f, 0.15f, 1.8f), // Bottom right fire
)

private fun seededUnit(i: Int, n: Int, mul: Double = 127.1, offset: Double = 311.7): Float {
    val raw = sin(i * mul + n * offset) * 43758.5453
    return (raw - floor(raw)).toFloat()
}

private val VOLCANIC_EMBERS: List<VolcanicEmber> = List(95) { i ->
    val s1 = seededUnit(i, 1)
    val s2 = seededUnit(i, 2)
    val s3 = seededUnit(i, 3)
    val s4 = seededUnit(i, 4)
    val s5 = seededUnit(i, 5)
    val s6 = seededUnit(i, 6)
    val s7 = seededUnit(i, 7)
    val s8 = seededUnit(i, 8)
    VolcanicEmber(
        x0 = s1,
        y0 = s2,
        speed = (s3 * 2f).toInt() + 1,
        sizeDp = 1.2f + s4 * 3.0f,
        swayAmp = 0.012f + s5 * 0.03f,
        swayFreq = (s6 * 2f).toInt() + 1,
        phase = s7 * (2f * PI.toFloat()),
        hue = when {
            s8 > 0.35f -> Color(0xFFFF6B35)
            s8 > 0.15f -> Color(0xFFFF3030)
            else -> Color(0xFFFFF3B0)
        },
    )
}

private val VOLCANIC_SMOKES: List<VolcanicSmoke> = List(16) { i ->
    val s1 = seededUnit(i, 1, mul = 269.5, offset = 183.3)
    val s2 = seededUnit(i, 2, mul = 269.5, offset = 183.3)
    val s3 = seededUnit(i, 3, mul = 269.5, offset = 183.3)
    val s4 = seededUnit(i, 4, mul = 269.5, offset = 183.3)
    val s5 = seededUnit(i, 5, mul = 269.5, offset = 183.3)
    val s6 = seededUnit(i, 6, mul = 269.5, offset = 183.3)
    VolcanicSmoke(
        x0 = s1,
        y0 = 0.68f + s2 * 0.35f,
        radiusFraction = 0.16f + s3 * 0.18f,
        driftX = (if (s4 > 0.5f) 1f else -1f) * 0.15f,
        phase = s5 * (2f * PI.toFloat()),
        alpha = 0.16f + s6 * 0.18f,
    )
}

/**
 * Animated Volcanic Warrior Backdrop reproducing the IRON ARENA Volcanic FX pipeline:
 * breathing camera zoom, additive molten hotspot pulse, firelight flicker, drifting lower
 * volcanic smoke, and seamless rising embers over the Spartan warrior background artwork.
 */
@Composable
fun VolcanicWarriorBackdrop(
    @DrawableRes imageRes: Int,
    reducedMotion: Boolean = false,
    embersStrength: Float = 0.75f,
    glowStrength: Float = 0.70f,
    smokeStrength: Float = 0.55f,
    flickerStrength: Float = 0.45f,
    zoomStrength: Float = 0.35f,
    topScrimAlpha: Float = 0.48f,
    midScrimAlpha: Float = 0.20f,
    bottomScrimAlpha: Float = 0.72f,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val t = if (!reducedMotion) {
        val transition = rememberInfiniteTransition(label = "volcanic_warrior_loop")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "volcanic_loop_t",
        ).value
    } else {
        0f
    }

    val tau = (2.0 * PI).toFloat()
    val angle = t * tau
    val zoomScale = 1f + zoomStrength * 0.045f * (0.5f - 0.5f * cos(angle))
    val panYFraction = zoomStrength * 0.008f * sin(angle)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ArenaColors.Background)
            .clipToBounds(),
    ) {
        // 1. Base Spartan Warrior image with seamless breathing camera zoom & subtle pan
        Image(
            painter = painterResource(id = imageRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoomScale
                    scaleY = zoomScale
                    translationY = size.height * panYFraction
                },
        )

        // 2-5. Molten hotspots, firelight flicker, drifting smoke, and rising embers
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas
            val maxDim = max(w, h)

            // 2. Molten Glow Pulse Hotspots
            if (glowStrength > 0.01f) {
                for (hs in DEFAULT_VOLCANIC_HOTSPOTS) {
                    val pulse = 0.55f + 0.45f * sin(angle * 2f + hs.phase)
                    val radius = maxDim * hs.radiusFraction * (0.88f + 0.24f * pulse)
                    val center = Offset(hs.x * w, hs.y * h)
                    val a = (glowStrength * 0.48f * pulse).coerceIn(0f, 1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.0f to Color(0xFFFFEBA0).copy(alpha = a),
                            0.4f to Color(0xFFFF6B35).copy(alpha = (a * 0.72f).coerceIn(0f, 1f)),
                            1.0f to Color(0xFFFF3030).copy(alpha = 0f),
                            center = center,
                            radius = radius,
                        ),
                        radius = radius,
                        center = center,
                        blendMode = BlendMode.Screen,
                    )
                }
            }

            // 3. Firelight Flicker Overlay
            if (flickerStrength > 0.01f) {
                val flick = (0.5f + 0.3f * sin(angle * 3f) + 0.2f * cos(angle * 5f)).coerceIn(0f, 1f)
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color(0xFFFF3030).copy(alpha = 0f),
                        0.33f to Color(0xFFFF3030).copy(alpha = (flickerStrength * 0.08f * flick).coerceIn(0f, 1f)),
                        1.0f to Color(0xFFFF4814).copy(alpha = (flickerStrength * 0.22f * flick).coerceIn(0f, 1f)),
                        startY = h * 0.25f,
                        endY = h,
                    ),
                    blendMode = BlendMode.Plus,
                )
            }

            // 4. Drifting Volcanic Smoke & Mist (Lower Foreground)
            if (smokeStrength > 0.01f) {
                for (sm in VOLCANIC_SMOKES) {
                    val xNorm = (((sm.x0 + sm.driftX * sin(angle + sm.phase)) % 1f) + 1f) % 1f
                    val sy = (sm.y0 - 0.05f * sin(angle + sm.phase)) * h
                    val sr = w * sm.radiusFraction
                    val center = Offset(xNorm * w, sy)
                    val a = (sm.alpha * smokeStrength).coerceIn(0f, 1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.0f to Color(0xFF180E0E).copy(alpha = a),
                            0.6f to Color(0xFF26100E).copy(alpha = (a * 0.55f).coerceIn(0f, 1f)),
                            1.0f to Color(0xFF0A0A0C).copy(alpha = 0f),
                            center = center,
                            radius = sr,
                        ),
                        radius = sr,
                        center = center,
                    )
                }
            }

            // 5. Rising Glowing Embers & Sparks (Seamless Wrap)
            if (embersStrength > 0.01f) {
                val activeCount = (VOLCANIC_EMBERS.size * embersStrength).toInt()
                val scale = w / 360f
                for (i in 0 until activeCount) {
                    val e = VOLCANIC_EMBERS[i]
                    val yNorm = (((e.y0 - t * e.speed) % 1f) + 1f) % 1f
                    val xNorm = e.x0 + sin(angle * e.swayFreq + e.phase) * e.swayAmp
                    val edgeFade = sin(yNorm * PI.toFloat()).coerceAtLeast(0f)
                    val twinkle = 0.65f + 0.35f * sin(angle * 4f + e.phase)
                    val alpha = (edgeFade * twinkle).coerceIn(0f, 1f)
                    val pos = Offset(xNorm * w, yNorm * h)
                    val r = e.sizeDp * scale

                    drawCircle(
                        color = Color(0xFFFF3030).copy(alpha = (alpha * 0.38f).coerceIn(0f, 1f)),
                        radius = r * 2.6f,
                        center = pos,
                        blendMode = BlendMode.Plus,
                    )
                    drawCircle(
                        color = e.hue.copy(alpha = (alpha * 0.95f).coerceIn(0f, 1f)),
                        radius = r,
                        center = pos,
                        blendMode = BlendMode.Plus,
                    )
                }
            }
        }

        // Subtle readability gradient scrim preserving the warrior artwork in the center
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to ArenaColors.Background.copy(alpha = topScrimAlpha),
                        0.45f to ArenaColors.Background.copy(alpha = midScrimAlpha),
                        1.0f to ArenaColors.Background.copy(alpha = bottomScrimAlpha),
                    ),
                ),
        )

        content()
    }
}

@Composable
fun IronArenaTitleText(
    text: String,
    fontSize: TextUnit = 38.sp,
    modifier: Modifier = Modifier,
) {
    // .text-molten-fire gradient
    Text(
        text = text,
        style = TextStyle(
            fontWeight = FontWeight.Black,
            fontSize = fontSize,
            letterSpacing = 1.8.sp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFFF3B0),
                    Color(0xFFFF8C42),
                    Color(0xFFFF3030),
                    Color(0xFF991B1B),
                ),
            ),
        ),
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}

@Composable
fun ForgedSteelText(
    text: String,
    fontSize: TextUnit = 22.sp,
    modifier: Modifier = Modifier,
) {
    // .text-forged-steel gradient
    Text(
        text = text,
        style = TextStyle(
            fontWeight = FontWeight.Black,
            fontSize = fontSize,
            letterSpacing = 1.2.sp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xFFD4D4D8),
                    Color(0xFF71717A),
                ),
            ),
        ),
        modifier = modifier,
    )
}

@Composable
fun EmberGoldText(
    text: String,
    fontSize: TextUnit = 24.sp,
    modifier: Modifier = Modifier,
) {
    // .text-ember-gold gradient
    Text(
        text = text,
        style = TextStyle(
            fontWeight = FontWeight.Black,
            fontSize = fontSize,
            letterSpacing = 1.1.sp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFEF08A),
                    Color(0xFFF59E0B),
                    Color(0xFFB45309),
                ),
            ),
        ),
        modifier = modifier,
    )
}

@Composable
fun MoltenProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 9.dp,
) {
    val clamped = progress.coerceIn(0.04f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF09080B), Color(0xFF161318)),
                ),
            )
            .border(1.dp, Color(0xFF3F3F4A), RoundedCornerShape(height / 2)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .fillMaxHeight()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF991B1B),
                            Color(0xFFFF3030),
                            Color(0xFFFF6B35),
                            Color(0xFFFEF08A),
                        ),
                    ),
                ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.42f)
                    .background(Color.White.copy(alpha = 0.22f)),
            )
        }
    }
}

@Composable
fun OrnateRpgDivider(
    label: String = "OR",
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.5.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0x99FF6B35),
                            Color(0xEEFF3030),
                        ),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .clip(chamferedShape(6.dp))
                .background(Color(0xFF1F1417))
                .border(1.dp, Color(0x88FF6B35), chamferedShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = ArenaColors.EmberGold,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.6.sp,
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.5.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xEEFF3030),
                            Color(0x99FF6B35),
                            Color.Transparent,
                        ),
                    ),
                ),
        )
    }
}

/**
 * Double-layer forged RPG panel (.rpg-panel-wrap + .rpg-panel + .forge-trim-top)
 */
@Composable
fun ChamferedPanel(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    borderColor: Color = if (highlighted) ArenaColors.Primary else ArenaColors.Border,
    cutDp: Dp = 15.dp,
    showTopTrim: Boolean = highlighted,
    content: @Composable ColumnScope.() -> Unit,
) {
    val outerShape = chamferedShape(cutDp)
    val innerShape = chamferedShape((cutDp - 1.5.dp).coerceAtLeast(4.dp))

    val outerBrush = if (highlighted) {
        Brush.linearGradient(
            colors = listOf(Color(0xFFFF4D35), Color(0xFFFF6B35), Color(0xFF991B1B), Color(0xFFFF3030)),
        )
    } else if (borderColor != ArenaColors.Border) {
        Brush.linearGradient(
            colors = listOf(borderColor, Color(0xFF454552), borderColor),
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xA6FF3030),
                Color(0xB342424E),
                Color(0x802E2E38),
                Color(0xA6FF6B35),
            ),
        )
    }

    val innerBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xF51D1B23),
            Color(0xFA100F14),
            Color(0xF5191013),
        ),
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(outerShape)
            .background(outerBrush)
            .padding(start = 1.5.dp, end = 1.5.dp, top = 1.5.dp, bottom = 2.5.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(innerShape)
                .background(innerBrush),
        ) {
            if (showTopTrim) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth(0.60f)
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0xFFFF6B35),
                                    Color(0xFFFFF3B0),
                                    Color(0xFFFF6B35),
                                    Color.Transparent,
                                ),
                            ),
                        ),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                content = content,
            )
        }
    }
}

private data class LavaButtonPalette(
    val deepR: Int, val deepG: Int, val deepB: Int,
    val midR: Int, val midG: Int, val midB: Int,
    val brightR: Int, val brightG: Int, val brightB: Int,
    val coreR: Int, val coreG: Int, val coreB: Int,
    val glowColor: Color,
    val baseHeat: Float,
    val flowSpeed: Float,
    val rimLightAlpha: Float,
)

private data class LavaCrackPath(
    val points: List<Offset>,
    val baseWidth: Float,
    val phase: Float,
)

private data class LavaEdgeTear(
    val points: List<Offset>,
)

private data class LavaFractureNetwork(
    val cracks: List<LavaCrackPath>,
    val tears: List<LavaEdgeTear>,
)

private data class CarvedBasaltRenderData(
    val bitmap: Bitmap,
    val fractures: LavaFractureNetwork,
    val textSizePx: Float,
    val textBaselineY: Float,
    val textCenterX: Float,
    val textWidthPx: Float,
)

private class LavaSeededRandom(seed: Int) {
    private var state: Int = seed
    fun nextFloat(): Float {
        state = state + 0x6D2B79F5
        var t = (state xor (state ushr 15)) * (1 or state)
        t = (t + (t xor (t ushr 7)) * (61 or t)) xor t
        val u = (t xor (t ushr 14)).toLong() and 0xFFFFFFFFL
        return u.toFloat() / 4294967296f
    }
}

private fun generateLavaFractures(w: Int, h: Int, seed: Int): LavaFractureNetwork {
    val rand = LavaSeededRandom(seed)
    val cracks = mutableListOf<LavaCrackPath>()
    val tears = mutableListOf<LavaEdgeTear>()
    val wf = w.toFloat()
    val hf = h.toFloat()
    val scale = (hf / 140f).coerceIn(0.65f, 1.35f)

    fun buildJaggedPath(
        x0: Float,
        y0: Float,
        angle: Float,
        length: Float,
        segments: Int,
        baseWidth: Float,
        jitter: Float,
    ): LavaCrackPath {
        val pts = ArrayList<Offset>(segments + 1)
        pts.add(Offset(x0, y0))
        var cx = x0
        var cy = y0
        var curAngle = angle
        val step = length / segments
        repeat(segments) {
            curAngle += (rand.nextFloat() - 0.5f) * jitter
            cx += cos(curAngle) * step
            cy += sin(curAngle) * step
            pts.add(Offset(cx, cy))
        }
        return LavaCrackPath(pts, baseWidth * scale, rand.nextFloat() * (2f * PI.toFloat()))
    }

    // Subtle minor hairline cracks nibbling inward from top & bottom basalt edges
    val edgeCrackCount = 6
    for (i in 0 until edgeCrackCount) {
        val fromTop = i % 2 == 0
        val startX = wf * (0.10f + (i.toFloat() / (edgeCrackCount - 1)) * 0.80f + (rand.nextFloat() - 0.5f) * 0.06f)
        val startY = if (fromTop) -1f else hf + 1f
        val baseAngle = if (fromTop) {
            (PI * 0.5).toFloat() + (rand.nextFloat() - 0.5f) * 0.80f
        } else {
            (-PI * 0.5).toFloat() + (rand.nextFloat() - 0.5f) * 0.80f
        }
        val len = hf * (0.17f + rand.nextFloat() * 0.17f)
        val crack = buildJaggedPath(startX, startY, baseAngle, len, 6, 1.35f + rand.nextFloat() * 0.8f, 0.80f)
        cracks.add(crack)

        if (rand.nextFloat() > 0.45f) {
            val anchorIdx = 2 + (rand.nextFloat() * 2f).toInt().coerceAtMost(crack.points.lastIndex)
            val anchor = crack.points[anchorIdx]
            val dir = if (rand.nextFloat() > 0.5f) 1f else -1f
            val bAngle = baseAngle + dir * (0.55f + rand.nextFloat() * 0.55f)
            cracks.add(buildJaggedPath(anchor.x, anchor.y, bAngle, hf * (0.09f + rand.nextFloat() * 0.08f), 4, 0.85f, 0.90f))
        }
    }

    // 2 minor horizontal stress fractures near left & right chamfers
    cracks.add(
        buildJaggedPath(
            -1f,
            hf * (0.40f + rand.nextFloat() * 0.20f),
            (rand.nextFloat() - 0.5f) * 0.40f,
            wf * 0.10f,
            5,
            1.4f,
            0.75f,
        ),
    )
    cracks.add(
        buildJaggedPath(
            wf + 1f,
            hf * (0.40f + rand.nextFloat() * 0.20f),
            PI.toFloat() + (rand.nextFloat() - 0.5f) * 0.40f,
            wf * 0.10f,
            5,
            1.4f,
            0.75f,
        ),
    )

    // Small jagged tears / chipped stone notches along top & bottom edges
    val tearCount = 5
    for (t in 0 until tearCount) {
        val isTop = t % 2 == 0
        val tx = wf * (0.14f + rand.nextFloat() * 0.72f)
        val tw = (12f + rand.nextFloat() * 16f) * scale
        val td = (5.5f + rand.nextFloat() * 6.5f) * scale
        val pts = if (isTop) {
            listOf(
                Offset(tx - tw * 0.50f, -1f),
                Offset(tx - tw * 0.18f, td * 0.70f),
                Offset(tx + tw * 0.08f, td),
                Offset(tx + tw * 0.28f, td * 0.55f),
                Offset(tx + tw * 0.50f, -1f),
            )
        } else {
            listOf(
                Offset(tx - tw * 0.50f, hf + 1f),
                Offset(tx - tw * 0.15f, hf - td * 0.65f),
                Offset(tx + tw * 0.10f, hf - td),
                Offset(tx + tw * 0.30f, hf - td * 0.50f),
                Offset(tx + tw * 0.50f, hf + 1f),
            )
        }
        tears.add(LavaEdgeTear(pts))
    }

    return LavaFractureNetwork(cracks, tears)
}

private fun buildCarvedBasaltBitmap(
    w: Int,
    h: Int,
    seed: Int,
    labelText: String,
    textCenterX: Float,
    availableTextWidth: Float,
    glowColor: Color,
): CarvedBasaltRenderData {
    val wf = w.toFloat()
    val hf = h.toFloat()
    val fractures = generateLavaFractures(w, h, seed)
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)

    // 1. Base dark charred basalt gradient (#262429 -> #19181C -> #111014 -> #09080B)
    val rockPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f,
            0f,
            0f,
            hf,
            intArrayOf(0xFF28262B.toInt(), 0xFF1A191E.toInt(), 0xFF111014.toInt(), 0xFF09080B.toInt()),
            floatArrayOf(0f, 0.28f, 0.75f, 1f),
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(0f, 0f, wf, hf, rockPaint)

    // 2. Procedural volcanic mineral grain & micro-pits (fast integer pixel pass)
    val pixels = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
    var rng = seed + 999
    for (idx in pixels.indices) {
        rng = rng * 1664525 + 1013904223
        val u1 = ((rng ushr 16) and 0xFF) / 255f
        val n = ((u1 - 0.5f) * 24f).toInt()
        val pit = if ((rng and 0x3FF) < 24) -20 else if ((rng and 0x3FF) > 1008) 15 else 0
        val delta = n + pit
        val c = pixels[idx]
        val r = (((c ushr 16) and 0xFF) + delta).coerceIn(0, 255)
        val g = (((c ushr 8) and 0xFF) + (delta * 95) / 100).coerceIn(0, 255)
        val b = ((c and 0xFF) + (delta * 92) / 100).coerceIn(0, 255)
        pixels[idx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
    bitmap.setPixels(pixels, 0, w, 0, 0, w, h)

    // 3. Subtle rocky facets / chipped highlights
    val rand = LavaSeededRandom(seed + 1777)
    val facetPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG)
    repeat(16) {
        val fx = rand.nextFloat() * wf
        val fy = rand.nextFloat() * hf
        val fr = (18f + rand.nextFloat() * 34f).coerceAtLeast(8f)
        val light = rand.nextFloat() > 0.5f
        facetPaint.shader = RadialGradient(
            fx,
            fy,
            fr,
            if (light) 0x0EFFFFFF else 0x48000000,
            0x00000000,
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(fx, fy, fr, facetPaint)
    }

    // 4. Chiseled 3D beveled stone border
    val topH = (hf * 0.11f).coerceAtLeast(6f)
    val topBevelPaint = AndroidPaint().apply {
        shader = LinearGradient(0f, 0f, 0f, topH, 0x38FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP)
    }
    canvas.drawRect(0f, 0f, wf, topH, topBevelPaint)

    val botH = (hf * 0.14f).coerceAtLeast(8f)
    val botBevelPaint = AndroidPaint().apply {
        shader = LinearGradient(0f, hf - botH, 0f, hf, 0x00000000, 0xB8000000.toInt(), Shader.TileMode.CLAMP)
    }
    canvas.drawRect(0f, hf - botH, wf, hf, botBevelPaint)

    // 5. Charred scorch halo & warm catchlight around minor cracks
    val crackScorchPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeCap = AndroidPaint.Cap.ROUND
        strokeJoin = AndroidPaint.Join.ROUND
    }
    for (crack in fractures.cracks) {
        val path = AndroidPath().apply {
            crack.points.forEachIndexed { idx, p ->
                if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
            }
        }
        crackScorchPaint.color = 0xB8000000.toInt()
        crackScorchPaint.strokeWidth = crack.baseWidth * 3.0f
        canvas.drawPath(path, crackScorchPaint)

        crackScorchPaint.color = glowColor.copy(alpha = 0.24f).toArgb()
        crackScorchPaint.strokeWidth = crack.baseWidth * 1.7f
        canvas.drawPath(path, crackScorchPaint)
    }

    // 6. Auto-fit forged serif text sizing & recessed scorch bevel around carved letters
    val textPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        textAlign = AndroidPaint.Align.CENTER
        letterSpacing = 0.12f
        textSize = hf * 0.35f
    }
    val measuredW = textPaint.measureText(labelText).coerceAtLeast(1f)
    if (measuredW > availableTextWidth && availableTextWidth > 10f) {
        textPaint.textSize = (textPaint.textSize * (availableTextWidth / measuredW)).coerceAtLeast(hf * 0.20f)
    }
    val finalTextWidthPx = textPaint.measureText(labelText).coerceAtLeast(1f)
    val fm = textPaint.fontMetrics
    val textBaselineY = hf * 0.5f - (fm.ascent + fm.descent) * 0.5f

    // Dark charred stone rim around letters
    textPaint.style = AndroidPaint.Style.STROKE
    textPaint.strokeJoin = AndroidPaint.Join.ROUND
    textPaint.color = 0xD9000000.toInt()
    textPaint.strokeWidth = (hf * 0.07f).coerceAtLeast(4f)
    canvas.drawText(labelText, textCenterX, textBaselineY + 1.5f, textPaint)

    // Warm subsurface catchlight on the chiseled rock lip
    textPaint.color = glowColor.copy(alpha = 0.38f).toArgb()
    textPaint.strokeWidth = (hf * 0.032f).coerceAtLeast(2f)
    canvas.drawText(labelText, textCenterX, textBaselineY + 0.5f, textPaint)

    // 7. CARVE OUT THE LAVA TEXT, MINOR CRACKS & EDGE TEARS (DST_OUT)
    val carvePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
        color = 0xFF000000.toInt()
    }

    // Carve text through the dark basalt rock
    textPaint.style = AndroidPaint.Style.FILL
    textPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
    textPaint.color = 0xFF000000.toInt()
    canvas.drawText(labelText, textCenterX, textBaselineY, textPaint)

    // Carve tapered minor hairline cracks
    carvePaint.style = AndroidPaint.Style.STROKE
    carvePaint.strokeCap = AndroidPaint.Cap.ROUND
    carvePaint.strokeJoin = AndroidPaint.Join.ROUND
    for (crack in fractures.cracks) {
        val pts = crack.points
        for (i in 0 until pts.lastIndex) {
            val taper = 1f - (i.toFloat() / pts.size) * 0.78f
            carvePaint.strokeWidth = (crack.baseWidth * taper).coerceAtLeast(0.8f)
            canvas.drawLine(pts[i].x, pts[i].y, pts[i + 1].x, pts[i + 1].y, carvePaint)
        }
    }

    // Carve jagged edge tears / notches
    carvePaint.style = AndroidPaint.Style.FILL
    for (tear in fractures.tears) {
        val tearPath = AndroidPath().apply {
            tear.points.forEachIndexed { idx, p ->
                if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
            }
            close()
        }
        canvas.drawPath(tearPath, carvePaint)
    }

    return CarvedBasaltRenderData(
        bitmap = bitmap,
        fractures = fractures,
        textSizePx = textPaint.textSize,
        textBaselineY = textBaselineY,
        textCenterX = textCenterX,
        textWidthPx = finalTextWidthPx,
    )
}

private const val MAGMA_BUF_W = 92
private const val MAGMA_BUF_H = 28

private fun fillMagmaPlasmaBuffer(
    pixels: IntArray,
    timeSec: Float,
    intensity: Float,
    pal: LavaButtonPalette,
) {
    val t = timeSec * (0.8f + pal.flowSpeed * 2.0f)
    for (y in 0 until MAGMA_BUF_H) {
        val ny = y * 0.22f
        val rowOffset = y * MAGMA_BUF_W
        for (x in 0 until MAGMA_BUF_W) {
            val nx = x * 0.14f
            val v1 = sin(nx + t) + cos(ny * 1.4f - t * 0.8f)
            val v2 = sin((nx * 0.8f - ny * 1.1f) + t * 1.3f)
            val v3 = cos(hypot(nx - 4.5f, ny - 2.6f) * 1.6f - t * 1.1f)
            val raw = (v1 + v2 + v3 + 3.6f) / 7.2f
            val value = (raw * (0.65f + intensity * 0.65f)).coerceIn(0f, 1f)

            val r: Int
            val g: Int
            val b: Int
            if (value < 0.35f) {
                val k = value / 0.35f
                r = (pal.deepR + (pal.midR - pal.deepR) * k).toInt()
                g = (pal.deepG + (pal.midG - pal.deepG) * k).toInt()
                b = (pal.deepB + (pal.midB - pal.deepB) * k).toInt()
            } else if (value < 0.72f) {
                val k = (value - 0.35f) / 0.37f
                r = (pal.midR + (pal.brightR - pal.midR) * k).toInt()
                g = (pal.midG + (pal.brightG - pal.midG) * k).toInt()
                b = (pal.midB + (pal.brightB - pal.midB) * k).toInt()
            } else {
                val k = (value - 0.72f) / 0.28f
                r = (pal.brightR + (pal.coreR - pal.brightR) * k).toInt()
                g = (pal.brightG + (pal.coreG - pal.brightG) * k).toInt()
                b = (pal.brightB + (pal.coreB - pal.brightB) * k).toInt()
            }
            pixels[rowOffset + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }
}

@Composable
fun RpgArmorButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: RpgButtonVariant = RpgButtonVariant.CRIMSON,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    height: Dp = 54.dp,
) {
    val activeVariant = if (!enabled) RpgButtonVariant.LOCKED else variant
    val isInspection = LocalInspectionMode.current
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressBoost by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.58f else 0f,
        animationSpec = tween(durationMillis = if (pressed) 80 else 240),
        label = "lava_press_boost",
    )

    val palette = when (activeVariant) {
        RpgButtonVariant.CRIMSON -> LavaButtonPalette(
            deepR = 62, deepG = 6, deepB = 4,
            midR = 215, midG = 36, midB = 12,
            brightR = 255, brightG = 118, brightB = 28,
            coreR = 255, coreG = 246, coreB = 195,
            glowColor = Color(0xFFFF4818),
            baseHeat = 0.88f,
            flowSpeed = 0.65f,
            rimLightAlpha = 0.34f,
        )
        RpgButtonVariant.GOLD -> LavaButtonPalette(
            deepR = 58, deepG = 16, deepB = 4,
            midR = 196, midG = 78, midB = 10,
            brightR = 255, brightG = 168, brightB = 28,
            coreR = 255, coreG = 252, coreB = 212,
            glowColor = Color(0xFFFF9820),
            baseHeat = 0.90f,
            flowSpeed = 0.58f,
            rimLightAlpha = 0.36f,
        )
        RpgButtonVariant.IRON -> LavaButtonPalette(
            deepR = 28, deepG = 10, deepB = 10,
            midR = 148, midG = 46, midB = 20,
            brightR = 245, brightG = 116, brightB = 42,
            coreR = 255, coreG = 228, coreB = 186,
            glowColor = Color(0xFFFF6B35),
            baseHeat = 0.66f,
            flowSpeed = 0.45f,
            rimLightAlpha = 0.20f,
        )
        RpgButtonVariant.EMERALD -> LavaButtonPalette(
            deepR = 8, deepG = 44, deepB = 22,
            midR = 22, midG = 163, midB = 74,
            brightR = 74, brightG = 222, brightB = 128,
            coreR = 236, coreG = 253, coreB = 245,
            glowColor = Color(0xFF22C55E),
            baseHeat = 0.85f,
            flowSpeed = 0.55f,
            rimLightAlpha = 0.32f,
        )
        RpgButtonVariant.LOCKED -> LavaButtonPalette(
            deepR = 28, deepG = 28, deepB = 34,
            midR = 52, midG = 52, midB = 60,
            brightR = 78, brightG = 78, brightB = 88,
            coreR = 113, coreG = 113, coreB = 122,
            glowColor = Color(0xFF52525B),
            baseHeat = 0.20f,
            flowSpeed = 0.0f,
            rimLightAlpha = 0.08f,
        )
    }

    val iconTint = when (activeVariant) {
        RpgButtonVariant.CRIMSON -> Color(0xFFFFD89B)
        RpgButtonVariant.GOLD -> Color(0xFFFEF3C7)
        RpgButtonVariant.IRON -> Color(0xFFFF8C42)
        RpgButtonVariant.EMERALD -> Color(0xFFA7F3D0)
        RpgButtonVariant.LOCKED -> Color(0xFF71717A)
    }

    val labelUpper = remember(text) { text.uppercase() }
    val seed = remember(labelUpper, activeVariant) {
        (labelUpper.hashCode() * 31) + (activeVariant.ordinal * 97) + 101
    }

    var timeSec by remember { mutableFloatStateOf(1.4f) }
    if (!isInspection && activeVariant != RpgButtonVariant.LOCKED) {
        LaunchedEffect(activeVariant) {
            val startNanos = withFrameNanos { it }
            while (isActive) {
                withFrameNanos { frameNanos ->
                    timeSec = 1.4f + (frameNanos - startNanos) / 1_000_000_000f
                }
            }
        }
    }

    val magmaPixels = remember { IntArray(MAGMA_BUF_W * MAGMA_BUF_H) }
    val magmaBitmap = remember { Bitmap.createBitmap(MAGMA_BUF_W, MAGMA_BUF_H, Bitmap.Config.ARGB_8888) }
    var sizePx by remember { mutableStateOf(IntSize.Zero) }

    val slabShape = remember { lavaSlabShape(16.dp) }
    val cutXPx = with(density) { 16.dp.toPx() }
    val leftIconWidthPx = with(density) { if (leadingIcon != null) (18.dp + 9.dp).toPx() else 0f }
    val rightIconWidthPx = with(density) { if (trailingIcon != null) (18.dp + 8.dp).toPx() else 0f }
    val horizontalInsetPx = with(density) { 22.dp.toPx() }

    val basaltData = remember(
        sizePx.width,
        sizePx.height,
        seed,
        labelUpper,
        leftIconWidthPx,
        rightIconWidthPx,
        palette.glowColor,
    ) {
        if (sizePx.width > 12 && sizePx.height > 12) {
            val wf = sizePx.width.toFloat()
            val textCenterX = wf * 0.5f + (leftIconWidthPx - rightIconWidthPx) * 0.5f
            val availableWidth = (wf - horizontalInsetPx * 2f - leftIconWidthPx - rightIconWidthPx)
                .coerceAtLeast(wf * 0.35f)
            buildCarvedBasaltBitmap(
                w = sizePx.width,
                h = sizePx.height,
                seed = seed,
                labelText = labelUpper,
                textCenterX = textCenterX,
                availableTextWidth = availableWidth,
                glowColor = palette.glowColor,
            )
        } else {
            null
        }
    }

    val glowPaint = remember {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = AndroidPaint.Align.CENTER
            letterSpacing = 0.12f
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer {
                val scale = if (pressed && enabled) 0.975f else 1f
                scaleX = scale
                scaleY = scale
                translationY = if (pressed && enabled) 2f else 0f
                alpha = if (enabled) 1f else 0.72f
            },
        contentAlignment = Alignment.Center,
    ) {
        // Subtle ambient volcanic glow beneath the slab
        if (activeVariant != RpgButtonVariant.LOCKED) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val glowRadius = size.width * 0.56f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.glowColor.copy(alpha = 0.24f + pressBoost * 0.25f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.55f),
                        radius = glowRadius,
                    ),
                    radius = glowRadius,
                    center = Offset(size.width * 0.5f, size.height * 0.55f),
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { sizePx = it }
                .clip(slabShape)
                .semantics(mergeDescendants = true) {
                    contentDescription = labelUpper
                    role = Role.Button
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas

                val pulse = 0.88f + 0.12f * sin(timeSec * 3.2f + seed)
                val totalHeat = (palette.baseHeat * pulse + pressBoost).coerceIn(0.15f, 1.48f)

                // LAYER 1: Live Animated Molten Magma Plasma underneath the basalt stone
                fillMagmaPlasmaBuffer(
                    pixels = magmaPixels,
                    timeSec = timeSec,
                    intensity = totalHeat,
                    pal = palette,
                )
                magmaBitmap.setPixels(magmaPixels, 0, MAGMA_BUF_W, 0, 0, MAGMA_BUF_W, MAGMA_BUF_H)
                drawImage(
                    image = magmaBitmap.asImageBitmap(),
                    dstSize = IntSize(w.toInt().coerceAtLeast(1), h.toInt().coerceAtLeast(1)),
                    filterQuality = FilterQuality.Medium,
                )

                val data = basaltData
                if (data != null) {
                    // LAYER 2: Carved Dark Volcanic Basalt Crust (with text, minor cracks & edge tears cut out)
                    drawImage(
                        image = data.bitmap.asImageBitmap(),
                        dstSize = IntSize(w.toInt().coerceAtLeast(1), h.toInt().coerceAtLeast(1)),
                    )

                    // LAYER 3: Additive Incandescent Glow on Lava Text, Minor Cracks & Slab Rim
                    if (activeVariant != RpgButtonVariant.LOCKED) {
                        // 3A. Fiery atmospheric bloom + incandescent molten shimmer over carved lettering
                        drawIntoCanvas { canvas ->
                            val nc = canvas.nativeCanvas
                            glowPaint.textSize = data.textSizePx
                            val haloAlpha = (0.58f * totalHeat).coerceIn(0f, 0.92f)
                            val coreAlpha = (0.20f * totalHeat).coerceIn(0f, 0.48f)
                            val blurRadius = (h * (0.16f + pressBoost * 0.14f)).coerceAtLeast(4f)
                            glowPaint.setShadowLayer(
                                blurRadius,
                                0f,
                                0f,
                                palette.glowColor.copy(alpha = haloAlpha).toArgb(),
                            )
                            glowPaint.color = palette.glowColor.copy(alpha = (0.24f * totalHeat).coerceIn(0f, 0.55f)).toArgb()
                            nc.drawText(labelUpper, data.textCenterX, data.textBaselineY, glowPaint)

                            glowPaint.setShadowLayer(
                                (h * 0.05f).coerceAtLeast(2f),
                                0f,
                                0f,
                                Color(0xFFFFD76E).copy(alpha = 0.75f).toArgb(),
                            )
                            glowPaint.color = Color(0xFFFFF4C4).copy(alpha = coreAlpha).toArgb()
                            nc.drawText(labelUpper, data.textCenterX, data.textBaselineY, glowPaint)
                            glowPaint.clearShadowLayer()
                        }

                        // 3B. Glowing heat bleeding out of the minor edge cracks
                        val outerAlpha = (0.20f * totalHeat).coerceIn(0f, 0.58f)
                        val coreAlpha = (0.30f * totalHeat).coerceIn(0f, 0.76f)
                        for (crack in data.fractures.cracks) {
                            val localFlicker = 0.85f + 0.15f * sin(timeSec * 5.0f + crack.phase)
                            val crackPath = Path().apply {
                                crack.points.forEachIndexed { idx, p ->
                                    if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                                }
                            }
                            drawPath(
                                path = crackPath,
                                color = palette.glowColor.copy(alpha = (outerAlpha * localFlicker).coerceIn(0f, 1f)),
                                style = Stroke(width = crack.baseWidth * 3.4f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                                blendMode = BlendMode.Plus,
                            )
                            drawPath(
                                path = crackPath,
                                color = Color(0xFFFFF0B4).copy(alpha = (coreAlpha * localFlicker).coerceIn(0f, 1f)),
                                style = Stroke(width = (crack.baseWidth * 0.45f).coerceAtLeast(0.7f), cap = StrokeCap.Round, join = StrokeJoin.Round),
                                blendMode = BlendMode.Plus,
                            )
                        }
                    }

                    // 3C. Subtle molten rim light along the chamfered stone perimeter
                    val cX = cutXPx.coerceAtMost(w * 0.18f)
                    val cY = h * 0.24f
                    val rimPath = Path().apply {
                        moveTo(cX, 1.5f)
                        lineTo(w - cX, 1.5f)
                        lineTo(w - 1.5f, cY)
                        lineTo(w - 1.5f, h - cY)
                        lineTo(w - cX, h - 1.5f)
                        lineTo(cX, h - 1.5f)
                        lineTo(1.5f, h - cY)
                        lineTo(1.5f, cY)
                        close()
                    }
                    drawPath(
                        path = rimPath,
                        color = palette.glowColor.copy(alpha = (palette.rimLightAlpha + pressBoost * 0.36f).coerceIn(0f, 0.85f)),
                        style = Stroke(width = 3.0f, join = StrokeJoin.Miter),
                        blendMode = BlendMode.Plus,
                    )
                }
            }

            // Optional flanking incandescent icons positioned cleanly outside the carved text bounds
            val carvedWidthDp = with(density) { (basaltData?.textWidthPx ?: 0f).toDp() }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(9.dp))
                }
                Spacer(modifier = Modifier.width(carvedWidthDp))
                if (trailingIcon != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = trailingIcon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun ChamferedCrimsonButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
) {
    RpgArmorButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        variant = RpgButtonVariant.CRIMSON,
        enabled = enabled,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        height = 56.dp,
    )
}

@Composable
fun ChamferedSteelButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    RpgArmorButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        variant = RpgButtonVariant.IRON,
        enabled = enabled,
        leadingIcon = leadingIcon,
        height = 52.dp,
    )
}

@Composable
fun RpgTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    var focused by remember { mutableStateOf(false) }
    val outerShape = chamferedShape(10.dp)
    val innerShape = chamferedShape(9.dp)
    val outerBrush = if (focused) {
        Brush.horizontalGradient(listOf(Color(0xFFFF3030), Color(0xFFFF6B35), Color(0xFFFF3030)))
    } else {
        Brush.horizontalGradient(listOf(Color(0xFF454552), Color(0xFF2B2B34), Color(0xFF454552)))
    }
    val innerBrush = Brush.verticalGradient(listOf(Color(0xFF0C0C10), Color(0xFF15151B)))

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(outerShape)
            .background(outerBrush)
            .padding(1.5.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(innerShape)
                .background(innerBrush)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (focused) ArenaColors.Secondary else ArenaColors.TextSecondary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = ArenaColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = ArenaColors.TextPrimary),
                    cursorBrush = SolidColor(ArenaColors.Primary),
                    visualTransformation = visualTransformation,
                    keyboardOptions = keyboardOptions,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused },
                )
            }
            if (trailingContent != null) {
                Spacer(modifier = Modifier.width(4.dp))
                trailingContent()
            }
        }
    }
}

@Composable
fun ArenaBottomNavBar(
    selected: MainDestination,
    onSelect: (MainDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val absorbInteraction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF0C0B0E))
            // Absorb pointer taps anywhere on the bottom bar so touches never pass through to content behind it
            .clickable(
                interactionSource = absorbInteraction,
                indication = null,
                onClick = {},
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            ArenaColors.Border,
                            ArenaColors.Primary.copy(alpha = 0.75f),
                            Color(0xFFFEF08A).copy(alpha = 0.7f),
                            ArenaColors.Primary.copy(alpha = 0.75f),
                            ArenaColors.Border,
                        ),
                    ),
                ),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MainDestination.entries.forEach { destination ->
                val isSelected = selected == destination
                val icon = when (destination) {
                    MainDestination.STORY -> Icons.Rounded.AutoStories
                    MainDestination.CHAT -> Icons.Rounded.Forum
                    MainDestination.BATTLE -> Icons.Rounded.Bolt
                    MainDestination.LEADERBOARD -> Icons.Rounded.Leaderboard
                    MainDestination.PROFILE -> Icons.Rounded.Person
                }
                val activeColor = ArenaColors.Primary
                val inactiveColor = Color(0xFF8C8C96)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                        .clickable { onSelect(destination) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        // Crisp forged active tab indicator bar at top
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth(0.55f)
                                .height(2.5.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            ArenaColors.Primary,
                                            Color(0xFFFEF08A),
                                            ArenaColors.Secondary,
                                        ),
                                    ),
                                ),
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .then(
                                    if (isSelected) {
                                        Modifier.background(
                                            Brush.radialGradient(
                                                colors = listOf(
                                                    activeColor.copy(alpha = 0.36f),
                                                    Color.Transparent,
                                                ),
                                            ),
                                            CircleShape,
                                        )
                                    } else {
                                        Modifier
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = destination.label,
                                tint = if (isSelected) Color(0xFFFF6B35) else inactiveColor,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Text(
                            text = destination.label,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) ArenaColors.EmberGold else inactiveColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun IronArenaCrest(
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFF100D10))
            .border(2.dp, ArenaColors.EmberGold.copy(alpha = 0.85f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.app_logo),
            contentDescription = "PushUp Slayer Logo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
fun WarriorHeroSilhouette(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.size(112.dp, 126.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ArenaColors.Secondary.copy(alpha = 0.50f),
                        ArenaColors.Primary.copy(alpha = 0.22f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.52f, h * 0.46f),
                    radius = w * 0.56f,
                ),
                center = Offset(w * 0.52f, h * 0.46f),
                radius = w * 0.56f,
            )
        }
        Image(
            painter = painterResource(id = R.drawable.warrior_avatar),
            contentDescription = "Warrior Avatar",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/**
 * Octagonal forged RPG medallion (.rpg-octagon-wrap + .rpg-octagon-inner)
 */
@Composable
fun AvatarMedallion(
    initials: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    ringColor: Color = ArenaColors.Primary,
    isOnline: Boolean = false,
) {
    val shape = octagonMedallionShape()
    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(ArenaColors.Secondary, Color(0xFF44403C), ringColor),
                    ),
                )
                .padding(2.5.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF2A1618), ArenaColors.Surface),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = initials.take(2).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = ArenaColors.TextPrimary,
                    fontWeight = FontWeight.Black,
                )
            }
        }
        if (isOnline) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(ArenaColors.Success)
                    .border(2.dp, ArenaColors.Background, CircleShape),
            )
        }
    }
}

@Composable
fun ExerciseSilhouetteGlyph(
    exerciseId: String,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val tint = if (active) ArenaColors.Primary else Color(0xFF6B6B76)
    val rim = if (active) ArenaColors.EmberGold else Color(0xFF8A8A96)
    Canvas(modifier = modifier.size(66.dp, 48.dp)) {
        val w = size.width
        val h = size.height
        if (active) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ArenaColors.Primary.copy(alpha = 0.45f), Color.Transparent),
                    center = Offset(w * 0.52f, h * 0.52f),
                    radius = w * 0.52f,
                ),
                center = Offset(w * 0.52f, h * 0.52f),
                radius = w * 0.52f,
            )
        }
        when (exerciseId) {
            "pushups" -> {
                drawCircle(color = tint, radius = 6f, center = Offset(w * 0.78f, h * 0.28f))
                drawLine(tint, Offset(w * 0.72f, h * 0.36f), Offset(w * 0.14f, h * 0.76f), strokeWidth = 10f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.68f, h * 0.38f), Offset(w * 0.68f, h * 0.78f), strokeWidth = 7f, cap = StrokeCap.Round)
                drawLine(rim, Offset(w * 0.72f, h * 0.34f), Offset(w * 0.16f, h * 0.72f), strokeWidth = 2.5f, cap = StrokeCap.Round)
            }
            "squats" -> {
                drawCircle(color = tint, radius = 5.5f, center = Offset(w * 0.50f, h * 0.18f))
                drawLine(tint, Offset(w * 0.50f, h * 0.26f), Offset(w * 0.36f, h * 0.54f), strokeWidth = 9f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.36f, h * 0.54f), Offset(w * 0.56f, h * 0.68f), strokeWidth = 7.5f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.56f, h * 0.68f), Offset(w * 0.48f, h * 0.88f), strokeWidth = 6.5f, cap = StrokeCap.Round)
            }
            "pullups" -> {
                drawLine(rim, Offset(w * 0.12f, h * 0.14f), Offset(w * 0.88f, h * 0.14f), strokeWidth = 4.5f, cap = StrokeCap.Round)
                drawCircle(color = tint, radius = 5.5f, center = Offset(w * 0.50f, h * 0.32f))
                drawLine(tint, Offset(w * 0.32f, h * 0.14f), Offset(w * 0.42f, h * 0.44f), strokeWidth = 6.5f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.68f, h * 0.14f), Offset(w * 0.58f, h * 0.44f), strokeWidth = 6.5f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.50f, h * 0.38f), Offset(w * 0.50f, h * 0.86f), strokeWidth = 9f, cap = StrokeCap.Round)
            }
            "situps" -> {
                drawCircle(color = tint, radius = 5.5f, center = Offset(w * 0.30f, h * 0.34f))
                drawLine(tint, Offset(w * 0.34f, h * 0.42f), Offset(w * 0.52f, h * 0.74f), strokeWidth = 9f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.52f, h * 0.74f), Offset(w * 0.68f, h * 0.46f), strokeWidth = 7f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.68f, h * 0.46f), Offset(w * 0.84f, h * 0.78f), strokeWidth = 6.5f, cap = StrokeCap.Round)
            }
            else -> {
                drawCircle(color = tint, radius = 5.5f, center = Offset(w * 0.80f, h * 0.46f))
                drawLine(tint, Offset(w * 0.74f, h * 0.54f), Offset(w * 0.14f, h * 0.74f), strokeWidth = 9f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.70f, h * 0.56f), Offset(w * 0.70f, h * 0.78f), strokeWidth = 7f, cap = StrokeCap.Round)
            }
        }
    }
}

@Composable
fun HexAchievementBadge(
    achievementId: String,
    unlocked: Boolean,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    tier: BadgeTier = BadgeTier.BRONZE,
) {
    val borderBrush = if (unlocked) {
        when (tier) {
            BadgeTier.BRONZE -> Brush.verticalGradient(listOf(Color(0xFFF59E0B), Color(0xFFB45309), Color(0xFF451A03)))
            BadgeTier.SILVER -> Brush.verticalGradient(listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFF334155)))
            BadgeTier.GOLD -> Brush.verticalGradient(listOf(Color(0xFFFDE047), Color(0xFFEA580C), Color(0xFF7F1D1D)))
            BadgeTier.CRIMSON -> Brush.verticalGradient(listOf(Color(0xFFFF5252), Color(0xFFDC2626), Color(0xFFFDE047)))
        }
    } else {
        Brush.verticalGradient(listOf(Color(0xFF52525B), Color(0xFF27272A)))
    }
    val innerBrush = if (unlocked) {
        when (tier) {
            BadgeTier.CRIMSON -> Brush.radialGradient(listOf(Color(0xFF3F1016), Color(0xFF111115)))
            BadgeTier.SILVER -> Brush.radialGradient(listOf(Color(0xFF1E2430), Color(0xFF111115)))
            else -> Brush.radialGradient(listOf(Color(0xFF2D1614), Color(0xFF111115)))
        }
    } else {
        Brush.radialGradient(listOf(ArenaColors.Elevated, Color(0xFF111115)))
    }
    val icon: ImageVector = if (!unlocked) {
        Icons.Rounded.Lock
    } else {
        when {
            achievementId.startsWith("rep_") -> Icons.Rounded.FitnessCenter
            achievementId.startsWith("pb_") -> Icons.Rounded.Bolt
            achievementId.startsWith("win_") -> Icons.Rounded.EmojiEvents
            achievementId.startsWith("streak_") -> Icons.Rounded.Whatshot
            achievementId.startsWith("daily_") -> Icons.Rounded.LocalFireDepartment
            achievementId.startsWith("form_") -> Icons.Rounded.Verified
            achievementId.startsWith("story_") -> Icons.Rounded.AutoStories
            achievementId.startsWith("sets_") -> Icons.Rounded.Timer
            achievementId.startsWith("social_") -> Icons.Rounded.Groups
            achievementId.startsWith("meta_") -> Icons.Rounded.Shield
            achievementId == "a1" -> Icons.Rounded.Whatshot
            achievementId == "a2" -> Icons.Rounded.FitnessCenter
            achievementId == "a3" -> Icons.Rounded.Bolt
            achievementId == "a4" -> Icons.Rounded.Verified
            achievementId == "a5" -> Icons.Rounded.EmojiEvents
            else -> Icons.Rounded.WorkspacePremium
        }
    }
    val iconTint = if (!unlocked) {
        ArenaColors.TextMuted
    } else {
        when (tier) {
            BadgeTier.BRONZE -> Color(0xFFFBBF24)
            BadgeTier.SILVER -> Color(0xFFE2E8F0)
            BadgeTier.GOLD -> Color(0xFFFDE047)
            BadgeTier.CRIMSON -> Color(0xFFFF6B6B)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(72.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                fun hexPath(r: Float) = Path().apply {
                    for (i in 0 until 6) {
                        val angle = Math.toRadians((60 * i - 30).toDouble())
                        val px = cx + (r * cos(angle)).toFloat()
                        val py = cy + (r * sin(angle)).toFloat()
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                val outer = hexPath(size.minDimension * 0.48f)
                val inner = hexPath(size.minDimension * 0.42f)
                drawPath(path = outer, brush = borderBrush)
                drawPath(path = inner, brush = innerBrush)
            }
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = if (unlocked) ArenaColors.TextPrimary else ArenaColors.TextMuted,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle.isNotEmpty()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = ArenaColors.TextSecondary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun StatMiniTile(
    label: String,
    value: String,
    accent: Color = ArenaColors.EmberGold,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = accent,
) {
    val outerShape = chamferedShape(10.dp)
    val innerShape = chamferedShape(9.dp)
    Box(
        modifier = modifier
            .clip(outerShape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0x99FF3030), Color(0x993F3F4A), Color(0x99FF6B35)),
                ),
            )
            .padding(1.2.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(innerShape)
                .background(Brush.verticalGradient(listOf(Color(0xFF1C1C24), Color(0xFF111116))))
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = ArenaColors.TextSecondary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
