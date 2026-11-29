package com.seureact.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ReactionDao {
    @Query("SELECT * FROM projects ORDER BY updatedAtEpochMs DESC")
    fun observeProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id")
    fun observeProject(id: String): Flow<ProjectEntity?>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun getProject(id: String): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertProject(project: ProjectEntity)

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Query("UPDATE projects SET status = :status, lastError = :error, updatedAtEpochMs = :updatedAt WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, error: String?, updatedAt: Long)

    @Query("UPDATE projects SET status = 'INTERRUPTED', updatedAtEpochMs = :updatedAt WHERE status = 'RECORDING'")
    suspend fun markRecordingProjectsInterrupted(updatedAt: Long)

    @Insert
    suspend fun insertEvent(event: TimelineEventEntity)

    @Query("SELECT * FROM timeline_events WHERE projectId = :projectId ORDER BY finalTimeNanos, id")
    suspend fun getEvents(projectId: String): List<TimelineEventEntity>

    @Query("SELECT * FROM caption_cues WHERE projectId = :projectId ORDER BY startMs, id")
    suspend fun getCaptionCues(projectId: String): List<CaptionCueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCaptionCue(cue: CaptionCueEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCaptionCues(cues: List<CaptionCueEntity>)

    @Query("DELETE FROM caption_cues WHERE projectId = :projectId")
    suspend fun deleteCaptionCues(projectId: String)

    @Query("DELETE FROM caption_cues WHERE id = :id")
    suspend fun deleteCaptionCue(id: String)

    @Query("SELECT * FROM edit_clips WHERE projectId = :projectId ORDER BY ordinal")
    suspend fun getEditClips(projectId: String): List<EditClipEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEditClips(clips: List<EditClipEntity>)

    @Query("DELETE FROM edit_clips WHERE projectId = :projectId")
    suspend fun deleteEditClips(projectId: String)

    @Transaction
    suspend fun replaceEditClips(projectId: String, clips: List<EditClipEntity>) {
        deleteEditClips(projectId)
        if (clips.isNotEmpty()) insertEditClips(clips)
    }

    @Transaction
    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProject(id: String)
}
