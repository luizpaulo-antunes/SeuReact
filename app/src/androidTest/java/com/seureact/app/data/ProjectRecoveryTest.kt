package com.seureact.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.seureact.app.data.local.ReactionDatabase
import com.seureact.app.domain.model.ProjectStatus
import com.seureact.app.domain.model.ArtworkFont
import com.seureact.app.domain.model.ArtworkKind
import com.seureact.app.domain.model.ArtworkSticker
import com.seureact.app.domain.model.ArtworkStyle
import com.seureact.app.domain.model.ReactionArtwork
import com.seureact.app.domain.model.ReactionLayout
import com.seureact.app.domain.model.CaptionCue
import com.seureact.app.domain.model.CaptionSettings
import com.seureact.app.domain.model.CaptionStyle
import com.seureact.app.domain.model.EditClip
import com.seureact.app.domain.model.ReactionProject
import com.seureact.app.domain.model.SourceMetadata
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProjectRecoveryTest {
    private lateinit var database: ReactionDatabase
    private lateinit var repository: RoomProjectRepository

    @Before
    fun setup() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            ReactionDatabase::class.java,
        ).allowMainThreadQueries().build()
        repository = RoomProjectRepository(database.reactionDao())
    }

    @After
    fun close() = database.close()

    @Test
    fun recordingProjectBecomesInterruptedAfterRestart() = runTest {
        val project = project(ProjectStatus.RECORDING)
        repository.createProject(project)
        repository.markRecordingProjectsInterrupted()
        assertEquals(ProjectStatus.INTERRUPTED, repository.getProject(project.id)?.status)
    }

    @Test
    fun rawFilePathsRemainAfterFailedExport() = runTest {
        val project = project(ProjectStatus.READY_TO_EXPORT).copy(
            cameraVideoPath = "/private/camera.mp4",
            microphoneAudioPath = "/private/camera.mp4",
        )
        repository.createProject(project)
        repository.updateStatus(project.id, ProjectStatus.FAILED, "codec")
        val recovered = repository.getProject(project.id)!!
        assertEquals("/private/camera.mp4", recovered.cameraVideoPath)
        assertEquals("/private/camera.mp4", recovered.microphoneAudioPath)
    }

    @Test
    fun captionSettingsAndCuesSurviveRepositoryReload() = runTest {
        val project = project(ProjectStatus.READY_TO_EXPORT).copy(
            captionSettings = CaptionSettings(enabled = true, style = CaptionStyle.KARAOKE),
        )
        val cue = CaptionCue(startMs = 200L, endMs = 1_200L, text = "Legenda de teste")

        repository.createProject(project)
        repository.replaceCaptionCues(project.id, listOf(cue))

        assertEquals(CaptionStyle.KARAOKE, repository.getProject(project.id)?.captionSettings?.style)
        assertEquals(listOf(cue), repository.getCaptionCues(project.id))
    }

    @Test
    fun editClipsPreserveOrderAndTiming() = runTest {
        val project = project(ProjectStatus.READY_TO_EXPORT)
        val clips = listOf(
            EditClip(id = "first", startNanos = 0L, endNanos = 2_000_000_000L),
            EditClip(id = "last", startNanos = 5_000_000_000L, endNanos = 8_000_000_000L),
        )

        repository.createProject(project)
        repository.replaceEditClips(project.id, clips)

        assertEquals(clips, repository.getEditClips(project.id))
    }

    @Test
    fun stackedLayoutAndArtworkSurviveReloadAndRemoval() = runTest {
        val title = ReactionArtwork(
            text = "Olha o detalhe\n\"É aqui\" 👀",
            style = ArtworkStyle.HEADLINE, font = ArtworkFont.SERIF,
            centerY = 0.33f, scale = 1.3f, rotationDegrees = -42f,
        )
        val sticker = ReactionArtwork(kind = ArtworkKind.STICKER, sticker = ArtworkSticker.EYES, centerX = 0.8f)
        val project = project(ProjectStatus.PREPARING).copy(
            initialLayout = ReactionLayout.CAMERA_TOP_THIRD,
            artwork = listOf(title, sticker),
        )
        repository.createProject(project)
        assertEquals(project, repository.getProject(project.id))
        repository.updateProject(project.copy(artwork = listOf(sticker)))
        assertEquals(listOf(sticker), repository.getProject(project.id)?.artwork)
    }

    @Test
    fun artworkSavedBeforeRotationStillDecodes() {
        val artwork = decodeArtwork(
            """[{"id":"old-title","kind":"TITLE","text":"Título","style":"IMPACT","font":"CONDENSED","sticker":"FIRE","x":0.5,"y":0.5,"scale":1.0}]""",
        )
        assertEquals(ReactionArtwork(id = "old-title", text = "Título"), artwork.single())
    }

    private fun project(status: ProjectStatus) = ReactionProject(
        sourceUri = "content://video/1",
        localSourcePath = "/private/source.mp4",
        metadata = SourceMetadata("video.mp4", 1_000, 1280, 720, true, "video/mp4"),
        status = status,
    )
}
