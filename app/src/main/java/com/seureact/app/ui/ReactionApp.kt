package com.seureact.app.ui

import android.Manifest
import android.content.pm.ActivityInfo
import android.content.Intent
import android.content.res.Configuration
import android.content.pm.PackageManager
import android.graphics.Matrix
import android.graphics.RectF
import android.net.Uri
import android.media.MediaMetadataRetriever
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.AdsClick
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.Player
import androidx.media3.ui.PlayerView
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.common.util.UnstableApi
import androidx.work.WorkInfo
import com.seureact.app.R
import com.seureact.app.domain.model.CameraShape
import com.seureact.app.domain.model.CameraFacing
import com.seureact.app.domain.model.CameraOverlayGeometry
import com.seureact.app.domain.model.CameraTransform
import com.seureact.app.domain.model.CaptionCue
import com.seureact.app.domain.model.CaptionSettings
import com.seureact.app.domain.model.CaptionStyle
import com.seureact.app.domain.model.OutputAspect
import com.seureact.app.domain.model.OutputResolution
import com.seureact.app.domain.model.PointerMarker
import com.seureact.app.domain.model.PointerMarkerAnimation
import com.seureact.app.domain.model.PointerMarkerLayout
import com.seureact.app.domain.model.PointerStyle
import com.seureact.app.domain.model.ProjectStatus
import com.seureact.app.domain.model.ReactionProject
import com.seureact.app.domain.model.ReactionLayout
import com.seureact.app.domain.model.SourceTransform
import com.seureact.app.domain.timeline.TimelineEditor
import com.seureact.app.media.capture.CameraCaptureController
import com.seureact.app.domain.model.ReactionArtwork
import com.seureact.app.domain.model.ArtworkKind
import com.seureact.app.media.ReactionArtworkPainter
import com.seureact.app.media.PointerMarkerPainter
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ReactionApp(viewModel: MainViewModel, requestCapturePermissions: ((Boolean) -> Unit) -> Unit) {
    val state by viewModel.state.collectAsState()
    val teleprompterSettings by viewModel.teleprompterSettings.collectAsState()
    val projects by viewModel.projects.collectAsState()
    val activity = LocalActivity.current
    val requestedOrientation = when {
        state.screen == AppScreen.STUDIO && (state.isRecording || state.isFinalizing) -> {
            ActivityInfo.SCREEN_ORIENTATION_LOCKED
        }
        state.screen == AppScreen.STUDIO &&
            state.project?.let(CameraOverlayGeometry::usesLandscapeCanvas) == true -> {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        else -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }
    LaunchedEffect(activity, requestedOrientation) {
        if (activity != null && activity.requestedOrientation != requestedOrientation) {
            activity.requestedOrientation = requestedOrientation
        }
    }
    when (state.screen) {
        AppScreen.HOME -> HomeScreen(
            projects,
            state,
            viewModel::importVideos,
            viewModel::openProject,
            viewModel::openDualCamera,
        )
        AppScreen.STUDIO -> StudioScreen(
            state = state,
            viewModel = viewModel,
            teleprompterSettings = teleprompterSettings,
            onTeleprompterSettingsChange = viewModel::updateTeleprompterSettings,
            requestCapturePermissions = requestCapturePermissions,
        )
        AppScreen.DUAL_CAMERA -> DualCameraScreen(
            onBack = viewModel::backHome,
            onOpenEditor = viewModel::openDualCameraEditor,
            teleprompterSettings = teleprompterSettings,
            onTeleprompterSettingsChange = viewModel::updateTeleprompterSettings,
            requestCapturePermissions = requestCapturePermissions,
        )
        AppScreen.EDITOR -> PostEditorScreen(state, viewModel)
        AppScreen.EXPORT -> ExportScreen(state, viewModel)
    }
    state.message?.takeIf { state.screen != AppScreen.EXPORT }?.let { message ->
        AlertDialog(
            onDismissRequest = viewModel::clearMessage,
            confirmButton = { TextButton(onClick = viewModel::clearMessage) { Text("Entendi") } },
            title = { Text("Atenção") },
            text = { Text(message) },
        )
    }
}

@Composable
private fun HomeScreen(
    projects: List<ReactionProject>,
    state: MainUiState,
    onImport: (List<Uri>) -> Unit,
    onOpen: (ReactionProject) -> Unit,
    onDualCamera: () -> Unit,
) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(), onImport)
    val resumableProject = projects.firstOrNull {
        it.status == ProjectStatus.PREPARING ||
            it.status == ProjectStatus.INTERRUPTED ||
            it.status == ProjectStatus.READY_TO_EXPORT ||
            it.status == ProjectStatus.FAILED
    }
    val launchPicker = {
        picker.launch(
            PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.VideoOnly)
                .setOrderedSelection(true)
                .build(),
        )
    }
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                listOf(MaterialTheme.colorScheme.background, Color(0xFF11111A)),
            ),
        ),
    ) {
        Scaffold(containerColor = Color.Transparent) { padding ->
            LazyVerticalGrid(
                columns = GridCells.Adaptive(148.dp),
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 32.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    HomeHero(
                        importing = state.importing,
                        importProgress = state.importProgress,
                        onNewReaction = launchPicker,
                        onDualCamera = onDualCamera,
                    )
                }
                resumableProject?.let { project ->
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column {
                            Spacer(Modifier.height(10.dp))
                            SectionEyebrow("CONTINUE CRIANDO")
                            Spacer(Modifier.height(8.dp))
                            ResumeProjectCard(project = project, onClick = { onOpen(project) })
                        }
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    GallerySectionHeader(projectCount = projects.size)
                }
                if (projects.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyGallery()
                    }
                } else {
                    items(projects, key = { it.id }) { project ->
                        ProjectGalleryCard(project = project, onClick = { onOpen(project) })
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHero(
    importing: Boolean,
    importProgress: Int?,
    onNewReaction: () -> Unit,
    onDualCamera: () -> Unit,
) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(
            Brush.linearGradient(
                listOf(Color(0xFFFF5C7A), Color(0xFFB73A87), Color(0xFF5344A2)),
            ),
        ),
    ) {
        Box(
            Modifier.align(Alignment.TopEnd).offset(x = 48.dp, y = (-54).dp).size(180.dp)
                .background(Color.White.copy(alpha = 0.08f), CircleShape),
        )
        Box(
            Modifier.align(Alignment.BottomEnd).offset(x = 32.dp, y = 52.dp).size(120.dp)
                .background(Color.Black.copy(alpha = 0.08f), CircleShape),
        )
        Column(Modifier.padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = Color.White.copy(alpha = 0.16f),
                    contentColor = Color.White,
                    shape = CircleShape,
                ) {
                    Icon(Icons.Default.Videocam, null, Modifier.padding(8.dp).size(18.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    "SEUREACT",
                    color = Color.White.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(22.dp))
            Text(
                "Sua reação,\ndo seu jeito.",
                color = Color.White,
                style = MaterialTheme.typography.headlineLarge,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Escolha um ou mais vídeos para comentar em sequência.",
                color = Color.White.copy(alpha = 0.84f),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth(0.88f),
            )
            Spacer(Modifier.height(22.dp))
            Button(
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                enabled = !importing,
                onClick = onNewReaction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF35101F),
                    disabledContainerColor = Color.White.copy(alpha = 0.7f),
                    disabledContentColor = Color(0xFF35101F).copy(alpha = 0.7f),
                ),
            ) {
                if (importing) {
                    CircularProgressIndicator(Modifier.size(22.dp), color = Color(0xFF35101F), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(importProgress?.let { "Preparando sequência · $it%" } ?: "Preparando vídeos…")
                } else {
                    Icon(Icons.Default.Add, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Criar novo react")
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onDualCamera,
                enabled = !importing,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = Color.White,
                    disabledContentColor = Color.White.copy(alpha = 0.6f),
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.52f)),
            ) {
                Icon(Icons.Default.Cameraswitch, null)
                Spacer(Modifier.width(8.dp))
                Text("Gravar com DualCam")
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Headphones, null, tint = Color.White.copy(alpha = 0.78f), modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(7.dp))
                Text(
                    "Fones de ouvido evitam eco na gravação",
                    color = Color.White.copy(alpha = 0.76f),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun SectionEyebrow(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun ResumeProjectCard(project: ReactionProject, onClick: () -> Unit) {
    val accent = projectStatusAccent(project.status)
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                modifier = Modifier.size(48.dp),
                color = accent.copy(alpha = 0.16f),
                contentColor = accent,
                shape = RoundedCornerShape(16.dp),
            ) {
                Icon(projectStatusIcon(project.status), null, Modifier.padding(12.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    project.metadata.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    statusLabel(project.status),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                "Abrir projeto",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GallerySectionHeader(projectCount: Int) {
    Row(
        Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Sua galeria", style = MaterialTheme.typography.titleLarge)
            Text(
                if (projectCount == 0) "Seus reacts vão aparecer aqui" else "Projetos recentes e exportados",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (projectCount > 0) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                shape = CircleShape,
            ) {
                Text(
                    projectCount.toString(),
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun EmptyGallery() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(24.dp),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                modifier = Modifier.size(64.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = CircleShape,
            ) {
                Icon(Icons.Default.VideoLibrary, null, Modifier.padding(17.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text("Sua primeira reação começa aqui", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(5.dp))
            Text(
                "Use o botão acima para escolher um vídeo do celular.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ProjectGalleryCard(project: ReactionProject, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column {
            ProjectArtwork(project)
            Column(Modifier.padding(12.dp)) {
                Text(
                    project.metadata.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(7.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.AccessTime,
                        null,
                        Modifier.size(13.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "${formatTime(project.metadata.durationMs)}  •  ${sourceOrientationLabel(project)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProjectArtwork(project: ReactionProject) {
    val palettes = listOf(
        listOf(Color(0xFF64304C), Color(0xFF2D274E)),
        listOf(Color(0xFF1D5B57), Color(0xFF17334E)),
        listOf(Color(0xFF5B3D25), Color(0xFF3E254C)),
        listOf(Color(0xFF3D466E), Color(0xFF39263F)),
    )
    val palette = palettes[Math.floorMod(project.id.hashCode(), palettes.size)]
    val isPortrait = project.metadata.height > project.metadata.width
    Box(
        Modifier.fillMaxWidth().aspectRatio(1.35f).background(Brush.linearGradient(palette)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.align(Alignment.TopEnd).offset(x = 24.dp, y = (-22).dp).size(90.dp)
                .background(Color.White.copy(alpha = 0.06f), CircleShape),
        )
        Box(
            Modifier
                .size(width = if (isPortrait) 42.dp else 72.dp, height = if (isPortrait) 68.dp else 44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black.copy(alpha = 0.22f))
                .border(1.dp, Color.White.copy(alpha = 0.34f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(28.dp))
        }
        Box(Modifier.align(Alignment.TopStart).padding(9.dp)) {
            ProjectStatusBadge(project.status)
        }
        Surface(
            modifier = Modifier.align(Alignment.BottomEnd).padding(9.dp),
            color = Color.Black.copy(alpha = 0.52f),
            contentColor = Color.White,
            shape = CircleShape,
        ) {
            Text(
                formatTime(project.metadata.durationMs),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (project.status == ProjectStatus.EXPORTING) {
            LinearProgressIndicator(
                progress = { project.exportProgress / 100f },
                modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
                color = MaterialTheme.colorScheme.primary,
                trackColor = Color.Transparent,
            )
        }
    }
}

@Composable
private fun ProjectStatusBadge(status: ProjectStatus) {
    val accent = projectStatusAccent(status)
    Surface(
        color = Color.Black.copy(alpha = 0.42f),
        contentColor = Color.White,
        shape = CircleShape,
    ) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(projectStatusIcon(status), null, Modifier.size(12.dp), tint = accent)
            Spacer(Modifier.width(4.dp))
            Text(shortStatusLabel(status), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun projectStatusAccent(status: ProjectStatus): Color = when (status) {
    ProjectStatus.RECORDING -> MaterialTheme.colorScheme.primary
    ProjectStatus.READY_TO_EXPORT, ProjectStatus.COMPLETED -> MaterialTheme.colorScheme.secondary
    ProjectStatus.FAILED -> MaterialTheme.colorScheme.error
    else -> MaterialTheme.colorScheme.tertiary
}

private fun projectStatusIcon(status: ProjectStatus) = when (status) {
    ProjectStatus.PREPARING -> Icons.Default.Tune
    ProjectStatus.RECORDING -> Icons.Default.FiberManualRecord
    ProjectStatus.INTERRUPTED -> Icons.Default.Restore
    ProjectStatus.READY_TO_EXPORT -> Icons.Default.Movie
    ProjectStatus.EXPORTING -> Icons.Default.Refresh
    ProjectStatus.COMPLETED -> Icons.Default.CheckCircle
    ProjectStatus.FAILED -> Icons.Default.ErrorOutline
}

private fun shortStatusLabel(status: ProjectStatus) = when (status) {
    ProjectStatus.PREPARING -> "Preparando"
    ProjectStatus.RECORDING -> "Gravando"
    ProjectStatus.INTERRUPTED -> "Pausado"
    ProjectStatus.READY_TO_EXPORT -> "Pronto"
    ProjectStatus.EXPORTING -> "Exportando"
    ProjectStatus.COMPLETED -> "Concluído"
    ProjectStatus.FAILED -> "Falhou"
}

private fun sourceOrientationLabel(project: ReactionProject) = when {
    project.metadata.width > project.metadata.height -> "Horizontal"
    project.metadata.height > project.metadata.width -> "Vertical"
    else -> "Quadrado"
}

@Composable
private fun StudioScreen(
    state: MainUiState,
    viewModel: MainViewModel,
    teleprompterSettings: TeleprompterSettings,
    onTeleprompterSettingsChange: (TeleprompterSettings) -> Unit,
    requestCapturePermissions: ((Boolean) -> Unit) -> Unit,
) {
    val project = state.project ?: return
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val cameraController = remember { CameraCaptureController(context) }
    val teleprompterState = rememberTeleprompterState(teleprompterSettings, onTeleprompterSettingsChange)
    var capturePermissionsGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val window = (context as? android.app.Activity)?.window
    LaunchedEffect(Unit) {
        if (!capturePermissionsGranted) {
            requestCapturePermissions { granted -> capturePermissionsGranted = granted }
        }
    }
    DisposableEffect(cameraController) {
        onDispose { cameraController.release() }
    }
    DisposableEffect(state.isRecording) {
        if (state.isRecording) window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    DisposableEffect(owner, state.isRecording) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && state.isRecording) viewModel.interruptRecording()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(state.isRecording) {
        if (state.isRecording) teleprompterState.onRecordingStarted(teleprompterSettings)
        while (state.isRecording) {
            viewModel.tick()
            delay(100)
        }
    }
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val startRecording = {
        if (capturePermissionsGranted) {
            viewModel.startRecording(cameraController)
        } else requestCapturePermissions { granted ->
            capturePermissionsGranted = granted
            if (granted) viewModel.startRecording(cameraController)
        }
    }

    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).background(MaterialTheme.colorScheme.background)) {
            StudioHeader(state, project, isLandscape, viewModel::backHome)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            if (isLandscape) {
                Row(Modifier.fillMaxSize()) {
                    ReactionCanvas(
                        state = state,
                        project = project,
                        viewModel = viewModel,
                        cameraController = cameraController,
                        capturePermissionsGranted = capturePermissionsGranted,
                        teleprompterSettings = teleprompterSettings,
                        teleprompterState = teleprompterState,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    StudioControls(
                        state = state,
                        project = project,
                        viewModel = viewModel,
                        onStart = startRecording,
                        landscape = true,
                        teleprompterSettings = teleprompterSettings,
                        teleprompterState = teleprompterState,
                        modifier = Modifier.widthIn(min = 304.dp, max = 380.dp).fillMaxHeight(),
                    )
                }
            } else {
                ReactionCanvas(
                    state = state,
                    project = project,
                    viewModel = viewModel,
                    cameraController = cameraController,
                    capturePermissionsGranted = capturePermissionsGranted,
                    teleprompterSettings = teleprompterSettings,
                    teleprompterState = teleprompterState,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )
                StudioControls(
                    state = state,
                    project = project,
                    viewModel = viewModel,
                    onStart = startRecording,
                    landscape = false,
                    teleprompterSettings = teleprompterSettings,
                    teleprompterState = teleprompterState,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
    TeleprompterEditorDialog(
        settings = teleprompterSettings,
        state = teleprompterState,
        onSave = onTeleprompterSettingsChange,
    )
}

@Composable
private fun StudioHeader(
    state: MainUiState,
    project: ReactionProject,
    compact: Boolean,
    onBack: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
        Row(
            Modifier.fillMaxWidth()
                .heightIn(min = if (compact) 56.dp else 64.dp)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                enabled = !state.isRecording && !state.isFinalizing,
                onClick = onBack,
            ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") }
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        state.isRecording -> "Gravando reação"
                        state.isDiscarding -> "Descartando gravação"
                        state.isFinalizing -> "Finalizando gravação"
                        else -> "Preparar reação"
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    project.metadata.displayName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (state.isRecording) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = CircleShape,
                ) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.FiberManualRecord, null, Modifier.size(12.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("REC", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
private fun ReactionCanvas(
    state: MainUiState,
    project: ReactionProject,
    viewModel: MainViewModel,
    cameraController: CameraCaptureController,
    capturePermissionsGranted: Boolean,
    teleprompterSettings: TeleprompterSettings,
    teleprompterState: TeleprompterState,
    modifier: Modifier = Modifier,
) {
    val outputAspectRatio = CameraOverlayGeometry.outputAspectRatio(project)
    val usesLandscapeCanvas = CameraOverlayGeometry.usesLandscapeCanvas(project)
    val layout = state.reactionLayout
    val cameraIsPrimary = layout == ReactionLayout.CAMERA_PRIMARY
    BoxWithConstraints(
        modifier = modifier.background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        val availableAspectRatio = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else outputAspectRatio
        val canvasWidth = if (availableAspectRatio > outputAspectRatio) maxHeight * outputAspectRatio else maxWidth
        val canvasHeight = if (availableAspectRatio > outputAspectRatio) maxHeight else maxWidth / outputAspectRatio
        Box(
            Modifier.size(canvasWidth, canvasHeight).clipToBounds().background(Color.Black),
        ) {
            val pipSize = CameraOverlayGeometry.normalizedSize(
                project.cameraTransform,
                project.cameraShape,
                outputAspectRatio,
            )
            val pipWidth = canvasWidth * pipSize.width
            val pipHeight = canvasHeight * pipSize.height
            val pipShape = cameraClipShape(project.cameraShape)
            val pipModifier = Modifier
                .offset(
                    x = canvasWidth * project.cameraTransform.centerX - pipWidth / 2,
                    y = canvasHeight * project.cameraTransform.centerY - pipHeight / 2,
                )
                .size(pipWidth, pipHeight)
                .clip(pipShape)
            Box(Modifier.sourcePane(layout, pipModifier).background(Color.Black)) {
                SourcePlayerPreview(viewModel.player, layout, state.sourceTransform)
                if (state.isRecording) {
                    SourceInteractionLayer(
                        transform = if (layout == ReactionLayout.SOURCE_PRIMARY) state.sourceTransform else SourceTransform(),
                        marker = state.activePointer,
                        markerAnimationId = state.activePointerAnimationId,
                        onTransform = { if (layout == ReactionLayout.SOURCE_PRIMARY) viewModel.changeSourceTransform(it) },
                        onTap = viewModel::placePointer,
                    )
                }
            }
            CameraOverlay(
                transform = project.cameraTransform,
                shape = project.cameraShape,
                controller = cameraController,
                project = project,
                capturePermissionsGranted = capturePermissionsGranted,
                onTransform = viewModel::changeTransform,
                onFacingResolved = viewModel::setCameraFacing,
                fullscreen = cameraIsPrimary || layout.topCameraFraction != null,
                modifier = Modifier.cameraPane(layout),
            )
            if (state.isRecording) {
                ReactionLayoutSwitchButton(
                    layout = state.reactionLayout,
                    showLabel = canvasWidth >= 240.dp,
                    onSelect = viewModel::selectReactionLayout,
                    modifier = Modifier.align(Alignment.BottomStart).padding(12.dp).zIndex(4f),
                )
                TeleprompterButton(
                    settings = teleprompterSettings,
                    state = teleprompterState,
                    enabled = !state.isFinalizing,
                    showLabel = false,
                    darkChrome = true,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp).zIndex(4f),
                )
                Text(
                    formatTime(state.elapsedNanos / 1_000_000L),
                    modifier = Modifier.align(Alignment.TopCenter).padding(12.dp).zIndex(4f).background(
                        Color.Black.copy(alpha = 0.62f), RoundedCornerShape(8.dp),
                    ).padding(horizontal = 12.dp, vertical = 6.dp),
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                )
            }
        }
        TeleprompterOverlay(
            settings = teleprompterSettings,
            state = teleprompterState,
            compact = usesLandscapeCanvas,
            modifier = Modifier.align(Alignment.TopCenter)
                .padding(start = 12.dp, top = 56.dp, end = 12.dp)
                .zIndex(5f),
        )
    }
}

private fun Modifier.sourcePane(layout: ReactionLayout, pip: Modifier): Modifier {
    val fraction = layout.topCameraFraction
    return when {
        fraction != null -> fillMaxSize().wrapContentHeight(Alignment.Bottom).fillMaxHeight(1f - fraction).clipToBounds()
        layout == ReactionLayout.CAMERA_PRIMARY -> then(pip).zIndex(2f)
        else -> fillMaxSize()
    }
}

private fun Modifier.cameraPane(layout: ReactionLayout, pip: Modifier = Modifier.fillMaxSize()): Modifier {
    val fraction = layout.topCameraFraction
    return when {
        fraction != null -> fillMaxWidth().fillMaxHeight(fraction).clipToBounds()
        layout == ReactionLayout.CAMERA_PRIMARY -> fillMaxSize()
        else -> then(pip).zIndex(2f)
    }
}

@Composable
@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
private fun SourcePlayerPreview(player: Player, layout: ReactionLayout, transform: SourceTransform) {
    val sourceIsPrimary = layout == ReactionLayout.SOURCE_PRIMARY
    AndroidView(
        modifier = Modifier.fillMaxSize().graphicsLayer {
            scaleX = if (sourceIsPrimary) transform.scale else 1f
            scaleY = scaleX
            transformOrigin = if (sourceIsPrimary) TransformOrigin(transform.focusX, transform.focusY) else TransformOrigin.Center
        },
        factory = {
            texturePlayerView(it).apply {
                useController = false
                setShutterBackgroundColor(android.graphics.Color.BLACK)
            }
        },
        update = {
            it.player = player
            it.resizeMode = if (sourceIsPrimary) AspectRatioFrameLayout.RESIZE_MODE_FIT else AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        },
    )
}

@Composable
internal fun ArtworkPreview(artwork: List<ReactionArtwork>, onChange: (List<ReactionArtwork>) -> Unit) {
    if (artwork.isEmpty()) return
    val painter = remember { ReactionArtworkPainter() }
    val current by rememberUpdatedState(artwork)
    val save by rememberUpdatedState(onChange)
    val bounds = remember { mutableMapOf<String, RectF>() }
    val view = LocalView.current
    var moving by remember { mutableStateOf<ReactionArtwork?>(null) }
    Canvas(Modifier.fillMaxSize().zIndex(3f).pointerInput(view) {
        awaitEachGesture {
            val down = awaitFirstDown()
            val item = current.lastOrNull {
                bounds[it.id]?.containsArtworkTouch(down.position, it.rotationDegrees) == true
            } ?: return@awaitEachGesture
            val rect = bounds.getValue(item.id)
            val startX = rect.centerX()
            val startY = rect.centerY()
            val isTitle = item.kind == ArtworkKind.TITLE
            val touchSlop = viewConfiguration.touchSlop
            var pan = Offset.Zero
            var scale = item.scale
            var rotation = 0f
            down.consume()
            try {
                do {
                    val event = awaitPointerEvent()
                    if (event.changes.any { it.isConsumed }) return@awaitEachGesture
                    pan += event.calculatePan()
                    if (isTitle) {
                        scale = (scale * event.calculateZoom()).coerceIn(ReactionArtwork.MIN_SCALE, ReactionArtwork.MAX_SCALE)
                        rotation += event.calculateRotation()
                    }
                    if (moving == null) {
                        val radius = event.calculateCentroidSize(useCurrent = false)
                        val zoomMotion = abs(1f - scale / item.scale) * radius
                        val rotationMotion = abs(Math.toRadians(rotation.toDouble())) * radius
                        if (pan.getDistance() <= touchSlop && zoomMotion <= touchSlop && rotationMotion <= touchSlop) continue
                    }
                    moving = item.copy(
                        centerX = ((startX + pan.x) / size.width).coerceIn(0f, 1f),
                        centerY = ((startY + pan.y) / size.height).coerceIn(0f, 1f),
                        scale = scale,
                        rotationDegrees = (item.rotationDegrees + rotation) % 360f,
                    )
                    event.changes.forEach { if (it.position != it.previousPosition) it.consume() }
                } while (event.changes.any { it.pressed })

                val moved = moving ?: return@awaitEachGesture
                save(current.map { latest ->
                    if (latest.id == moved.id) {
                        latest.copy(
                            centerX = moved.centerX,
                            centerY = moved.centerY,
                            scale = moved.scale,
                            rotationDegrees = moved.rotationDegrees,
                        )
                    } else {
                        latest
                    }
                })
                if (isTitle) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            } finally {
                moving = null
            }
        }
    }) {
        val moved = moving
        val displayed = if (moved == null) artwork else artwork.map { if (it.id == moved.id) moved else it }
        bounds.clear()
        painter.draw(drawContext.canvas.nativeCanvas, displayed, size.width, size.height, bounds)
    }
}

private fun RectF.containsArtworkTouch(position: Offset, rotationDegrees: Float): Boolean {
    if (rotationDegrees == 0f) return contains(position.x, position.y)
    val point = floatArrayOf(position.x, position.y)
    Matrix().apply { setRotate(-rotationDegrees, centerX(), centerY()) }.mapPoints(point)
    return contains(point[0], point[1])
}

private fun texturePlayerView(context: android.content.Context): PlayerView {
    val parent = android.widget.FrameLayout(context)
    return LayoutInflater.from(context).inflate(R.layout.view_texture_player, parent, false) as PlayerView
}

private fun cameraClipShape(shape: CameraShape): Shape = when (shape) {
    CameraShape.CIRCLE -> CircleShape
    CameraShape.SQUARE -> RoundedCornerShape(0.dp)
    CameraShape.ROUNDED_RECTANGLE -> RoundedCornerShape(24.dp)
}

@Composable
private fun ReactionLayoutSwitchButton(
    layout: ReactionLayout,
    showLabel: Boolean,
    onSelect: (ReactionLayout) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val (next, action) = when (layout) {
        ReactionLayout.SOURCE_PRIMARY -> ReactionLayout.CAMERA_PRIMARY to "Ampliar câmera"
        ReactionLayout.CAMERA_PRIMARY -> ReactionLayout.SOURCE_PRIMARY to "Ampliar vídeo"
        ReactionLayout.CAMERA_TOP_HALF -> ReactionLayout.CAMERA_TOP_THIRD to "Reduzir câmera"
        ReactionLayout.CAMERA_TOP_THIRD -> ReactionLayout.CAMERA_TOP_HALF to "Ampliar câmera"
    }
    Button(
        onClick = {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            onSelect(next)
        },
        modifier = modifier.heightIn(min = 52.dp).semantics { stateDescription = layout.displayName },
        colors = ButtonDefaults.filledTonalButtonColors(),
        contentPadding = PaddingValues(horizontal = 14.dp),
    ) {
        Icon(Icons.Default.SwapHoriz, contentDescription = if (showLabel) null else action)
        if (showLabel) {
            Spacer(Modifier.width(6.dp))
            Text(action)
        }
    }
}

@Composable
private fun StudioControls(
    state: MainUiState,
    project: ReactionProject,
    viewModel: MainViewModel,
    onStart: () -> Unit,
    landscape: Boolean,
    teleprompterSettings: TeleprompterSettings,
    teleprompterState: TeleprompterState,
    modifier: Modifier = Modifier,
) {
    when {
        state.isRecording -> RecordingControls(state, project, viewModel, modifier, landscape)
        state.isFinalizing -> FinalizingControls(
            state,
            if (landscape) modifier else modifier.height(90.dp),
        )
        else -> PreparationControls(
            project = project,
            viewModel = viewModel,
            onStart = onStart,
            teleprompterSettings = teleprompterSettings,
            teleprompterState = teleprompterState,
            modifier = if (landscape) modifier else modifier.height(320.dp),
            landscape = landscape,
        )
    }
}

@Composable
private fun FinalizingControls(state: MainUiState, modifier: Modifier = Modifier) {
    Row(
        modifier.padding(20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(Modifier.size(28.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            if (state.isDiscarding) "Descartando gravação…" else "Finalizando câmera e microfone…",
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SourceInteractionLayer(
    transform: SourceTransform,
    marker: PointerMarker?,
    markerAnimationId: Long,
    onTransform: (SourceTransform) -> Unit,
    onTap: (Float, Float) -> Unit,
) {
    val density = LocalDensity.current
    var width by remember { mutableIntStateOf(1) }
    var height by remember { mutableIntStateOf(1) }
    Box(
        Modifier.fillMaxSize()
            .onSizeChanged { width = it.width; height = it.height }
            .pointerInput(transform) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    onTransform(
                        transform.copy(
                            scale = transform.scale * zoom,
                            focusX = centroid.x / width - pan.x / width,
                            focusY = centroid.y / height - pan.y / height,
                        ),
                    )
                }
            }
            .pointerInput(transform) {
                detectTapGestures { position ->
                    val screenX = position.x / width
                    val screenY = position.y / height
                    onTap(
                        transform.focusX + (screenX - transform.focusX) / transform.scale,
                        transform.focusY + (screenY - transform.focusY) / transform.scale,
                    )
                }
            },
    ) {
        marker?.let {
            val screenX = transform.focusX + (it.x - transform.focusX) * transform.scale
            val screenY = transform.focusY + (it.y - transform.focusY) * transform.scale
            val screenMarker = it.copy(x = screenX, y = screenY)
            val markerSizePx = with(density) { 84.dp.toPx() }
            val placement = PointerMarkerLayout.place(screenMarker, width.toFloat(), height.toFloat(), markerSizePx)
            PointerMarkerEffect(
                marker = screenMarker,
                placement = placement,
                animationId = markerAnimationId,
            )
        }
    }
}

@Composable
private fun PointerMarkerEffect(
    marker: PointerMarker,
    placement: com.seureact.app.domain.model.PointerDrawablePlacement,
    animationId: Long,
) {
    val progress = remember(animationId) { Animatable(0f) }
    val painter = remember { PointerMarkerPainter() }
    val sizePx = placement.right - placement.left
    val target = Offset(
        x = placement.left + sizePx * placement.pivotFractionX,
        y = placement.top + sizePx * placement.pivotFractionY,
    )
    LaunchedEffect(animationId) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(PointerMarkerAnimation.DURATION_MS.toInt(), easing = LinearEasing),
        )
    }
    Canvas(Modifier.fillMaxSize()) {
        val frame = PointerMarkerAnimation.frame(
            marker.style,
            (progress.value * PointerMarkerAnimation.DURATION_MS).roundToLong(),
        )
        drawContext.canvas.nativeCanvas.let { canvas ->
            painter.draw(
                canvas = canvas,
                style = marker.style,
                targetX = target.x,
                targetY = target.y,
                size = sizePx,
                frame = frame,
                directionX = placement.scaleX,
                directionY = if (marker.y > 0.62f) -1f else placement.scaleY,
            )
        }
    }
}

@Composable
private fun CameraOverlay(
    transform: CameraTransform,
    shape: CameraShape,
    controller: CameraCaptureController,
    project: ReactionProject,
    capturePermissionsGranted: Boolean,
    onTransform: (CameraTransform) -> Unit,
    onFacingResolved: (CameraFacing) -> Unit,
    fullscreen: Boolean,
    modifier: Modifier = Modifier,
) {
    val owner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    var parentWidth by remember { mutableIntStateOf(1) }
    var parentHeight by remember { mutableIntStateOf(1) }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    LaunchedEffect(previewView, project.cameraFacing, capturePermissionsGranted) {
        if (capturePermissionsGranted) {
            previewView?.let {
                val resolvedFacing = controller.bind(owner, it, project.cameraFacing)
                if (resolvedFacing != project.cameraFacing) onFacingResolved(resolvedFacing)
            }
        }
    }
    Box(modifier.fillMaxSize().onSizeChanged { parentWidth = it.width; parentHeight = it.height }) {
        val previewSize = CameraOverlayGeometry.normalizedSize(
            transform,
            shape,
            parentWidth.toFloat() / parentHeight.coerceAtLeast(1),
        )
        val width = parentWidth * previewSize.width
        val height = parentHeight * previewSize.height
        val widthDp = with(density) { width.toDp() }
        val heightDp = with(density) { height.toDp() }
        val clipShape = cameraClipShape(shape)
        val previewModifier = if (fullscreen) {
            Modifier.fillMaxSize()
        } else {
            Modifier
                .offset {
                    IntOffset(
                        (parentWidth * transform.centerX - width / 2).roundToInt(),
                        (parentHeight * transform.centerY - height / 2).roundToInt(),
                    )
                }
                .size(widthDp, heightDp)
                .clip(clipShape)
                .pointerInput(transform) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        onTransform(transform.copy(
                            centerX = transform.centerX + pan.x / parentWidth,
                            centerY = transform.centerY + pan.y / parentHeight,
                            width = transform.width * zoom,
                            height = transform.height * zoom,
                        ))
                    }
                }
        }
        AndroidView(
            modifier = previewModifier,
            factory = { context ->
                PreviewView(context).also { view ->
                    view.implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    view.scaleType = PreviewView.ScaleType.FILL_CENTER
                    previewView = view
                }
            },
        )
        if (!capturePermissionsGranted) {
            Text(
                "Permita câmera e microfone para exibir a câmera frontal.",
                modifier = Modifier.align(Alignment.Center).padding(12.dp),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PreparationControls(
    project: ReactionProject,
    viewModel: MainViewModel,
    onStart: () -> Unit,
    teleprompterSettings: TeleprompterSettings,
    teleprompterState: TeleprompterState,
    modifier: Modifier = Modifier,
    landscape: Boolean = false,
) {
    val panelShape = if (landscape) {
        RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)
    } else {
        RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    }
    LazyColumn(
        modifier = modifier.clip(panelShape).background(MaterialTheme.colorScheme.surfaceContainerLow),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Monte seu enquadramento", style = MaterialTheme.typography.titleMedium)
                    Text(
                        when (project.initialLayout) {
                            ReactionLayout.CAMERA_TOP_HALF -> "A câmera fica na metade de cima e o vídeo na metade de baixo."
                            ReactionLayout.CAMERA_TOP_THIRD -> "A câmera fica no terço superior e o vídeo ocupa o restante."
                            ReactionLayout.CAMERA_PRIMARY -> "A câmera preenche o quadro e o vídeo aparece na janela."
                            ReactionLayout.SOURCE_PRIMARY -> "Arraste ou redimensione a câmera sobre o vídeo."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = CircleShape,
                ) {
                    Icon(Icons.Default.Videocam, null, Modifier.padding(9.dp).size(18.dp))
                }
            }
        }
        item { ReactionLayoutControls(project.initialLayout, viewModel::selectReactionLayout) }
        if (project.initialLayout.topCameraFraction == null) {
            item { ChoiceRow("Formato da janela", CameraShape.entries, project.cameraShape, ::cameraShapeLabel) { viewModel.updateSetup(shape = it) } }
        }
        item {
            OutlinedButton(
                onClick = {
                    viewModel.setCameraFacing(if (project.cameraFacing == CameraFacing.FRONT) CameraFacing.BACK else CameraFacing.FRONT)
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.Videocam, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (project.cameraFacing == CameraFacing.FRONT) "Trocar para câmera traseira" else "Trocar para câmera frontal")
            }
        }
        item { ChoiceRow("Proporção", OutputAspect.entries, project.outputAspect, { aspectLabel(it) }) { viewModel.updateSetup(aspect = it) } }
        item { ChoiceRow("Qualidade", OutputResolution.entries, project.outputResolution, { if (it == OutputResolution.HD_720) "720p" else "1080p" }) { viewModel.updateSetup(resolution = it) } }
        item {
            TeleprompterButton(
                settings = teleprompterSettings,
                state = teleprompterState,
                enabled = true,
                showLabel = true,
                darkChrome = false,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                shape = RoundedCornerShape(18.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.ClosedCaption, null, Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Legendas automáticas", style = MaterialTheme.typography.labelLarge)
                        Text(
                            "Gerar, revisar e gravar no MP4",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = project.captionSettings.enabled,
                        onCheckedChange = {
                            viewModel.updateCaptionSettings(project.captionSettings.copy(enabled = it))
                        },
                    )
                }
            }
        }
        if (project.captionSettings.enabled) {
            item {
                ChoiceRow(
                    "Estilo da legenda",
                    CaptionStyle.entries,
                    project.captionSettings.style,
                    ::captionStyleLabel,
                ) { style -> viewModel.updateCaptionSettings(project.captionSettings.copy(style = style)) }
            }
            item {
                ChoiceRow(
                    "Cor principal",
                    CaptionColorOption.entries,
                    CaptionColorOption.closest(project.captionSettings.textColorArgb),
                    CaptionColorOption::label,
                ) { color -> viewModel.updateCaptionSettings(project.captionSettings.copy(textColorArgb = color.argb)) }
            }
            item {
                ChoiceRow(
                    "Cor de destaque",
                    CaptionColorOption.entries,
                    CaptionColorOption.closest(project.captionSettings.accentColorArgb),
                    CaptionColorOption::label,
                ) { color -> viewModel.updateCaptionSettings(project.captionSettings.copy(accentColorArgb = color.argb)) }
            }
        }
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(18.dp),
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text("Volume do vídeo ${percent(project.sourceVolume)}", style = MaterialTheme.typography.labelLarge)
                    Slider(project.sourceVolume, { viewModel.updateSetup(sourceVolume = it) }, valueRange = 0f..1f)
                    Text("Volume do microfone ${percent(project.microphoneVolume)}", style = MaterialTheme.typography.labelLarge)
                    Slider(project.microphoneVolume, { viewModel.updateSetup(microphoneVolume = it) }, valueRange = 0f..1.5f)
                }
            }
        }
        item {
            Button(onClick = onStart, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Icon(Icons.Default.Mic, null)
                Spacer(Modifier.width(8.dp))
                Text("Começar a gravar")
            }
        }
    }
}

@Composable
private fun <T> ChoiceRow(title: String, values: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Column {
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(3.dp))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            values.forEach { value -> FilterChip(selected == value, { onSelect(value) }, { Text(label(value)) }) }
        }
    }
}

@Composable
private fun RecordingControls(
    state: MainUiState,
    project: ReactionProject,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
    landscape: Boolean = false,
) {
    var confirmDiscard by remember { mutableStateOf(false) }
    var toolsExpanded by remember { mutableStateOf(false) }
    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text("Descartar esta gravação?") },
            text = { Text("A câmera, o áudio e os eventos desta sessão serão apagados. Nenhum vídeo será exportado.") },
            dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text("Continuar gravando") } },
            confirmButton = {
                TextButton(onClick = {
                    confirmDiscard = false
                    viewModel.discardRecording()
                }) { Text("Descartar", color = MaterialTheme.colorScheme.error) }
            },
        )
    }
    val panelShape = if (landscape) {
        RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp)
    } else {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    }
    Column(
        modifier.then(
            if (landscape || !toolsExpanded) Modifier else Modifier.heightIn(max = LocalConfiguration.current.screenHeightDp.dp * 0.48f),
        ).verticalScroll(rememberScrollState()).background(
            MaterialTheme.colorScheme.surfaceContainer,
            panelShape,
        ).navigationBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Vídeo", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "${formatTime(state.sourcePositionMs)} / ${formatTime(project.metadata.durationMs)}",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            TextButton(onClick = { toolsExpanded = !toolsExpanded }) {
                Icon(Icons.Default.Tune, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (toolsExpanded) "Fechar ferramentas" else "Destaques e ajustes")
            }
        }
        Slider(
            value = state.sourcePositionMs.toFloat().coerceIn(0f, project.metadata.durationMs.toFloat()),
            onValueChange = { viewModel.seekTo(it.toLong()) },
            valueRange = 0f..project.metadata.durationMs.toFloat().coerceAtLeast(1f),
            modifier = Modifier.fillMaxWidth().height(32.dp),
        )
        Row(Modifier.fillMaxWidth().height(56.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { viewModel.seekTo(state.sourcePositionMs - 5_000) }) {
                Icon(Icons.Default.FastRewind, "Voltar 5 segundos")
            }
            IconButton(onClick = viewModel::togglePlayback, modifier = Modifier.size(52.dp).background(MaterialTheme.colorScheme.primary, CircleShape)) {
                Icon(if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, "Play ou pause")
            }
            IconButton(onClick = { viewModel.seekTo(state.sourcePositionMs + 5_000) }) {
                Icon(Icons.Default.FastForward, "Avançar 5 segundos")
            }
            IconButton(onClick = viewModel::toggleMute) {
                Icon(
                    if (state.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    "Áudio original",
                )
            }
        }
        if (toolsExpanded) {
            Column(
                Modifier.fillMaxWidth().background(
                    MaterialTheme.colorScheme.surfaceContainerHigh,
                    RoundedCornerShape(16.dp),
                ).padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                OutlinedButton(
                    onClick = viewModel::switchCamera,
                    enabled = !state.isSwitchingCamera,
                ) {
                    Icon(Icons.Default.Cameraswitch, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(when {
                        state.isSwitchingCamera -> "Trocando câmera…"
                        project.cameraFacing == CameraFacing.FRONT -> "Usar câmera traseira"
                        else -> "Usar câmera frontal"
                    })
                }
                ReactionLayoutControls(state.reactionLayout, viewModel::selectReactionLayout)
                if (state.reactionLayout == ReactionLayout.SOURCE_PRIMARY) {
                    Text("Marcador ao tocar no vídeo", style = MaterialTheme.typography.labelLarge)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PointerStyle.entries.forEach { style ->
                            FilterChip(
                                selected = state.pointerStyle == style,
                                onClick = { viewModel.setPointerStyle(style) },
                                label = { Text(pointerStyleLabel(style)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = when (style) {
                                            PointerStyle.FINGER -> Icons.Default.TouchApp
                                            PointerStyle.ARROW -> Icons.Default.NorthEast
                                            PointerStyle.MOUSE -> Icons.Default.AdsClick
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                },
                            )
                        }
                    }
                    Row(Modifier.height(42.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ZoomOutMap, "Zoom", Modifier.size(18.dp))
                        Slider(
                            value = state.sourceTransform.scale,
                            onValueChange = { viewModel.changeSourceTransform(state.sourceTransform.copy(scale = it)) },
                            valueRange = 1f..4f,
                            modifier = Modifier.weight(1f),
                        )
                        Text(String.format(java.util.Locale.getDefault(), "%.1fx", state.sourceTransform.scale))
                        TextButton(enabled = state.sourceTransform.scale > 1f, onClick = viewModel::resetSourceZoom) {
                            Text("Resetar")
                        }
                    }
                }
                Row(Modifier.height(42.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (state.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        "Volume do vídeo",
                        Modifier.size(18.dp),
                    )
                    Slider(
                        value = project.sourceVolume,
                        onValueChange = { viewModel.updateSetup(sourceVolume = it) },
                        valueRange = 0f..1f,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = { confirmDiscard = true },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Icon(Icons.Default.DeleteOutline, null)
                Spacer(Modifier.width(6.dp))
                Text("Descartar")
            }
            Button(
                onClick = viewModel::finishRecording,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Icon(Icons.Default.Stop, null)
                Spacer(Modifier.width(6.dp))
                Text("Finalizar")
            }
        }
    }
}

private fun pointerStyleLabel(style: PointerStyle) = when (style) {
    PointerStyle.FINGER -> "Toque"
    PointerStyle.ARROW -> "Seta"
    PointerStyle.MOUSE -> "Clique"
}

private fun cameraShapeLabel(shape: CameraShape) = when (shape) {
    CameraShape.CIRCLE -> "Círculo"
    CameraShape.SQUARE -> "Quadrado"
    CameraShape.ROUNDED_RECTANGLE -> "Arredondado"
}

private fun captionStyleLabel(style: CaptionStyle) = when (style) {
    CaptionStyle.CLEAN -> "Clean"
    CaptionStyle.BOXED -> "Caixa"
    CaptionStyle.KARAOKE -> "Karaokê"
    CaptionStyle.IMPACT -> "Impacto"
    CaptionStyle.MINIMAL -> "Minimal"
}

private enum class CaptionColorOption(val label: String, val argb: Int) {
    BLACK("Preto", 0xFF111111.toInt()),
    WHITE("Branco", 0xFFFFFFFF.toInt()),
    YELLOW("Amarelo", 0xFFFFD54F.toInt()),
    GREEN("Verde", 0xFF4ADE80.toInt()),
    BLUE("Azul", 0xFF60A5FA.toInt()),
    PINK("Rosa", 0xFFF472B6.toInt());

    companion object {
        fun closest(argb: Int) = entries.minBy { colorDistance(it.argb, argb) }

        private fun colorDistance(first: Int, second: Int): Long {
            val red = android.graphics.Color.red(first) - android.graphics.Color.red(second)
            val green = android.graphics.Color.green(first) - android.graphics.Color.green(second)
            val blue = android.graphics.Color.blue(first) - android.graphics.Color.blue(second)
            return (red * red + green * green + blue * blue).toLong()
        }
    }
}

private enum class EditorPanel(val label: String) { TIMELINE("Cortes"), CAPTIONS("Legendas"), ARTWORK("Títulos e adesivos") }

@Composable
private fun PostEditorScreen(state: MainUiState, viewModel: MainViewModel) {
    val project = state.project ?: return
    var panel by rememberSaveable(project.id) { mutableStateOf(EditorPanel.TIMELINE) }
    LaunchedEffect(state.isEditorPlaying) {
        while (state.isEditorPlaying) {
            viewModel.tickEditor()
            delay(100)
        }
    }
    Scaffold(
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().heightIn(min = 64.dp).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = viewModel::backHome) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Salvar e voltar")
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Pós-edição", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${formatTime(state.editorDurationMs)} • ${state.editClips.size} ${if (state.editClips.size == 1) "trecho" else "trechos"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        shape = CircleShape,
                    ) {
                        Text("RASCUNHO", Modifier.padding(horizontal = 10.dp, vertical = 6.dp), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 6.dp) {
                Button(
                    onClick = {
                        if (project.captionSettings.enabled && state.captionCues.any { it.text.isNotBlank() }) {
                            viewModel.exportWithCaptions()
                        } else {
                            viewModel.exportWithoutCaptions()
                        }
                    },
                    enabled = state.editClips.isNotEmpty() && !state.isTranscribing,
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp).heightIn(min = 52.dp),
                ) {
                    Icon(Icons.Default.Movie, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Exportar vídeo")
                }
            }
        },
    ) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
            val previewHeight = (maxHeight * 0.42f).coerceAtMost(440.dp)
            Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                EditorPreview(state, viewModel, Modifier.heightIn(max = previewHeight).padding(top = 8.dp))
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EditorPanel.entries.forEach { option ->
                        FilterChip(
                            selected = panel == option,
                            onClick = { panel = option },
                            label = { Text(option.label) },
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item { EditorTransport(state, viewModel) }
                    if (panel == EditorPanel.TIMELINE) {
                        item { EditTimeline(state, viewModel) }
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(18.dp),
                            ) {
                                Row(
                                    Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Button(
                                        onClick = viewModel::splitAtPlayhead,
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    ) {
                                        Icon(Icons.Default.ContentCut, null, Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Dividir")
                                    }
                                    OutlinedButton(
                                        onClick = viewModel::deleteSelectedClip,
                                        enabled = state.editClips.size > 1 && state.selectedClipId != null,
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, null, Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Excluir trecho")
                                    }
                                }
                            }
                        }
                        item {
                            Text(
                                "Divida no cursor e exclua apenas o trecho selecionado. Os arquivos originais permanecem intactos.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else if (panel == EditorPanel.ARTWORK) {
                        item { ArtworkControls(project.artwork, viewModel::updateArtwork) }
                    } else {
                        item { CaptionControls(state, project, viewModel) }
                        lazyItems(state.captionCues, key = CaptionCue::id) { cue ->
                            CaptionCueEditor(cue, viewModel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
private fun EditorPreview(state: MainUiState, viewModel: MainViewModel, modifier: Modifier = Modifier) {
    val project = state.project ?: return
    val located = TimelineEditor.locate(state.editClips, state.editorPositionMs * 1_000_000L)
    val originalNanos = located?.originalPositionNanos ?: 0L
    val segment = state.recordedSegments.firstOrNull { originalNanos in it.finalStartNanos until it.finalEndNanos }
        ?: state.recordedSegments.lastOrNull()
    val transform = segment?.cameraTransform ?: project.cameraTransform
    val shape = segment?.cameraShape ?: project.cameraShape
    val sourceTransform = segment?.sourceTransform ?: SourceTransform()
    val layout = segment?.reactionLayout ?: project.initialLayout
    val activeCaption = state.captionCues.firstOrNull {
        originalNanos / 1_000_000L in it.startMs until it.endMs
    }
    val outputAspectRatio = CameraOverlayGeometry.outputAspectRatio(project)
    BoxWithConstraints(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        val availableAspect = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else outputAspectRatio
        val canvasWidth = if (availableAspect > outputAspectRatio) maxHeight * outputAspectRatio else maxWidth
        val canvasHeight = if (availableAspect > outputAspectRatio) maxHeight else maxWidth / outputAspectRatio
        val normalizedSize = CameraOverlayGeometry.normalizedSize(transform, shape, outputAspectRatio)
        val pipWidth = canvasWidth * normalizedSize.width
        val pipHeight = canvasHeight * normalizedSize.height
        val pipShape = cameraClipShape(shape)
        val pipModifier = Modifier
            .offset(
                x = canvasWidth * transform.centerX - pipWidth / 2,
                y = canvasHeight * transform.centerY - pipHeight / 2,
            )
            .size(pipWidth, pipHeight)
            .clip(pipShape)
            .border(2.dp, Color.White.copy(alpha = 0.9f), pipShape)
        Box(
            Modifier.size(canvasWidth, canvasHeight).clipToBounds().background(Color.Black),
        ) {
            Box(Modifier.sourcePane(layout, pipModifier)) {
                SourcePlayerPreview(viewModel.player, layout, sourceTransform)
            }
            if (project.cameraVideoPath != null) {
                Box(Modifier.cameraPane(layout, pipModifier)) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            scaleX = if (transform.mirrored) -1f else 1f
                        },
                        factory = {
                            texturePlayerView(it).apply {
                                player = viewModel.editorCameraPlayer
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            }
                        },
                        update = {
                            it.player = viewModel.editorCameraPlayer
                            it.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        },
                    )
                }
            }
            ArtworkPreview(project.artwork, viewModel::updateArtwork)
            if (project.captionSettings.enabled && activeCaption != null) {
                EditorCaptionOverlay(
                    project.captionSettings,
                    activeCaption,
                    Modifier.zIndex(4f),
                )
            }
        }
    }
}

@Composable
private fun EditorCaptionOverlay(
    settings: CaptionSettings,
    cue: CaptionCue,
    modifier: Modifier = Modifier,
) {
    val alignment = when {
        settings.verticalPosition < 0.42f -> Alignment.TopCenter
        settings.verticalPosition < 0.68f -> Alignment.Center
        else -> Alignment.BottomCenter
    }
    Box(modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 24.dp), contentAlignment = alignment) {
        CaptionPreviewText(settings, cue.text)
    }
}

@Composable
private fun EditorTransport(state: MainUiState, viewModel: MainViewModel) {
    Column {
        Slider(
            value = state.editorPositionMs.toFloat().coerceIn(0f, state.editorDurationMs.toFloat()),
            onValueChange = { viewModel.seekEditor(it.toLong()) },
            valueRange = 0f..state.editorDurationMs.toFloat().coerceAtLeast(1f),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = viewModel::toggleEditorPlayback, modifier = Modifier.size(48.dp)) {
                Icon(
                    if (state.isEditorPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    if (state.isEditorPlaying) "Pausar preview" else "Reproduzir preview",
                )
            }
            Text(
                "${formatTimePrecise(state.editorPositionMs)} / ${formatTimePrecise(state.editorDurationMs)}",
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            )
            Spacer(Modifier.weight(1f))
            Text(
                "Preview",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EditTimeline(state: MainUiState, viewModel: MainViewModel) {
    val thumbnailPath = state.project?.cameraVideoPath ?: state.project?.localSourcePath
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Timeline", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(
                "Toque em um trecho para selecionar",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            state.editClips.forEachIndexed { index, clip ->
                val selected = clip.id == state.selectedClipId
                val durationMs = clip.durationNanos / 1_000_000L
                Surface(
                    onClick = { viewModel.selectEditClip(clip.id) },
                    modifier = Modifier.width((84L + durationMs / 250L).coerceIn(92L, 220L).toInt().dp).height(72.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = if (selected) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                ) {
                    Box(
                        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    ) {
                        if (thumbnailPath != null) {
                            TimelineThumbnail(
                                path = thumbnailPath,
                                positionUs = clip.startNanos / 1_000L,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Box(
                            Modifier.fillMaxSize().background(
                            Brush.linearGradient(
                                listOf(
                                        Color.Black.copy(alpha = 0.48f),
                                        MaterialTheme.colorScheme.primary.copy(alpha = if (selected) 0.42f else 0.12f),
                                ),
                            ),
                        ).padding(10.dp),
                        ) {
                            Text("Trecho ${index + 1}", style = MaterialTheme.typography.labelLarge, color = Color.White)
                            Text(
                                formatTimePrecise(durationMs),
                                modifier = Modifier.align(Alignment.BottomStart),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = Color.White.copy(alpha = 0.86f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineThumbnail(path: String, positionUs: Long, modifier: Modifier = Modifier) {
    val thumbnail by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, path, positionUs) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(path)
                    retriever.getScaledFrameAtTime(
                        positionUs,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                        240,
                        135,
                    )?.asImageBitmap()
                } finally {
                    retriever.release()
                }
            }.getOrNull()
        }
    }
    thumbnail?.let {
        Image(
            bitmap = it,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    }
}

@Composable
private fun CaptionControls(state: MainUiState, project: ReactionProject, viewModel: MainViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(18.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.ClosedCaption, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Legendas no vídeo", style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (state.captionCues.isEmpty()) "Gere automaticamente ou adicione manualmente" else "${state.captionCues.size} trechos de legenda",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = project.captionSettings.enabled,
                    onCheckedChange = { viewModel.updateCaptionSettings(project.captionSettings.copy(enabled = it)) },
                )
            }
        }
        CaptionStylePreview(project.captionSettings, state.captionCues.firstOrNull())
        ChoiceRow("Modelo", CaptionStyle.entries, project.captionSettings.style, ::captionStyleLabel) {
            viewModel.updateCaptionSettings(project.captionSettings.copy(style = it))
        }
        ChoiceRow(
            "Cor do texto",
            CaptionColorOption.entries,
            CaptionColorOption.closest(project.captionSettings.textColorArgb),
            CaptionColorOption::label,
        ) { viewModel.updateCaptionSettings(project.captionSettings.copy(textColorArgb = it.argb)) }
        ChoiceRow(
            "Destaque",
            CaptionColorOption.entries,
            CaptionColorOption.closest(project.captionSettings.accentColorArgb),
            CaptionColorOption::label,
        ) { viewModel.updateCaptionSettings(project.captionSettings.copy(accentColorArgb = it.argb)) }
        if (project.captionSettings.style == CaptionStyle.BOXED) {
            ChoiceRow(
                "Cor do fundo",
                CaptionColorOption.entries,
                CaptionColorOption.closest(project.captionSettings.backgroundColorArgb),
                CaptionColorOption::label,
            ) {
                val translucent = (it.argb and 0x00FFFFFF) or 0xB3000000.toInt()
                viewModel.updateCaptionSettings(project.captionSettings.copy(backgroundColorArgb = translucent))
            }
        }
        Column(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text("Tamanho ${String.format(java.util.Locale.getDefault(), "%.0f%%", project.captionSettings.textScale * 100)}")
            Slider(
                value = project.captionSettings.textScale,
                onValueChange = { viewModel.updateCaptionSettings(project.captionSettings.copy(textScale = it)) },
                valueRange = 0.75f..1.4f,
            )
            Text("Posição vertical")
            Slider(
                value = project.captionSettings.verticalPosition,
                onValueChange = { viewModel.updateCaptionSettings(project.captionSettings.copy(verticalPosition = it)) },
                valueRange = 0.22f..0.88f,
            )
        }
        if (state.isTranscribing) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(18.dp)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 3.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Criando legendas", style = MaterialTheme.typography.titleSmall)
                        Text("Você pode continuar no editor.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = viewModel::regenerateCaptions, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Default.Refresh, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (state.captionCues.isEmpty()) "Gerar" else "Gerar novamente")
                }
                OutlinedButton(onClick = viewModel::addCaptionCue, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Adicionar")
                }
            }
        }
        state.captionError?.let { error ->
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                shape = RoundedCornerShape(18.dp),
            ) {
                Text(error, Modifier.fillMaxWidth().padding(14.dp), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun CaptionCueEditor(cue: CaptionCue, viewModel: MainViewModel) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(18.dp)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = cue.text,
                onValueChange = { viewModel.updateCaptionCue(cue, it) },
                label = { Text("${formatTime(cue.startMs)} – ${formatTime(cue.endMs)}") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { viewModel.deleteCaptionCue(cue) }) {
                Icon(Icons.Default.DeleteOutline, "Excluir legenda")
            }
        }
    }
}

@Composable
private fun CaptionStylePreview(settings: CaptionSettings, cue: CaptionCue?) {
    val text = cue?.text?.takeIf(String::isNotBlank) ?: "Sua legenda aparece assim"
    val previewAlignment = when {
        settings.verticalPosition < 0.42f -> Alignment.TopCenter
        settings.verticalPosition < 0.68f -> Alignment.Center
        else -> Alignment.BottomCenter
    }
    Surface(shape = RoundedCornerShape(22.dp), color = Color(0xFF171717)) {
        Box(Modifier.fillMaxWidth().height(150.dp).padding(18.dp), contentAlignment = previewAlignment) {
            CaptionPreviewText(settings, text)
        }
    }
}

@Composable
private fun CaptionPreviewText(settings: CaptionSettings, text: String) {
    val accentColor = Color(settings.accentColorArgb)
    Text(
        text = if (settings.style == CaptionStyle.IMPACT) text.uppercase() else text,
        color = when (settings.style) {
            CaptionStyle.IMPACT -> Color.Black
            CaptionStyle.KARAOKE -> accentColor
            else -> Color(settings.textColorArgb)
        },
        fontWeight = if (settings.style == CaptionStyle.MINIMAL) FontWeight.Medium else FontWeight.ExtraBold,
        style = MaterialTheme.typography.titleLarge.copy(
            fontSize = MaterialTheme.typography.titleLarge.fontSize * settings.textScale,
        ),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        modifier = when (settings.style) {
            CaptionStyle.BOXED -> Modifier.background(
                Color(settings.backgroundColorArgb),
                RoundedCornerShape(8.dp),
            ).padding(8.dp)
            CaptionStyle.IMPACT -> Modifier.background(accentColor, RoundedCornerShape(7.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp)
            else -> Modifier
        },
        maxLines = 2,
    )
}

@Composable
private fun ExportScreen(state: MainUiState, viewModel: MainViewModel) {
    val context = LocalContext.current
    val project = state.project
    val completed = state.exportState == WorkInfo.State.SUCCEEDED || project?.status == ProjectStatus.COMPLETED
    val exporting = state.exportState == WorkInfo.State.ENQUEUED || state.exportState == WorkInfo.State.RUNNING ||
        state.exportState == WorkInfo.State.BLOCKED || project?.status == ProjectStatus.EXPORTING
    val accent = when {
        completed -> MaterialTheme.colorScheme.secondary
        exporting -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.error
    }
    val title = when {
        completed -> "Sua reação está pronta"
        exporting -> "Criando seu vídeo"
        else -> "Não foi possível exportar"
    }
    val subtitle = when {
        completed -> "O MP4 foi salvo em Filmes/SeuReact."
        exporting -> "Você pode sair desta tela enquanto finalizamos tudo."
        else -> "Nada foi perdido. Os arquivos brutos continuam salvos."
    }
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surfaceContainerLow),
            ),
        ).statusBarsPadding().navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                modifier = Modifier.size(78.dp),
                color = accent.copy(alpha = 0.14f),
                contentColor = accent,
                shape = CircleShape,
            ) {
                Icon(
                    when {
                        completed -> Icons.Default.CheckCircle
                        exporting -> Icons.Default.Refresh
                        else -> Icons.Default.ErrorOutline
                    },
                    null,
                    Modifier.padding(20.dp),
                )
            }
            Spacer(Modifier.height(22.dp))
            Text(title, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(26.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(26.dp),
                tonalElevation = 2.dp,
            ) {
                Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (exporting) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Exportando", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text(
                                "${state.exportProgress}%",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        LinearProgressIndicator(
                            progress = { state.exportProgress / 100f },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                        )
                        Spacer(Modifier.height(16.dp))
                        TextButton(onClick = viewModel::cancelExport) { Text("Cancelar exportação") }
                    } else if (completed) {
                        Button(
                            onClick = {
                                project?.outputUri?.let { uri ->
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW).setDataAndType(uri.toUri(), "video/mp4")
                                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                        ) {
                            Icon(Icons.Default.PlayArrow, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Assistir agora")
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                project?.outputUri?.let { uri ->
                                    context.startActivity(
                                        Intent.createChooser(
                                            Intent(Intent.ACTION_SEND).setType("video/mp4")
                                                .putExtra(Intent.EXTRA_STREAM, uri.toUri())
                                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
                                            "Compartilhar reação",
                                        ),
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                        ) {
                            Icon(Icons.Default.Share, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Compartilhar")
                        }
                        Spacer(Modifier.height(8.dp))
                        TextButton(
                            onClick = viewModel::editCompletedProject,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Default.ContentCut, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Editar novamente")
                        }
                    } else {
                        Text(
                            "Você pode tentar novamente sem regravar sua reação.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = viewModel::retryExport,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                        ) {
                            Icon(Icons.Default.Refresh, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Tentar novamente")
                        }
                    }
                }
            }
            state.message?.let {
                Spacer(Modifier.height(14.dp))
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.42f),
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(it, modifier = Modifier.fillMaxWidth().padding(14.dp), style = MaterialTheme.typography.bodySmall)
                }
            }
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = viewModel::backHome) { Text("Voltar para a galeria") }
        }
    }
}

private fun formatTime(milliseconds: Long): String {
    val totalSeconds = milliseconds.coerceAtLeast(0) / 1_000
    return "%02d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}

private fun formatTimePrecise(milliseconds: Long): String {
    val safe = milliseconds.coerceAtLeast(0)
    val minutes = safe / 60_000
    val seconds = safe % 60_000 / 1_000
    val tenths = safe % 1_000 / 100
    return "%02d:%02d.%d".format(minutes, seconds, tenths)
}

private fun percent(value: Float) = "${(value * 100).roundToInt()}%"
private fun aspectLabel(aspect: OutputAspect) = when (aspect) {
    OutputAspect.ORIGINAL -> "Original"
    OutputAspect.PORTRAIT_9_16 -> "9:16"
    OutputAspect.LANDSCAPE_16_9 -> "16:9"
    OutputAspect.SQUARE -> "1:1"
}
private fun statusLabel(status: ProjectStatus) = when (status) {
    ProjectStatus.PREPARING -> "Em preparação"
    ProjectStatus.RECORDING -> "Gravando"
    ProjectStatus.INTERRUPTED -> "Interrompido — recuperável"
    ProjectStatus.READY_TO_EXPORT -> "Pronto para exportar"
    ProjectStatus.EXPORTING -> "Exportando"
    ProjectStatus.COMPLETED -> "Concluído"
    ProjectStatus.FAILED -> "Falha — arquivos preservados"
}
