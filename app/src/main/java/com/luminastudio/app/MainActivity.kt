package com.luminastudio.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.luminastudio.app.ui.EditorViewModel
import com.luminastudio.app.ui.StudioScreen
import com.luminastudio.app.ui.components.LuminaExportDialog
import com.luminastudio.app.ui.screens.FilterGalleryScreen
import com.luminastudio.app.ui.screens.PhotoEditorScreen
import com.luminastudio.app.ui.theme.LuminaStudioTheme

class MainActivity : ComponentActivity() {

    private val viewModel: EditorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingImage(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsState()
            val context = LocalContext.current

            val photoPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia(),
            ) { uri: Uri? ->
                if (uri != null) {
                    viewModel.loadCustomPhoto(uri)
                }
            }

            LuminaStudioTheme(darkTheme = uiState.darkTheme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding(),
                    ) {
                        AnimatedContent(
                            targetState = uiState.screen,
                            label = "screen_transition",
                            transitionSpec = {
                                if (targetState == StudioScreen.FILTER_GALLERY) {
                                    (slideInHorizontally { it / 3 } + fadeIn()) togetherWith fadeOut()
                                } else {
                                    fadeIn() togetherWith (slideOutHorizontally { it / 3 } + fadeOut())
                                }
                            },
                        ) { screen ->
                            when (screen) {
                                StudioScreen.EDITOR -> PhotoEditorScreen(
                                    uiState = uiState,
                                    onPickPhoto = {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    },
                                    onSelectSample = viewModel::loadSamplePhoto,
                                    onToggleTheme = viewModel::toggleTheme,
                                    onUndo = viewModel::undo,
                                    onRedo = viewModel::redo,
                                    onOpenExport = { viewModel.setExportDialogVisible(true) },
                                    onOpenFilterGallery = viewModel::openFilterGallery,
                                    onSelectToolTab = viewModel::selectEditorTool,
                                    onQuickSelectFilter = viewModel::quickSelectFilter,
                                    onUpdateAdjustments = { viewModel.updateAdjustments(it, recordHistory = false) },
                                    onCommitAdjustments = viewModel::commitCurrentAdjustments,
                                    onResetAdjustments = viewModel::resetAdjustments,
                                    onRotateLeft = viewModel::rotateLeft,
                                    onRotateRight = viewModel::rotateRight,
                                    onFlipHorizontal = viewModel::toggleFlipHorizontal,
                                    onFlipVertical = viewModel::toggleFlipVertical,
                                    onSelectCropAspect = viewModel::selectCropAspect,
                                    onResetAll = viewModel::resetAllEdits,
                                    onComparingChange = viewModel::setComparingOriginal,
                                )

                                StudioScreen.FILTER_GALLERY -> FilterGalleryScreen(
                                    uiState = uiState,
                                    onBack = viewModel::closeFilterGallery,
                                    onApply = viewModel::applyDraftFilter,
                                    onResetOriginal = viewModel::resetDraftFilter,
                                    onSelectCategory = viewModel::selectGalleryCategory,
                                    onSelectFilter = viewModel::selectDraftFilter,
                                    onIntensityChange = viewModel::updateDraftIntensity,
                                )
                            }
                        }

                        if (uiState.showExportDialog) {
                            LuminaExportDialog(
                                onDismiss = { viewModel.setExportDialogVisible(false) },
                                onSave = { format, quality -> viewModel.exportToGallery(format, quality) },
                                onShare = {
                                    viewModel.sharePhoto { shareIntent ->
                                        context.startActivity(
                                            Intent.createChooser(shareIntent, "Share edited photo"),
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingImage(intent)
    }

    private fun handleIncomingImage(intent: Intent?) {
        if (intent == null) return
        val uri: Uri? = when (intent.action) {
            Intent.ACTION_EDIT -> intent.data
            Intent.ACTION_SEND -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
            }
            else -> null
        }
        if (uri != null) {
            viewModel.loadCustomPhoto(uri)
        }
    }
}
