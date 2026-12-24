package com.luminastudio.app.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.exifinterface.media.ExifInterface
import com.luminastudio.app.data.EditState
import com.luminastudio.app.data.EffectType
import com.luminastudio.app.data.FilterSpec
import com.luminastudio.app.data.PhotoTransform
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

object ImageProcessor {

    private var cachedGrainTile: Bitmap? = null

    fun decodeSampleBitmap(
        context: Context,
        @DrawableRes resId: Int,
        maxDimension: Int = 1280,
    ): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, bounds)
        val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeResource(context.resources, resId, opts)
        return scaleDownIfNeeded(decoded, maxDimension)
    }

    fun decodeUriBitmap(
        context: Context,
        uri: Uri,
        maxDimension: Int = 1440,
    ): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: return null

        val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        } ?: return null

        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val oriented = applyExifOrientation(raw, orientation)
        return scaleDownIfNeeded(oriented, maxDimension)
    }

    fun createThumbnail(source: Bitmap, maxDimension: Int = 260): Bitmap =
        scaleDownIfNeeded(source, maxDimension)

    fun renderFilterThumbnail(source: Bitmap, filter: FilterSpec, intensity: Int = 100): Bitmap {
        val state = EditState(filter = filter, filterIntensity = intensity)
        return render(source, state, maxOutputDimension = 260)
    }

    /** Renders the complete edited photo (transform + interpolated ColorMatrix + real effects + vignette). */
    fun render(
        source: Bitmap,
        state: EditState,
        maxOutputDimension: Int? = null,
    ): Bitmap {
        val transformed = applyTransform(source, state.transform)
        val working = if (maxOutputDimension != null) {
            scaleDownIfNeeded(transformed, maxOutputDimension)
        } else {
            transformed
        }

        val width = working.width
        val height = working.height
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val matrixArray = ColorMatrixMath.buildCombined(
            filter = state.filter,
            intensityPercent = state.filterIntensity,
            adjustments = state.adjustments,
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(ColorMatrix(matrixArray))
        }
        canvas.drawBitmap(working, 0f, 0f, paint)

        val intensityFraction = (state.filterIntensity / 100f).coerceIn(0f, 1f)
        if (intensityFraction > 0f) {
            when (state.filter.effect) {
                EffectType.BOKEH_BLUR -> applySoftBlur(canvas, output, intensityFraction)
                EffectType.FILM_GRAIN -> applyFilmGrain(canvas, width, height, intensityFraction)
                EffectType.WARM_GLOW -> applyWarmGlow(canvas, output, intensityFraction)
                EffectType.HALATION -> applyHalation(canvas, output, intensityFraction)
                EffectType.NONE -> Unit
            }
        }

        if (state.adjustments.vignette > 0f) {
            applyVignette(canvas, width, height, state.adjustments.vignette / 100f)
        }

        if (working !== source && working !== transformed) working.recycle()
        if (transformed !== source) transformed.recycle()
        return output
    }

    fun applyTransform(source: Bitmap, transform: PhotoTransform): Bitmap {
        if (transform.isDefault) return source

        val matrix = Matrix().apply {
            if (transform.rotationDegrees != 0) {
                postRotate(transform.rotationDegrees.toFloat())
            }
            val sx = if (transform.flipHorizontal) -1f else 1f
            val sy = if (transform.flipVertical) -1f else 1f
            if (sx != 1f || sy != 1f) {
                postScale(sx, sy)
            }
        }
        val rotated = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        val crop = ColorMatrixMath.computeCenterCrop(
            srcWidth = rotated.width,
            srcHeight = rotated.height,
            targetAspect = transform.cropAspect.ratio,
        )
        return if (crop.left == 0 && crop.top == 0 &&
            crop.width == rotated.width && crop.height == rotated.height
        ) {
            rotated
        } else {
            val cropped = Bitmap.createBitmap(rotated, crop.left, crop.top, crop.width, crop.height)
            if (rotated !== source) rotated.recycle()
            cropped
        }
    }

    /** Multi-pass downscale/upscale soft blur blended proportionally to intensity (API 26+ safe). */
    private fun applySoftBlur(canvas: Canvas, base: Bitmap, strength: Float) {
        val divisor = (2 + (strength * 10)).roundToInt().coerceAtLeast(2)
        val smallW = (base.width / divisor).coerceAtLeast(16)
        val smallH = (base.height / divisor).coerceAtLeast(16)
        val blurred = Bitmap.createScaledBitmap(base, smallW, smallH, true)
        val upscaled = Bitmap.createScaledBitmap(blurred, base.width, base.height, true)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
            alpha = (strength * 210f).roundToInt().coerceIn(0, 225)
        }
        canvas.drawBitmap(upscaled, 0f, 0f, paint)
        blurred.recycle()
        upscaled.recycle()
    }

    /** Overlays a deterministic 35mm film grain tile across the canvas. */
    private fun applyFilmGrain(canvas: Canvas, width: Int, height: Int, strength: Float) {
        val tile = getOrCreateGrainTile()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            alpha = (strength * 95f).roundToInt().coerceIn(0, 110)
            xfermode = PorterDuffXfermode(PorterDuff.Mode.OVERLAY)
        }
        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                canvas.drawBitmap(tile, x.toFloat(), y.toFloat(), paint)
                x += tile.width
            }
            y += tile.height
        }
    }

    /** Adds a warm golden bloom across bright areas via soft screen blending. */
    private fun applyWarmGlow(canvas: Canvas, base: Bitmap, strength: Float) {
        val smallW = (base.width / 8).coerceAtLeast(24)
        val smallH = (base.height / 8).coerceAtLeast(24)
        val tiny = Bitmap.createScaledBitmap(base, smallW, smallH, true)
        val bloom = Bitmap.createScaledBitmap(tiny, base.width, base.height, true)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            alpha = (strength * 115f).roundToInt().coerceIn(0, 140)
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
            colorFilter = ColorMatrixColorFilter(
                ColorMatrix(ColorMatrixMath.warmth(65f)),
            )
        }
        canvas.drawBitmap(bloom, 0f, 0f, paint)
        tiny.recycle()
        bloom.recycle()
    }

    /** Simulates subtle red-amber highlight halation aura. */
    private fun applyHalation(canvas: Canvas, base: Bitmap, strength: Float) {
        val smallW = (base.width / 6).coerceAtLeast(24)
        val smallH = (base.height / 6).coerceAtLeast(24)
        val tiny = Bitmap.createScaledBitmap(base, smallW, smallH, true)
        val aura = Bitmap.createScaledBitmap(tiny, base.width, base.height, true)
        val tint = ColorMatrix(
            floatArrayOf(
                1.15f, 0f, 0f, 0f, 18f,
                0f, 0.55f, 0f, 0f, 0f,
                0f, 0f, 0.35f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            alpha = (strength * 100f).roundToInt().coerceIn(0, 125)
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
            colorFilter = ColorMatrixColorFilter(tint)
        }
        canvas.drawBitmap(aura, 0f, 0f, paint)
        tiny.recycle()
        aura.recycle()
    }

    private fun applyVignette(canvas: Canvas, width: Int, height: Int, strength: Float) {
        val cx = width / 2f
        val cy = height / 2f
        val radius = max(width, height) * 0.72f
        val edgeAlpha = (strength.coerceIn(0f, 1f) * 200f).roundToInt()
        val gradient = RadialGradient(
            cx,
            cy,
            radius,
            intArrayOf(
                Color.TRANSPARENT,
                Color.TRANSPARENT,
                Color.argb(edgeAlpha, 12, 10, 8),
            ),
            floatArrayOf(0f, 0.42f, 1f),
            Shader.TileMode.CLAMP,
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = gradient }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    }

    private fun getOrCreateGrainTile(): Bitmap {
        cachedGrainTile?.let { if (!it.isRecycled) return it }
        val size = 256
        val pixels = IntArray(size * size)
        val rng = Random(35001)
        for (i in pixels.indices) {
            val luma = (128 + (rng.nextFloat() - 0.5f) * 190f).roundToInt().coerceIn(0, 255)
            pixels[i] = Color.argb(255, luma, luma, luma)
        }
        val tile = Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
        cachedGrainTile = tile
        return tile
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return bitmap
        }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated !== bitmap) bitmap.recycle()
        return rotated
    }

    private fun computeInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        val largest = max(width, height)
        while (largest / (sample * 2) >= maxDim) {
            sample *= 2
        }
        return sample
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val targetW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}
