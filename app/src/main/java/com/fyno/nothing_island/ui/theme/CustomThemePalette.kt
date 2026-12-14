package com.fyno.nothing_island.ui.theme

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Pure Kotlin color math (HSV <-> ARGB, HEX parsing/formatting, WCAG luminance,
 * and accessible surface/border/text derivation) for Custom Theme mode.
 */
object CustomColorUtils {

    fun argbToHsv(argb: Int): Triple<Float, Float, Float> {
        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f

        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val delta = maxC - minC

        val hue = when {
            delta == 0f -> 0f
            maxC == r -> 60f * (((g - b) / delta) % 6f)
            maxC == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }

        val sat = if (maxC == 0f) 0f else delta / maxC
        return Triple(hue.coerceIn(0f, 360f), sat.coerceIn(0f, 1f), maxC.coerceIn(0f, 1f))
    }

    fun hsvToArgb(hue: Float, saturation: Float, value: Float): Int {
        val h = ((hue % 360f) + 360f) % 360f
        val s = saturation.coerceIn(0f, 1f)
        val v = value.coerceIn(0f, 1f)

        val c = v * s
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = v - c

        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }

        val r = ((r1 + m) * 255f).roundToInt().coerceIn(0, 255)
        val g = ((g1 + m) * 255f).roundToInt().coerceIn(0, 255)
        val b = ((b1 + m) * 255f).roundToInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    fun argbToHex(argb: Int): String {
        val rgb = argb and 0x00FFFFFF
        return "#%06X".format(rgb)
    }

    fun parseHexColor(input: String): Int? {
        val cleaned = input.trim().removePrefix("#")
        if (cleaned.length != 6) return null
        val rgb = cleaned.toIntOrNull(16) ?: return null
        return (0xFF shl 24) or rgb
    }

    fun relativeLuminance(argb: Int): Float {
        fun linearize(channel: Int): Float {
            val c = channel / 255f
            return if (c <= 0.03928f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)
        }
        val r = linearize((argb ushr 16) and 0xFF)
        val g = linearize((argb ushr 8) and 0xFF)
        val b = linearize(argb and 0xFF)
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }

    fun isLightColor(argb: Int): Boolean = relativeLuminance(argb) > 0.38f

    fun blendArgb(baseArgb: Int, overlayArgb: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        val r1 = (baseArgb ushr 16) and 0xFF
        val g1 = (baseArgb ushr 8) and 0xFF
        val b1 = baseArgb and 0xFF

        val r2 = (overlayArgb ushr 16) and 0xFF
        val g2 = (overlayArgb ushr 8) and 0xFF
        val b2 = overlayArgb and 0xFF

        val r = (r1 + (r2 - r1) * t).roundToInt().coerceIn(0, 255)
        val g = (g1 + (g2 - g1) * t).roundToInt().coerceIn(0, 255)
        val b = (b1 + (b2 - b1) * t).roundToInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    fun deriveSurfaceArgb(backgroundArgb: Int): Int {
        return if (isLightColor(backgroundArgb)) {
            blendArgb(backgroundArgb, 0xFFFFFFFF.toInt(), 0.55f)
        } else {
            blendArgb(backgroundArgb, 0xFFFFFFFF.toInt(), 0.07f)
        }
    }

    fun deriveSurfaceVariantArgb(backgroundArgb: Int): Int {
        return if (isLightColor(backgroundArgb)) {
            blendArgb(backgroundArgb, 0xFF000000.toInt(), 0.07f)
        } else {
            blendArgb(backgroundArgb, 0xFFFFFFFF.toInt(), 0.13f)
        }
    }

    fun deriveBorderArgb(backgroundArgb: Int): Int {
        return if (isLightColor(backgroundArgb)) {
            blendArgb(backgroundArgb, 0xFF000000.toInt(), 0.18f)
        } else {
            blendArgb(backgroundArgb, 0xFFFFFFFF.toInt(), 0.20f)
        }
    }

    fun deriveOnColorArgb(backgroundArgb: Int): Int {
        return if (isLightColor(backgroundArgb)) 0xFF0E0E10.toInt() else 0xFFF5F5F7.toInt()
    }

    fun deriveSecondaryOnColorArgb(backgroundArgb: Int): Int {
        return if (isLightColor(backgroundArgb)) 0xFF52525B.toInt() else 0xFFA1A1AA.toInt()
    }
}
