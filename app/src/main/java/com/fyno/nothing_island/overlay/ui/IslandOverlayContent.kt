package com.fyno.nothing_island.overlay.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fyno.nothing_island.data.model.AnimationStyle
import com.fyno.nothing_island.data.model.IslandSettings
import com.fyno.nothing_island.island.IslandAction
import com.fyno.nothing_island.island.IslandActionIcon
import com.fyno.nothing_island.island.IslandBadgeType
import com.fyno.nothing_island.island.IslandDisplayMode
import com.fyno.nothing_island.island.IslandEvent
import com.fyno.nothing_island.island.IslandState
import com.fyno.nothing_island.ui.theme.NothingBlack
import com.fyno.nothing_island.ui.theme.NothingBodyFontFamily
import com.fyno.nothing_island.ui.theme.NothingBorderDark
import com.fyno.nothing_island.ui.theme.NothingDotFontFamily
import com.fyno.nothing_island.ui.theme.NothingGreenOk
import com.fyno.nothing_island.ui.theme.NothingRed
import com.fyno.nothing_island.ui.theme.NothingSurfaceVariantDark
import com.fyno.nothing_island.ui.theme.NothingTextPrimaryDark
import com.fyno.nothing_island.ui.theme.NothingTextSecondaryDark
import kotlin.math.abs

private const val SWIPE_THRESHOLD_PX = 84f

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

    val expanded = state.displayMode == IslandDisplayMode.EXPANDED
    val speed = settings.animationSpeed.coerceIn(0.5f, 2.0f)
    val dpSpec = remember(settings.animationStyle, speed) {
        dpAnimationSpec(settings.animationStyle, speed)
    }

    val targetWidth = if (expanded) 332.dp else settings.pillWidthDp.coerceIn(112, 260).dp
    val targetCorner = if (expanded) 26.dp else (settings.pillHeightDp / 2).coerceAtLeast(16).dp

    val animatedWidth by animateDpAsState(
        targetValue = targetWidth,
        animationSpec = dpSpec,
        label = "islandWidth"
    )
    val animatedCorner by animateDpAsState(
        targetValue = targetCorner,
        animationSpec = dpSpec,
        label = "islandCorner"
    )

    var accumulatedDrag by remember(event.id, expanded) { mutableFloatStateOf(0f) }

    val borderColor = if (event.accentHighlight) {
        NothingRed.copy(alpha = 0.7f)
    } else {
        NothingBorderDark
    }

    Surface(
        modifier = Modifier
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .widthIn(min = settings.pillWidthDp.dp, max = 348.dp)
            .width(animatedWidth)
            .pointerInput(event.id, state.hasMultipleEvents) {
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
                indication = null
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
            },
        shape = RoundedCornerShape(animatedCorner),
        color = NothingBlack,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 6.dp
    ) {
        AnimatedContent(
            targetState = expanded to event,
            transitionSpec = {
                if (settings.animationStyle == AnimationStyle.MINIMAL_POWER_SAVE) {
                    fadeIn(animationSpec = snap()) togetherWith fadeOut(animationSpec = snap())
                } else {
                    val duration = (160 / speed).toInt().coerceIn(80, 260)
                    fadeIn(tween(duration)) togetherWith fadeOut(tween(duration / 2))
                }
            },
            label = "islandModeTransition"
        ) { (isExpanded, activeEvent) ->
            if (isExpanded) {
                ExpandedIslandBody(
                    event = activeEvent,
                    eventCount = state.activeEvents.size,
                    currentIndex = state.currentIndex,
                    onCollapse = onCollapse,
                    onDismiss = onDismiss
                )
            } else {
                CompactIslandBody(
                    event = activeEvent,
                    minHeightDp = settings.pillHeightDp.coerceIn(28, 48).dp,
                    hasMultipleEvents = state.hasMultipleEvents
                )
            }
        }
    }
}

@Composable
private fun CompactIslandBody(
    event: IslandEvent,
    minHeightDp: Dp,
    hasMultipleEvents: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = minHeightDp)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = iconForBadge(event.badge),
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = tintForBadge(event)
            )
            Text(
                text = event.compactLabel.ifBlank { event.title },
                fontFamily = NothingDotFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                letterSpacing = 0.8.sp,
                color = NothingTextPrimaryDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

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
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (event.accentHighlight) NothingRed else tintForBadge(event))
            )
        }
    }
}

@Composable
private fun ExpandedIslandBody(
    event: IslandEvent,
    eventCount: Int,
    currentIndex: Int,
    onCollapse: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(NothingSurfaceVariantDark),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconForBadge(event.badge),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = tintForBadge(event)
                    )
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
                    if (event.subtitle.isNotBlank()) {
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
                    .background(NothingSurfaceVariantDark)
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
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(34.dp)
            .clickable(onClick = action.onClick),
        shape = CircleShape,
        color = NothingSurfaceVariantDark,
        border = BorderStroke(1.dp, NothingBorderDark)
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
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessMediumLow * speed
    )
    AnimationStyle.SNAPPY -> tween(
        durationMillis = (180 / speed).toInt().coerceIn(80, 320)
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
