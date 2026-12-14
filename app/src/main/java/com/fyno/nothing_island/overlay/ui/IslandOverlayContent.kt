package com.fyno.nothing_island.overlay.ui

import android.graphics.Bitmap
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CallEnd
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fyno.nothing_island.data.model.AnimationStyle
import com.fyno.nothing_island.data.model.AppThemeMode
import com.fyno.nothing_island.data.model.CutoutAlignment
import com.fyno.nothing_island.data.model.IslandSettings
import com.fyno.nothing_island.island.ChronometerFormatter
import com.fyno.nothing_island.island.IslandAction
import com.fyno.nothing_island.island.IslandActionIcon
import com.fyno.nothing_island.island.IslandBadgeType
import com.fyno.nothing_island.island.IslandDisplayMode
import com.fyno.nothing_island.island.IslandEvent
import com.fyno.nothing_island.island.IslandEventType
import com.fyno.nothing_island.island.IslandState
import com.fyno.nothing_island.ui.theme.LiquidGlassChipSurface
import com.fyno.nothing_island.ui.theme.LiquidGlassIslandBottom
import com.fyno.nothing_island.ui.theme.LiquidGlassIslandTop
import com.fyno.nothing_island.ui.theme.NothingBlack
import com.fyno.nothing_island.ui.theme.NothingBodyFontFamily
import com.fyno.nothing_island.ui.theme.NothingBorderDark
import com.fyno.nothing_island.ui.theme.NothingDotFontFamily
import com.fyno.nothing_island.ui.theme.NothingGreenOk
import com.fyno.nothing_island.ui.theme.NothingRed
import com.fyno.nothing_island.ui.theme.NothingSurfaceVariantDark
import com.fyno.nothing_island.ui.theme.NothingTextPrimaryDark
import com.fyno.nothing_island.ui.theme.NothingTextSecondaryDark
import kotlinx.coroutines.delay
import kotlin.math.abs

private const val SWIPE_THRESHOLD_PX = 84f
private const val CALIBRATION_GUIDE_ID = "calibration-position-guide"
private val CalibrationBlue = Color(0xFF0EA5E9)
private val CalibrationBlueCore = Color(0xFF2563EB)

