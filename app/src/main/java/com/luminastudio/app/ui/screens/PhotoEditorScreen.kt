package com.luminastudio.app.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.RotateLeft
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.luminastudio.app.data.CropAspect
import com.luminastudio.app.data.FilterCatalog
import com.luminastudio.app.data.FilterSpec
import com.luminastudio.app.data.PhotoAdjustments
import com.luminastudio.app.data.SamplePhoto
import com.luminastudio.app.ui.EditorToolTab
import com.luminastudio.app.ui.StudioUiState
import com.luminastudio.app.ui.components.LuminaCircleIconButton
import com.luminastudio.app.ui.components.LuminaPillTabs
import com.luminastudio.app.ui.components.LuminaSliderCard
import com.luminastudio.app.ui.components.LuminaToastBanner
import com.luminastudio.app.ui.theme.MonoSm
import kotlin.math.roundToInt

@Composable
fun PhotoEditorScreen(
    uiState: StudioUiState,
    onPickPhoto: () -> Unit,
    onSelectSample: (SamplePhoto) -> Unit,
    onToggleTheme: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onOpenExport: () -> Unit,
    onOpenFilterGallery: () -> Unit,
    onSelectToolTab: (EditorToolTab) -> Unit,
    onQuickSelectFilter: (FilterSpec) -> Unit,
    onUpdateAdjustments: (PhotoAdjustments) -> Unit,
    onCommitAdjustments: () -> Unit,
    onResetAdjustments: () -> Unit,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit,
    onFlipHorizontal: () -> Unit,
    onFlipVertical: () -> Unit,
    onSelectCropAspect: (CropAspect) -> Unit,
    onResetAll: () -> Unit,
    onComparingChange: (Boolean) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        // Top Studio Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "Lumina Studio",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (uiState.isCustomPhoto) "Device photo" else uiState.selectedSample?.label ?: "Photo editor",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LuminaCircleIconButton(
                    icon = Icons.Outlined.PhotoLibrary,
                    contentDescription = "Open photo from gallery",
                    onClick = onPickPhoto,
                )
                LuminaCircleIconButton(
                    icon = if (uiState.darkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                    contentDescription = "Toggle light or dark theme",
                    onClick = onToggleTheme,
                )
                Button(
                    onClick = onOpenExport,
                    enabled = !uiState.isExporting && uiState.sourceBitmap != null,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier.heightIn(min = 44.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SaveAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Export", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Editor Body
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Toast confirmation banner (e.g., "Filter applied to editor")
            LuminaToastBanner(message = uiState.toastMessage)

            // Sample Switcher + Undo/Redo Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SamplePhoto.entries.forEach { sample ->
                        val active = !uiState.isCustomPhoto && uiState.selectedSample == sample
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (active) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainer,
                                )
                                .clickable { onSelectSample(sample) }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = sample.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LuminaCircleIconButton(
                        icon = Icons.AutoMirrored.Outlined.Undo,
                        contentDescription = "Undo edit",
                        enabled = uiState.canUndo,
                        onClick = onUndo,
                        modifier = Modifier.size(38.dp),
                    )
                    LuminaCircleIconButton(
                        icon = Icons.AutoMirrored.Outlined.Redo,
                        contentDescription = "Redo edit",
                        enabled = uiState.canRedo,
                        onClick = onRedo,
                        modifier = Modifier.size(38.dp),
                    )
                }
            }

            // Live Photo Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                onComparingChange(true)
                                tryAwaitRelease()
                                onComparingChange(false)
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                val activeBitmap = if (uiState.isComparingOriginal) {
                    uiState.originalTransformedBitmap ?: uiState.sourceBitmap
                } else {
                    uiState.previewBitmap ?: uiState.sourceBitmap
                }

                if (uiState.isLoading || uiState.isExporting) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                } else if (activeBitmap != null) {
                    Image(
                        bitmap = activeBitmap.asImageBitmap(),
                        contentDescription = "Edited photo preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Active Filter Badge (top-left)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.82f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (uiState.isComparingOriginal) "Before" else uiState.editState.activeFilterLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (!uiState.isComparingOriginal && uiState.editState.filterIntensity > 0) {
                            Text(
                                text = "${uiState.editState.filterIntensity}%",
                                style = MonoSm,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Compare Hint Pill (bottom-right)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.82f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Compare,
                            contentDescription = "Hold to compare",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Hold to compare",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Bottom Tool Dock Tabs
            LuminaPillTabs(
                items = EditorToolTab.entries,
                selectedItem = uiState.editorToolTab,
                labelOf = { it.label },
                onSelect = onSelectToolTab,
            )

            // Active Tool Panel
            when (uiState.editorToolTab) {
                EditorToolTab.FILTERS -> FiltersToolPanel(
                    uiState = uiState,
                    onOpenGallery = onOpenFilterGallery,
                    onQuickSelect = onQuickSelectFilter,
                    onResetAll = onResetAll,
                )

                EditorToolTab.ADJUST -> AdjustToolPanel(
                    adjustments = uiState.editState.adjustments,
                    onChange = onUpdateAdjustments,
                    onCommit = onCommitAdjustments,
                    onReset = onResetAdjustments,
                )

                EditorToolTab.TRANSFORM -> TransformToolPanel(
                    selectedAspect = uiState.editState.transform.cropAspect,
                    rotationDegrees = uiState.editState.transform.rotationDegrees,
                    flipHorizontal = uiState.editState.transform.flipHorizontal,
                    flipVertical = uiState.editState.transform.flipVertical,
                    onRotateLeft = onRotateLeft,
                    onRotateRight = onRotateRight,
                    onFlipHorizontal = onFlipHorizontal,
                    onFlipVertical = onFlipVertical,
                    onSelectCropAspect = onSelectCropAspect,
                )
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun FiltersToolPanel(
    uiState: StudioUiState,
    onOpenGallery: () -> Unit,
    onQuickSelect: (FilterSpec) -> Unit,
    onResetAll: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Quick Filter Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuickFilterChip(
                name = "Original",
                thumbnail = uiState.sourceBitmap,
                selected = uiState.editState.filterIntensity == 0 || uiState.editState.filter.id == FilterSpec.ORIGINAL.id,
                onClick = { onQuickSelect(FilterSpec.ORIGINAL) },
            )
            FilterCatalog.filters.forEach { filter ->
                QuickFilterChip(
                    name = filter.name,
                    thumbnail = uiState.filterThumbnails[filter.id],
                    selected = uiState.editState.filterIntensity > 0 && uiState.editState.filter.id == filter.id,
                    onClick = { onQuickSelect(filter) },
                )
            }
        }

        // Open Full Gallery CTA + Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onOpenGallery,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Open Filters & Effects",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            OutlinedButton(
                onClick = onResetAll,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.RestartAlt,
                    contentDescription = "Reset all edits",
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text("Reset", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun QuickFilterChip(
    name: String,
    thumbnail: Bitmap?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow
    val borderMod = if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)) else Modifier

    Column(
        modifier = Modifier
            .width(74.dp)
            .clip(RoundedCornerShape(12.dp))
            .then(borderMod)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer),
        ) {
            if (thumbnail != null) {
                Image(
                    bitmap = thumbnail.asImageBitmap(),
                    contentDescription = "$name quick filter",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Text(
            text = name,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AdjustToolPanel(
    adjustments: PhotoAdjustments,
    onChange: (PhotoAdjustments) -> Unit,
    onCommit: () -> Unit,
    onReset: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LuminaSliderCard(
            label = "Brightness",
            value = adjustments.brightness,
            valueRange = -100f..100f,
            valueText = formatSigned(adjustments.brightness),
            onValueChange = { onChange(adjustments.copy(brightness = it)) },
            onValueChangeFinished = onCommit,
        )
        LuminaSliderCard(
            label = "Contrast",
            value = adjustments.contrast,
            valueRange = -100f..100f,
            valueText = formatSigned(adjustments.contrast),
            onValueChange = { onChange(adjustments.copy(contrast = it)) },
            onValueChangeFinished = onCommit,
        )
        LuminaSliderCard(
            label = "Saturation",
            value = adjustments.saturation,
            valueRange = -100f..100f,
            valueText = formatSigned(adjustments.saturation),
            onValueChange = { onChange(adjustments.copy(saturation = it)) },
            onValueChangeFinished = onCommit,
        )
        LuminaSliderCard(
            label = "Warmth",
            value = adjustments.warmth,
            valueRange = -100f..100f,
            valueText = formatSigned(adjustments.warmth),
            onValueChange = { onChange(adjustments.copy(warmth = it)) },
            onValueChangeFinished = onCommit,
        )
        LuminaSliderCard(
            label = "Vignette",
            value = adjustments.vignette,
            valueRange = 0f..100f,
            valueText = "${adjustments.vignette.roundToInt()}%",
            onValueChange = { onChange(adjustments.copy(vignette = it)) },
            onValueChangeFinished = onCommit,
        )

        if (!adjustments.isDefault) {
            OutlinedButton(
                onClick = onReset,
                shape = CircleShape,
                modifier = Modifier.align(Alignment.End),
            ) {
                Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reset Adjustments", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun TransformToolPanel(
    selectedAspect: CropAspect,
    rotationDegrees: Int,
    flipHorizontal: Boolean,
    flipVertical: Boolean,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit,
    onFlipHorizontal: () -> Unit,
    onFlipVertical: () -> Unit,
    onSelectCropAspect: (CropAspect) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TransformActionCard(
                icon = Icons.AutoMirrored.Outlined.RotateLeft,
                label = "Left 90°",
                active = false,
                onClick = onRotateLeft,
                modifier = Modifier.weight(1f),
            )
            TransformActionCard(
                icon = Icons.AutoMirrored.Outlined.RotateRight,
                label = "Right 90°",
                active = rotationDegrees != 0,
                onClick = onRotateRight,
                modifier = Modifier.weight(1f),
            )
            TransformActionCard(
                icon = Icons.Outlined.Flip,
                label = "Flip H",
                active = flipHorizontal,
                onClick = onFlipHorizontal,
                modifier = Modifier.weight(1f),
            )
            TransformActionCard(
                icon = Icons.Outlined.Flip,
                label = "Flip V",
                active = flipVertical,
                iconRotation = 90f,
                onClick = onFlipVertical,
                modifier = Modifier.weight(1f),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Crop Aspect Ratio",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CropAspect.entries.forEach { aspect ->
                    val active = aspect == selectedAspect
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (active) MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                            )
                            .then(
                                if (active) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                else Modifier,
                            )
                            .clickable { onSelectCropAspect(aspect) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = aspect.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TransformActionCard(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconRotation: Float = 0f,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (active) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.surfaceContainerLow,
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .size(22.dp)
                .rotate(iconRotation),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

private fun formatSigned(value: Float): String {
    val rounded = value.roundToInt()
    return if (rounded > 0) "+$rounded" else "$rounded"
}
