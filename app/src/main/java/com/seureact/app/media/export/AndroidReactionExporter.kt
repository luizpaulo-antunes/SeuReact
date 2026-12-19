package com.seureact.app.media.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.ChannelMixingAudioProcessor
import androidx.media3.common.audio.ToInt16PcmAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Size
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.TextureOverlay
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import com.seureact.app.domain.model.ReactionLayout
import com.seureact.app.domain.model.CameraOverlayGeometry
import com.seureact.app.domain.model.CaptionCue
import com.seureact.app.domain.model.ReactionProject
import com.seureact.app.domain.timeline.RenderSegment
import com.seureact.app.domain.timeline.SourceRenderMode
import com.seureact.app.media.SourceVideoGeometry
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@UnstableApi
class AndroidReactionExporter(private val context: Context) : ReactionExporter {
    override suspend fun export(
        project: ReactionProject,
        segments: List<RenderSegment>,
        captions: List<CaptionCue>,
        onProgress: suspend (Int) -> Unit,
    ): ExportResult {
        require(segments.isNotEmpty()) { "A reação não possui conteúdo" }
        val cameraFile = project.cameraVideoPath?.let(::File)
        require(File(project.localSourcePath).canRead()) { "Vídeo original indisponível" }
        if (cameraFile != null) {
            require(cameraFile.canRead() && cameraFile.length() > 0) { "Gravação da câmera indisponível" }
        }
        if (FlatVideoExportPolicy.canReuseOriginal(project, segments, captions)) {
            val originalUri = Uri.parse(project.sourceUri)
            if (canRead(originalUri)) {
                onProgress(100)
                return ExportResult(originalUri, segments.last().finalEndNanos / 1_000_000L)
            }
        }

        val exportDirectory = File(context.cacheDir, "exports").apply { mkdirs() }
        val temporaryOutput = File(exportDirectory, "${project.id}.mp4")
        if (temporaryOutput.exists()) temporaryOutput.delete()
        val composition = withContext(Dispatchers.IO) { buildComposition(project, segments, captions, cameraFile) }
        transformToMp4(context, composition, temporaryOutput, onProgress)
        val outputUri = withContext(Dispatchers.IO) { copyToGallery(project, temporaryOutput) }
        return ExportResult(outputUri, segments.last().finalEndNanos / 1_000_000L)
    }

    private fun canRead(uri: Uri): Boolean = runCatching {
        context.contentResolver.openFileDescriptor(uri, "r")?.use { descriptor ->
            descriptor.statSize != 0L
        } == true
    }.getOrDefault(false)

    private fun buildComposition(
        project: ReactionProject,
        segments: List<RenderSegment>,
        captions: List<CaptionCue>,
        cameraFile: File?,
    ): Composition {
        if (cameraFile == null) return buildFlatComposition(project, segments, captions)
        val stillDirectory = File(context.cacheDir, "stills/${project.id}").apply { mkdirs() }
        val retriever = MediaMetadataRetriever().apply { setDataSource(project.localSourcePath) }
        val encodedWidth = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull()
            ?: project.metadata.width
        val encodedHeight = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull()
            ?: project.metadata.height
        val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        val orientedDimensions = SourceVideoGeometry.orientedSize(encodedWidth, encodedHeight, rotation)
        val sourceDisplaySize = Size(orientedDimensions.width, orientedDimensions.height)
        val cameraDisplaySize = videoDisplaySize(cameraFile)
        val compositor = ReactionVideoCompositorSettings(project, segments, sourceDisplaySize, cameraDisplaySize)
        val sourceItems = try {
            segments.mapIndexed { index, segment ->
                val effects = sourceVideoEffects(segment, compositor.outputAspectRatio)
                when (segment.sourceMode) {
                    SourceRenderMode.PLAYING -> editedVideo(
                        path = project.localSourcePath,
                        startMs = segment.sourceStartMs,
                        endMs = segment.sourceEndMs,
                        volume = if (segment.sourceMuted) 0f else segment.sourceVolume,
                        videoEffects = effects,
                    )
                    SourceRenderMode.FROZEN -> {
                        val frameFile = File(stillDirectory, "frame_$index.jpg")
                        val bitmap = retriever.getFrameAtTime(
                            segment.sourceStartMs * 1_000L,
                            MediaMetadataRetriever.OPTION_CLOSEST,
                        ) ?: error("Não foi possível obter o frame congelado em ${segment.sourceStartMs} ms")
                        frameFile.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
                        bitmap.recycle()
                        editedImage(frameFile, segment.durationNanos / 1_000_000L, effects)
                    }
                }
            }
        } finally {
            retriever.release()
        }
        val cameraForegroundItems = segments.map { segment ->
            editedVideo(
                path = cameraFile.absolutePath,
                startMs = segment.cameraStartNanos / 1_000_000L,
                endMs = segment.cameraEndNanos / 1_000_000L,
                volume = segment.microphoneVolume,
                videoEffects = layoutVideoEffects(
                    segment.reactionLayout,
                    segment.cameraShape,
                    ReactionVideoLayer.CAMERA_FOREGROUND,
                    compositor.outputAspectRatio,
                ),
            )
        }
        val cameraBackgroundItems = segments.map { segment ->
            editedVideo(
                path = cameraFile.absolutePath,
                startMs = segment.cameraStartNanos / 1_000_000L,
                endMs = segment.cameraEndNanos / 1_000_000L,
                volume = 0f,
            )
        }
        val sourceSequence = EditedMediaItemSequence.withAudioAndVideoFrom(sourceItems)
        val cameraForegroundSequence = EditedMediaItemSequence.withAudioAndVideoFrom(cameraForegroundItems)
        val cameraBackgroundSequence = EditedMediaItemSequence.withVideoFrom(cameraBackgroundItems)
        val sequences = mapOf(
            ReactionVideoLayer.CAMERA_FOREGROUND to cameraForegroundSequence,
            ReactionVideoLayer.SOURCE to sourceSequence,
            ReactionVideoLayer.CAMERA_BACKGROUND to cameraBackgroundSequence,
        )
        return Composition.Builder(ReactionVideoLayerOrder.compositionOrder.map(sequences::getValue))
            .setVideoCompositorSettings(compositor)
            .setEffects(compositionEffects(project, captions))
            .build()
    }