@Composable
fun IslandOverlayContent(
    state: IslandState,
    settings: IslandSettings,
    onToggleExpand: () -> Unit,
    onCollapse: () -> Unit,
    onCycleNext: () -> Unit,
    onCyclePrevious: () -> Unit,
    onDismiss: () -> Unit
) {
    val event = state.currentEvent ?: return
    if (!state.isVisible) return

    val isCalibration = event.id == CALIBRATION_GUIDE_ID
    val expanded = !isCalibration && state.displayMode == IslandDisplayMode.EXPANDED
    val speed = settings.animationSpeed.coerceIn(0.5f, 2.0f)
    val powerSave = settings.animationStyle == AnimationStyle.MINIMAL_POWER_SAVE
    val isLiquidGlass = settings.themeMode == AppThemeMode.LIQUID_GLASS
    val dpSpec = remember(settings.animationStyle, speed) {
        dpAnimationSpec(settings.animationStyle, speed)
    }

    val compactWidth = settings.pillWidthDp.coerceIn(88, 260).dp
    val compactHeight = settings.pillHeightDp.coerceIn(24, 56).dp
    val expandedHeight = if (event.actions.isNotEmpty()) 158.dp else 118.dp

    val targetWidth = if (expanded) 336.dp else compactWidth
    val targetHeight = if (expanded) expandedHeight else compactHeight
    val targetCorner = if (expanded) 26.dp else (settings.pillHeightDp / 2).coerceAtLeast(14).dp

    val animatedWidth by animateDpAsState(
        targetValue = targetWidth,
        animationSpec = dpSpec,
        label = "islandWidth"
    )
    val animatedHeight by animateDpAsState(
        targetValue = targetHeight,
        animationSpec = dpSpec,
        label = "islandHeight"
    )
    val animatedCorner by animateDpAsState(
        targetValue = targetCorner,
        animationSpec = dpSpec,
        label = "islandCorner"
    )
    val expandedAlpha by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = if (powerSave) {
            snap()
        } else {
            tween(durationMillis = (150 / speed).toInt().coerceIn(80, 220), easing = FastOutSlowInEasing)
        },
        label = "expandedAlpha"
    )

    val boxAlignment = when (settings.cutoutAlignment) {
        CutoutAlignment.LEFT -> Alignment.TopStart
        CutoutAlignment.CENTER -> Alignment.TopCenter
        CutoutAlignment.RIGHT -> Alignment.TopEnd
    }

    var accumulatedDrag by remember(event.id, expanded) { mutableFloatStateOf(0f) }

    val islandShape = RoundedCornerShape(animatedCorner)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp),
        contentAlignment = boxAlignment
    ) {
        val baseModifier = Modifier
            .width(animatedWidth)
            .height(animatedHeight)
            .clip(islandShape)
            .then(
                when {
                    isCalibration -> Modifier
                        .background(Color(0x99000000))
                        .border(1.5.dp, CalibrationBlue, islandShape)
                    isLiquidGlass -> Modifier
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(LiquidGlassIslandTop, LiquidGlassIslandBottom)
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                colors = if (event.accentHighlight) {
                                    listOf(Color.White.copy(alpha = 0.58f), NothingRed.copy(alpha = 0.78f))
                                } else {
                                    listOf(
                                        Color.White.copy(alpha = 0.48f),
                                        Color.White.copy(alpha = 0.12f),
                                        Color.White.copy(alpha = 0.28f)
                                    )
                                }
                            ),
                            shape = islandShape
                        )
                    else -> Modifier
                        .background(NothingBlack)
                        .border(
                            width = 1.dp,
                            color = if (event.accentHighlight) NothingRed.copy(alpha = 0.78f) else NothingBorderDark,
                            shape = islandShape
                        )
                }
            )
            .pointerInput(event.id, state.hasMultipleEvents, isCalibration) {
                if (isCalibration) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { accumulatedDrag = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        accumulatedDrag += dragAmount
                    },
                    onDragEnd = {
                        if (abs(accumulatedDrag) >= SWIPE_THRESHOLD_PX) {
                            if (state.hasMultipleEvents) {
                                if (accumulatedDrag < 0f) onCycleNext() else onCyclePrevious()
                            } else {
                                onDismiss()
                            }
                        }
                        accumulatedDrag = 0f
                    },
                    onDragCancel = { accumulatedDrag = 0f }
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = !isCalibration
            ) {
                if (expanded) {
                    val openAction = event.onOpen
                    if (openAction != null) {
                        openAction()
                        onCollapse()
                    } else {
                        onCollapse()
                    }
                } else {
                    onToggleExpand()
                }
            }

        Box(modifier = baseModifier) {
            if (isCalibration) {
                CalibrationBlueDotBody(pillHeightDp = compactHeight)
            } else if (expanded) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = expandedAlpha }
                ) {
                    ExpandedIslandBody(
                        event = event,
                        eventCount = state.activeEvents.size,
                        currentIndex = state.currentIndex,
                        powerSave = powerSave,
                        isLiquidGlass = isLiquidGlass,
                        onCollapse = onCollapse,
                        onDismiss = onDismiss
                    )
                }
            } else {
                CompactIslandBody(
                    event = event,
                    pillHeightDp = compactHeight,
                    hasMultipleEvents = state.hasMultipleEvents,
                    powerSave = powerSave
                )
            }
        }
    }
}

/**
 * Blue-dot alignment target for real-world camera punch-hole calibration:
 * oversized relative to the physical camera cutout so a bright blue halo peeks out
 * evenly all around the lens once the island is centered.
 */
@Composable
private fun CalibrationBlueDotBody(pillHeightDp: Dp) {
    val targetDiameter = (pillHeightDp - 4.dp).coerceIn(24.dp, 34.dp)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            drawLine(
                color = CalibrationBlue.copy(alpha = 0.72f),
                start = Offset(cx, 0f),
                end = Offset(cx, size.height),
                strokeWidth = 1.5.dp.toPx()
            )
            drawLine(
                color = CalibrationBlue.copy(alpha = 0.72f),
                start = Offset(0f, cy),
                end = Offset(size.width, cy),
                strokeWidth = 1.5.dp.toPx()
            )
        }
        Box(
            modifier = Modifier
                .size(targetDiameter)
                .clip(CircleShape)
                .background(CalibrationBlueCore)
                .border(2.5.dp, CalibrationBlue, CircleShape)
        )
    }
}

