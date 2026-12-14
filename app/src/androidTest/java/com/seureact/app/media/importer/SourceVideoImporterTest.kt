package com.seureact.app.media.importer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.seureact.app.media.export.transformToMp4
import java.io.File
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@UnstableApi
@RunWith(AndroidJUnit4::class)
class SourceVideoImporterTest {
    @Test
    fun importsDifferentOrientationsAndAudioTracksAsOneOrderedVideo() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val inputs = File(context.cacheDir, UUID.randomUUID().toString()).apply { mkdirs() }
        try {
            val first = clip(context, inputs, "red", Color.RED, 320, 240, withAudio = false)
            val second = clip(context, inputs, "blue", Color.BLUE, 240, 320, withAudio = true)
            val project = SourceVideoImporter(context).import(listOf(first, second))
            val file = File(project.localSourcePath)
            try {
                assertTrue(project.metadata.hasAudio)
                assertTrue(project.metadata.durationMs in 1850L..2150L)
                assertEquals(320, project.metadata.width)
                assertEquals(240, project.metadata.height)
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(file.absolutePath)
                    fun centerColor(timeUs: Long): Int {
                        val bitmap = checkNotNull(retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST))
                        return bitmap.getPixel(bitmap.width / 2, bitmap.height / 2).also { bitmap.recycle() }
                    }
                    assertTrue(Color.red(centerColor(500_000)) > 200)
                    assertTrue(Color.blue(centerColor(1_500_000)) > 200)
                } finally {
                    retriever.release()
                }
            } finally {
                file.parentFile?.deleteRecursively()
            }
        } finally {
            inputs.deleteRecursively()
        }
        Unit
    }

    private suspend fun clip(
        context: Context, inputs: File, name: String, color: Int, width: Int, height: Int, withAudio: Boolean,
    ): Uri {
        val png = File(inputs, "$name.png")
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(color)
        png.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        val image = MediaItem.Builder().setUri(Uri.fromFile(png)).setImageDurationMs(1_000).build()
        val items = listOf(EditedMediaItem.Builder(image).setFrameRate(30).build())
        val sequence = if (withAudio) EditedMediaItemSequence.withAudioAndVideoFrom(items)
            else EditedMediaItemSequence.withVideoFrom(items)
        val output = File(inputs, "$name.mp4")
        transformToMp4(context, Composition.Builder(listOf(sequence)).build(), output)
        return Uri.fromFile(output)
    }
}
