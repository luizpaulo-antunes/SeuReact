package com.seureact.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.core.content.edit
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.seureact.app.AppContainer
import com.seureact.app.domain.model.CameraShape
import com.seureact.app.domain.model.CameraFacing
import com.seureact.app.domain.model.CameraOverlayGeometry
import com.seureact.app.domain.model.CameraTransform
import com.seureact.app.domain.model.CaptionCue
import com.seureact.app.domain.model.CaptionSettings
import com.seureact.app.domain.model.EditClip
import com.seureact.app.domain.model.OutputAspect
import com.seureact.app.domain.model.OutputResolution
import com.seureact.app.domain.model.PointerMarkerAnimation
import com.seureact.app.domain.model.PointerMarker
import com.seureact.app.domain.model.PointerStyle
import com.seureact.app.domain.model.ProjectStatus
import com.seureact.app.domain.model.ReactionProject
import com.seureact.app.domain.model.ReactionArtwork
import com.seureact.app.domain.model.ReactionLayout
import com.seureact.app.domain.model.TimelineEvent
import com.seureact.app.domain.model.SourceTransform
import com.seureact.app.domain.session.RecordingFinalizationPolicy
import com.seureact.app.domain.session.RecordingCompletionIntent
import com.seureact.app.domain.timeline.ReactionPreviewSource
import com.seureact.app.domain.timeline.RenderSegment
import com.seureact.app.domain.timeline.SourceRenderMode
import com.seureact.app.domain.timeline.TimelineCompiler
import com.seureact.app.domain.timeline.TimelineEditor
import com.seureact.app.media.capture.CameraCaptureController
import com.seureact.app.media.capture.SessionClock
import com.seureact.app.worker.ExportWorker
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppScreen { HOME, STUDIO, DUAL_CAMERA, EDITOR, EXPORT }

data class MainUiState(
    val screen: AppScreen = AppScreen.HOME,
    val project: ReactionProject? = null,
    val importing: Boolean = false,
    val importProgress: Int? = null,
    val isRecording: Boolean = false,
    val isSwitchingCamera: Boolean = false,
    val isFinalizing: Boolean = false,
    val isDiscarding: Boolean = false,
    val isPlaying: Boolean = false,
    val isMuted: Boolean = false,
    val elapsedNanos: Long = 0,
    val sourcePositionMs: Long = 0,
    val message: String? = null,
    val exportProgress: Int = 0,
    val exportState: WorkInfo.State? = null,
    val sourceTransform: SourceTransform = SourceTransform(),
    val reactionLayout: ReactionLayout = ReactionLayout.SOURCE_PRIMARY,
    val pointerStyle: PointerStyle = PointerStyle.FINGER,
    val activePointer: PointerMarker? = null,
    val activePointerAnimationId: Long = 0L,
    val captionCues: List<CaptionCue> = emptyList(),
    val isTranscribing: Boolean = false,
    val captionError: String? = null,
    val recordedSegments: List<RenderSegment> = emptyList(),
    val editClips: List<EditClip> = emptyList(),
    val selectedClipId: String? = null,
    val editorPositionMs: Long = 0L,
    val editorDurationMs: Long = 0L,
    val isEditorPlaying: Boolean = false,
)

class MainViewModel(application: Application, private val container: AppContainer) : AndroidViewModel(application) {
    private val repository = container.projectRepository
    private val mutableState = MutableStateFlow(MainUiState())
    val state: StateFlow<MainUiState> = mutableState.asStateFlow()
    private val teleprompterPreferences = application.getSharedPreferences(
        TELEPROMPTER_PREFERENCES,
        Application.MODE_PRIVATE,
    )
    private val mutableTeleprompterSettings = MutableStateFlow(
        TeleprompterSettings(
            enabled = teleprompterPreferences.getBoolean(TELEPROMPTER_ENABLED, false),
            script = teleprompterPreferences.getString(TELEPROMPTER_SCRIPT, "").orEmpty(),
            speed = teleprompterPreferences.getString(TELEPROMPTER_SPEED, null)
                ?.let { stored -> runCatching { TeleprompterSpeed.valueOf(stored) }.getOrNull() }
                ?: TeleprompterSpeed.MEDIUM,
        ),
    )
    val teleprompterSettings: StateFlow<TeleprompterSettings> = mutableTeleprompterSettings.asStateFlow()
    val projects = repository.observeProjects().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val player = ExoPlayer.Builder(application).build()
    val editorCameraPlayer = ExoPlayer.Builder(application).build()
    private var clock: SessionClock? = null
    private var recordingController: CameraCaptureController? = null
    private var completionIntent = RecordingCompletionIntent.INTERRUPT
    private var activeRecordingProjectId: String? = null
    private var interruptionReason: String? = null
    private var finalizationTimeout: Job? = null
    private var pointerClearJob: Job? = null
    private var captionJob: Job? = null
    private val previewSource = ReactionPreviewSource()