@Composable
private fun rememberLiveChronometerText(event: IslandEvent): String? {
    val baseMs = event.chronometerBaseMs ?: return null
    var nowMs by remember(event.id, baseMs) { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(event.id, baseMs) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    return ChronometerFormatter.format(
        nowMs = nowMs,
        baseMs = baseMs,
        countDown = event.chronometerCountDown
    )
}

@Composable
private fun SpinningAlbumArt(
    artwork: Any?,
    isPlaying: Boolean,
    size: Dp,
    powerSave: Boolean
) {
    val bitmap = artwork as? Bitmap
    val imageBitmap = remember(bitmap) { bitmap?.asImageBitmap() }

    val rotationDegrees = if (isPlaying && !powerSave) {
        val infiniteTransition = rememberInfiniteTransition(label = "vinylSpin")
        val angle by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "vinylAngle"
        )
        angle
    } else {
        0f
    }

    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer { rotationZ = rotationDegrees }
            .clip(CircleShape)
            .background(NothingSurfaceVariantDark)
            .border(
                width = 1.dp,
                color = if (isPlaying) NothingRed.copy(alpha = 0.65f) else NothingBorderDark,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = "Portada del álbum",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .size((size * 0.24f).coerceAtLeast(4.dp))
                    .clip(CircleShape)
                    .background(NothingBlack)
                    .border(0.8.dp, Color.White.copy(alpha = 0.55f), CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(size * 0.72f)
                    .clip(CircleShape)
                    .border(0.8.dp, NothingBorderDark, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.MusicNote,
                    contentDescription = null,
                    modifier = Modifier.size(size * 0.46f),
                    tint = if (isPlaying) NothingRed else NothingTextPrimaryDark
                )
            }
        }
    }
}

/**
 * Punch-hole-safe compact layout:
 * - Left edge: spinning album art (media) or crisp icon.
 * - Center: intentionally empty so centered front cameras never cover any text.
 * - Right edge: minimal indicator (bars for media, short time for timers, % for battery/BT, dot otherwise).
 */
