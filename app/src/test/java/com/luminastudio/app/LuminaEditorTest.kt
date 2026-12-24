package com.luminastudio.app

import com.luminastudio.app.data.EditState
import com.luminastudio.app.data.EditorHistory
import com.luminastudio.app.data.FilterCatalog
import com.luminastudio.app.data.FilterSpec
import com.luminastudio.app.data.PhotoAdjustments
import com.luminastudio.app.engine.ColorMatrixMath
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LuminaEditorTest {

    @Test
    fun colorMatrix_zeroIntensityReturnsIdentity() {
        val kodak = FilterCatalog.defaultFilter
        val matrix = ColorMatrixMath.buildCombined(kodak, intensityPercent = 0)
        assertArrayEquals(ColorMatrixMath.identity(), matrix, 1e-4f)
    }

    @Test
    fun colorMatrix_interpolatesSmoothlyBetweenZeroAndFull() {
        val mono = FilterCatalog.filters.first { it.id == "mono" }
        val half = ColorMatrixMath.buildCombined(mono, intensityPercent = 50)
        val full = ColorMatrixMath.buildCombined(mono, intensityPercent = 100)
        // Diagonal red weight decreases toward grayscale luminance (0.213) as intensity grows
        assertTrue(half[0] < 1f && half[0] > full[0])
    }

    @Test
    fun colorMatrix_warmthBoostsRedOverBlue() {
        val warm = ColorMatrixMath.buildCombined(
            filter = FilterSpec.ORIGINAL,
            intensityPercent = 0,
            adjustments = PhotoAdjustments(warmth = 80f),
        )
        assertTrue("Expected red scale > blue scale", warm[0] > warm[12])
        assertTrue("Expected red offset > 0", warm[4] > 0f)
        assertTrue("Expected blue offset < 0", warm[14] < 0f)
    }

    @Test
    fun centerCrop_computesAccurateBounds() {
        val square = ColorMatrixMath.computeCenterCrop(srcWidth = 1200, srcHeight = 900, targetAspect = 1f)
        assertEquals(ColorMatrixMath.CropRect(150, 0, 900, 900), square)

        val wide = ColorMatrixMath.computeCenterCrop(srcWidth = 1600, srcHeight = 1200, targetAspect = 16f / 9f)
        assertEquals(1600, wide.width)
        assertEquals(900, wide.height)
        assertEquals(150, wide.top)

        val original = ColorMatrixMath.computeCenterCrop(srcWidth = 800, srcHeight = 600, targetAspect = null)
        assertEquals(ColorMatrixMath.CropRect(0, 0, 800, 600), original)
    }

    @Test
    fun editorHistory_supportsUndoRedoAndBranchClear() {
        val initial = EditState(filterIntensity = 80)
        val history = EditorHistory(initial, maxEntries = 3)
        assertFalse(history.canUndo)
        assertFalse(history.canRedo)

        val s1 = initial.copy(filterIntensity = 50)
        val s2 = initial.copy(filterIntensity = 20)
        history.commit(s1)
        history.commit(s2)
        assertTrue(history.canUndo)

        assertEquals(s1, history.undo())
        assertTrue(history.canRedo)

        val s3 = initial.copy(filter = FilterCatalog.filters.first { it.id == "noir" }, filterIntensity = 90)
        history.commit(s3)
        assertFalse("New commit must clear redo stack", history.canRedo)
        assertNull(history.redo())
        assertEquals(s1, history.undo())
        assertNotNull(history.redo())
    }

    @Test
    fun filterCatalog_containsExpectedItems() {
        assertEquals(9, FilterCatalog.filters.size)
        assertEquals(4, FilterCatalog.effects.size)
        assertEquals(2, FilterCatalog.presets.size)
        assertEquals("Kodak", FilterCatalog.defaultFilter.name)
    }
}
