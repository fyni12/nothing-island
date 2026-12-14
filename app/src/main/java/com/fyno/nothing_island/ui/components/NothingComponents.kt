package com.fyno.nothing_island.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.fyno.nothing_island.ui.theme.LiquidGlassIslandBottom
import com.fyno.nothing_island.ui.theme.LiquidGlassIslandTop
import com.fyno.nothing_island.ui.theme.LocalIsLiquidGlass
import com.fyno.nothing_island.ui.theme.NothingBlack
import com.fyno.nothing_island.ui.theme.NothingRed

@Composable
fun NothingCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val isLiquidGlass = LocalIsLiquidGlass.current
    val shape = RoundedCornerShape(22.dp)
    if (isLiquidGlass) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.14f),
                            Color.White.copy(alpha = 0.05f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.42f),
                            Color.White.copy(alpha = 0.10f),
                            Color.White.copy(alpha = 0.24f)
                        )
                    ),
                    shape = shape
                )
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                content = content
            )
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                content = content
            )
        }
    }
}

@Composable
fun NothingSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    accentDot: Boolean = false
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (accentDot) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(NothingRed)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun DotMatrixDivider(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.outline
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
    ) {
        val spacing = 8.dp.toPx()
        val radius = 1.2.dp.toPx()
        var x = radius
        val y = size.height / 2f
        while (x < size.width) {
            drawCircle(color = color, radius = radius, center = Offset(x, y))
            x += spacing
        }
    }
}

@Composable
fun NothingStatusBadge(
    label: String,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun IslandPreviewPill(
    enabled: Boolean,
    widthDp: Int,
    heightDp: Int,
    modifier: Modifier = Modifier
) {
    val isLiquidGlass = LocalIsLiquidGlass.current
    val pillModifier = if (isLiquidGlass) {
        modifier
            .width(widthDp.coerceIn(110, 220).dp)
            .height(heightDp.coerceIn(30, 48).dp)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(LiquidGlassIslandTop, LiquidGlassIslandBottom)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = if (enabled) {
                        listOf(Color.White.copy(alpha = 0.55f), NothingRed.copy(alpha = 0.55f))
                    } else {
                        listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f))
                    }
                ),
                shape = CircleShape
            )
            .padding(horizontal = 14.dp)
    } else {
        modifier
            .width(widthDp.coerceIn(110, 220).dp)
            .height(heightDp.coerceIn(30, 48).dp)
            .clip(CircleShape)
            .background(NothingBlack)
            .border(
                width = 1.dp,
                color = if (enabled) NothingRed.copy(alpha = 0.65f) else Color(0xFF2B2B30),
                shape = CircleShape
            )
            .padding(horizontal = 14.dp)
    }
    Box(
        modifier = pillModifier,
        contentAlignment = Alignment.Center
    ) {
        // Left: active status dot indicator
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(14.dp)
                .clip(CircleShape)
                .background(if (enabled) NothingRed.copy(alpha = 0.22f) else Color(0xFF222227))
                .border(
                    width = 1.dp,
                    color = if (enabled) NothingRed else Color(0xFF44444C),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(if (enabled) NothingRed else Color(0xFF666670))
            )
        }

        // Exact geometric center: camera punch-hole reference
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(13.dp)
                .clip(CircleShape)
                .background(Color(0xFF121216))
                .border(1.dp, Color(0xFF2E2E36), CircleShape)
        )

        // Right: minimal 3-bar Nothing waveform matching compact mode
        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val barColor = if (enabled) Color.White else Color(0xFF55555C)
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(barColor.copy(alpha = 0.65f))
            )
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(if (enabled) NothingRed else barColor)
            )
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(7.dp)
                    .clip(CircleShape)
                    .background(barColor.copy(alpha = 0.75f))
            )
        }
    }
}
