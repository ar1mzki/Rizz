package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "clip_projects")
data class ClipProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val sourceUri: String,
    val sourceDurationMs: Long,
    val nicheName: String,
    val clipCount: Int,
    val clipsJson: String,
    val updatedAtMs: Long
)

@Entity(tableName = "scene_projects")
data class SceneProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val nicheName: String,
    val scenesJson: String,
    val updatedAtMs: Long
)

@Entity(tableName = "exported_videos")
data class ExportedVideoEntity(
    @PrimaryKey val id: String,
    val title: String,
    val filePath: String,
    val platformName: String,
    val aspectRatioName: String,
    val durationMs: Long,
    val fileSizeBytes: Long,
    val captionSummary: String,
    val hashtags: String,
    val createdAtMs: Long
)
