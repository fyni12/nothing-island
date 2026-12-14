package com.fyno.nothing_island.overlay.ui

import android.content.Context
import android.graphics.Bitmap
import android.os.PowerManager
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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fyno.nothing_island.data.model.AccentColorPreset
import com.fyno.nothing_island.data.model.AnimationStyle
import com.fyno.nothing_island.data.model.AppThemeMode
import com.fyno.nothing_island.data.model.CompactLongPressAction
import com.fyno.nothing_island.data.model.CompactRightIndicator
import com.fyno.nothing_island.data.model.CutoutAlignment
import com.fyno.nothing_island.data.model.HorizontalSwipeAction
import com.fyno.nothing_island.data.model.IslandBorderStyle
import com.fyno.nothing_island.data.model.IslandSettings
import com.fyno.nothing_island.data.model.MediaVisualStyle
import com.fyno.nothing_island.island.ChronometerFormatter
import com.fyno.nothing_island.island.IslandAction
import com.fyno.nothing_island.island.IslandActionIcon
import com.fyno.nothing_island.island.IslandBadgeType
import com.fyno.nothing_island.island.IslandDisplayMode
import com.fyno.nothing_island.island.IslandEvent
import com.fyno.nothing_island.island.IslandEventType
import com.fyno.nothing_island.island.IslandState
import com.fyno.nothing_island.ui.theme.CustomColorUtils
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

