package com.seureact.app.media.importer

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.media3.common.MediaItem
import androidx.media3.common.audio.ChannelMixingAudioProcessor
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.audio.ToInt16PcmAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import com.seureact.app.media.export.StereoChannelMixingMatrixFactory
import com.seureact.app.media.export.transformToMp4
import com.seureact.app.domain.model.ReactionProject
import com.seureact.app.domain.model.SourceMetadata
import com.seureact.app.media.SourceVideoGeometry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

class SourceVideoImporter(private val context: Context) {
    suspend fun import(uri: Uri): ReactionProject = import(listOf(uri))

    @androidx.annotation.OptIn(markerClass = [UnstableApi::class])
    suspend fun import(
        uris: List<Uri>,
        onProgress: (suspend (Int) -> Unit)? = null,
    ): ReactionProject = withContext(Dispatchers.IO) {
        require(uris.isNotEmpty()) { "Selecione pelo menos um vídeo" }
        val projectId = java.util.UUID.randomUUID().toString()
        val scratch = File(context.cacheDir, "imports/$projectId")
        check(scratch.mkdirs()) { "Não foi possível preparar os arquivos" }
        val source = File(scratch, "source.mp4")
        try {
            val inputs = uris.mapIndexed { index, uri ->
                val mimeType = context.contentResolver.getType(uri).orEmpty()
                require(mimeType.startsWith("video/") || mimeType.isBlank()) { "O item ${index + 1} precisa ser um vídeo" }
                val file = if (uris.size == 1) source else File(scratch, "input_$index")
                val name = queryName(uri) ?: "Vídeo ${index + 1}"
                val stream = context.contentResolver.openInputStream(uri) ?: error("Não foi possível abrir $name")
                stream.use { input -> file.outputStream().use(input::copyTo) }
                InputVideo(file, readMetadata(file, name, mimeType))
            }
            val metadata = if (inputs.size == 1) {
                inputs.first().metadata
            } else {
                joinVideos(inputs, source, onProgress)
                readMetadata(source, "${inputs.first().metadata.displayName} + ${inputs.size - 1}", "video/mp4")
            }
            val directory = File(context.filesDir, "projects/$projectId")
            check(directory.mkdirs()) { "Não foi possível criar o projeto" }
            val savedSource = File(directory, "source.mp4")
            if (!source.renameTo(savedSource)) {
                directory.delete()
                error("Não foi possível salvar o vídeo preparado")
            }
            ReactionProject(
                id = projectId,
                sourceUri = (uris.singleOrNull() ?: Uri.fromFile(savedSource)).toString(),
                localSourcePath = savedSource.absolutePath,
                metadata = metadata,
            )
        } finally {
            scratch.deleteRecursively()
        }
    }

    private data class InputVideo(val file: File, val metadata: SourceMetadata)

    @UnstableApi
    private suspend fun joinVideos(
        inputs: List<InputVideo>,
        output: File,
        onProgress: (suspend (Int) -> Unit)?,
    ) {
        val first = inputs.first().metadata
        val longEdge = inputs.maxOf { (_, metadata) -> maxOf(metadata.width, metadata.height) }.coerceAtMost(1920)
        val scale = longEdge.toDouble() / maxOf(first.width, first.height)
        fun evenSize(value: Int) = ((value * scale / 2).roundToInt() * 2).coerceAtLeast(2)
        val width = evenSize(first.width)
        val height = evenSize(first.height)
        val items = inputs.map { (file, _) ->
            val frame = Presentation.createForWidthAndHeight(width, height, Presentation.LAYOUT_SCALE_TO_FIT)
            val stereo = ChannelMixingAudioProcessor().apply {
                (1..8).forEach { putChannelMixingMatrix(StereoChannelMixingMatrixFactory.create(it)) }
            }
            val resampler = SonicAudioProcessor().apply { setOutputSampleRateHz(48_000) }
            EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(file)))
                .setEffects(Effects(listOf(ToInt16PcmAudioProcessor(), stereo, resampler), listOf(frame)))
                .build()
        }
        val sequence = if (inputs.any { it.metadata.hasAudio }) {
            EditedMediaItemSequence.withAudioAndVideoFrom(items)
        } else {
            EditedMediaItemSequence.withVideoFrom(items)
        }
        val composition = Composition.Builder(listOf(sequence))
            .setHdrMode(Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL)
            .build()
        transformToMp4(context, composition, output, onProgress)
    }

    private fun readMetadata(localSource: File, displayName: String, mimeType: String): SourceMetadata {
        val retriever = MediaMetadataRetriever()
        val extractor = MediaExtractor()
        try {
            retriever.setDataSource(localSource.absolutePath)
            extractor.setDataSource(localSource.absolutePath)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            require(durationMs > 0 && width > 0 && height > 0) { "Vídeo inválido ou não decodificável" }
            val orientedSize = SourceVideoGeometry.orientedSize(width, height, rotation)
            var hasVideo = false
            var hasAudio = false
            repeat(extractor.trackCount) { index ->
                val trackMime = extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME).orEmpty()
                hasVideo = hasVideo || trackMime.startsWith("video/")
                hasAudio = hasAudio || trackMime.startsWith("audio/")
            }
            require(hasVideo) { "O arquivo não possui uma trilha de vídeo" }
            return SourceMetadata(
                displayName, durationMs, orientedSize.width, orientedSize.height,
                hasAudio, mimeType.ifBlank { "video/mp4" },
            )
        } finally {
            retriever.release()
            extractor.release()
        }
    }

    private fun queryName(uri: Uri): String? = context.contentResolver.query(
        uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null,
    )?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }
}
