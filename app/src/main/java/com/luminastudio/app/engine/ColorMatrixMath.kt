package com.luminastudio.app.engine

import com.luminastudio.app.data.FilterSpec
import com.luminastudio.app.data.PhotoAdjustments
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure Kotlin 4x5 color matrix math (compatible with Android ColorMatrix)
 * so filter interpolation and crop geometry can be unit-tested on the JVM.
 */
object ColorMatrixMath {

    fun identity(): FloatArray = floatArrayOf(
        1f, 0f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f, 0f,
        0f, 0f, 1f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f,
    )

    /** Multiplies 4x5 matrix A by B (equivalent to applying B first, then A). */
    fun multiply(a: FloatArray, b: FloatArray): FloatArray {
        val out = FloatArray(20)
        for (row in 0..3) {
            val r = row * 5
            for (col in 0..4) {
                var sum = a[r] * b[col] +
                    a[r + 1] * b[5 + col] +
                    a[r + 2] * b[10 + col] +
                    a[r + 3] * b[15 + col]
                if (col == 4) {
                    sum += a[r + 4]
                }
                out[r + col] = sum
            }
        }
        return out
    }

    fun brightness(scale: Float): FloatArray = floatArrayOf(
        scale, 0f, 0f, 0f, 0f,
        0f, scale, 0f, 0f, 0f,
        0f, 0f, scale, 0f, 0f,
        0f, 0f, 0f, 1f, 0f,
    )

    fun contrast(scale: Float): FloatArray {
        val translate = (-0.5f * scale + 0.5f) * 255f
        return floatArrayOf(
            scale, 0f, 0f, 0f, translate,
            0f, scale, 0f, 0f, translate,
            0f, 0f, scale, 0f, translate,
            0f, 0f, 0f, 1f, 0f,
        )
    }

    fun saturation(sat: Float): FloatArray {
        val inv = 1f - sat
        val r = 0.213f * inv
        val g = 0.715f * inv
        val b = 0.072f * inv
        return floatArrayOf(
            r + sat, g, b, 0f, 0f,
            r, g + sat, b, 0f, 0f,
            r, g, b + sat, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
    }

    fun sepia(amount: Float): FloatArray {
        val a = amount.coerceIn(0f, 1f)
        val inv = 1f - a
        return floatArrayOf(
            inv + a * 0.393f, a * 0.769f, a * 0.189f, 0f, 0f,
            a * 0.349f, inv + a * 0.686f, a * 0.168f, 0f, 0f,
            a * 0.272f, a * 0.534f, inv + a * 0.131f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
    }

    fun grayscale(amount: Float): FloatArray {
        val sat = 1f - amount.coerceIn(0f, 1f)
        return saturation(sat)
    }

    fun hueRotate(degrees: Float): FloatArray {
        if (degrees == 0f) return identity()
        val rad = Math.toRadians(degrees.toDouble())
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        return floatArrayOf(
            0.213f + c * 0.787f - s * 0.213f,
            0.715f - c * 0.715f - s * 0.715f,
            0.072f - c * 0.072f + s * 0.928f,
            0f, 0f,
            0.213f - c * 0.213f + s * 0.143f,
            0.715f + c * 0.285f + s * 0.140f,
            0.072f - c * 0.072f - s * 0.283f,
            0f, 0f,
            0.213f - c * 0.213f - s * 0.787f,
            0.715f - c * 0.715f + s * 0.715f,
            0.072f + c * 0.928f + s * 0.072f,
            0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
    }

    /** Positive warmth shifts red/amber up and blue down; negative shifts cooler. */
    fun warmth(value: Float): FloatArray {
        val normalized = (value / 100f).coerceIn(-1f, 1f)
        val rScale = 1f + normalized * 0.18f
        val gScale = 1f + normalized * 0.04f
        val bScale = 1f - normalized * 0.20f
        val rOffset = normalized * 12f
        val bOffset = -normalized * 12f
        return floatArrayOf(
            rScale, 0f, 0f, 0f, rOffset,
            0f, gScale, 0f, 0f, 0f,
            0f, 0f, bScale, 0f, bOffset,
            0f, 0f, 0f, 1f, 0f,
        )
    }

    /**
     * Builds the combined 4x5 color matrix for a filter smoothly interpolated
     * from 0% (identity) to 100% (full preset), then applies user fine adjustments.
     */
    fun buildCombined(
        filter: FilterSpec,
        intensityPercent: Int,
        adjustments: PhotoAdjustments = PhotoAdjustments(),
    ): FloatArray {
        val t = (intensityPercent / 100f).coerceIn(0f, 1f)
        var m = identity()

        if (t > 0f && filter.id != FilterSpec.ORIGINAL.id) {
            val fBrightness = lerp(1f, filter.brightness, t)
            val fContrast = lerp(1f, filter.contrast, t)
            val fSaturation = lerp(1f, filter.saturation, t)
            val fSepia = lerp(0f, filter.sepia, t)
            val fGrayscale = lerp(0f, filter.grayscale, t)
            val fHue = lerp(0f, filter.hueRotateDeg, t)

            if (fGrayscale > 0f) m = multiply(grayscale(fGrayscale), m)
            if (fSaturation != 1f) m = multiply(saturation(fSaturation), m)
            if (fHue != 0f) m = multiply(hueRotate(fHue), m)
            if (fSepia > 0f) m = multiply(sepia(fSepia), m)
            if (fContrast != 1f) m = multiply(contrast(fContrast), m)
            if (fBrightness != 1f) m = multiply(brightness(fBrightness), m)
        }

        if (adjustments.saturation != 0f) {
            m = multiply(saturation((1f + adjustments.saturation / 100f).coerceAtLeast(0f)), m)
        }
        if (adjustments.warmth != 0f) {
            m = multiply(warmth(adjustments.warmth), m)
        }
        if (adjustments.contrast != 0f) {
            val c = (1f + adjustments.contrast / 160f).coerceIn(0.35f, 1.85f)
            m = multiply(contrast(c), m)
        }
        if (adjustments.brightness != 0f) {
            val b = (1f + adjustments.brightness / 180f).coerceIn(0.45f, 1.75f)
            m = multiply(brightness(b), m)
        }

        return m
    }

    private fun lerp(start: Float, end: Float, fraction: Float): Float =
        start + (end - start) * fraction

    data class CropRect(val left: Int, val top: Int, val width: Int, val height: Int)

    /** Calculates centered crop bounds for a target width/height aspect ratio. */
    fun computeCenterCrop(srcWidth: Int, srcHeight: Int, targetAspect: Float?): CropRect {
        if (targetAspect == null || targetAspect <= 0f || srcWidth <= 0 || srcHeight <= 0) {
            return CropRect(0, 0, srcWidth, srcHeight)
        }
        val srcAspect = srcWidth.toFloat() / srcHeight.toFloat()
        return if (srcAspect > targetAspect) {
            val newWidth = min(srcWidth, (srcHeight * targetAspect).roundToInt().coerceAtLeast(1))
            val left = (srcWidth - newWidth) / 2
            CropRect(left, 0, newWidth, srcHeight)
        } else {
            val newHeight = min(srcHeight, (srcWidth / targetAspect).roundToInt().coerceAtLeast(1))
            val top = (srcHeight - newHeight) / 2
            CropRect(0, top, srcWidth, newHeight)
        }
    }
}