@OptIn(ExperimentalFoundationApi::class)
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

    val haptics = LocalHapticFeedback.current
    val triggerHaptic = {
        if (settings.hapticFeedbackEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val context = LocalContext.current
    val systemPowerSave = remember(context, state.isVisible) {
        (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isPowerSaveMode == true
    }
    val isCalibration = event.id == CALIBRATION_GUIDE_ID
    val expanded = !isCalibration && state.displayMode == IslandDisplayMode.EXPANDED
    val isPeek = !isCalibration && state.displayMode == IslandDisplayMode.PEEK
    val speed = settings.animationSpeed.coerceIn(0.5f, 2.0f)
    val powerSave = settings.animationStyle == AnimationStyle.MINIMAL_POWER_SAVE || systemPowerSave
    val isLiquidGlass = settings.themeMode == AppThemeMode.LIQUID_GLASS
    val isCustomTheme = settings.themeMode == AppThemeMode.CUSTOM
    val accentColor = resolveAccentColor(settings, event)
    val bgOpacity = settings.islandOpacity.coerceIn(0.60f, 1.0f)
    val islandTextPrimary = if (isCustomTheme) {
        Color(CustomColorUtils.deriveOnColorArgb(settings.customBackgroundColorArgb))
    } else {
        NothingTextPrimaryDark
    }
    val islandTextSecondary = if (isCustomTheme) {
        Color(CustomColorUtils.deriveSecondaryOnColorArgb(settings.customBackgroundColorArgb))
    } else {
        NothingTextSecondaryDark
    }
    val islandSurfaceVariant = if (isCustomTheme) {
        Color(CustomColorUtils.deriveSurfaceVariantArgb(settings.customBackgroundColorArgb))
    } else if (isLiquidGlass) {
        LiquidGlassChipSurface
    } else {
        NothingSurfaceVariantDark
    }
    val islandBorderColor = if (isCustomTheme) {
        Color(CustomColorUtils.deriveBorderArgb(settings.customBackgroundColorArgb))
    } else {
        NothingBorderDark
    }
    val redactSensitive = settings.hideSensitiveOnLockScreen &&
        state.isDeviceLocked &&
        event.type == IslandEventType.NOTIFICATION

    val dpSpec = remember(settings.animationStyle, speed) {
        dpAnimationSpec(settings.animationStyle, speed)
    }

    val compactWidth = settings.pillWidthDp.coerceIn(88, 260).dp
    val compactHeight = settings.pillHeightDp.coerceIn(24, 56).dp
    val showActions = settings.showExpandedActions && event.actions.isNotEmpty() && !redactSensitive
    val showFooterRow = settings.showExpandedFooterHint || state.activeEvents.size > 1
    val expandedTopPadding = settings.expandedTopPaddingDp.coerceIn(12, 56)
    val fontScale = settings.expandedFontScale.coerceIn(0.85f, 1.25f)
    val fontExtraDp = ((fontScale - 1.0f).coerceAtLeast(0f) * 32f).toInt()
    val expandedHeight = (
        expandedTopPadding +
            74 +
            (if (showActions) 42 else 0) +
            (if (showFooterRow) 20 else 0) +
            fontExtraDp
        ).dp

    val peekWidth = (settings.expandedWidthDp - 12).coerceIn(248, 344).dp
    val peekHeight = (expandedTopPadding + 58 + fontExtraDp).dp

    val targetWidth = when {
        expanded -> settings.expandedWidthDp.coerceIn(260, 360).dp
        isPeek -> peekWidth
        else -> compactWidth
    }
    val targetHeight = when {
        expanded -> expandedHeight
        isPeek -> peekHeight
        else -> compactHeight
    }
    val targetCorner = when {
        expanded -> settings.expandedCornerRadiusDp.coerceIn(14, 36).dp
        isPeek -> settings.expandedCornerRadiusDp.coerceIn(18, 28).dp
        else -> (settings.pillHeightDp / 2).coerceAtLeast(12).dp
    }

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
        targetValue = if (expanded || isPeek) 1f else 0f,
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
        val borderModifier = when {
            isCalibration -> Modifier.border(1.5.dp, CalibrationBlue, islandShape)
            settings.borderStyle == IslandBorderStyle.NONE -> Modifier
            settings.borderStyle == IslandBorderStyle.ACCENT_GLOW -> Modifier.border(
                width = 1.5.dp,
                color = accentColor.copy(alpha = 0.85f),
                shape = islandShape
            )
            isLiquidGlass -> Modifier.border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = if (event.accentHighlight) {
                        listOf(Color.White.copy(alpha = 0.58f), accentColor.copy(alpha = 0.78f))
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
            else -> Modifier.border(
                width = 1.dp,
                color = if (event.accentHighlight) accentColor.copy(alpha = 0.78f) else islandBorderColor,
                shape = islandShape
            )
        }

        val backgroundModifier = when {
            isCalibration -> Modifier.background(Color(0x99000000))
            isCustomTheme -> Modifier.background(Color(settings.customBackgroundColorArgb).copy(alpha = bgOpacity))
            isLiquidGlass -> Modifier.background(
                Brush.verticalGradient(
                    colors = listOf(
                        LiquidGlassIslandTop.copy(alpha = (LiquidGlassIslandTop.alpha * bgOpacity).coerceIn(0.45f, 0.95f)),
                        LiquidGlassIslandBottom.copy(alpha = (LiquidGlassIslandBottom.alpha * bgOpacity).coerceIn(0.40f, 0.90f))
                    )
                )
            )
            else -> Modifier.background(NothingBlack.copy(alpha = bgOpacity))
        }

        val baseModifier = Modifier
            .width(animatedWidth)
            .height(animatedHeight)
            .clip(islandShape)
            .then(backgroundModifier)
            .then(borderModifier)
            .pointerInput(event.id, state.hasMultipleEvents, isCalibration, settings.horizontalSwipeAction) {
                if (isCalibration || settings.horizontalSwipeAction == HorizontalSwipeAction.DISABLED) {
                    return@pointerInput
                }
                detectHorizontalDragGestures(
                    onDragStart = { accumulatedDrag = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        accumulatedDrag += dragAmount
                    },
                    onDragEnd = {
                        if (abs(accumulatedDrag) >= SWIPE_THRESHOLD_PX) {
                            when (settings.horizontalSwipeAction) {
                                HorizontalSwipeAction.CYCLE_OR_DISMISS -> {
                                    if (state.hasMultipleEvents) {
                                        triggerHaptic()
                                        if (accumulatedDrag < 0f) onCycleNext() else onCyclePrevious()
                                    }
                                }
                                HorizontalSwipeAction.DISMISS_ONLY -> {
                                    triggerHaptic()
                                    onDismiss()
                                }
                                HorizontalSwipeAction.DISABLED -> Unit
                            }
                        }
                        accumulatedDrag = 0f
                    },
                    onDragCancel = { accumulatedDrag = 0f }
                )
            }
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = !isCalibration,
                onClick = {
                    triggerHaptic()
                    when {
                        isPeek -> {
                            val openAction = if (redactSensitive) null else event.onOpen
                            openAction?.invoke()
                            onDismiss()
                        }
                        expanded -> {
                            val openAction = if (redactSensitive) null else event.onOpen
                            if (openAction != null) {
                                openAction()
                                onCollapse()
                            } else {
                                onCollapse()
                            }
                        }
                        else -> onToggleExpand()
                    }
                },
                onLongClick = {
                    if (!expanded && !isPeek) {
                        when (settings.compactLongPressAction) {
                            CompactLongPressAction.OPEN_APP -> {
                                if (!redactSensitive) {
                                    event.onOpen?.let {
                                        triggerHaptic()
                                        it()
                                    }
                                }
                            }
                            CompactLongPressAction.DISMISS -> {
                                triggerHaptic()
                                onDismiss()
                            }
                            CompactLongPressAction.NONE -> Unit
                        }
                    }
                }
            )

        Box(modifier = baseModifier) {
            if (isCalibration) {
                CalibrationBlueDotBody(pillHeightDp = compactHeight)
            } else if (isPeek) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = expandedAlpha }
                ) {
                    PeekIslandBody(
                        event = event,
                        accentColor = accentColor,
                        textPrimary = islandTextPrimary,
                        textSecondary = islandTextSecondary,
                        chipSurface = islandSurfaceVariant,
                        redactSensitive = redactSensitive,
                        topPaddingDp = expandedTopPadding.dp,
                        fontScale = fontScale
                    )
                }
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
                        accentColor = accentColor,
                        textPrimary = islandTextPrimary,
                        textSecondary = islandTextSecondary,
                        chipSurface = islandSurfaceVariant,
                        borderColor = islandBorderColor,
                        mediaVisualStyle = settings.mediaVisualStyle,
                        redactSensitive = redactSensitive,
                        topPaddingDp = expandedTopPadding.dp,
                        fontScale = fontScale,
                        showActions = showActions,
                        showFooterHint = settings.showExpandedFooterHint,
                        onCollapse = {
                            triggerHaptic()
                            onCollapse()
                        },
                        onDismiss = {
                            triggerHaptic()
                            onDismiss()
                        }
                    )
                }
            } else {
                CompactIslandBody(
                    event = event,
                    pillHeightDp = compactHeight,
                    hasMultipleEvents = state.hasMultipleEvents,
                    powerSave = powerSave,
                    accentColor = accentColor,
                    textPrimary = islandTextPrimary,
                    textSecondary = islandTextSecondary,
                    mediaVisualStyle = settings.mediaVisualStyle,
                    showMediaVisualizer = settings.showMediaVisualizer,
                    rightIndicator = settings.compactRightIndicator,
                    redactSensitive = redactSensitive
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
    powerSave: Boolean,
    accentColor: Color,
    visualStyle: MediaVisualStyle
) {
    val bitmap = artwork as? Bitmap
    val imageBitmap = remember(bitmap) { bitmap?.asImageBitmap() }
    val shouldRotate = visualStyle == MediaVisualStyle.SPINNING_VINYL && isPlaying && !powerSave
    val shape = if (visualStyle == MediaVisualStyle.STATIC_ARTWORK) RoundedCornerShape(6.dp) else CircleShape

    // Defer reading animated rotation state to graphicsLayer so spinning artwork
    // updates only the GPU layer transform with zero Compose recompositions per frame.
    val rotationState = if (shouldRotate) {
        val infiniteTransition = rememberInfiniteTransition(label = "vinylSpin")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "vinylAngle"
        )
    } else {
        null
    }

    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer { rotationZ = rotationState?.value ?: 0f }
            .clip(shape)
            .background(NothingSurfaceVariantDark)
            .border(
                width = 1.dp,
                color = if (isPlaying) accentColor.copy(alpha = 0.65f) else NothingBorderDark,
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (imageBitmap != null && visualStyle != MediaVisualStyle.MINIMAL_ICON) {
            Image(
                bitmap = imageBitmap,
                contentDescription = "Portada del álbum",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (visualStyle == MediaVisualStyle.SPINNING_VINYL) {
                Box(
                    modifier = Modifier
                        .size((size * 0.24f).coerceAtLeast(4.dp))
                        .clip(CircleShape)
                        .background(NothingBlack)
                        .border(0.8.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                )
            }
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
                    tint = if (isPlaying) accentColor else NothingTextPrimaryDark
                )
            }
        }
    }
}

