package io.github.saidur1004.kothakey.core.design

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Pure Kotlin WCAG 2.1 color contrast utility (KMP commonMain-clean, zero Android/JVM deps).
 *
 * Guarantees crisp, readable text on every preset theme, Material You dynamic wallpaper,
 * and custom Theme Studio swatch — specifically preventing dark-on-dark suggestion chips
 * (such as the "বাং করি" / EN toggle / secondary badges).
 */
object ThemeContrastHelper {

    const val WCAG_AA_NORMAL: Double = 4.5
    const val WCAG_AA_LARGE: Double = 3.0

    /**
     * Composites a possibly translucent foreground [fgArgb] over an opaque [bgArgb].
     */
    fun blendOverOpaque(fgArgb: Long, bgArgb: Long): Long {
        val alpha = ((fgArgb ushr 24) and 0xFFL).toDouble() / 255.0
        if (alpha >= 0.999) return (0xFFL shl 24) or (fgArgb and 0x00FFFFFFL)
        if (alpha <= 0.001) return (0xFFL shl 24) or (bgArgb and 0x00FFFFFFL)

        val fgR = ((fgArgb ushr 16) and 0xFFL).toDouble()
        val fgG = ((fgArgb ushr 8) and 0xFFL).toDouble()
        val fgB = (fgArgb and 0xFFL).toDouble()

        val bgR = ((bgArgb ushr 16) and 0xFFL).toDouble()
        val bgG = ((bgArgb ushr 8) and 0xFFL).toDouble()
        val bgB = (bgArgb and 0xFFL).toDouble()

        val outR = (fgR * alpha + bgR * (1.0 - alpha)).toInt().coerceIn(0, 255).toLong()
        val outG = (fgG * alpha + bgG * (1.0 - alpha)).toInt().coerceIn(0, 255).toLong()
        val outB = (fgB * alpha + bgB * (1.0 - alpha)).toInt().coerceIn(0, 255).toLong()
        return (0xFFL shl 24) or (outR shl 16) or (outG shl 8) or outB
    }

    /**
     * Exact WCAG 2.1 sRGB relative luminance in [0.0, 1.0].
     */
    fun relativeLuminance(argb: Long): Double {
        fun channel(byteVal: Long): Double {
            val s = byteVal.toDouble() / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        val r = channel((argb ushr 16) and 0xFFL)
        val g = channel((argb ushr 8) and 0xFFL)
        val b = channel(argb and 0xFFL)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    /**
     * Exact WCAG 2.1 contrast ratio in [1.0, 21.0].
     * If [fgArgb] is translucent, it is blended over [bgArgb] first.
     */
    fun contrastRatio(fgArgb: Long, bgArgb: Long): Double {
        val opaqueBg = (0xFFL shl 24) or (bgArgb and 0x00FFFFFFL)
        val effectiveFg = blendOverOpaque(fgArgb, opaqueBg)
        val l1 = relativeLuminance(effectiveFg)
        val l2 = relativeLuminance(opaqueBg)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    /**
     * Returns [preferredFgArgb] if it already meets [minRatio] against [bgArgb].
     * Otherwise gently lifts (on dark backgrounds) or deepens (on light backgrounds)
     * the preferred hue until [minRatio] is satisfied, falling back to high-contrast
     * white/ink if needed.
     */
    fun ensureReadableTextColor(
        preferredFgArgb: Long,
        bgArgb: Long,
        minRatio: Double = WCAG_AA_NORMAL,
    ): Long {
        val opaqueBg = (0xFFL shl 24) or (bgArgb and 0x00FFFFFFL)
        val opaqueFg = (0xFFL shl 24) or (preferredFgArgb and 0x00FFFFFFL)
        if (contrastRatio(opaqueFg, opaqueBg) >= minRatio) {
            return opaqueFg
        }

        val bgLum = relativeLuminance(opaqueBg)
        val preferLight = bgLum < 0.35
        val target = if (preferLight) 0xFFFFFFFFL else 0xFF0B1220L

        for (step in 1..20) {
            val fraction = step / 20.0
            val candidate = lerpRgb(opaqueFg, target, fraction)
            if (contrastRatio(candidate, opaqueBg) >= minRatio) {
                return candidate
            }
        }

        val whiteContrast = contrastRatio(0xFFFFFFFFL, opaqueBg)
        val darkContrast = contrastRatio(0xFF0B1220L, opaqueBg)
        return if (whiteContrast >= darkContrast) 0xFFFFFFFFL else 0xFF0B1220L
    }

    private fun lerpRgb(fromArgb: Long, toArgb: Long, t: Double): Long {
        val r1 = ((fromArgb ushr 16) and 0xFFL).toDouble()
        val g1 = ((fromArgb ushr 8) and 0xFFL).toDouble()
        val b1 = (fromArgb and 0xFFL).toDouble()

        val r2 = ((toArgb ushr 16) and 0xFFL).toDouble()
        val g2 = ((toArgb ushr 8) and 0xFFL).toDouble()
        val b2 = (toArgb and 0xFFL).toDouble()

        val r = (r1 + (r2 - r1) * t).toInt().coerceIn(0, 255).toLong()
        val g = (g1 + (g2 - g1) * t).toInt().coerceIn(0, 255).toLong()
        val b = (b1 + (b2 - b1) * t).toInt().coerceIn(0, 255).toLong()
        return (0xFFL shl 24) or (r shl 16) or (g shl 8) or b
    }
}
