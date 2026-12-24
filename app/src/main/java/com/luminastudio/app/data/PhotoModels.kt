package com.luminastudio.app.data

import androidx.annotation.DrawableRes
import com.luminastudio.app.R

enum class FilterCategory(val label: String) {
    FILTERS("Filters"),
    EFFECTS("Effects"),
    PRESETS("Presets"),
}

enum class EffectType {
    NONE,
    BOKEH_BLUR,
    FILM_GRAIN,
    WARM_GLOW,
    HALATION,
}

enum class CropAspect(val label: String, val ratio: Float?) {
    ORIGINAL("Original", null),
    SQUARE("1:1", 1f),
    FOUR_THREE("4:3", 4f / 3f),
    THREE_FOUR("3:4", 3f / 4f),
    SIXTEEN_NINE("16:9", 16f / 9f),
}

enum class SamplePhoto(val id: String, val label: String, @DrawableRes val resId: Int) {
    COASTAL("coastal", "Coastal Hour", R.drawable.coastal_golden_hour),
    URBAN("urban", "Tokyo Dusk", R.drawable.urban_dusk),
}

data class FilterSpec(
    val id: String,
    val name: String,
    val subtitle: String = "",
    val category: FilterCategory,
    val brightness: Float = 1f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val sepia: Float = 0f,
    val grayscale: Float = 0f,
    val hueRotateDeg: Float = 0f,
    val effect: EffectType = EffectType.NONE,
    val defaultIntensity: Int = 80,
    @DrawableRes val presetPreviewRes: Int? = null,
) {
    companion object {
        val ORIGINAL = FilterSpec(
            id = "original",
            name = "Original",
            category = FilterCategory.FILTERS,
            defaultIntensity = 0,
        )
    }
}

data class PhotoAdjustments(
    val brightness: Float = 0f,   // -100..100
    val contrast: Float = 0f,     // -100..100
    val saturation: Float = 0f,   // -100..100
    val warmth: Float = 0f,       // -100..100
    val vignette: Float = 0f,     // 0..100
) {
    val isDefault: Boolean
        get() = brightness == 0f && contrast == 0f && saturation == 0f && warmth == 0f && vignette == 0f
}

data class PhotoTransform(
    val rotationDegrees: Int = 0, // 0, 90, 180, 270
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val cropAspect: CropAspect = CropAspect.ORIGINAL,
) {
    val isDefault: Boolean
        get() = rotationDegrees == 0 && !flipHorizontal && !flipVertical && cropAspect == CropAspect.ORIGINAL
}

data class EditState(
    val filter: FilterSpec = FilterCatalog.defaultFilter,
    val filterIntensity: Int = 80, // 0..100
    val adjustments: PhotoAdjustments = PhotoAdjustments(),
    val transform: PhotoTransform = PhotoTransform(),
) {
    val activeFilterLabel: String
        get() = if (filterIntensity == 0 || filter.id == FilterSpec.ORIGINAL.id) "Original" else filter.name
}

enum class ExportFormat(val label: String, val mimeType: String, val extension: String) {
    JPEG("JPEG", "image/jpeg", "jpg"),
    PNG("PNG", "image/png", "png"),
}

object FilterCatalog {
    val filters: List<FilterSpec> = listOf(
        FilterSpec(
            id = "golden",
            name = "Golden",
            category = FilterCategory.FILTERS,
            brightness = 1.06f,
            saturation = 1.28f,
            sepia = 0.22f,
        ),
        FilterSpec(
            id = "kodak",
            name = "Kodak",
            category = FilterCategory.FILTERS,
            contrast = 1.12f,
            saturation = 1.24f,
            sepia = 0.16f,
        ),
        FilterSpec(
            id = "cinema",
            name = "Cinema",
            category = FilterCategory.FILTERS,
            contrast = 1.18f,
            saturation = 0.88f,
            hueRotateDeg = -8f,
        ),
        FilterSpec(
            id = "mono",
            name = "Mono",
            category = FilterCategory.FILTERS,
            contrast = 1.20f,
            grayscale = 1f,
        ),
        FilterSpec(
            id = "crisp",
            name = "Crisp",
            category = FilterCategory.FILTERS,
            brightness = 1.04f,
            contrast = 1.22f,
            saturation = 1.10f,
        ),
        FilterSpec(
            id = "fade",
            name = "Fade",
            category = FilterCategory.FILTERS,
            brightness = 1.08f,
            contrast = 0.86f,
            saturation = 0.85f,
        ),
        FilterSpec(
            id = "moody",
            name = "Moody",
            category = FilterCategory.FILTERS,
            brightness = 0.90f,
            contrast = 1.24f,
            saturation = 0.76f,
        ),
        FilterSpec(
            id = "fuji",
            name = "Fuji",
            category = FilterCategory.FILTERS,
            contrast = 1.08f,
            saturation = 1.16f,
            hueRotateDeg = 6f,
        ),
        FilterSpec(
            id = "noir",
            name = "Noir",
            category = FilterCategory.FILTERS,
            brightness = 0.92f,
            contrast = 1.42f,
            grayscale = 1f,
        ),
    )

    val effects: List<FilterSpec> = listOf(
        FilterSpec(
            id = "bokeh_blur",
            name = "Bokeh Blur",
            subtitle = "Soft depth",
            category = FilterCategory.EFFECTS,
            brightness = 1.04f,
            effect = EffectType.BOKEH_BLUR,
            defaultIntensity = 70,
        ),
        FilterSpec(
            id = "film_grain",
            name = "Film Grain",
            subtitle = "35mm texture",
            category = FilterCategory.EFFECTS,
            contrast = 1.10f,
            sepia = 0.12f,
            effect = EffectType.FILM_GRAIN,
            defaultIntensity = 65,
        ),
        FilterSpec(
            id = "warm_glow",
            name = "Warm Glow",
            subtitle = "Sun bloom",
            category = FilterCategory.EFFECTS,
            brightness = 1.10f,
            saturation = 1.20f,
            sepia = 0.16f,
            effect = EffectType.WARM_GLOW,
            defaultIntensity = 75,
        ),
        FilterSpec(
            id = "halation",
            name = "Halation",
            subtitle = "Highlight aura",
            category = FilterCategory.EFFECTS,
            contrast = 1.14f,
            saturation = 1.26f,
            hueRotateDeg = -6f,
            effect = EffectType.HALATION,
            defaultIntensity = 75,
        ),
    )

    val presets: List<FilterSpec> = listOf(
        FilterSpec(
            id = "coastal_sun",
            name = "Coastal Sun",
            subtitle = "Warm golden beach",
            category = FilterCategory.PRESETS,
            brightness = 1.08f,
            contrast = 1.08f,
            saturation = 1.22f,
            sepia = 0.14f,
            presetPreviewRes = R.drawable.coastal_golden_hour,
        ),
        FilterSpec(
            id = "tokyo_neon",
            name = "Tokyo Neon",
            subtitle = "Electric twilight",
            category = FilterCategory.PRESETS,
            contrast = 1.24f,
            saturation = 1.32f,
            hueRotateDeg = -10f,
            presetPreviewRes = R.drawable.urban_dusk,
        ),
    )

    val defaultFilter: FilterSpec = filters.first { it.id == "kodak" }

    val all: List<FilterSpec> = filters + effects + presets

    fun byCategory(category: FilterCategory): List<FilterSpec> = when (category) {
        FilterCategory.FILTERS -> filters
        FilterCategory.EFFECTS -> effects
        FilterCategory.PRESETS -> presets
    }
}
