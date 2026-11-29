package com.seureact.app.data

import com.seureact.app.data.local.ReactionDao
import com.seureact.app.domain.model.ProjectStatus
import com.seureact.app.domain.model.CaptionCue
import com.seureact.app.domain.model.EditClip
import com.seureact.app.domain.model.ReactionProject
import com.seureact.app.domain.model.TimelineEvent
import com.seureact.app.domain.repository.ProjectRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomProjectRepository(private val dao: ReactionDao) : ProjectRepository {
    override fun observeProjects(): Flow<List<ReactionProject>> = dao.observeProjects().map { list -> list.map { it.toDomain() } }
    override fun observeProject(id: String): Flow<ReactionProject?> = dao.observeProject(id).map { it?.toDomain() }
    override suspend fun getProject(id: String): ReactionProject? = dao.getProject(id)?.toDomain()
    override suspend fun createProject(project: ReactionProject) = dao.insertProject(project.toEntity())
    override suspend fun updateProject(project: ReactionProject) = dao.updateProject(project.toEntity())
    override suspend fun updateStatus(id: String, status: ProjectStatus, error: String?) =
        dao.updateStatus(id, status.name, error, System.currentTimeMillis())
    override suspend fun appendEvent(projectId: String, event: TimelineEvent) = dao.insertEvent(event.toEntity(projectId))
    override suspend fun getEvents(projectId: String): List<TimelineEvent> = dao.getEvents(projectId).map { it.toDomain() }
    override suspend fun getCaptionCues(projectId: String): List<CaptionCue> =
        dao.getCaptionCues(projectId).map { it.toDomain() }
    override suspend fun replaceCaptionCues(projectId: String, cues: List<CaptionCue>) {
        dao.deleteCaptionCues(projectId)
        if (cues.isNotEmpty()) dao.insertCaptionCues(cues.map { it.toEntity(projectId) })
    }
    override suspend fun upsertCaptionCue(projectId: String, cue: CaptionCue) =
        dao.upsertCaptionCue(cue.toEntity(projectId))
    override suspend fun deleteCaptionCue(id: String) = dao.deleteCaptionCue(id)
    override suspend fun getEditClips(projectId: String): List<EditClip> =
        dao.getEditClips(projectId).map { it.toDomain() }
    override suspend fun replaceEditClips(projectId: String, clips: List<EditClip>) =
        dao.replaceEditClips(projectId, clips.mapIndexed { index, clip -> clip.toEntity(projectId, index) })
    override suspend fun markRecordingProjectsInterrupted() = dao.markRecordingProjectsInterrupted(System.currentTimeMillis())
    override suspend fun deleteProject(id: String) = dao.deleteProject(id)
}
