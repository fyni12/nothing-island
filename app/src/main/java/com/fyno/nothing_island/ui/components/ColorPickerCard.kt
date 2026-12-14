package com.fyno.nothing_island.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fyno.nothing_island.ui.theme.CustomColorUtils
import com.fyno.nothing_island.ui.theme.NothingDotFontFamily

private enum class CustomColorTarget {
    BACKGROUND,
    ACCENT
}

private val BACKGROUND_SWATCHES = listOf(
    0xFF000000.toInt(), // Pure OLED
    0xFF0B1020.toInt(), // Midnight Navy
    0xFF140E1F.toInt(), // Deep Plum
    0xFF0B1A16.toInt(), // Forest OLED
    0xFF1F1612.toInt(), // Espresso
    0xFF1C1F26.toInt(), // Graphite
    0xFFF4F1EA.toInt(), // Warm Paper
    0xFFEBF2FA.toInt()  // Soft Ice
)

private val ACCENT_SWATCHES = listOf(
    0xFFD71921.toInt(), // Nothing Red
    0xFF0EA5E9.toInt(), // Electric Blue
    0xFF22C55E.toInt(), // Matrix Green
    0xFFA855F7.toInt(), // Violet
    0xFFF59E0B.toInt(), // Amber
    0xFFEC4899.toInt(), // Pink
    0xFF14B8A6.toInt(), // Teal
    0xFFF5F5F7.toInt()  // Pure White
)

