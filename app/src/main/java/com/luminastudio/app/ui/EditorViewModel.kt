package com.luminastudio.app.ui

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.luminastudio.app.R
import com.luminastudio.app.data.CropAspect
import com.luminastudio.app.data.EditState
import com.luminastudio.app.data.EditorHistory
import com.luminastudio.app.data.ExportFormat
import com.luminastudio.app.data.FilterCatalog
import com.luminastudio.app.data.FilterCategory
import com.luminastudio.app.data.FilterSpec
import com.luminastudio.app.data.PhotoAdjustments
import com.luminastudio.app.data.SamplePhoto
import com.luminastudio.app.engine.ImageProcessor
import com.luminastudio.app.engine.MediaExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class StudioScreen {
    EDITOR,
    FILTER_GALLERY,
}

enum class EditorToolTab(val label: String) {
    FILTERS("Filters"),
    ADJUST("Adjust"),
    TRANSFORM("Transform"),
}

data class StudioUiState(
    val screen: StudioScreen = StudioScreen.EDITOR,
    val darkTheme: Boolean = true,
    val selectedSample: SamplePhoto? = SamplePhoto.COASTAL,
    val isCustomPhoto: Boolean = false,
    val editorToolTab: EditorToolTab = EditorToolTab.FILTERS,
    val galleryCategory: FilterCategory = FilterCategory.FILTERS,
    val editState: EditState = EditState(),
    val draftFilter: FilterSpec = FilterCatalog.defaultFilter,
    val draftIntensity: Int = 80,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isLoading: Boolean = true,
    val isExporting: Boolean = false,
    val isComparingOriginal: Boolean = false,
    val sourceBitmap: Bitmap? = null,
    val previewBitmap: Bitmap? = null,
    val originalTransformedBitmap: Bitmap? = null,
    val galleryPreviewBitmap: Bitmap? = null,
    val filterThumbnails: Map<String, Bitmap> = emptyMap(),
    val toastMessage: String? = null,
    val showExportDialog: Boolean = false,
)

class EditorViewModel(application: Application) : AndroidViewModel(application) {

    private val history = EditorHistory(EditState())
    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    private var renderJob: Job? = null
    private var galleryRenderJob: Job? = null
    private var toastJob: Job? = null

    init {
        loadSamplePhoto(SamplePhoto.COASTAL)
    }

    fun toggleTheme() {
        _uiState.update { it.copy(darkTheme = !it.darkTheme) }
    }

    fun selectEditorTool(tab: EditorToolTab) {
        _uiState.update { it.copy(editorToolTab = tab) }
    }

    fun openFilterGallery() {
        val current = _uiState.value.editState
        _uiState.update {
            it.copy(
                screen = StudioScreen.FILTER_GALLERY,
                draftFilter = current.filter,
                draftIntensity = current.filterIntensity,
            )
        }
        scheduleGalleryRender(immediate = true)
    }

    fun closeFilterGallery() {
        _uiState.update { it.copy(screen = StudioScreen.EDITOR) }
    }

    fun selectGalleryCategory(category: FilterCategory) {
        _uiState.update { it.copy(galleryCategory = category) }
    }

    fun selectDraftFilter(filter: FilterSpec) {
        val nextIntensity = if (filter.id == FilterSpec.ORIGINAL.id) {
            0
        } else if (_uiState.value.draftIntensity == 0) {
            filter.defaultIntensity
        } else {
            _uiState.value.draftIntensity
        }
        _uiState.update {
            it.copy(
                draftFilter = filter,
                draftIntensity = nextIntensity,
            )
        }
        scheduleGalleryRender(immediate = true)
    }

    fun updateDraftIntensity(value: Int) {
        val clamped = value.coerceIn(0, 100)
        val currentFilter = _uiState.value.draftFilter
        _uiState.update {
            it.copy(
                draftIntensity = clamped,
                draftFilter = if (clamped > 0 && currentFilter.id == FilterSpec.ORIGINAL.id) {
                    FilterCatalog.defaultFilter
                } else {
                    currentFilter
                },
            )
        }
        scheduleGalleryRender(immediate = false)
    }

    fun resetDraftFilter() {
        _uiState.update {
            it.copy(
                draftFilter = FilterSpec.ORIGINAL,
                draftIntensity = 0,
            )
        }
        scheduleGalleryRender(immediate = true)
    }

    fun applyDraftFilter() {
        val s = _uiState.value
        val next = s.editState.copy(
            filter = s.draftFilter,
            filterIntensity = s.draftIntensity,
        )
        commitEditState(next)
        _uiState.update { it.copy(screen = StudioScreen.EDITOR) }
        showToast("Filter applied to editor")
    }

