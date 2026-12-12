package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ClipForgeDao {
    @Query("SELECT * FROM clip_projects ORDER BY updatedAtMs DESC")
    fun observeClipProjects(): Flow<List<ClipProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClipProject(project: ClipProjectEntity)

    @Query("DELETE FROM clip_projects WHERE id = :id")
    suspend fun deleteClipProject(id: String)

    @Query("SELECT * FROM scene_projects ORDER BY updatedAtMs DESC")
    fun observeSceneProjects(): Flow<List<SceneProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSceneProject(project: SceneProjectEntity)

    @Query("DELETE FROM scene_projects WHERE id = :id")
    suspend fun deleteSceneProject(id: String)

    @Query("SELECT * FROM exported_videos ORDER BY createdAtMs DESC")
    fun observeExportedVideos(): Flow<List<ExportedVideoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExportedVideo(video: ExportedVideoEntity)

    @Query("DELETE FROM exported_videos WHERE id = :id")
    suspend fun deleteExportedVideo(id: String)
}