    fun updateTeleprompterSettings(settings: TeleprompterSettings) {
        mutableTeleprompterSettings.value = settings
        teleprompterPreferences.edit {
            putBoolean(TELEPROMPTER_ENABLED, settings.enabled)
            putString(TELEPROMPTER_SCRIPT, settings.script)
            putString(TELEPROMPTER_SPEED, settings.speed.name)
        }
    }

    fun importVideos(uris: List<Uri>) {
        if (uris.isEmpty() || mutableState.value.importing) return
        mutableState.value = mutableState.value.copy(importing = true, importProgress = null, message = null)
        viewModelScope.launch {
            try {
                val project = container.sourceImporter.import(uris) { progress ->
                    mutableState.value = mutableState.value.copy(importProgress = progress)
                }
                repository.createProject(project)
                loadInPlayer(project)
                mutableState.value = MainUiState(screen = AppScreen.STUDIO, project = project, reactionLayout = project.initialLayout)
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                mutableState.value = mutableState.value.copy(
                    importing = false, importProgress = null,
                    message = "Não foi possível preparar os vídeos. ${error.localizedMessage.orEmpty()}",
                )
            }
        }
    }

    fun openProject(project: ReactionProject) {
        if (mutableState.value.importing) return
        val destination = when (project.status) {
            ProjectStatus.PREPARING -> AppScreen.STUDIO
            ProjectStatus.RECORDING -> AppScreen.STUDIO
            ProjectStatus.READY_TO_EXPORT, ProjectStatus.FAILED -> AppScreen.EDITOR
            ProjectStatus.INTERRUPTED -> AppScreen.STUDIO
            else -> AppScreen.EXPORT
        }
        mutableState.value = mutableState.value.copy(
            screen = destination,
            project = project,
            reactionLayout = project.initialLayout,
            exportProgress = project.exportProgress,
            message = project.lastError,
        )
        loadInPlayer(project)
        if (destination == AppScreen.EDITOR) loadEditor(project)
        if (project.status == ProjectStatus.EXPORTING) observeExport(project.id)
    }

    fun backHome() {
        if (!mutableState.value.isRecording && !mutableState.value.isFinalizing) {
            captionJob?.cancel()
            player.pause()
            editorCameraPlayer.pause()
            mutableState.value = MainUiState()
        }
    }

    fun openDualCamera() {
        player.pause()
        mutableState.value = MainUiState(screen = AppScreen.DUAL_CAMERA)
    }

    fun openDualCameraEditor(uri: Uri) {
        viewModelScope.launch {
            mutableState.value = mutableState.value.copy(importing = true, message = null)
            runCatching {
                val imported = container.sourceImporter.import(uri)
                val project = imported.copy(
                    status = ProjectStatus.READY_TO_EXPORT,
                    outputAspect = OutputAspect.ORIGINAL,
                    microphoneAudioPath = imported.localSourcePath,
                    updatedAtEpochMs = System.currentTimeMillis(),
                )
                repository.createProject(project)
                repository.appendEvent(
                    project.id,
                    TimelineEvent.SessionStarted(
                        sourcePositionMs = 0L,
                        sourcePlaying = true,
                        sourceVolume = 1f,
                        microphoneVolume = 1f,
                    ),
                )
                repository.appendEvent(
                    project.id,
                    TimelineEvent.SessionFinished(
                        finalTimeNanos = project.metadata.durationMs * 1_000_000L,
                        sourcePositionMs = project.metadata.durationMs,
                    ),
                )
                project
            }.onSuccess { project ->
                loadInPlayer(project)
                mutableState.value = MainUiState(screen = AppScreen.EDITOR, project = project)
                loadEditor(project)
            }.onFailure { error ->
                mutableState.value = MainUiState(
                    message = error.message ?: "Não foi possível abrir a gravação DualCam no editor.",
                )
            }
        }
    }