/**
 * Punch-hole-safe compact layout:
 * - Left edge: spinning album art (media) or crisp icon.
 * - Center: intentionally empty so centered front cameras never cover any text.
 * - Right edge: configurable minimal indicator (bars for media, short time for timers, % for battery/BT, dot, or clean).
 */
@Composable
private fun CompactIslandBody(
    event: IslandEvent,
    pillHeightDp: Dp,
    hasMultipleEvents: Boolean,
    powerSave: Boolean,
    accentColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    mediaVisualStyle: MediaVisualStyle,
    showMediaVisualizer: Boolean,
    rightIndicator: CompactRightIndicator,
    redactSensitive: Boolean
) {
    val liveChrono = rememberLiveChronometerText(event)
    val timerDisplayText = liveChrono ?: event.compactLabel.takeIf {
        event.type == IslandEventType.TIMER && it.contains(":")
    }
    val iconSize = (pillHeightDp - 10.dp).coerceIn(16.dp, 24.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        // Left side of camera punch-hole: artwork or icon only
        Box(modifier = Modifier.align(Alignment.CenterStart)) {
            if (event.type == IslandEventType.MEDIA && mediaVisualStyle != MediaVisualStyle.MINIMAL_ICON) {
                SpinningAlbumArt(
                    artwork = event.artwork,
                    isPlaying = event.isPlaying,
                    size = iconSize,
                    powerSave = powerSave,
                    accentColor = accentColor,
                    visualStyle = mediaVisualStyle
                )
            } else if (!redactSensitive &&
                (event.type == IslandEventType.NOTIFICATION || event.type == IslandEventType.CALL) &&
                event.artwork is Bitmap
            ) {
                NotificationAvatar(
                    event = event,
                    redactSensitive = false,
                    size = iconSize,
                    chipSurface = Color.Transparent,
                    borderColor = accentColor.copy(alpha = 0.45f),
                    accentColor = accentColor,
                    textPrimary = textPrimary
                )
            } else {
                Icon(
                    imageVector = iconForBadge(event.badge),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = tintForBadge(event, accentColor, textPrimary)
                )
            }
        }

        // Right side of camera punch-hole: configurable ultra-compact metric or minimal dot indicator
        if (rightIndicator != CompactRightIndicator.CLEAN) {
            Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                when {
                    rightIndicator == CompactRightIndicator.DOT_ONLY -> {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (event.accentHighlight) accentColor else tintForBadge(event, accentColor))
                        )
                    }
                    timerDisplayText != null -> {
                        Text(
                            text = timerDisplayText,
                            fontFamily = NothingDotFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            letterSpacing = 0.5.sp,
                            color = accentColor,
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
                            color = tintForBadge(event, accentColor, textPrimary),
                            maxLines = 1
                        )
                    }
                    event.type == IslandEventType.MEDIA && showMediaVisualizer -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            val barColor = if (event.isPlaying) accentColor else textSecondary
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
                                        .background(textSecondary)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (event.accentHighlight) accentColor else tintForBadge(event, accentColor, textPrimary))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationAvatar(
    event: IslandEvent,
    redactSensitive: Boolean,
    size: Dp,
    chipSurface: Color,
    borderColor: Color,
    accentColor: Color,
    textPrimary: Color,
    iconTint: Color = tintForBadge(event, accentColor, textPrimary)
) {
    val bitmap = if (redactSensitive) null else event.artwork as? Bitmap
    val imageBitmap = remember(bitmap) { bitmap?.takeIf { !it.isRecycled }?.asImageBitmap() }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(chipSurface)
            .border(1.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = iconForBadge(event.badge),
                contentDescription = null,
                modifier = Modifier.size(size * 0.5f),
                tint = iconTint
            )
        }
    }
}

