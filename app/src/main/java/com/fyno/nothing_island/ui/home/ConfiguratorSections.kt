package com.fyno.nothing_island.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fyno.nothing_island.data.model.AnimationStyle
import com.fyno.nothing_island.data.model.CutoutAlignment
import com.fyno.nothing_island.data.model.IslandSettings
import com.fyno.nothing_island.system.InstalledAppInfo
import com.fyno.nothing_island.ui.components.DotMatrixDivider
import com.fyno.nothing_island.ui.components.IslandPreviewPill
import com.fyno.nothing_island.ui.components.NothingCard
import com.fyno.nothing_island.ui.components.NothingSectionHeader
import com.fyno.nothing_island.ui.components.NothingStatusBadge
import com.fyno.nothing_island.ui.theme.NothingGreenOk
import com.fyno.nothing_island.ui.theme.NothingRed
import java.util.Locale
import kotlin.math.roundToInt

fun LazyListScope.geometryConfiguratorItems(
    settings: IslandSettings,
    accessibilityReady: Boolean,
    positionGuideActive: Boolean,
    onTogglePositionGuide: (Boolean) -> Unit,
    onUpdateGeometry: (
        offsetXdp: Int?,
        offsetYdp: Int?,
        pillWidthDp: Int?,
        pillHeightDp: Int?,
        cutoutAlignment: CutoutAlignment?
    ) -> Unit,
    onResetGeometry: () -> Unit
) {
    item {
        NothingCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NothingSectionHeader(
                    title = "Guía de Posición Real",
                    modifier = Modifier.weight(1f),
                    accentDot = true
                )
                NothingStatusBadge(
                    label = "${settings.pillWidthDp}×${settings.pillHeightDp}",
                    dotColor = NothingRed
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Blueprint calibration box with grid, punch-hole marker, and live X/Y guide lines
            val previewAlignment = when (settings.cutoutAlignment) {
                CutoutAlignment.LEFT -> Alignment.TopStart
                CutoutAlignment.CENTER -> Alignment.TopCenter
                CutoutAlignment.RIGHT -> Alignment.TopEnd
            }
            val gridColor = MaterialTheme.colorScheme.outline
            val scaledOffsetX = (settings.offsetXdp / 2.5f).coerceIn(-64f, 64f)
            val scaledOffsetY = (settings.offsetYdp * 0.75f).coerceIn(0f, 68f)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 16.dp.toPx()
                    var gx = step
                    while (gx < size.width) {
                        var gy = step
                        while (gy < size.height) {
                            drawCircle(
                                color = gridColor.copy(alpha = 0.45f),
                                radius = 1.dp.toPx(),
                                center = Offset(gx, gy)
                            )
                            gy += step
                        }
                        gx += step
                    }

                    val anchorX = when (settings.cutoutAlignment) {
                        CutoutAlignment.LEFT -> 28.dp.toPx()
                        CutoutAlignment.CENTER -> size.width / 2f
                        CutoutAlignment.RIGHT -> size.width - 28.dp.toPx()
                    }
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)

                    // Vertical reference axis for selected alignment
                    drawLine(
                        color = gridColor,
                        start = Offset(anchorX, 0f),
                        end = Offset(anchorX, size.height),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dashEffect
                    )

                    // Camera punch-hole reference marker at top bezel
                    val cameraY = 14.dp.toPx()
                    drawCircle(
                        color = Color(0xFF0A0A0C),
                        radius = 6.dp.toPx(),
                        center = Offset(anchorX, cameraY)
                    )
                    drawCircle(
                        color = gridColor,
                        radius = 6.dp.toPx(),
                        center = Offset(anchorX, cameraY),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                    )

                    // Red live offset guide vectors (Y from top bezel, X from anchor)
                    val targetY = 8.dp.toPx() + scaledOffsetY.dp.toPx()
                    val targetX = (anchorX + scaledOffsetX.dp.toPx()).coerceIn(12f, size.width - 12f)
                    if (targetY > 2f) {
                        drawLine(
                            color = NothingRed.copy(alpha = 0.85f),
                            start = Offset(anchorX, 0f),
                            end = Offset(anchorX, targetY),
                            strokeWidth = 1.5.dp.toPx()
                        )
                    }
                    if (kotlin.math.abs(targetX - anchorX) > 2f) {
                        drawLine(
                            color = NothingRed.copy(alpha = 0.85f),
                            start = Offset(anchorX, targetY),
                            end = Offset(targetX, targetY),
                            strokeWidth = 1.5.dp.toPx()
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = previewAlignment
                ) {
                    IslandPreviewPill(
                        enabled = settings.islandEnabled,
                        widthDp = settings.pillWidthDp,
                        heightDp = settings.pillHeightDp,
                        modifier = Modifier.offset(
                            x = scaledOffsetX.dp,
                            y = scaledOffsetY.dp
                        )
                    )
                }

                // Bottom-right live coordinate badge
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "X ${if (settings.offsetXdp >= 0) "+" else ""}${settings.offsetXdp}dp",
                        style = MaterialTheme.typography.labelSmall,
                        color = NothingRed
                    )
                    Text(
                        text = "Y ${settings.offsetYdp}dp",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            DotMatrixDivider()
            Spacer(modifier = Modifier.height(10.dp))

            if (accessibilityReady && settings.islandEnabled) {
                NothingSettingToggleRow(
                    title = "Mostrar guía real arriba",
                    description = "Mantiene la isla visible en tu pantalla mientras mueves los controles para clavarla sobre la cámara.",
                    checked = positionGuideActive,
                    onCheckedChange = onTogglePositionGuide
                )
            } else {
                Text(
                    text = "Activa el Servicio de Accesibilidad en la pestaña INICIO para ver la guía real en vivo sobre tu cámara.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    item {
        NothingCard {
            NothingSectionHeader(title = "Alineación de Cámara", accentDot = true)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CutoutAlignment.entries.forEach { alignment ->
                    val label = when (alignment) {
                        CutoutAlignment.LEFT -> "IZQ"
                        CutoutAlignment.CENTER -> "CENTRO"
                        CutoutAlignment.RIGHT -> "DER"
                    }
                    NothingChoiceChip(
                        label = label,
                        selected = settings.cutoutAlignment == alignment,
                        onClick = { onUpdateGeometry(null, null, null, null, alignment) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            DotMatrixDivider()
            Spacer(modifier = Modifier.height(16.dp))

            NothingSliderRow(
                title = "Ancho de cápsula",
                valueLabel = "${settings.pillWidthDp} dp",
                value = settings.pillWidthDp.toFloat(),
                valueRange = 88f..260f,
                onValueChange = { onUpdateGeometry(null, null, it.roundToInt(), null, null) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            NothingSliderRow(
                title = "Alto de cápsula",
                valueLabel = "${settings.pillHeightDp} dp",
                value = settings.pillHeightDp.toFloat(),
                valueRange = 24f..56f,
                onValueChange = { onUpdateGeometry(null, null, null, it.roundToInt(), null) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            NothingSliderRow(
                title = "Desplazamiento horizontal (X)",
                valueLabel = "${settings.offsetXdp} dp",
                value = settings.offsetXdp.toFloat(),
                valueRange = -120f..120f,
                onValueChange = { onUpdateGeometry(it.roundToInt(), null, null, null, null) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            NothingSliderRow(
                title = "Desplazamiento vertical (Y)",
                valueLabel = "${settings.offsetYdp} dp",
                value = settings.offsetYdp.toFloat(),
                valueRange = 0f..80f,
                onValueChange = { onUpdateGeometry(null, it.roundToInt(), null, null, null) }
            )

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedButton(
                onClick = onResetGeometry,
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Icon(
                    imageVector = Icons.Outlined.RestartAlt,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = "RESTABLECER GEOMETRÍA",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

fun LazyListScope.behaviorConfiguratorItems(
    settings: IslandSettings,
    onAnimationStyleSelected: (AnimationStyle) -> Unit,
    onAnimationSpeedChanged: (Float) -> Unit,
    onUpdateTimeouts: (
        notificationAutoHideSec: Int?,
        systemEventAutoHideSec: Int?,
        autoHideMediaWhenIdle: Boolean?,
        mediaAutoHideSec: Int?
    ) -> Unit,
    onUpdateVisibilityGuards: (
        hideInFullscreen: Boolean?,
        hideInLandscape: Boolean?,
        hideOnLockScreen: Boolean?
    ) -> Unit,
    onResetAll: () -> Unit
) {
    item {
        NothingCard {
            NothingSectionHeader(title = "Animaciones y Energía", accentDot = true)
            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AnimationStyle.entries.forEach { style ->
                    val (title, desc) = when (style) {
                        AnimationStyle.FLUID_SPRING ->
                            "MUELLE FLUIDO" to "Transiciones elásticas suaves estilo Dynamic Island."
                        AnimationStyle.SNAPPY ->
                            "RÁPIDA" to "Respuesta directa con menor tiempo de fotogramas activos."
                        AnimationStyle.MINIMAL_POWER_SAVE ->
                            "AHORRO MÁXIMO" to "Desactiva animaciones continuas para mínimo consumo de batería."
                    }
                    AnimationStyleRow(
                        title = title,
                        description = desc,
                        selected = settings.animationStyle == style,
                        onClick = { onAnimationStyleSelected(style) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            DotMatrixDivider()
            Spacer(modifier = Modifier.height(14.dp))

            NothingSliderRow(
                title = "Velocidad de animación",
                valueLabel = String.format(Locale.US, "%.1fx", settings.animationSpeed),
                value = settings.animationSpeed,
                valueRange = 0.5f..2.0f,
                steps = 5,
                onValueChange = { raw ->
                    val snapped = (raw * 4f).roundToInt() / 4f
                    onAnimationSpeedChanged(snapped)
                }
            )
        }
    }

    item {
        NothingCard {
            NothingSectionHeader(title = "Tiempos de Auto-ocultado", accentDot = true)
            Spacer(modifier = Modifier.height(14.dp))

            NothingSliderRow(
                title = "Notificaciones",
                valueLabel = "${settings.notificationAutoHideSec} s",
                value = settings.notificationAutoHideSec.toFloat(),
                valueRange = 2f..30f,
                onValueChange = { onUpdateTimeouts(it.roundToInt(), null, null, null) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            NothingSliderRow(
                title = "Eventos del sistema (carga, BT, sonido)",
                valueLabel = "${settings.systemEventAutoHideSec} s",
                value = settings.systemEventAutoHideSec.toFloat(),
                valueRange = 1f..15f,
                onValueChange = { onUpdateTimeouts(null, it.roundToInt(), null, null) }
            )

            Spacer(modifier = Modifier.height(12.dp))
            DotMatrixDivider()
            Spacer(modifier = Modifier.height(10.dp))

            NothingSettingToggleRow(
                title = "Auto-ocultar música en reposo",
                description = "Oculta la isla tras unos segundos si no interactúas con el reproductor.",
                checked = settings.autoHideMediaWhenIdle,
                onCheckedChange = { onUpdateTimeouts(null, null, it, null) }
            )

            if (settings.autoHideMediaWhenIdle) {
                Spacer(modifier = Modifier.height(10.dp))
                NothingSliderRow(
                    title = "Espera multimedia",
                    valueLabel = "${settings.mediaAutoHideSec} s",
                    value = settings.mediaAutoHideSec.toFloat(),
                    valueRange = 5f..60f,
                    onValueChange = { onUpdateTimeouts(null, null, null, it.roundToInt()) }
                )
            }
        }
    }

    item {
        NothingCard {
            NothingSectionHeader(title = "Guardas de Visibilidad", accentDot = true)
            Spacer(modifier = Modifier.height(10.dp))

            NothingSettingToggleRow(
                title = "Ocultar en pantalla completa",
                description = "Desmonta la isla al ver vídeos o jugar en modo inmersivo.",
                checked = settings.hideInFullscreen,
                onCheckedChange = { onUpdateVisibilityGuards(it, null, null) }
            )

            Spacer(modifier = Modifier.height(6.dp))
            DotMatrixDivider()
            Spacer(modifier = Modifier.height(6.dp))

            NothingSettingToggleRow(
                title = "Ocultar en modo horizontal",
                description = "Evita interferencias al girar el teléfono en apaisado.",
                checked = settings.hideInLandscape,
                onCheckedChange = { onUpdateVisibilityGuards(null, it, null) }
            )

            Spacer(modifier = Modifier.height(6.dp))
            DotMatrixDivider()
            Spacer(modifier = Modifier.height(6.dp))

            NothingSettingToggleRow(
                title = "Ocultar en pantalla de bloqueo",
                description = "Mantiene la isla oculta hasta desbloquear el dispositivo.",
                checked = settings.hideOnLockScreen,
                onCheckedChange = { onUpdateVisibilityGuards(null, null, it) }
            )
        }
    }

    item {
        NothingCard {
            NothingSectionHeader(title = "Restablecer Configuración")
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Devuelve posición, tiempos, módulos y aplicaciones ignoradas a sus valores iniciales.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onResetAll,
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
                border = BorderStroke(1.dp, NothingRed)
            ) {
                Text(
                    text = "RESTABLECER TODO",
                    style = MaterialTheme.typography.labelSmall,
                    color = NothingRed
                )
            }
        }
    }
}

fun LazyListScope.ignoredAppsConfiguratorItems(
    apps: List<InstalledAppInfo>,
    ignoredPackages: Set<String>,
    loading: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onTogglePackageIgnored: (String, Boolean) -> Unit
) {
    val normalizedQuery = searchQuery.trim().lowercase()
    val filteredApps = if (normalizedQuery.isEmpty()) {
        apps
    } else {
        apps.filter {
            it.label.lowercase().contains(normalizedQuery) ||
                it.packageName.lowercase().contains(normalizedQuery)
        }
    }

    item {
        NothingCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NothingSectionHeader(
                    title = "Aplicaciones Ignoradas",
                    modifier = Modifier.weight(1f),
                    accentDot = true
                )
                NothingStatusBadge(
                    label = "${ignoredPackages.size} SILENCIADAS",
                    dotColor = if (ignoredPackages.isEmpty()) NothingGreenOk else NothingRed
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Activa el interruptor en las apps que NO quieres que muestren avisos en la isla.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                placeholder = {
                    Text(
                        text = "Buscar aplicación o paquete...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Limpiar búsqueda",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NothingRed,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )
        }
    }

    if (loading) {
        item {
            NothingCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = NothingRed
                    )
                    Spacer(modifier = Modifier.size(12.dp))
                    Text(
                        text = "Cargando aplicaciones locales...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    } else if (filteredApps.isEmpty()) {
        item {
            NothingCard {
                Text(
                    text = if (apps.isEmpty()) {
                        "No se encontraron aplicaciones lanzables."
                    } else {
                        "Ninguna aplicación coincide con \"$searchQuery\"."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        items(items = filteredApps, key = { it.packageName }) { app ->
            val isIgnored = app.packageName in ignoredPackages
            NothingCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = app.packageName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Switch(
                        checked = isIgnored,
                        onCheckedChange = { onTogglePackageIgnored(app.packageName, it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = NothingRed
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun NothingChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (selected) {
        Button(
            onClick = onClick,
            modifier = modifier,
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = NothingRed,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier,
            shape = CircleShape,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AnimationStyleRow(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (selected) NothingRed else MaterialTheme.colorScheme.outline
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) NothingRed else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (selected) NothingRed else MaterialTheme.colorScheme.outline)
            )
        }
    }
}

@Composable
private fun NothingSliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    steps: Int = 0
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium,
                color = NothingRed
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = NothingRed,
                activeTrackColor = NothingRed,
                inactiveTrackColor = MaterialTheme.colorScheme.outline
            )
        )
    }
}

@Composable
private fun NothingSettingToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = NothingRed
            )
        )
    }
}
