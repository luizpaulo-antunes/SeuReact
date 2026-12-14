package com.seureact.app.media.export

import android.content.Context
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@UnstableApi
internal suspend fun transformToMp4(
    context: Context,
    composition: Composition,
    output: File,
    onProgress: (suspend (Int) -> Unit)? = null,
) = withContext(Dispatchers.Main) {
    val completion = CompletableDeferred<Unit>()
    val transformer = Transformer.Builder(context)
        .setVideoMimeType(MimeTypes.VIDEO_H264)
        .setAudioMimeType(MimeTypes.AUDIO_AAC)
        .addListener(object : Transformer.Listener {
            override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                completion.complete(Unit)
            }

            override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                completion.completeExceptionally(exportException)
            }
        })
        .build()
    transformer.start(composition, output.absolutePath)
    val progressJob = onProgress?.let { report ->
        launch {
            val holder = ProgressHolder()
            while (!completion.isCompleted) {
                if (transformer.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) {
                    report(holder.progress.coerceIn(0, 99))
                }
                delay(500)
            }
        }
    }
    try {
        completion.await()
    } finally {
        progressJob?.cancel()
        if (!completion.isCompleted) transformer.cancel()
    }
}