@Composable
private fun CompactIslandBody(
    event: IslandEvent,
    pillHeightDp: Dp,
    hasMultipleEvents: Boolean,
    powerSave: Boolean
) {
    val liveChrono = rememberLiveChronometerText(event)
    val iconSize = (pillHeightDp - 12.dp).coerceIn(16.dp, 24.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        // Left side of camera punch-hole: artwork or icon only
        Box(modifier = Modifier.align(Alignment.CenterStart)) {
            if (event.type == IslandEventType.MEDIA) {
                SpinningAlbumArt(
                    artwork = event.artwork,
                    isPlaying = event.isPlaying,
                    size = iconSize,
                    powerSave = powerSave
                )
            } else {
                Icon(
                    imageVector = iconForBadge(event.badge),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = tintForBadge(event)
                )
            }
        }

        // Right side of camera punch-hole: ultra-compact metric or minimal dot indicator
        Box(modifier = Modifier.align(Alignment.CenterEnd)) {
            when {
                liveChrono != null -> {
                    Text(
                        text = liveChrono,
                        fontFamily = NothingDotFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp,
                        letterSpacing = 0.5.sp,
                        color = NothingRed,
                        maxLines = 1
                    )
                }
                (event.type == IslandEventType.CHARGING || event.type == IslandEventType.AUDIO_DEVICE) &&
                    event.compactLabel.endsWith("%") -> {
                    Text(
                        text = event.compactLabel,
                        fontFamily = NothingDotFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp,
                        color = tintForBadge(event),
                        maxLines = 1
                    )
                }
                event.type == IslandEventType.MEDIA -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val barColor = if (event.isPlaying) NothingRed else NothingTextSecondaryDark
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(barColor.copy(alpha = 0.7f))
                        )
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .height(11.dp)
                                .clip(CircleShape)
                                .background(barColor)
                        )
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .height(7.dp)
                                .clip(CircleShape)
                                .background(barColor.copy(alpha = 0.8f))
                        )
                    }
                }
                else -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (hasMultipleEvents) {
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(NothingTextSecondaryDark)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (event.accentHighlight) NothingRed else tintForBadge(event))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandedIslandBody(
    event: IslandEvent,
    eventCount: Int,
    currentIndex: Int,
    powerSave: Boolean,
    isLiquidGlass: Boolean,
    onCollapse: () -> Unit,
    onDismiss: () -> Unit
) {
    val liveChrono = rememberLiveChronometerText(event)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (event.type == IslandEventType.MEDIA) {
                    SpinningAlbumArt(
                        artwork = event.artwork,
                        isPlaying = event.isPlaying,
                        size = 44.dp,
                        powerSave = powerSave
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isLiquidGlass) LiquidGlassChipSurface else NothingSurfaceVariantDark),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = iconForBadge(event.badge),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = tintForBadge(event)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = event.title.uppercase(),
                        fontFamily = NothingDotFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        letterSpacing = 0.9.sp,
                        color = NothingTextPrimaryDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (liveChrono != null) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = liveChrono,
                            fontFamily = NothingDotFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            letterSpacing = 1.4.sp,
                            color = NothingRed,
                            maxLines = 1
                        )
                    } else if (event.subtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = event.subtitle,
                            fontFamily = NothingBodyFontFamily,
                            fontSize = 13.sp,
                            color = NothingTextSecondaryDark,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (isLiquidGlass) LiquidGlassChipSurface else NothingSurfaceVariantDark)
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Descartar",
                    modifier = Modifier.size(14.dp),
                    tint = NothingTextSecondaryDark
                )
            }
        }

        if (event.actions.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                event.actions.forEach { action ->
                    IslandActionChip(
                        action = action,
                        isLiquidGlass = isLiquidGlass,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (event.onOpen != null) "TOCA PARA ABRIR · DESLIZA" else "TOCA PARA COLAPSAR · DESLIZA",
                fontFamily = NothingDotFontFamily,
                fontSize = 9.sp,
                letterSpacing = 0.8.sp,
                color = NothingTextSecondaryDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onCollapse)
            )

            if (eventCount > 1) {
                Spacer(modifier = Modifier.width(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(eventCount) { index ->
                        Box(
                            modifier = Modifier
                                .size(if (index == currentIndex) 6.dp else 4.dp)
                                .clip(CircleShape)
                                .background(
                                    if (index == currentIndex) NothingRed else NothingBorderDark
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IslandActionChip(
    action: IslandAction,
    isLiquidGlass: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(34.dp)
            .clickable(onClick = action.onClick),
        shape = CircleShape,
        color = if (isLiquidGlass) LiquidGlassChipSurface else NothingSurfaceVariantDark,
        border = BorderStroke(
            1.dp,
            if (isLiquidGlass) Color.White.copy(alpha = 0.28f) else NothingBorderDark
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = iconForAction(action.icon),
                contentDescription = action.label,
                modifier = Modifier.size(16.dp),
                tint = NothingTextPrimaryDark
            )
            if (action.label.isNotBlank()) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = action.label.uppercase(),
                    fontFamily = NothingDotFontFamily,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                    color = NothingTextPrimaryDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun dpAnimationSpec(
    style: AnimationStyle,
    speed: Float
): FiniteAnimationSpec<Dp> = when (style) {
    AnimationStyle.FLUID_SPRING -> spring(
        dampingRatio = 0.88f,
        stiffness = 700f * speed
    )
    AnimationStyle.SNAPPY -> tween(
        durationMillis = (150 / speed).toInt().coerceIn(80, 220),
        easing = FastOutSlowInEasing
    )
    AnimationStyle.MINIMAL_POWER_SAVE -> snap()
}

private fun iconForBadge(badge: IslandBadgeType): ImageVector = when (badge) {
    IslandBadgeType.NOTIFICATION -> Icons.Outlined.NotificationsActive
    IslandBadgeType.MUSIC -> Icons.Outlined.MusicNote
    IslandBadgeType.BATTERY_CHARGING -> Icons.Outlined.BatteryChargingFull
    IslandBadgeType.BATTERY_FAST -> Icons.Outlined.Bolt
    IslandBadgeType.HEADPHONES -> Icons.Outlined.Headphones
    IslandBadgeType.SOUND_NORMAL -> Icons.AutoMirrored.Outlined.VolumeUp
    IslandBadgeType.SOUND_VIBRATE -> Icons.Outlined.Vibration
    IslandBadgeType.SOUND_SILENT -> Icons.AutoMirrored.Outlined.VolumeOff
    IslandBadgeType.CALL -> Icons.Outlined.Call
    IslandBadgeType.TIMER -> Icons.Outlined.Timer
}

private fun tintForBadge(event: IslandEvent): Color = when {
    event.accentHighlight -> NothingRed
    event.badge == IslandBadgeType.BATTERY_CHARGING || event.badge == IslandBadgeType.BATTERY_FAST -> NothingGreenOk
    event.badge == IslandBadgeType.CALL -> NothingGreenOk
    else -> NothingTextPrimaryDark
}

private fun iconForAction(icon: IslandActionIcon): ImageVector = when (icon) {
    IslandActionIcon.PLAY -> Icons.Outlined.PlayArrow
    IslandActionIcon.PAUSE -> Icons.Outlined.Pause
    IslandActionIcon.PREVIOUS -> Icons.Outlined.SkipPrevious
    IslandActionIcon.NEXT -> Icons.Outlined.SkipNext
    IslandActionIcon.ANSWER -> Icons.Outlined.Call
    IslandActionIcon.HANG_UP -> Icons.Outlined.CallEnd
    IslandActionIcon.DISMISS -> Icons.Outlined.Close
    IslandActionIcon.OPEN -> Icons.AutoMirrored.Outlined.OpenInNew
}