@Composable
private fun PeekIslandBody(
    event: IslandEvent,
    accentColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    chipSurface: Color,
    redactSensitive: Boolean,
    topPaddingDp: Dp,
    fontScale: Float
) {
    val displayTitle = if (redactSensitive) "NOTIFICACIÓN" else event.title
    val displaySubtitle = if (redactSensitive) {
        "Contenido oculto en pantalla de bloqueo"
    } else {
        event.subtitle.ifEmpty { event.compactLabel }
    }
    val appTag = if (redactSensitive) "" else event.compactLabel.take(12).uppercase()

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 14.dp, end = 14.dp, top = topPaddingDp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        NotificationAvatar(
            event = event,
            redactSensitive = redactSensitive,
            size = 36.dp,
            chipSurface = chipSurface,
            borderColor = accentColor.copy(alpha = 0.45f),
            accentColor = accentColor,
            textPrimary = textPrimary,
            iconTint = accentColor
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = displayTitle,
                    fontFamily = NothingBodyFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (12.5f * fontScale).sp,
                    color = textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (appTag.isNotEmpty() && !displayTitle.equals(event.compactLabel, ignoreCase = true)) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = appTag,
                        fontFamily = NothingDotFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = (9f * fontScale).sp,
                        letterSpacing = 0.6.sp,
                        color = accentColor,
                        maxLines = 1
                    )
                }
            }
            if (displaySubtitle.isNotEmpty()) {
                Text(
                    text = displaySubtitle,
                    fontFamily = NothingBodyFontFamily,
                    fontSize = (11.5f * fontScale).sp,
                    lineHeight = (14.5f * fontScale).sp,
                    color = textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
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
    accentColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    chipSurface: Color,
    borderColor: Color,
    mediaVisualStyle: MediaVisualStyle,
    redactSensitive: Boolean,
    topPaddingDp: Dp,
    fontScale: Float,
    showActions: Boolean,
    showFooterHint: Boolean,
    onCollapse: () -> Unit,
    onDismiss: () -> Unit
) {
    val liveChrono = rememberLiveChronometerText(event)
    val timerDisplayText = liveChrono ?: event.compactLabel.takeIf {
        event.type == IslandEventType.TIMER && it.contains(":")
    }
    val displayTitle = if (redactSensitive) "NOTIFICACIÓN" else event.title.uppercase()
    val displaySubtitle = if (redactSensitive) "Contenido oculto en pantalla de bloqueo" else event.subtitle

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = topPaddingDp, bottom = 14.dp),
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
                if (event.type == IslandEventType.MEDIA && mediaVisualStyle != MediaVisualStyle.MINIMAL_ICON) {
                    SpinningAlbumArt(
                        artwork = event.artwork,
                        isPlaying = event.isPlaying,
                        size = 44.dp,
                        powerSave = powerSave,
                        accentColor = accentColor,
                        visualStyle = mediaVisualStyle
                    )
                } else {
                    NotificationAvatar(
                        event = event,
                        redactSensitive = redactSensitive,
                        size = 38.dp,
                        chipSurface = chipSurface,
                        borderColor = borderColor.copy(alpha = 0.65f),
                        accentColor = accentColor,
                        textPrimary = textPrimary
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayTitle,
                        fontFamily = NothingDotFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (12f * fontScale).sp,
                        letterSpacing = 0.9.sp,
                        color = textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (timerDisplayText != null && !redactSensitive) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = timerDisplayText,
                            fontFamily = NothingDotFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (20f * fontScale).sp,
                            letterSpacing = 1.4.sp,
                            color = accentColor,
                            maxLines = 1
                        )
                    } else if (displaySubtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = displaySubtitle,
                            fontFamily = NothingBodyFontFamily,
                            fontSize = (13f * fontScale).sp,
                            color = textSecondary,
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
                    .background(chipSurface)
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Descartar",
                    modifier = Modifier.size(14.dp),
                    tint = textSecondary
                )
            }
        }

        if (showActions) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                event.actions.forEach { action ->
                    IslandActionChip(
                        action = action,
                        isLiquidGlass = isLiquidGlass,
                        chipSurface = chipSurface,
                        borderColor = borderColor,
                        textPrimary = textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (showFooterHint || eventCount > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showFooterHint) {
                    Text(
                        text = if (event.onOpen != null && !redactSensitive) {
                            "TOCA PARA ABRIR · TOCA FUERA PARA CERRAR"
                        } else {
                            "TOCA FUERA PARA CERRAR"
                        },
                        fontFamily = NothingDotFontFamily,
                        fontSize = 9.sp,
                        letterSpacing = 0.8.sp,
                        color = textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onCollapse)
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                if (eventCount > 1) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(eventCount) { index ->
                            Box(
                                modifier = Modifier
                                    .size(if (index == currentIndex) 6.dp else 4.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (index == currentIndex) accentColor else NothingBorderDark
                                    )
                            )
                        }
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
    chipSurface: Color,
    borderColor: Color,
    textPrimary: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(34.dp)
            .clickable(onClick = action.onClick),
        shape = CircleShape,
        color = chipSurface,
        border = BorderStroke(
            1.dp,
            if (isLiquidGlass) Color.White.copy(alpha = 0.28f) else borderColor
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
                tint = textPrimary
            )
            if (action.label.isNotBlank()) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = action.label.uppercase(),
                    fontFamily = NothingDotFontFamily,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                    color = textPrimary,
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

private fun resolveAccentColor(settings: IslandSettings, event: IslandEvent): Color {
    if (settings.themeMode == AppThemeMode.CUSTOM) {
        if (settings.accentColorPreset == AccentColorPreset.DYNAMIC_ARTWORK && event.accentColorArgb != null) {
            return Color(event.accentColorArgb)
        }
        return Color(settings.customAccentColorArgb)
    }
    return when (settings.accentColorPreset) {
        AccentColorPreset.NOTHING_RED -> NothingRed
        AccentColorPreset.PURE_WHITE -> Color(0xFFF5F5F5)
        AccentColorPreset.ELECTRIC_BLUE -> Color(0xFF0EA5E9)
        AccentColorPreset.MATRIX_GREEN -> Color(0xFF22C55E)
        AccentColorPreset.AMBER -> Color(0xFFF59E0B)
        AccentColorPreset.DYNAMIC_ARTWORK -> event.accentColorArgb?.let(::Color) ?: NothingRed
    }
}

private fun tintForBadge(
    event: IslandEvent,
    accentColor: Color,
    defaultTint: Color = NothingTextPrimaryDark
): Color = when {
    event.accentHighlight -> accentColor
    event.badge == IslandBadgeType.BATTERY_CHARGING || event.badge == IslandBadgeType.BATTERY_FAST -> NothingGreenOk
    event.badge == IslandBadgeType.CALL -> NothingGreenOk
    else -> defaultTint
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