    private fun buildFlatComposition(
        project: ReactionProject,
        segments: List<RenderSegment>,
        captions: List<CaptionCue>,
    ): Composition {
        val items = segments.map { segment ->
            require(segment.sourceMode == SourceRenderMode.PLAYING) {
                "A pós-edição do DualCam não suporta quadros congelados"
            }
            editedVideo(
                path = project.localSourcePath,
                startMs = segment.sourceStartMs,
                endMs = segment.sourceEndMs,
                volume = if (segment.sourceMuted) 0f else segment.sourceVolume,
                videoEffects = sourceVideoEffects(segment, CameraOverlayGeometry.outputAspectRatio(project)),
            )
        }
        return Composition.Builder(listOf(EditedMediaItemSequence.withAudioAndVideoFrom(items)))
            .setEffects(compositionEffects(project, captions))
            .build()
    }

    private fun compositionEffects(project: ReactionProject, captions: List<CaptionCue>): Effects {
        val overlays = buildList<TextureOverlay> {
            if (project.artwork.isNotEmpty()) add(ReactionArtworkCanvasOverlay(project.artwork))
            if (project.captionSettings.enabled && captions.isNotEmpty()) {
                add(CaptionCanvasOverlay(captions, project.captionSettings))
            }
        }
        return if (overlays.isEmpty()) Effects.EMPTY else Effects(emptyList(), listOf(OverlayEffect(overlays)))
    }

    private fun videoDisplaySize(file: File): Size {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            val width = checkNotNull(
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull(),
            ) { "Largura da câmera indisponível" }
            val height = checkNotNull(
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull(),
            ) { "Altura da câmera indisponível" }
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            val oriented = SourceVideoGeometry.orientedSize(width, height, rotation)
            Size(oriented.width, oriented.height)
        } finally {
            retriever.release()
        }
    }

    private fun editedVideo(
        path: String,
        startMs: Long,
        endMs: Long,
        volume: Float,
        videoEffects: List<Effect> = emptyList(),
    ): EditedMediaItem {
        val mediaItem = MediaItem.Builder()
            .setUri(Uri.fromFile(File(path)))
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(startMs.coerceAtLeast(0))
                    .setEndPositionMs(endMs.coerceAtLeast(startMs + 1))
                    .build(),
            )
            .build()
        return EditedMediaItem.Builder(mediaItem)
            .setEffects(mediaEffects(volume, videoEffects))
            .build()
    }

    private fun editedImage(file: File, durationMs: Long, videoEffects: List<Effect>): EditedMediaItem {
        val mediaItem = MediaItem.Builder()
            .setUri(Uri.fromFile(file))
            .setImageDurationMs(durationMs.coerceAtLeast(1))
            .build()
        return EditedMediaItem.Builder(mediaItem)
            .setFrameRate(30)
            .setEffects(Effects(emptyList(), videoEffects))
            .build()
    }

    private fun mediaEffects(volume: Float, videoEffects: List<Effect>): Effects {
        val channelMixer = ChannelMixingAudioProcessor().apply {
            (1..8).forEach { inputChannels ->
                putChannelMixingMatrix(StereoChannelMixingMatrixFactory.create(inputChannels))
            }
        }
        val processors: List<AudioProcessor> = listOf(
            ToInt16PcmAudioProcessor(),
            channelMixer,
            PcmVolumeAudioProcessor(volume.coerceIn(0f, 2f) * MIX_HEADROOM),
        )
        return Effects(processors, videoEffects)
    }

    private fun sourceVideoEffects(segment: RenderSegment, outputAspectRatio: Float): List<Effect> = buildList {
        val marker = segment.pointerMarker
        if (marker != null) {
            val initialElapsedUs = segment.pointerMarkerStartedNanos
                ?.let { (segment.finalStartNanos - it).coerceAtLeast(0L) / 1_000L }
                ?: 0L
            val cropAspect = segment.reactionLayout.topCameraFraction?.let { outputAspectRatio / (1f - it) }
                ?: if (segment.reactionLayout == ReactionLayout.CAMERA_PRIMARY) cameraCropAspectRatio(segment.cameraShape) else null
            add(OverlayEffect(listOf(PointerCanvasOverlay(marker, initialElapsedUs, cropAspect))))
        }
        addAll(layoutVideoEffects(segment.reactionLayout, segment.cameraShape, ReactionVideoLayer.SOURCE, outputAspectRatio))
    }

    private fun copyToGallery(project: ReactionProject, source: File): Uri {
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, "SeuReact_${project.id.take(8)}.mp4")
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/SeuReact")
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("Não foi possível criar o vídeo na galeria")
        try {
            resolver.openOutputStream(uri)?.use { output -> source.inputStream().use { it.copyTo(output) } }
                ?: error("Não foi possível escrever o vídeo na galeria")
            resolver.update(uri, ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }, null, null)
            return uri
        } catch (error: Throwable) {
            resolver.delete(uri, null, null)
            throw error
        }
    }

    private companion object {
        const val MIX_HEADROOM = 0.7f
    }
}
