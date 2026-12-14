package com.fyno.nothing_island.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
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
import com.fyno.nothing_island.data.model.AccentColorPreset
import com.fyno.nothing_island.data.model.AnimationStyle
import com.fyno.nothing_island.data.model.CompactLongPressAction
import com.fyno.nothing_island.data.model.CompactRightIndicator
import com.fyno.nothing_island.data.model.CutoutAlignment
import com.fyno.nothing_island.data.model.HorizontalSwipeAction
import com.fyno.nothing_island.data.model.IslandBorderStyle
import com.fyno.nothing_island.data.model.IslandSettings
import com.fyno.nothing_island.data.model.MediaVisualStyle
import com.fyno.nothing_island.system.InstalledAppInfo
import com.fyno.nothing_island.ui.components.DotMatrixDivider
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
    onUpdateAppearance: (
        accentColorPreset: AccentColorPreset?,
        borderStyle: IslandBorderStyle?,
        expandedCornerRadiusDp: Int?,
        islandOpacity: Float?,
        mediaVisualStyle: MediaVisualStyle?,
        showMediaVisualizer: Boolean?
    ) -> Unit,
    onUpdateExpandedLayout: (
        expandedTopPaddingDp: Int?,
        expandedWidthDp: Int?,
        expandedFontScale: Float?,
        showExpandedActions: Boolean?,
        showExpandedFooterHint: Boolean?
    ) -> Unit,
    onUpdateCompactIndicator: (CompactRightIndicator) -> Unit,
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
                    title = "Calibración con Punto Azul",
                    modifier = Modifier.weight(1f),
                    accentDot = true
                )
                NothingStatusBadge(
                    label = "${settings.pillWidthDp}×${settings.pillHeightDp}",
                    dotColor = Color(0xFF0EA5E9)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Ajusta X e Y hasta que el halo azul sobresalga de forma uniforme alrededor de tu cámara frontal.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NothingStatusBadge(
                    label = "X ${if (settings.offsetXdp >= 0) "+" else ""}${settings.offsetXdp}DP",
                    dotColor = NothingRed
                )
                NothingStatusBadge(
                    label = "Y ${settings.offsetYdp}DP",
                    dotColor = Color(0xFF0EA5E9)
                )
                NothingStatusBadge(
                    label = settings.cutoutAlignment.name,
                    dotColor = NothingGreenOk
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            DotMatrixDivider()
            Spacer(modifier = Modifier.height(10.dp))

            if (accessibilityReady && settings.islandEnabled) {
                NothingSettingToggleRow(
                    title = "Mostrar punto azul en cámara",
                    description = "Dibuja una mira con punto azul central en la barra de estado para centrarla con precisión.",
                    checked = positionGuideActive,
                    onCheckedChange = onTogglePositionGuide
                )
            } else {
                Text(
                    text = "Activa el Servicio de Accesibilidad en la pestaña INICIO para usar la calibración con punto azul.",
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
                    text = "RESTABLECER (NOTHING 2A)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }

    item {
        NothingCard {
            NothingSectionHeader(title = "Estética de la Isla", accentDot = true)
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "COLOR DE ACENTO",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))

            val accentRows = AccentColorPreset.entries.chunked(3)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                accentRows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { preset ->
                            val (label, swatch) = when (preset) {
                                AccentColorPreset.NOTHING_RED -> "ROJO" to NothingRed
                                AccentColorPreset.PURE_WHITE -> "BLANCO" to Color(0xFFF5F5F5)
                                AccentColorPreset.ELECTRIC_BLUE -> "AZUL" to Color(0xFF0EA5E9)
                                AccentColorPreset.MATRIX_GREEN -> "VERDE" to Color(0xFF22C55E)
                                AccentColorPreset.AMBER -> "ÁMBAR" to Color(0xFFF59E0B)
                                AccentColorPreset.DYNAMIC_ARTWORK -> "ÁLBUM" to Color(0xFFA855F7)
                            }
                            OptionPillButton(
                                label = label,
                                selected = settings.accentColorPreset == preset,
                                leadingDotColor = swatch,
                                onClick = { onUpdateAppearance(preset, null, null, null, null, null) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            DotMatrixDivider()
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "BORDE DE CÁPSULA",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IslandBorderStyle.entries.forEach { style ->
                    val label = when (style) {
                        IslandBorderStyle.SUBTLE -> "SUTIL"
                        IslandBorderStyle.ACCENT_GLOW -> "GLOW"
                        IslandBorderStyle.NONE -> "NINGUNO"
                    }
                    OptionPillButton(
                        label = label,
                        selected = settings.borderStyle == style,
                        onClick = { onUpdateAppearance(null, style, null, null, null, null) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            NothingSliderRow(
                title = "Redondeo al expandir",
                valueLabel = "${settings.expandedCornerRadiusDp} dp",
                value = settings.expandedCornerRadiusDp.toFloat(),
                valueRange = 14f..36f,
                onValueChange = { onUpdateAppearance(null, null, it.roundToInt(), null, null, null) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            NothingSliderRow(
                title = "Opacidad del fondo",
                valueLabel = "${(settings.islandOpacity * 100).roundToInt()}%",
                value = settings.islandOpacity,
                valueRange = 0.60f..1.0f,
                onValueChange = { raw ->
                    val snapped = (raw * 20f).roundToInt() / 20f
                    onUpdateAppearance(null, null, null, snapped, null, null)
                }
            )

            Spacer(modifier = Modifier.height(14.dp))
            DotMatrixDivider()
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "ESTILO DE MÚSICA",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MediaVisualStyle.entries.forEach { style ->
                    val label = when (style) {
                        MediaVisualStyle.SPINNING_VINYL -> "VINILO"
                        MediaVisualStyle.STATIC_ARTWORK -> "PORTADA"
                        MediaVisualStyle.MINIMAL_ICON -> "ICONO"
                    }
                    OptionPillButton(
                        label = label,
                        selected = settings.mediaVisualStyle == style,
                        onClick = { onUpdateAppearance(null, null, null, null, style, null) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            NothingSettingToggleRow(
                title = "Barras de ecualizador",
                description = "Muestra las barras de audio a la derecha al reproducir música.",
                checked = settings.showMediaVisualizer,
                onCheckedChange = { onUpdateAppearance(null, null, null, null, null, it) }
            )

            Spacer(modifier = Modifier.height(12.dp))
            DotMatrixDivider()
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "INDICADOR DERECHO (COMPACTO)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactRightIndicator.entries.forEach { indicator ->
                    val label = when (indicator) {
                        CompactRightIndicator.AUTO -> "AUTO"
                        CompactRightIndicator.DOT_ONLY -> "PUNTO"
                        CompactRightIndicator.CLEAN -> "LIMPIO"
                    }
                    OptionPillButton(
                        label = label,
                        selected = settings.compactRightIndicator == indicator,
                        onClick = { onUpdateCompactIndicator(indicator) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    item {
        NothingCard {
            NothingSectionHeader(title = "Modo Desplegado", accentDot = true)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Ajusta el margen superior para que el texto quede siempre por debajo de la cámara frontal y personaliza la tarjeta expandida.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            NothingSliderRow(
                title = "Margen superior (despeje cámara)",
                valueLabel = "${settings.expandedTopPaddingDp} dp",
                value = settings.expandedTopPaddingDp.toFloat(),
                valueRange = 12f..56f,
                onValueChange = { onUpdateExpandedLayout(it.roundToInt(), null, null, null, null) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            NothingSliderRow(
                title = "Ancho de tarjeta desplegada",
                valueLabel = "${settings.expandedWidthDp} dp",
                value = settings.expandedWidthDp.toFloat(),
                valueRange = 260f..360f,
                onValueChange = { onUpdateExpandedLayout(null, it.roundToInt(), null, null, null) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            NothingSliderRow(
                title = "Tamaño de texto",
                valueLabel = String.format(Locale.US, "%.2fx", settings.expandedFontScale),
                value = settings.expandedFontScale,
                valueRange = 0.85f..1.25f,
                steps = 7,
                onValueChange = { raw ->
                    val snapped = (raw * 20f).roundToInt() / 20f
                    onUpdateExpandedLayout(null, null, snapped, null, null)
                }
            )

            Spacer(modifier = Modifier.height(12.dp))
            DotMatrixDivider()
            Spacer(modifier = Modifier.height(10.dp))

            NothingSettingToggleRow(
                title = "Botones de acción rápida",
                description = "Muestra botones como Responder, Pausar o Siguiente en la tarjeta desplegada.",
                checked = settings.showExpandedActions,
                onCheckedChange = { onUpdateExpandedLayout(null, null, null, it, null) }
            )

            Spacer(modifier = Modifier.height(6.dp))
            DotMatrixDivider()
            Spacer(modifier = Modifier.height(6.dp))

            NothingSettingToggleRow(
                title = "Texto de ayuda inferior",
                description = "Muestra el aviso discreto «Toca para abrir · Toca fuera para cerrar».",
                checked = settings.showExpandedFooterHint,
                onCheckedChange = { onUpdateExpandedLayout(null, null, null, null, it) }
            )
        }
    }
}

fun LazyListScope.behaviorConfiguratorItems(
    settings: IslandSettings,
    onAnimationStyleSelected: (AnimationStyle) -> Unit,
    onAnimationSpeedChanged: (Float) -> Unit,
    onUpdateInteractions: (
        collapseOnOutsideTouch: Boolean?,
        hapticFeedbackEnabled: Boolean?,
        compactLongPressAction: CompactLongPressAction?,
        horizontalSwipeAction: HorizontalSwipeAction?,
        expandedAutoCollapseSec: Int?
    ) -> Unit,
    onUpdateTimeouts: (
        notificationAutoHideSec: Int?,
        systemEventAutoHideSec: Int?,
        autoHideMediaWhenIdle: Boolean?,
        mediaAutoHideSec: Int?
    ) -> Unit,
    onUpdateVisibilityGuards: (
        hideInFullscreen: Boolean?,
        hideInLandscape: Boolean?,
        hideOnLockScreen: Boolean?,
        hideInGameMode: Boolean?
    ) -> Unit,
    onPeekDurationChanged: (Int) -> Unit,
    onHideSensitiveOnLockScreenChanged: (Boolean) -> Unit,
    onAutoStartOnBootChanged: (Boolean) -> Unit,
    onResetAll: () -> Unit
) {
    item {
        NothingCard {
            NothingSectionHeader(title = "Inicio y Persistencia", accentDot = true)
            Spacer(modifier = Modifier.height(10.dp))

            NothingSettingToggleRow(
                title = "Iniciar al encender el teléfono",
                description = "Reactiva la isla automáticamente tras reiniciar el dispositivo (solo si la isla está activada).",
                checked = settings.autoStartOnBoot,
                onCheckedChange = onAutoStartOnBootChanged
            )
        }
    }

    item {
        NothingCard {
            NothingSectionHeader(title = "Gestos e Interacción", accentDot = true)
            Spacer(modifier = Modifier.height(10.dp))

            NothingSettingToggleRow(
                title = "Tocar fuera para cerrar",
                description = "Colapsa automáticamente la isla al pulsar en cualquier punto fuera de ella.",
                checked = settings.collapseOnOutsideTouch,
                onCheckedChange = { onUpdateInteractions(it, null, null, null, null) }
            )

            Spacer(modifier = Modifier.height(6.dp))
            DotMatrixDivider()
            Spacer(modifier = Modifier.height(6.dp))

            NothingSettingToggleRow(
                title = "Vibración háptica",
                description = "Respuesta táctil sutil al expandir, colapsar o descartar eventos.",
                checked = settings.hapticFeedbackEnabled,
                onCheckedChange = { onUpdateInteractions(null, it, null, null, null) }
            )

            Spacer(modifier = Modifier.height(12.dp))
            DotMatrixDivider()
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "PULSACIÓN LARGA (MODO COMPACTO)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactLongPressAction.entries.forEach { action ->
                    val label = when (action) {
                        CompactLongPressAction.OPEN_APP -> "ABRIR APP"
                        CompactLongPressAction.DISMISS -> "DESCARTAR"
                        CompactLongPressAction.NONE -> "NADA"
                    }
                    OptionPillButton(
                        label = label,
                        selected = settings.compactLongPressAction == action,
                        onClick = { onUpdateInteractions(null, null, action, null, null) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "GESTO SWIPE HORIZONTAL",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HorizontalSwipeAction.entries.forEach { swipe ->
                    val label = when (swipe) {
                        HorizontalSwipeAction.CYCLE_OR_DISMISS -> "CAMBIAR"
                        HorizontalSwipeAction.DISMISS_ONLY -> "DESCARTAR"
                        HorizontalSwipeAction.DISABLED -> "OFF"
                    }
                    OptionPillButton(
                        label = label,
                        selected = settings.horizontalSwipeAction == swipe,
                        onClick = { onUpdateInteractions(null, null, null, swipe, null) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            NothingSliderRow(
                title = "Auto-colapsar vista expandida",
                valueLabel = if (settings.expandedAutoCollapseSec == 0) "OFF" else "${settings.expandedAutoCollapseSec} s",
                value = settings.expandedAutoCollapseSec.toFloat(),
                valueRange = 0f..20f,
                onValueChange = { raw ->
                    val rounded = raw.roundToInt()
                    val clamped = if (rounded in 1..2) 3 else rounded
                    onUpdateInteractions(null, null, null, null, clamped)
                }
            )
        }
    }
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
                title = "Aviso emergente (Peek)",
                valueLabel = "${settings.peekDurationSec} s",
                value = settings.peekDurationSec.toFloat(),
                valueRange = 1f..8f,
                steps = 6,
                onValueChange = { onPeekDurationChanged(it.roundToInt()) }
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
                title = "Ocultar en Modo Juego",
                description = "Suprime la isla por completo al jugar (detección automática de juegos + lista manual en la pestaña APPS).",
                checked = settings.hideInGameMode,
                onCheckedChange = { onUpdateVisibilityGuards(null, null, null, it) }
            )

            Spacer(modifier = Modifier.height(6.dp))
            DotMatrixDivider()
            Spacer(modifier = Modifier.height(6.dp))

            NothingSettingToggleRow(
                title = "Ocultar en pantalla completa",
                description = "Desmonta la isla al ver vídeos o jugar en modo inmersivo.",
                checked = settings.hideInFullscreen,
                onCheckedChange = { onUpdateVisibilityGuards(it, null, null, null) }
            )

            Spacer(modifier = Modifier.height(6.dp))
            DotMatrixDivider()
            Spacer(modifier = Modifier.height(6.dp))

            NothingSettingToggleRow(
                title = "Ocultar en modo horizontal",
                description = "Evita interferencias al girar el teléfono en apaisado.",
                checked = settings.hideInLandscape,
                onCheckedChange = { onUpdateVisibilityGuards(null, it, null, null) }
            )

            Spacer(modifier = Modifier.height(6.dp))
            DotMatrixDivider()
            Spacer(modifier = Modifier.height(6.dp))

            NothingSettingToggleRow(
                title = "Ocultar en pantalla de bloqueo",
                description = "Mantiene la isla oculta hasta desbloquear el dispositivo.",
                checked = settings.hideOnLockScreen,
                onCheckedChange = { onUpdateVisibilityGuards(null, null, it, null) }
            )

            if (!settings.hideOnLockScreen) {
                Spacer(modifier = Modifier.height(6.dp))
                DotMatrixDivider()
                Spacer(modifier = Modifier.height(6.dp))

                NothingSettingToggleRow(
                    title = "Ocultar contenido sensible al bloquear",
                    description = "Muestra solo el icono de notificación y oculta remitente y texto en bloqueo.",
                    checked = settings.hideSensitiveOnLockScreen,
                    onCheckedChange = onHideSensitiveOnLockScreenChanged
                )
            }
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

enum class AppsFilterSubTab(val label: String) {
    PEEK("PEEK"),
    GAMES("JUEGOS"),
    IGNORED("IGNORADAS")
}

fun LazyListScope.appsConfiguratorItems(
    subTab: AppsFilterSubTab,
    onSelectSubTab: (AppsFilterSubTab) -> Unit,
    apps: List<InstalledAppInfo>,
    settings: IslandSettings,
    loading: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onPeekDurationChanged: (Int) -> Unit,
    onTogglePackagePeek: (String, Boolean) -> Unit,
    onSelectMessagingForPeek: () -> Unit,
    onTestPeek: () -> Unit,
    onOpenAppNotificationSettings: (String) -> Unit,
    onToggleGameModePackage: (String, Boolean) -> Unit,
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
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppsFilterSubTab.entries.forEach { tab ->
                    NothingChoiceChip(
                        label = tab.label,
                        selected = subTab == tab,
                        onClick = { onSelectSubTab(tab) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            DotMatrixDivider()
            Spacer(modifier = Modifier.height(12.dp))

            when (subTab) {
                AppsFilterSubTab.PEEK -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NothingSectionHeader(
                            title = "Avisos Emergentes (Peek)",
                            modifier = Modifier.weight(1f),
                            accentDot = true
                        )
                        NothingStatusBadge(
                            label = "${settings.peekNotificationPackages.size} ACTIVAS",
                            dotColor = if (settings.peekNotificationPackages.isEmpty()) {
                                MaterialTheme.colorScheme.outline
                            } else {
                                NothingRed
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Las apps marcadas despliegan la isla en formato Peek sin robar foco durante el tiempo elegido. Toca el aviso para ir directo al chat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    NothingSliderRow(
                        title = "Duración del Peek",
                        valueLabel = "${settings.peekDurationSec} s",
                        value = settings.peekDurationSec.toFloat(),
                        valueRange = 1f..8f,
                        steps = 6,
                        onValueChange = { onPeekDurationChanged(it.roundToInt()) }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSelectMessagingForPeek,
                            modifier = Modifier.weight(1f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "MARCAR MENSAJERÍA",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = onTestPeek,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NothingRed,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = "PROBAR",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Consejo: pulsa el botón de ajustes junto a cada app marcada y desactiva «Mostrar en pantalla» en su canal para evitar la burbuja por defecto de Android.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AppsFilterSubTab.GAMES -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NothingSectionHeader(
                            title = "Apps en Modo Juego",
                            modifier = Modifier.weight(1f),
                            accentDot = true
                        )
                        NothingStatusBadge(
                            label = if (settings.hideInGameMode) {
                                "${settings.gameModePackages.size} MANUALES"
                            } else {
                                "DESACTIVADO"
                            },
                            dotColor = if (settings.hideInGameMode) NothingGreenOk else NothingRed
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Android detecta juegos automáticamente (etiquetados AUTO). Marca aquí cualquier otra app donde quieras ocultar la isla por completo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AppsFilterSubTab.IGNORED -> {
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
                            label = "${settings.ignoredPackages.size} SILENCIADAS",
                            dotColor = if (settings.ignoredPackages.isEmpty()) NothingGreenOk else NothingRed
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Activa el interruptor en las apps que NO quieres que muestren avisos en la isla.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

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
        items(items = filteredApps, key = { "${subTab.name}:${it.packageName}" }) { app ->
            val checked = when (subTab) {
                AppsFilterSubTab.PEEK -> app.packageName in settings.peekNotificationPackages
                AppsFilterSubTab.GAMES -> app.packageName in settings.gameModePackages
                AppsFilterSubTab.IGNORED -> app.packageName in settings.ignoredPackages
            }
            NothingCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (subTab == AppsFilterSubTab.GAMES && app.isSystemGame) {
                                NothingStatusBadge(
                                    label = "AUTO",
                                    dotColor = NothingGreenOk
                                )
                            }
                        }
                        Text(
                            text = app.packageName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (subTab == AppsFilterSubTab.PEEK && checked) {
                            IconButton(
                                onClick = { onOpenAppNotificationSettings(app.packageName) }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = "Ajustes de notificaciones de ${app.label}",
                                    tint = NothingRed
                                )
                            }
                        }

                        Switch(
                            checked = checked,
                            onCheckedChange = { enabled ->
                                when (subTab) {
                                    AppsFilterSubTab.PEEK -> onTogglePackagePeek(app.packageName, enabled)
                                    AppsFilterSubTab.GAMES -> onToggleGameModePackage(app.packageName, enabled)
                                    AppsFilterSubTab.IGNORED -> onTogglePackageIgnored(app.packageName, enabled)
                                }
                            },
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

@Composable
private fun OptionPillButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingDotColor: Color? = null
) {
    if (selected) {
        Button(
            onClick = onClick,
            modifier = modifier.height(36.dp),
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.onBackground,
                contentColor = MaterialTheme.colorScheme.background
            )
        ) {
            if (leadingDotColor != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(leadingDotColor)
                )
                Spacer(modifier = Modifier.size(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.height(36.dp),
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            if (leadingDotColor != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(leadingDotColor)
                )
                Spacer(modifier = Modifier.size(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