    fun updateSetup(
        shape: CameraShape? = null,
        aspect: OutputAspect? = null,
        resolution: OutputResolution? = null,
        sourceVolume: Float? = null,
        microphoneVolume: Float? = null,
    ) {
        val current = mutableState.value.project ?: return
        val configured = current.copy(
            cameraShape = shape ?: current.cameraShape,
            outputAspect = aspect ?: current.outputAspect,
            outputResolution = resolution ?: current.outputResolution,
            sourceVolume = sourceVolume ?: current.sourceVolume,
            microphoneVolume = microphoneVolume ?: current.microphoneVolume,
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        val updated = configured.copy(cameraTransform = CameraOverlayGeometry.constrain(
            configured.cameraTransform,
            configured.cameraShape,
            CameraOverlayGeometry.outputAspectRatio(configured),
        ))
        mutableState.value = mutableState.value.copy(project = updated)
        player.volume = if (mutableState.value.isMuted) 0f else updated.sourceVolume
        if (mutableState.value.isRecording && sourceVolume != null) {
            persist(TimelineEvent.SourceVolumeChanged(clock!!.elapsedNanos(), player.currentPosition, sourceVolume))
        }
        if (mutableState.value.isRecording && microphoneVolume != null) {
            persist(TimelineEvent.MicrophoneVolumeChanged(clock!!.elapsedNanos(), player.currentPosition, microphoneVolume))
        }
        viewModelScope.launch { repository.updateProject(updated) }
    }

    fun updateCaptionSettings(settings: CaptionSettings) {
        val project = mutableState.value.project ?: return
        val updated = project.copy(
            captionSettings = settings.copy(
                textScale = settings.textScale.coerceIn(0.75f, 1.4f),
                verticalPosition = settings.verticalPosition.coerceIn(0.18f, 0.9f),
            ),
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        mutableState.value = mutableState.value.copy(project = updated)
        viewModelScope.launch { repository.updateProject(updated) }
    }

    fun updateArtwork(artwork: List<ReactionArtwork>) {
        val state = mutableState.value
        val project = state.project ?: return
        val updated = project.copy(artwork = artwork, updatedAtEpochMs = System.currentTimeMillis())
        mutableState.value = state.copy(project = updated)
        viewModelScope.launch { repository.updateProject(updated) }
    }

    fun setCameraFacing(facing: CameraFacing) {
        val project = mutableState.value.project ?: return
        val updated = project.copy(
            cameraFacing = facing,
            cameraTransform = project.cameraTransform.copy(mirrored = facing == CameraFacing.FRONT),
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        mutableState.value = mutableState.value.copy(project = updated)
        viewModelScope.launch { repository.updateProject(updated) }
    }

    fun startRecording(controller: CameraCaptureController) {
        val currentProject = mutableState.value.project ?: return
        if (mutableState.value.isRecording || mutableState.value.isFinalizing || activeRecordingProjectId != null) return
        val project = currentProject.copy(
            cameraFacing = controller.activeFacing,
            cameraTransform = currentProject.cameraTransform.copy(mirrored = controller.activeFacing == CameraFacing.FRONT),
        )
        val rawFile = File(getApplication<Application>().filesDir, "projects/${project.id}/camera.mp4")
        recordingController = controller
        clock = null
        completionIntent = RecordingCompletionIntent.INTERRUPT
        activeRecordingProjectId = project.id
        interruptionReason = null
        runCatching { controller.start(
            outputFile = rawFile,
            onError = { message -> completeRecording(project.id, message) },
            onStarted = {
                viewModelScope.launch {
                    val sessionClock = SessionClock().also { it.start() }
                    clock = sessionClock
                    val updated = project.copy(
                        status = ProjectStatus.RECORDING,
                        cameraVideoPath = rawFile.absolutePath,
                        microphoneAudioPath = rawFile.absolutePath,
                        updatedAtEpochMs = System.currentTimeMillis(),
                    )
                    repository.updateProject(updated)
                    repository.appendEvent(project.id, TimelineEvent.SessionStarted(
                        sourcePositionMs = player.currentPosition,
                        sourcePlaying = true,
                        sourceVolume = updated.sourceVolume,
                        microphoneVolume = updated.microphoneVolume,
                        cameraTransform = updated.cameraTransform,
                        cameraShape = updated.cameraShape,
                        cameraFacing = updated.cameraFacing,
                        sourceTransform = mutableState.value.sourceTransform,
                        reactionLayout = updated.initialLayout,
                    ))
                    mutableState.value = mutableState.value.copy(
                        project = updated,
                        isRecording = true,
                        isSwitchingCamera = false,
                        isPlaying = true,
                        reactionLayout = updated.initialLayout,
                        activePointer = null,
                        message = null,
                    )
                    player.play()
                }
            },
            onFinalized = { completeRecording(project.id, null) },
        ) }.onFailure { error ->
            completeRecording(project.id, error.message ?: "Não foi possível iniciar a câmera.")
        }
    }

    fun switchCamera() {
        val controller = recordingController ?: return
        if (!mutableState.value.isRecording || mutableState.value.isSwitchingCamera) return
        mutableState.value = mutableState.value.copy(isSwitchingCamera = true, message = null)
        viewModelScope.launch {
            val facing = try {
                controller.switchCamera()
            } catch (error: Exception) {
                mutableState.value = mutableState.value.copy(
                    isSwitchingCamera = false,
                    message = error.message ?: "Não foi possível trocar de câmera.",
                )
                return@launch
            }
            val project = mutableState.value.project ?: return@launch
            if (!mutableState.value.isRecording || activeRecordingProjectId != project.id) {
                mutableState.value = mutableState.value.copy(isSwitchingCamera = false)
                return@launch
            }
            val sessionClock = clock
            if (sessionClock == null) {
                mutableState.value = mutableState.value.copy(isSwitchingCamera = false)
                interruptRecording("A troca de câmera não pôde ser registrada na timeline.")
                return@launch
            }
            val eventTimeNanos = sessionClock.elapsedNanos()
            val sourcePositionMs = player.currentPosition
            val updated = project.copy(
                cameraFacing = facing,
                cameraTransform = project.cameraTransform.copy(mirrored = facing == CameraFacing.FRONT),
                updatedAtEpochMs = System.currentTimeMillis(),
            )
            mutableState.value = mutableState.value.copy(
                project = updated,
                isSwitchingCamera = false,
            )
            try {
                repository.appendEvent(
                    updated.id,
                    TimelineEvent.CameraSwitched(eventTimeNanos, sourcePositionMs, facing),
                )
            } catch (_: Exception) {
                interruptRecording("A troca de câmera não pôde ser salva. O material bruto foi preservado.")
                return@launch
            }
            runCatching { repository.updateProject(updated) }
                .onFailure {
                    mutableState.value = mutableState.value.copy(
                        message = "A câmera foi trocada, mas a preferência não pôde ser salva.",
                    )
                }
        }
    }

    fun togglePlayback() {
        if (!mutableState.value.isRecording) return
        val elapsed = clock?.elapsedNanos() ?: return
        val position = player.currentPosition
        val event = if (player.isPlaying) {
            player.pause()
            TimelineEvent.SourcePause(elapsed, position)
        } else {
            player.play()
            TimelineEvent.SourcePlay(elapsed, position)
        }
        mutableState.value = mutableState.value.copy(isPlaying = player.isPlaying, sourcePositionMs = position)
        persist(event)
    }

    fun selectReactionLayout(layout: ReactionLayout) {
        val state = mutableState.value
        val project = state.project ?: return
        if (state.isFinalizing || state.reactionLayout == layout) return
        if (!state.isRecording) {
            if (activeRecordingProjectId != null) return
            val updated = project.copy(initialLayout = layout, updatedAtEpochMs = System.currentTimeMillis())
            mutableState.value = state.copy(project = updated, reactionLayout = layout)
            viewModelScope.launch { repository.updateProject(updated) }
            return
        }
        val sessionClock = clock ?: return
        val eventTimeNanos = sessionClock.elapsedNanos()
        val sourcePositionMs = player.currentPosition
        mutableState.value = state.copy(
            reactionLayout = layout,
            sourcePositionMs = sourcePositionMs,
        )
        persist(TimelineEvent.ReactionLayoutChanged(eventTimeNanos, sourcePositionMs, layout))
    }

    fun seekTo(positionMs: Long) {
        val project = mutableState.value.project ?: return
        val target = positionMs.coerceIn(0, project.metadata.durationMs)
        player.seekTo(target)
        mutableState.value = mutableState.value.copy(sourcePositionMs = target)
        if (mutableState.value.isRecording) persist(TimelineEvent.SourceSeek(clock!!.elapsedNanos(), target))
    }

    fun toggleMute() {
        val muted = !mutableState.value.isMuted
        player.volume = if (muted) 0f else (mutableState.value.project?.sourceVolume ?: 1f)
        mutableState.value = mutableState.value.copy(isMuted = muted)
        if (mutableState.value.isRecording) {
            persist(TimelineEvent.SourceMuted(clock!!.elapsedNanos(), player.currentPosition, muted))
        }
    }

    fun changeTransform(transform: CameraTransform) {
        val project = mutableState.value.project ?: return
        val constrained = CameraOverlayGeometry.constrain(
            transform,
            project.cameraShape,
            CameraOverlayGeometry.outputAspectRatio(project),
        )
        val updated = project.copy(cameraTransform = constrained)
        mutableState.value = mutableState.value.copy(project = updated)
        if (mutableState.value.isRecording) {
            persist(TimelineEvent.CameraTransformChanged(clock!!.elapsedNanos(), player.currentPosition, constrained))
        } else {
            viewModelScope.launch { repository.updateProject(updated) }
        }
    }

    fun changeSourceTransform(transform: SourceTransform) {
        if (!mutableState.value.isRecording) return
        val constrained = transform.copy(
            scale = transform.scale.coerceIn(1f, 4f),
            focusX = transform.focusX.coerceIn(0f, 1f),
            focusY = transform.focusY.coerceIn(0f, 1f),
        )
        mutableState.value = mutableState.value.copy(sourceTransform = constrained)
        persist(TimelineEvent.SourceTransformChanged(clock!!.elapsedNanos(), player.currentPosition, constrained))
    }

    fun resetSourceZoom() = changeSourceTransform(SourceTransform())

    fun setPointerStyle(style: PointerStyle) {
        mutableState.value = mutableState.value.copy(pointerStyle = style)
    }

    fun placePointer(x: Float, y: Float) {
        if (!mutableState.value.isRecording) return
        val marker = PointerMarker(x.coerceIn(0.1f, 0.9f), y.coerceIn(0.08f, 0.82f), mutableState.value.pointerStyle)
        mutableState.value = mutableState.value.copy(
            activePointer = marker,
            activePointerAnimationId = mutableState.value.activePointerAnimationId + 1L,
        )
        persist(TimelineEvent.PointerPlaced(clock!!.elapsedNanos(), player.currentPosition, marker))
        pointerClearJob?.cancel()
        pointerClearJob = viewModelScope.launch {
            delay(PointerMarkerAnimation.DURATION_MS)
            if (mutableState.value.isRecording) {
                persist(TimelineEvent.PointerCleared(clock!!.elapsedNanos(), player.currentPosition))
                mutableState.value = mutableState.value.copy(activePointer = null)
            }
        }
    }

    fun tick() {
        val currentClock = clock ?: return
        val previousWasPlaying = mutableState.value.isPlaying
        if (previousWasPlaying && player.playbackState == Player.STATE_ENDED) {
            persist(TimelineEvent.SourcePause(currentClock.elapsedNanos(), player.currentPosition))
        }
        mutableState.value = mutableState.value.copy(
            elapsedNanos = currentClock.elapsedNanos(),
            sourcePositionMs = player.currentPosition,
            isPlaying = player.isPlaying,
        )
    }

    fun finishRecording() {
        if (!mutableState.value.isRecording) return
        player.pause()
        pointerClearJob?.cancel()
        completionIntent = RecordingCompletionIntent.EXPORT
        interruptionReason = null
        mutableState.value = mutableState.value.copy(
            isRecording = false,
            isSwitchingCamera = false,
            isFinalizing = true,
            isDiscarding = false,
            isPlaying = false,
            message = null,
        )
        recordingController?.stop()
        scheduleFinalizationTimeout(mutableState.value.project?.id ?: return)
    }

    fun interruptRecording(reason: String = "Sessão interrompida ao sair do aplicativo") {
        val project = mutableState.value.project ?: return
        if (!mutableState.value.isRecording) return
        completionIntent = RecordingCompletionIntent.INTERRUPT
        interruptionReason = reason
        recordingController?.stop()
        player.pause()
        pointerClearJob?.cancel()
        mutableState.value = mutableState.value.copy(
            isRecording = false,
            isSwitchingCamera = false,
            isFinalizing = true,
            isDiscarding = false,
            isPlaying = false,
            message = null,
        )
        scheduleFinalizationTimeout(project.id)
    }

    fun discardRecording() {
        val project = mutableState.value.project ?: return
        if (!mutableState.value.isRecording) return
        completionIntent = RecordingCompletionIntent.DISCARD
        player.pause()
        pointerClearJob?.cancel()
        mutableState.value = mutableState.value.copy(
            isRecording = false,
            isSwitchingCamera = false,
            isFinalizing = true,
            isDiscarding = true,
            isPlaying = false,
            activePointer = null,
            message = null,
        )
        recordingController?.stop()
        scheduleFinalizationTimeout(project.id)
    }

    fun retryExport() {
        val project = mutableState.value.project ?: return
        enqueueExport(project.id)
    }

    fun regenerateCaptions() {
        mutableState.value.project?.let { project ->
            val updated = project.copy(
                captionSettings = project.captionSettings.copy(enabled = true),
                updatedAtEpochMs = System.currentTimeMillis(),
            )
            mutableState.value = mutableState.value.copy(project = updated)
            viewModelScope.launch { repository.updateProject(updated) }
            generateCaptions(updated)
        }
    }

    fun updateCaptionCue(cue: CaptionCue, text: String) {
        val project = mutableState.value.project ?: return
        val updatedCue = cue.copy(text = text, words = emptyList())
        mutableState.value = mutableState.value.copy(
            captionCues = mutableState.value.captionCues.map { if (it.id == cue.id) updatedCue else it },
        )
        viewModelScope.launch { repository.upsertCaptionCue(project.id, updatedCue) }
    }

    fun deleteCaptionCue(cue: CaptionCue) {
        mutableState.value = mutableState.value.copy(
            captionCues = mutableState.value.captionCues.filterNot { it.id == cue.id },
        )
        viewModelScope.launch { repository.deleteCaptionCue(cue.id) }
    }

    fun addCaptionCue() {
        val project = mutableState.value.project ?: return
        val start = TimelineEditor.locate(
            mutableState.value.editClips,
            mutableState.value.editorPositionMs * 1_000_000L,
        )?.originalPositionNanos?.div(1_000_000L)
            ?: ((mutableState.value.captionCues.maxOfOrNull(CaptionCue::endMs) ?: 0L) + 1L)
        val cue = CaptionCue(startMs = start, endMs = start + 2_500L, text = "Nova legenda")
        val updatedProject = project.copy(
            captionSettings = project.captionSettings.copy(enabled = true),
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        mutableState.value = mutableState.value.copy(
            project = updatedProject,
            captionCues = mutableState.value.captionCues + cue,
        )
        viewModelScope.launch {
            repository.updateProject(updatedProject)
            repository.upsertCaptionCue(project.id, cue)
        }
    }

    fun editCompletedProject() {
        val project = mutableState.value.project ?: return
        val editable = project.copy(
            status = ProjectStatus.READY_TO_EXPORT,
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        mutableState.value = mutableState.value.copy(project = editable)
        viewModelScope.launch {
            repository.updateProject(editable)
            loadEditor(editable)
        }
    }

    fun exportWithCaptions() {
        val project = mutableState.value.project ?: return
        val updated = project.copy(
            captionSettings = project.captionSettings.copy(enabled = true),
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        mutableState.value = mutableState.value.copy(project = updated)
        viewModelScope.launch {
            repository.updateProject(updated)
            enqueueExport(updated.id)
        }
    }

    fun exportWithoutCaptions() {
        val project = mutableState.value.project ?: return
        val updated = project.copy(
            captionSettings = project.captionSettings.copy(enabled = false),
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        mutableState.value = mutableState.value.copy(project = updated)
        viewModelScope.launch {
            repository.updateProject(updated)
            enqueueExport(updated.id)
        }
    }

    fun cancelExport() {
        val project = mutableState.value.project ?: return
        WorkManager.getInstance(getApplication()).cancelUniqueWork(workName(project.id))
    }

    fun clearMessage() {
        mutableState.value = mutableState.value.copy(message = null)
    }

    fun seekEditor(positionMs: Long) {
        val state = mutableState.value
        val target = positionMs.coerceIn(0L, state.editorDurationMs)
        val located = TimelineEditor.locate(state.editClips, target * 1_000_000L) ?: return
        val positionInClipMs = (located.originalPositionNanos - located.clip.startNanos) / 1_000_000L
        editorClockPlayer(state).seekTo(located.clipIndex, positionInClipMs)
        updateEditorPlayback(state, target, located.clip, located.originalPositionNanos, forceSourceSeek = true)
    }

    fun toggleEditorPlayback() {
        val state = mutableState.value
        if (state.isEditorPlaying) {
            pauseEditorPlayback()
            return
        }
        if (state.editorDurationMs <= 0L) return
        if (state.editorPositionMs >= state.editorDurationMs) seekEditor(0L)
        mutableState.value = mutableState.value.copy(isEditorPlaying = true)
        tickEditor()
    }

    fun tickEditor() {
        val state = mutableState.value
        if (!state.isEditorPlaying) return
        val clockPlayer = editorClockPlayer(state)
        val playbackError = clockPlayer.playerError ?: player.playerError
        if (playbackError != null) {
            pauseEditorPlayback()
            mutableState.value = mutableState.value.copy(
                message = "Falha na reprodução da prévia (${playbackError.errorCodeName}).",
            )
            return
        }
        val index = clockPlayer.currentMediaItemIndex
        val clip = state.editClips.getOrNull(index) ?: return
        if (clockPlayer.playbackState == Player.STATE_ENDED) {
            mutableState.value = state.copy(editorPositionMs = state.editorDurationMs, selectedClipId = clip.id)
            pauseEditorPlayback()
            return
        }
        val inClipNanos = (clockPlayer.currentPosition * 1_000_000L).coerceIn(0L, clip.durationNanos)
        val editedNanos = TimelineEditor.editedPositionNanos(state.editClips, index, inClipNanos) ?: return
        updateEditorPlayback(
            state, editedNanos / 1_000_000L, clip,
            clip.startNanos + inClipNanos.coerceAtMost(clip.durationNanos - 1L),
        )
    }

    fun selectEditClip(clipId: String) {
        val state = mutableState.value
        var cursor = 0L
        state.editClips.forEach { clip ->
            if (clip.id == clipId) {
                mutableState.value = state.copy(selectedClipId = clipId)
                seekEditor(cursor / 1_000_000L)
                return
            }
            cursor += clip.durationNanos
        }
    }

    fun splitAtPlayhead() {
        val state = mutableState.value
        val updated = TimelineEditor.split(state.editClips, state.editorPositionMs * 1_000_000L)
        if (updated == state.editClips) {
            mutableState.value = state.copy(message = "Posicione o cursor pelo menos 0,25 s longe da borda do trecho.")
            return
        }
        val selected = TimelineEditor.locate(updated, state.editorPositionMs * 1_000_000L)?.clip?.id
        pauseEditorPlayback()
        persistEditClips(updated, selected, state.editorPositionMs)
    }

    fun deleteSelectedClip() {
        val state = mutableState.value
        val selected = state.selectedClipId ?: return
        val updated = TimelineEditor.delete(state.editClips, selected)
        if (updated == state.editClips) {
            mutableState.value = state.copy(message = "O vídeo precisa manter pelo menos um trecho.")
            return
        }
        val durationMs = TimelineEditor.totalDurationNanos(updated) / 1_000_000L
        val target = state.editorPositionMs.coerceAtMost((durationMs - 1L).coerceAtLeast(0L))
        val nextSelected = TimelineEditor.locate(updated, target * 1_000_000L)?.clip?.id
        pauseEditorPlayback()
        persistEditClips(updated, nextSelected, target)
    }

    private fun completeRecording(projectId: String, captureError: String?) {
        if (activeRecordingProjectId != projectId) return
        activeRecordingProjectId = null
        player.pause()
        finalizationTimeout?.cancel()
        finalizationTimeout = null
        if (clock == null) {
            completionIntent = RecordingCompletionIntent.INTERRUPT
            interruptionReason = null
            mutableState.value = mutableState.value.copy(
                isRecording = false,
                isSwitchingCamera = false,
                isFinalizing = false,
                isDiscarding = false,
                isPlaying = false,
                message = captureError ?: "Não foi possível iniciar a gravação.",
            )
            return
        }
        val decision = RecordingFinalizationPolicy.decide(completionIntent, captureError, interruptionReason)
        completionIntent = RecordingCompletionIntent.INTERRUPT
        interruptionReason = null
        viewModelScope.launch {
            if (decision.shouldDiscard) {
                repository.deleteProject(projectId)
                withContext(Dispatchers.IO) {
                    File(getApplication<Application>().filesDir, "projects/$projectId").deleteRecursively()
                }
                clock = null
                mutableState.value = MainUiState(message = "Gravação descartada.")
                return@launch
            }
            val elapsed = clock?.elapsedNanos() ?: 0L
            repository.appendEvent(projectId, TimelineEvent.SessionFinished(elapsed, player.currentPosition))
            repository.updateStatus(projectId, requireNotNull(decision.status), decision.error)
            val updated = repository.getProject(projectId)
            mutableState.value = mutableState.value.copy(
                project = updated,
                isRecording = false,
                reactionLayout = updated?.initialLayout ?: ReactionLayout.SOURCE_PRIMARY,
                isSwitchingCamera = false,
                isFinalizing = false,
                isDiscarding = false,
                isPlaying = false,
                activePointer = null,
                screen = if (decision.shouldExport) AppScreen.EDITOR else AppScreen.STUDIO,
                message = decision.error,
            )
            if (decision.shouldExport && updated != null) loadEditor(updated)
        }
    }

    private fun loadEditor(project: ReactionProject) {
        captionJob?.cancel()
        captionJob = viewModelScope.launch {
            val segments = TimelineCompiler().compile(repository.getEvents(project.id))
            val storedClips = repository.getEditClips(project.id)
            val clips = storedClips.ifEmpty {
                listOfNotNull(TimelineEditor.initialClip(segments)).also {
                    if (it.isNotEmpty()) repository.replaceEditClips(project.id, it)
                }
            }
            val cues = repository.getCaptionCues(project.id)
            editorCameraPlayer.pause()
            editorCameraPlayer.clearMediaItems()
            editorCameraPlayer.volume = (project.microphoneVolume * 0.7f).coerceIn(0f, 1f)
            player.volume = (project.sourceVolume * 0.7f).coerceIn(0f, 1f)
            val durationMs = TimelineEditor.totalDurationNanos(clips) / 1_000_000L
            mutableState.value = mutableState.value.copy(
                screen = AppScreen.EDITOR,
                project = project,
                recordedSegments = segments,
                editClips = clips,
                selectedClipId = clips.firstOrNull()?.id,
                editorPositionMs = 0L,
                editorDurationMs = durationMs,
                isEditorPlaying = false,
                captionCues = cues,
                captionError = null,
            )
            configureEditorPlaylist(project, clips, 0L)
        }
    }

    private fun generateCaptions(project: ReactionProject) {
        captionJob?.cancel()
        captionJob = viewModelScope.launch {
            mutableState.value = mutableState.value.copy(
                isTranscribing = true,
                captionError = null,
            )
            val result = runCatching {
                val recording = project.microphoneAudioPath?.let(::File)
                    ?: error("A gravação do microfone não foi encontrada.")
                container.captionTranscriber.transcribe(recording)
            }
            result.onSuccess { cues ->
                repository.replaceCaptionCues(project.id, cues)
                mutableState.value = mutableState.value.copy(
                    captionCues = cues,
                    isTranscribing = false,
                    captionError = if (cues.isEmpty()) "Nenhuma fala foi encontrada. Você pode adicionar legendas manualmente." else null,
                )
            }.onFailure { error ->
                mutableState.value = mutableState.value.copy(
                    isTranscribing = false,
                    captionError = error.message ?: "Não foi possível gerar as legendas.",
                )
            }
        }
    }

    private fun scheduleFinalizationTimeout(projectId: String) {
        finalizationTimeout?.cancel()
        finalizationTimeout = viewModelScope.launch {
            delay(15_000)
            completeRecording(projectId, "A câmera não conseguiu finalizar o arquivo. O material bruto foi preservado.")
        }
    }

    private fun enqueueExport(projectId: String) {
        pauseEditorPlayback()
        val request = OneTimeWorkRequestBuilder<ExportWorker>()
            .setInputData(workDataOf(ExportWorker.KEY_PROJECT_ID to projectId))
            .addTag(workName(projectId))
            .build()
        WorkManager.getInstance(getApplication()).enqueueUniqueWork(workName(projectId), ExistingWorkPolicy.REPLACE, request)
        mutableState.value = mutableState.value.copy(screen = AppScreen.EXPORT, exportProgress = 0, exportState = WorkInfo.State.ENQUEUED)
        observeExport(projectId)
    }

    private fun observeExport(projectId: String) {
        viewModelScope.launch {
            WorkManager.getInstance(getApplication()).getWorkInfosForUniqueWorkFlow(workName(projectId)).collect { works ->
                val work = works.firstOrNull() ?: return@collect
                mutableState.value = mutableState.value.copy(
                    exportProgress = work.progress.getInt(ExportWorker.KEY_PROGRESS, mutableState.value.exportProgress),
                    exportState = work.state,
                    message = work.outputData.getString(ExportWorker.KEY_ERROR) ?: mutableState.value.message,
                )
                if (work.state.isFinished) {
                    repository.getProject(projectId)?.let { completed ->
                        mutableState.value = mutableState.value.copy(project = completed)
                    }
                }
            }
        }
    }

    private fun persist(event: TimelineEvent) {
        val projectId = mutableState.value.project?.id ?: return
        viewModelScope.launch { repository.appendEvent(projectId, event) }
    }

    private fun loadInPlayer(project: ReactionProject) {
        player.setMediaItem(MediaItem.fromUri(Uri.fromFile(File(project.localSourcePath))))
        player.prepare()
        player.volume = project.sourceVolume
    }

    private fun persistEditClips(clips: List<EditClip>, selectedClipId: String?, positionMs: Long) {
        val project = mutableState.value.project ?: return
        val durationMs = TimelineEditor.totalDurationNanos(clips) / 1_000_000L
        val target = positionMs.coerceIn(0L, durationMs)
        mutableState.value = mutableState.value.copy(
            editClips = clips,
            selectedClipId = selectedClipId,
            editorPositionMs = target,
            editorDurationMs = durationMs,
            isEditorPlaying = false,
        )
        configureEditorPlaylist(project, clips, target)
        viewModelScope.launch { repository.replaceEditClips(project.id, clips) }
    }

    // The camera and microphone run continuously, including while the imported video is frozen.
    // DualCam already contains both views in its single source file.
    private fun editorClockPlayer(state: MainUiState): ExoPlayer =
        if (state.project?.cameraVideoPath != null) editorCameraPlayer else player

    private fun updateEditorPlayback(
        state: MainUiState,
        positionMs: Long,
        clip: EditClip,
        originalNanos: Long,
        forceSourceSeek: Boolean = false,
    ) {
        if (state.project?.cameraVideoPath == null) {
            player.setEditorPlaying(state.isEditorPlaying)
        } else {
            val segment = state.recordedSegments.firstOrNull {
                originalNanos in it.finalStartNanos until it.finalEndNanos
            } ?: return
            val target = previewSource.seekTargetMs(segment, originalNanos, positionMs, forceSourceSeek)
            if (target != null && player.currentPosition != target) player.seekTo(target)
            val sourcePlaying = segment.sourceMode == SourceRenderMode.PLAYING
            val cameraReady = editorCameraPlayer.playbackState == Player.STATE_READY
            val waitingForSource = sourcePlaying && player.playbackState == Player.STATE_BUFFERING
            player.setEditorPlaying(state.isEditorPlaying && sourcePlaying && cameraReady)
            editorCameraPlayer.setEditorPlaying(state.isEditorPlaying && !waitingForSource)
        }
        mutableState.value = state.copy(editorPositionMs = positionMs, selectedClipId = clip.id)
    }

    private fun Player.setEditorPlaying(playing: Boolean) {
        if (playWhenReady != playing) playWhenReady = playing
    }

    private fun configureEditorPlaylist(
        project: ReactionProject,
        clips: List<EditClip>,
        positionMs: Long,
    ) {
        val state = mutableState.value
        val clockPlayer = editorClockPlayer(state)
        val recordingUri = Uri.fromFile(File(project.cameraVideoPath ?: project.localSourcePath))
        clockPlayer.pause()
        player.pause()
        val mediaItems = clips.map { clip ->
            MediaItem.Builder()
                .setMediaId(clip.id)
                .setUri(recordingUri)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.startNanos / 1_000_000L)
                        .setEndPositionMs(clip.endNanos / 1_000_000L)
                        .build(),
                )
                .build()
        }
        if (mediaItems.isEmpty()) {
            clockPlayer.clearMediaItems()
            return
        }
        val located = TimelineEditor.locate(clips, positionMs * 1_000_000L) ?: return
        val positionInClipMs = (located.originalPositionNanos - located.clip.startNanos) / 1_000_000L
        clockPlayer.setMediaItems(mediaItems, located.clipIndex, positionInClipMs)
        clockPlayer.prepare()
        updateEditorPlayback(state, positionMs, located.clip, located.originalPositionNanos, forceSourceSeek = true)
    }

    private fun pauseEditorPlayback() {
        editorCameraPlayer.pause()
        player.pause()
        mutableState.value = mutableState.value.copy(isEditorPlaying = false)
    }

    override fun onCleared() {
        captionJob?.cancel()
        player.release()
        editorCameraPlayer.release()
        recordingController?.release()
    }

    private fun workName(projectId: String) = "export_$projectId"

    private companion object {
        const val TELEPROMPTER_PREFERENCES = "teleprompter_draft"
        const val TELEPROMPTER_ENABLED = "enabled"
        const val TELEPROMPTER_SCRIPT = "script"
        const val TELEPROMPTER_SPEED = "speed"
    }

}