    fun quickSelectFilter(filter: FilterSpec) {
        val current = _uiState.value.editState
        val intensity = if (filter.id == FilterSpec.ORIGINAL.id) {
            0
        } else if (current.filterIntensity == 0) {
            filter.defaultIntensity
        } else {
            current.filterIntensity
        }
        commitEditState(current.copy(filter = filter, filterIntensity = intensity))
    }

    fun updateAdjustments(adjustments: PhotoAdjustments, recordHistory: Boolean = false) {
        val next = _uiState.value.editState.copy(adjustments = adjustments)
        if (recordHistory) {
            commitEditState(next)
        } else {
            _uiState.update { it.copy(editState = next) }
            scheduleEditorRender(immediate = false)
        }
    }

    fun commitCurrentAdjustments() {
        val current = _uiState.value.editState
        history.commit(current)
        _uiState.update {
            it.copy(
                canUndo = history.canUndo,
                canRedo = history.canRedo,
            )
        }
    }

    fun resetAdjustments() {
        commitEditState(_uiState.value.editState.copy(adjustments = PhotoAdjustments()))
    }

    fun rotateLeft() {
        val t = _uiState.value.editState.transform
        val nextDeg = (t.rotationDegrees + 270) % 360
        commitEditState(_uiState.value.editState.copy(transform = t.copy(rotationDegrees = nextDeg)))
    }

    fun rotateRight() {
        val t = _uiState.value.editState.transform
        val nextDeg = (t.rotationDegrees + 90) % 360
        commitEditState(_uiState.value.editState.copy(transform = t.copy(rotationDegrees = nextDeg)))
    }

    fun toggleFlipHorizontal() {
        val t = _uiState.value.editState.transform
        commitEditState(_uiState.value.editState.copy(transform = t.copy(flipHorizontal = !t.flipHorizontal)))
    }

    fun toggleFlipVertical() {
        val t = _uiState.value.editState.transform
        commitEditState(_uiState.value.editState.copy(transform = t.copy(flipVertical = !t.flipVertical)))
    }

    fun selectCropAspect(aspect: CropAspect) {
        val t = _uiState.value.editState.transform
        commitEditState(_uiState.value.editState.copy(transform = t.copy(cropAspect = aspect)))
    }

    fun resetAllEdits() {
        commitEditState(
            EditState(
                filter = FilterSpec.ORIGINAL,
                filterIntensity = 0,
            ),
        )
        showToast("Reset to original photo")
    }

    fun setComparingOriginal(comparing: Boolean) {
        _uiState.update { it.copy(isComparingOriginal = comparing) }
    }

    fun undo() {
        val prev = history.undo() ?: return
        _uiState.update {
            it.copy(
                editState = prev,
                canUndo = history.canUndo,
                canRedo = history.canRedo,
            )
        }
        scheduleEditorRender(immediate = true)
    }

    fun redo() {
        val next = history.redo() ?: return
        _uiState.update {
            it.copy(
                editState = next,
                canUndo = history.canUndo,
                canRedo = history.canRedo,
            )
        }
        scheduleEditorRender(immediate = true)
    }