@Composable
fun CustomThemeColorPickerCard(
    backgroundColorArgb: Int,
    accentColorArgb: Int,
    onBackgroundColorChange: (Int) -> Unit,
    onAccentColorChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var target by rememberSaveable { mutableStateOf(CustomColorTarget.BACKGROUND) }
    val activeArgb = if (target == CustomColorTarget.BACKGROUND) backgroundColorArgb else accentColorArgb
    val onActiveColorChange: (Int) -> Unit = { newArgb ->
        if (target == CustomColorTarget.BACKGROUND) {
            onBackgroundColorChange(newArgb)
        } else {
            onAccentColorChange(newArgb)
        }
    }

    val initialHsv = remember(activeArgb) { CustomColorUtils.argbToHsv(activeArgb) }
    var hue by remember(target) { mutableFloatStateOf(initialHsv.first) }
    var saturation by remember(target) { mutableFloatStateOf(initialHsv.second) }
    var value by remember(target) { mutableFloatStateOf(initialHsv.third) }
    var hexInput by remember(target) { mutableStateOf(CustomColorUtils.argbToHex(activeArgb)) }
    var hexError by remember(target) { mutableStateOf(false) }

    // Keep HSV and HEX synced when changed externally (e.g. via swatch or reset).
    LaunchedEffect(activeArgb) {
        val currentFromHsv = CustomColorUtils.hsvToArgb(hue, saturation, value)
        if (currentFromHsv != activeArgb) {
            val (h, s, v) = CustomColorUtils.argbToHsv(activeArgb)
            hue = h
            saturation = s
            value = v
        }
        val formatted = CustomColorUtils.argbToHex(activeArgb)
        if (!hexInput.equals(formatted, ignoreCase = true)) {
            hexInput = formatted
            hexError = false
        }
    }

    NothingCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NothingSectionHeader(
                title = "Tema Personalizado",
                modifier = Modifier.weight(1f),
                accentDot = true
            )
            NothingStatusBadge(
                label = CustomColorUtils.argbToHex(activeArgb),
                dotColor = Color(activeArgb)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Elige cualquier color de fondo y acento. Se aplica automáticamente a la app y a la cápsula de la isla con contraste inteligente.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Live mini island preview
        val previewBg = Color(backgroundColorArgb)
        val previewAccent = Color(accentColorArgb)
        val previewOnBg = Color(CustomColorUtils.deriveOnColorArgb(backgroundColorArgb))
        val previewBorder = Color(CustomColorUtils.deriveBorderArgb(backgroundColorArgb))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .width(180.dp)
                    .height(34.dp)
                    .clip(CircleShape)
                    .background(previewBg)
                    .border(1.dp, previewBorder, CircleShape)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(previewAccent)
                )
                Text(
                    text = "NOTHING ISLAND",
                    fontFamily = NothingDotFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 9.sp,
                    letterSpacing = 1.sp,
                    color = previewOnBg
                )
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(previewAccent.copy(alpha = 0.85f))
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Target selector: FONDO | ACENTO
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ColorTargetChip(
                label = "FONDO",
                swatchColor = Color(backgroundColorArgb),
                selected = target == CustomColorTarget.BACKGROUND,
                onClick = { target = CustomColorTarget.BACKGROUND },
                modifier = Modifier.weight(1f)
            )
            ColorTargetChip(
                label = "ACENTO",
                swatchColor = Color(accentColorArgb),
                selected = target == CustomColorTarget.ACCENT,
                onClick = { target = CustomColorTarget.ACCENT },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 2D Saturation / Value Panel
        SaturationValuePanel(
            hue = hue,
            saturation = saturation,
            value = value,
            onSaturationValueChange = { newS, newV ->
                saturation = newS
                value = newV
                val argb = CustomColorUtils.hsvToArgb(hue, newS, newV)
                hexInput = CustomColorUtils.argbToHex(argb)
                hexError = false
                onActiveColorChange(argb)
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Hue Spectrum Bar
        HueSliderBar(
            hue = hue,
            onHueChange = { newHue ->
                hue = newHue
                val argb = CustomColorUtils.hsvToArgb(newHue, saturation, value)
                hexInput = CustomColorUtils.argbToHex(argb)
                hexError = false
                onActiveColorChange(argb)
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // HEX input row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(activeArgb))
                    .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
            )

            OutlinedTextField(
                value = hexInput,
                onValueChange = { raw ->
                    val cleaned = raw.uppercase().take(7)
                    hexInput = cleaned
                    val parsed = CustomColorUtils.parseHexColor(cleaned)
                    if (parsed != null) {
                        hexError = false
                        val (h, s, v) = CustomColorUtils.argbToHsv(parsed)
                        hue = h
                        saturation = s
                        value = v
                        onActiveColorChange(parsed)
                    } else {
                        hexError = cleaned.isNotEmpty()
                    }
                },
                modifier = Modifier.weight(1f),
                singleLine = true,
                isError = hexError,
                shape = RoundedCornerShape(14.dp),
                placeholder = { Text(text = "#0EA5E9", style = MaterialTheme.typography.bodyMedium) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        DotMatrixDivider()
        Spacer(modifier = Modifier.height(10.dp))

        // Quick swatches
        val swatches = if (target == CustomColorTarget.BACKGROUND) BACKGROUND_SWATCHES else ACCENT_SWATCHES
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            swatches.forEach { swatchArgb ->
                val isSelected = (swatchArgb and 0x00FFFFFF) == (activeArgb and 0x00FFFFFF)
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(swatchArgb))
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = CircleShape
                        )
                        .clickable { onActiveColorChange(swatchArgb) }
                )
            }
        }
    }
}

@Composable
private fun ColorTargetChip(
    label: String,
    swatchColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (selected) {
        Button(
            onClick = onClick,
            modifier = modifier.height(38.dp),
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .border(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f), CircleShape)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = label, style = MaterialTheme.typography.labelSmall)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.height(38.dp),
            shape = CircleShape,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SaturationValuePanel(
    hue: Float,
    saturation: Float,
    value: Float,
    onSaturationValueChange: (Float, Float) -> Unit
) {
    val pureHueColor = remember(hue) {
        Color(CustomColorUtils.hsvToArgb(hue, 1f, 1f))
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            .pointerInput(hue) {
                detectTapGestures { offset ->
                    val s = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val v = (1f - (offset.y / size.height.coerceAtLeast(1))).coerceIn(0f, 1f)
                    onSaturationValueChange(s, v)
                }
            }
            .pointerInput(hue) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val pos = change.position
                    val s = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val v = (1f - (pos.y / size.height.coerceAtLeast(1))).coerceIn(0f, 1f)
                    onSaturationValueChange(s, v)
                }
            }
    ) {
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.White, pureHueColor)
            )
        )
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.Black)
            )
        )

        val thumbX = (saturation * size.width).coerceIn(0f, size.width)
        val thumbY = ((1f - value) * size.height).coerceIn(0f, size.height)
        val thumbCenter = Offset(thumbX, thumbY)

        drawCircle(
            color = Color.Black.copy(alpha = 0.45f),
            radius = 11.dp.toPx(),
            center = thumbCenter,
            style = Stroke(width = 3.dp.toPx())
        )
        drawCircle(
            color = Color.White,
            radius = 9.dp.toPx(),
            center = thumbCenter,
            style = Stroke(width = 2.5.dp.toPx())
        )
    }
}

@Composable
private fun HueSliderBar(
    hue: Float,
    onHueChange: (Float) -> Unit
) {
    val hueColors = remember {
        listOf(
            Color(0xFFFF0000),
            Color(0xFFFFFF00),
            Color(0xFF00FF00),
            Color(0xFF00FFFF),
            Color(0xFF0000FF),
            Color(0xFFFF00FF),
            Color(0xFFFF0000)
        )
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .clip(CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val newHue = ((offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)) * 360f
                    onHueChange(newHue)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val newHue = ((change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)) * 360f
                    onHueChange(newHue)
                }
            }
    ) {
        drawRoundRect(
            brush = Brush.horizontalGradient(colors = hueColors),
            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
        )

        val thumbX = ((hue / 360f).coerceIn(0f, 1f) * size.width)
            .coerceIn(size.height / 2f, size.width - size.height / 2f)
        val center = Offset(thumbX, size.height / 2f)
        drawCircle(
            color = Color.Black.copy(alpha = 0.4f),
            radius = 11.dp.toPx(),
            center = center
        )
        drawCircle(
            color = Color.White,
            radius = 9.dp.toPx(),
            center = center
        )
        drawCircle(
            color = Color(CustomColorUtils.hsvToArgb(hue, 1f, 1f)),
            radius = 6.dp.toPx(),
            center = center
        )
    }
}
