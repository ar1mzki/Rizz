package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AspectRatioPreset
import com.example.domain.CaptionStyle
import com.example.domain.ExportPlatform
import com.example.domain.ExportedVideoItem
import com.example.domain.NicheType
import com.example.domain.StoryboardScene
import com.example.domain.VideoClipSegment
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.studioPrefs by preferencesDataStore(name = "clipforge_prefs")

data class StudioPreferences(
    val defaultNiche: NicheType = NicheType.WHOP_CLIPPING,
    val defaultPlatform: ExportPlatform = ExportPlatform.TIKTOK,
    val defaultCaptionStyle: CaptionStyle = CaptionStyle.HORMOZI_POP
)

data class SavedClipProject(
    val id: String,
    val name: String,
    val sourceUri: String,
    val sourceDurationMs: Long,
    val niche: NicheType,
    val clips: List<VideoClipSegment>,
    val updatedAtMs: Long
)

data class SavedSceneProject(
    val id: String,
    val title: String,
    val niche: NicheType,
    val scenes: List<StoryboardScene>,
    val updatedAtMs: Long
)

class ClipForgeRepository(
    private val context: Context,
    private val dao: ClipForgeDao
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val keyNiche = stringPreferencesKey("default_niche")
    private val keyPlatform = stringPreferencesKey("default_platform")
    private val keyCaptionStyle = stringPreferencesKey("default_caption_style")

    val preferences: Flow<StudioPreferences> = context.studioPrefs.data.map { prefs ->
        StudioPreferences(
            defaultNiche = prefs[keyNiche]?.let { runCatching { NicheType.valueOf(it) }.getOrNull() }
                ?: NicheType.WHOP_CLIPPING,
            defaultPlatform = prefs[keyPlatform]?.let { runCatching { ExportPlatform.valueOf(it) }.getOrNull() }
                ?: ExportPlatform.TIKTOK,
            defaultCaptionStyle = prefs[keyCaptionStyle]?.let { runCatching { CaptionStyle.valueOf(it) }.getOrNull() }
                ?: CaptionStyle.HORMOZI_POP
        )
    }

    suspend fun savePreferences(
        niche: NicheType? = null,
        platform: ExportPlatform? = null,
        captionStyle: CaptionStyle? = null
    ) {
        context.studioPrefs.edit { prefs ->
            niche?.let { prefs[keyNiche] = it.name }
            platform?.let { prefs[keyPlatform] = it.name }
            captionStyle?.let { prefs[keyCaptionStyle] = it.name }
        }
    }

    val clipProjects: Flow<List<SavedClipProject>> = dao.observeClipProjects().map { list ->
        list.map { entity ->
            val clips = runCatching {
                json.decodeFromString<List<VideoClipSegment>>(entity.clipsJson)
            }.getOrDefault(emptyList())
            val niche = runCatching { NicheType.valueOf(entity.nicheName) }.getOrDefault(NicheType.WHOP_CLIPPING)
            SavedClipProject(
                id = entity.id,
                name = entity.name,
                sourceUri = entity.sourceUri,
                sourceDurationMs = entity.sourceDurationMs,
                niche = niche,
                clips = clips,
                updatedAtMs = entity.updatedAtMs
            )
        }
    }

    suspend fun saveClipProject(
        id: String,
        name: String,
        sourceUri: String,
        sourceDurationMs: Long,
        niche: NicheType,
        clips: List<VideoClipSegment>
    ) {
        dao.upsertClipProject(
            ClipProjectEntity(
                id = id,
                name = name,
                sourceUri = sourceUri,
                sourceDurationMs = sourceDurationMs,
                nicheName = niche.name,
                clipCount = clips.size,
                clipsJson = json.encodeToString(clips),
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteClipProject(id: String) = dao.deleteClipProject(id)

    val sceneProjects: Flow<List<SavedSceneProject>> = dao.observeSceneProjects().map { list ->
        list.map { entity ->
            val scenes = runCatching {
                json.decodeFromString<List<StoryboardScene>>(entity.scenesJson)
            }.getOrDefault(emptyList())
            val niche = runCatching { NicheType.valueOf(entity.nicheName) }.getOrDefault(NicheType.VIRAL_ANIMATION)
            SavedSceneProject(
                id = entity.id,
                title = entity.title,
                niche = niche,
                scenes = scenes,
                updatedAtMs = entity.updatedAtMs
            )
        }
    }

    suspend fun saveSceneProject(
        id: String,
        title: String,
        niche: NicheType,
        scenes: List<StoryboardScene>
    ) {
        dao.upsertSceneProject(
            SceneProjectEntity(
                id = id,
                title = title,
                nicheName = niche.name,
                scenesJson = json.encodeToString(scenes),
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteSceneProject(id: String) = dao.deleteSceneProject(id)

    val exportedVideos: Flow<List<ExportedVideoItem>> = dao.observeExportedVideos().map { list ->
        list.map { entity ->
            ExportedVideoItem(
                id = entity.id,
                title = entity.title,
                filePath = entity.filePath,
                platform = runCatching { ExportPlatform.valueOf(entity.platformName) }
                    .getOrDefault(ExportPlatform.TIKTOK),
                aspectRatio = runCatching { AspectRatioPreset.valueOf(entity.aspectRatioName) }
                    .getOrDefault(AspectRatioPreset.VERTICAL_9_16),
                durationMs = entity.durationMs,
                fileSizeBytes = entity.fileSizeBytes,
                captionSummary = entity.captionSummary,
                hashtags = entity.hashtags,
                createdAtMs = entity.createdAtMs
            )
        }
    }

    suspend fun recordExportedVideo(item: ExportedVideoItem) {
        dao.insertExportedVideo(
            ExportedVideoEntity(
                id = item.id,
                title = item.title,
                filePath = item.filePath,
                platformName = item.platform.name,
                aspectRatioName = item.aspectRatio.name,
                durationMs = item.durationMs,
                fileSizeBytes = item.fileSizeBytes,
                captionSummary = item.captionSummary,
                hashtags = item.hashtags,
                createdAtMs = item.createdAtMs
            )
        )
    }

    suspend fun deleteExportedVideo(id: String) = dao.deleteExportedVideo(id)
}