    fun loadSamplePhoto(sample: SamplePhoto) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val app = getApplication<Application>()
            val decoded = withContext(Dispatchers.IO) {
                ImageProcessor.decodeSampleBitmap(app, sample.resId, maxDimension = 1280)
            }
            val thumbs = withContext(Dispatchers.Default) {
                buildThumbnails(app, decoded)
            }
            val defaultState = EditState()
            history.reset(defaultState)
            _uiState.update {
                it.copy(
                    selectedSample = sample,
                    isCustomPhoto = false,
                    sourceBitmap = decoded,
                    filterThumbnails = thumbs,
                    editState = defaultState,
                    draftFilter = defaultState.filter,
                    draftIntensity = defaultState.filterIntensity,
                    canUndo = false,
                    canRedo = false,
                    isLoading = false,
                )
            }
            scheduleEditorRender(immediate = true)
            if (_uiState.value.screen == StudioScreen.FILTER_GALLERY) {
                scheduleGalleryRender(immediate = true)
            }
        }
    }

    fun loadCustomPhoto(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val app = getApplication<Application>()
            val decoded = withContext(Dispatchers.IO) {
                ImageProcessor.decodeUriBitmap(app, uri, maxDimension = 1440)
            }
            if (decoded == null) {
                _uiState.update { it.copy(isLoading = false) }
                showToast("Could not load selected image")
                return@launch
            }
            val thumbs = withContext(Dispatchers.Default) {
                buildThumbnails(app, decoded)
            }
            val defaultState = EditState()
            history.reset(defaultState)
            _uiState.update {
                it.copy(
                    selectedSample = null,
                    isCustomPhoto = true,
                    sourceBitmap = decoded,
                    filterThumbnails = thumbs,
                    editState = defaultState,
                    draftFilter = defaultState.filter,
                    draftIntensity = defaultState.filterIntensity,
                    canUndo = false,
                    canRedo = false,
                    isLoading = false,
                )
            }
            scheduleEditorRender(immediate = true)
            showToast("Photo loaded")
        }
    }

    fun setExportDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showExportDialog = visible) }
    }

    fun exportToGallery(format: ExportFormat, quality: Int) {
        val source = _uiState.value.sourceBitmap ?: return
        val state = _uiState.value.editState
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, showExportDialog = false) }
            val app = getApplication<Application>()
            val result = withContext(Dispatchers.IO) {
                val rendered = ImageProcessor.render(source, state)
                val saved = MediaExporter.saveToGallery(app, rendered, format, quality)
                rendered.recycle()
                saved
            }
            _uiState.update { it.copy(isExporting = false) }
            if (result.isSuccess) {
                showToast("Saved to Pictures/Lumina Studio")
            } else {
                showToast("Export failed: ${result.exceptionOrNull()?.localizedMessage ?: "unknown error"}")
            }
        }
    }

    fun sharePhoto(onShareIntent: (Intent) -> Unit) {
        val source = _uiState.value.sourceBitmap ?: return
        val state = _uiState.value.editState
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, showExportDialog = false) }
            val app = getApplication<Application>()
            val result = withContext(Dispatchers.IO) {
                val rendered = ImageProcessor.render(source, state)
                val intentResult = MediaExporter.createShareIntent(app, rendered)
                rendered.recycle()
                intentResult
            }
            _uiState.update { it.copy(isExporting = false) }
            result.onSuccess(onShareIntent).onFailure {
                showToast("Share failed")
            }
        }
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(toastMessage = message) }
        toastJob = viewModelScope.launch {
            delay(2400L)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }

    private fun commitEditState(next: EditState) {
        history.commit(next)
        _uiState.update {
            it.copy(
                editState = next,
                canUndo = history.canUndo,
                canRedo = history.canRedo,
            )
        }
        scheduleEditorRender(immediate = true)
    }

    private fun scheduleEditorRender(immediate: Boolean) {
        val source = _uiState.value.sourceBitmap ?: return
        val state = _uiState.value.editState
        renderJob?.cancel()
        renderJob = viewModelScope.launch {
            if (!immediate) delay(16L)
            val (rendered, transformedOriginal) = withContext(Dispatchers.Default) {
                val edited = ImageProcessor.render(source, state, maxOutputDimension = 1280)
                val orig = ImageProcessor.applyTransform(source, state.transform)
                edited to orig
            }
            _uiState.update {
                it.copy(
                    previewBitmap = rendered,
                    originalTransformedBitmap = transformedOriginal,
                )
            }
        }
    }

    private fun scheduleGalleryRender(immediate: Boolean) {
        val source = _uiState.value.sourceBitmap ?: return
        val s = _uiState.value
        val draftState = s.editState.copy(
            filter = s.draftFilter,
            filterIntensity = s.draftIntensity,
        )
        galleryRenderJob?.cancel()
        galleryRenderJob = viewModelScope.launch {
            if (!immediate) delay(16L)
            val rendered = withContext(Dispatchers.Default) {
                ImageProcessor.render(source, draftState, maxOutputDimension = 1080)
            }
            _uiState.update { it.copy(galleryPreviewBitmap = rendered) }
        }
    }

    private fun buildThumbnails(app: Application, source: Bitmap): Map<String, Bitmap> {
        val baseThumb = ImageProcessor.createThumbnail(source, maxDimension = 220)
        val coastalThumb = ImageProcessor.createThumbnail(
            ImageProcessor.decodeSampleBitmap(app, R.drawable.coastal_golden_hour, maxDimension = 320),
            maxDimension = 320,
        )
        val urbanThumb = ImageProcessor.createThumbnail(
            ImageProcessor.decodeSampleBitmap(app, R.drawable.urban_dusk, maxDimension = 320),
            maxDimension = 320,
        )
        return buildMap {
            FilterCatalog.filters.forEach { filter ->
                put(filter.id, ImageProcessor.renderFilterThumbnail(baseThumb, filter, intensity = 100))
            }
            FilterCatalog.effects.forEach { effect ->
                put(effect.id, ImageProcessor.renderFilterThumbnail(baseThumb, effect, intensity = effect.defaultIntensity))
            }
            FilterCatalog.presets.forEach { preset ->
                val src = when (preset.presetPreviewRes) {
                    R.drawable.urban_dusk -> urbanThumb
                    R.drawable.coastal_golden_hour -> coastalThumb
                    else -> baseThumb
                }
                put(preset.id, ImageProcessor.renderFilterThumbnail(src, preset, intensity = 100))
            }
        }
    }
}
