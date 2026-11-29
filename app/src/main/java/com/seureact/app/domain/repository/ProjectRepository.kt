package com.seureact.app.domain.repository

import com.seureact.app.domain.model.ProjectStatus
import com.seureact.app.domain.model.CaptionCue
import com.seureact.app.domain.model.EditClip
import com.seureact.app.domain.model.ReactionProject
import com.seureact.app.domain.model.TimelineEvent
import kotlinx.coroutines.flow.Flow

interface ProjectRepository {
    fun observeProjects(): Flow<List<ReactionProject>>
    fun observeProject(id: String): Flow<ReactionProject?>
    suspend fun getProject(id: String): ReactionProject?
    suspend fun createProject(project: ReactionProject)
    suspend fun updateProject(project: ReactionProject)
    suspend fun updateStatus(id: String, status: ProjectStatus, error: String? = null)
    suspend fun appendEvent(projectId: String, event: TimelineEvent)
    suspend fun getEvents(projectId: String): List<TimelineEvent>
    suspend fun getCaptionCues(projectId: String): List<CaptionCue>
    suspend fun replaceCaptionCues(projectId: String, cues: List<CaptionCue>)
    suspend fun upsertCaptionCue(projectId: String, cue: CaptionCue)
    suspend fun deleteCaptionCue(id: String)
    suspend fun getEditClips(projectId: String): List<EditClip>
    suspend fun replaceEditClips(projectId: String, clips: List<EditClip>)
    suspend fun markRecordingProjectsInterrupted()
    suspend fun deleteProject(id: String)
}
