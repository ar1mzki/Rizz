package com.example.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiStudioEngine
import com.example.data.local.ClipForgeDatabase
import com.example.data.local.ClipForgeRepository
import com.example.data.local.SavedClipProject
import com.example.data.local.SavedSceneProject
import com.example.data.local.StudioPreferences
import com.example.domain.AspectRatioPreset
import com.example.domain.CameraMotion
import com.example.domain.CaptionCue
import com.example.domain.CaptionStyle
import com.example.domain.EditStyle
import com.example.domain.ExportPlatform
import com.example.domain.ExportedVideoItem
import com.example.domain.MusicTrackPreset
import com.example.domain.NicheType
import com.example.domain.PacingMode
import com.example.domain.SourceVideoInfo
import com.example.domain.StoryboardScene
import com.example.domain.TransitionStyle
import com.example.domain.VideoClipSegment
import com.example.media.Media3ExportEngine
import com.example.media.MediaMetadataHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "ClipForgeViewModel"

sealed interface AiOpState {
    data object Idle : AiOpState
    data class Loading(val label: String) : AiOpState
    data class Error(val message: String) : AiOpState
    data class Success(val message: String) : AiOpState
}

data class ClipperUiState(
    val projectId: String = UUID.randomUUID().toString(),
    val sourceVideo: SourceVideoInfo? = null,
    val niche: NicheType = NicheType.WHOP_CLIPPING,
    val editStyle: EditStyle = EditStyle.VIRAL_EDIT,
    val pacingMode: PacingMode = PacingMode.DYNAMIC_MIX,
    val transition: TransitionStyle = TransitionStyle.ZOOM_PUNCH,
    val captionStyle: CaptionStyle = CaptionStyle.HORMOZI_POP,
    val musicPreset: MusicTrackPreset = MusicTrackPreset.PHONK_DRIVE,
    val customAudioUri: String? = null,
    val desiredClipCount: Int = 10,
    val creatorNotes: String = "",
    val clips: List<VideoClipSegment> = emptyList(),
    val selectedClipId: String? = null,
    val platformTitle: String = "",
    val hashtags: String = "#fyp #whop #clipping #viral",
    val aiState: AiOpState = AiOpState.Idle
)

data class SceneStudioUiState(
    val projectId: String = UUID.randomUUID().toString(),
    val projectTitle: String = "Viral Scene Reel",
    val niche: NicheType = NicheType.VIRAL_ANIMATION,
    val storyConcept: String = "",
    val visualStyleNotes: String = "",
    val desiredSceneCount: Int = 4,
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.VERTICAL_9_16,
    val captionStyle: CaptionStyle = CaptionStyle.MEME_IMPACT,
    val musicPreset: MusicTrackPreset = MusicTrackPreset.CINEMATIC_RISE,
    val customAudioUri: String? = null,
    val scenes: List<StoryboardScene> = listOf(
        StoryboardScene(
            id = UUID.randomUUID().toString(),
            index = 1,
            prompt = "",
            captionText = "",
            durationMs = 3500L,
            cameraMotion = CameraMotion.ZOOM_IN,
            transition = TransitionStyle.FLASH_CUT
        )
    ),
    val hashtags: String = "#animation #meme #viral #Shorts",
    val storyboardAiState: AiOpState = AiOpState.Idle
)

data class ExportUiState(
    val targetPlatform: ExportPlatform = ExportPlatform.TIKTOK,
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.VERTICAL_9_16,
    val captionStyle: CaptionStyle = CaptionStyle.HORMOZI_POP,
    val musicPreset: MusicTrackPreset = MusicTrackPreset.PHONK_DRIVE,
    val customAudioUri: String? = null,
    val isExporting: Boolean = false,
    val currentTitle: String = "",
    val currentIndex: Int = 0,
    val totalCount: Int = 0,
    val progress: Float = 0f,
    val errorMessage: String? = null,
    val statusMessage: String? = null
)

class ClipForgeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ClipForgeRepository(
        context = application,
        dao = ClipForgeDatabase.getInstance(application).clipForgeDao()
    )
    private val aiEngine = GeminiStudioEngine()

    val preferences: StateFlow<StudioPreferences> = repository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StudioPreferences())

    val savedClipProjects: StateFlow<List<SavedClipProject>> = repository.clipProjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedSceneProjects: StateFlow<List<SavedSceneProject>> = repository.sceneProjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val exportedVideos: StateFlow<List<ExportedVideoItem>> = repository.exportedVideos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _clipperState = MutableStateFlow(ClipperUiState())
    val clipperState: StateFlow<ClipperUiState> = _clipperState.asStateFlow()

    private val _sceneState = MutableStateFlow(SceneStudioUiState())
    val sceneState: StateFlow<SceneStudioUiState> = _sceneState.asStateFlow()

    private val _exportState = MutableStateFlow(ExportUiState())
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    // --- Clipper Actions ---

    fun selectSourceVideo(uri: Uri) {
        viewModelScope.launch {
            _clipperState.update { it.copy(aiState = AiOpState.Loading("Inspecting video metadata...")) }
            try {
                val info = MediaMetadataHelper.inspectVideo(getApplication(), uri)
                _clipperState.update {
                    it.copy(
                        projectId = UUID.randomUUID().toString(),
                        sourceVideo = info,
                        platformTitle = info.displayName.substringBeforeLast('.'),
                        clips = emptyList(),
                        selectedClipId = null,
                        aiState = AiOpState.Idle
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to inspect source video", e)
                _clipperState.update {
                    it.copy(aiState = AiOpState.Error(e.localizedMessage ?: "Failed to read video."))
                }
            }
        }
    }

    fun updateClipperNiche(niche: NicheType) {
        _clipperState.update { it.copy(niche = niche) }
        viewModelScope.launch { repository.savePreferences(niche = niche) }
    }

    fun updateClipperEditStyle(style: EditStyle) = _clipperState.update { state ->
        state.copy(
            editStyle = style,
            clips = state.clips.map { it.copy(editStyle = style) }
        )
    }

    fun updateClipperPacing(mode: PacingMode) = _clipperState.update { state ->
        state.copy(
            pacingMode = mode,
            clips = state.clips.mapIndexed { idx, clip ->
                val pace = if (mode == PacingMode.DYNAMIC_MIX) {
                    listOf(1.1f, 1.25f, 1.0f, 1.35f, 1.15f)[idx % 5]
                } else mode.defaultSpeed
                clip.copy(speed = pace)
            }
        )
    }

    fun updateClipperTransition(transition: TransitionStyle) = _clipperState.update { state ->
        state.copy(
            transition = transition,
            clips = state.clips.map { it.copy(transition = transition) }
        )
    }

    fun updateClipperCaptionStyle(style: CaptionStyle) {
        _clipperState.update { it.copy(captionStyle = style) }
        _exportState.update { it.copy(captionStyle = style) }
        viewModelScope.launch { repository.savePreferences(captionStyle = style) }
    }

    fun updateClipperMusic(preset: MusicTrackPreset, customUri: Uri? = null) {
        _clipperState.update {
            it.copy(
                musicPreset = preset,
                customAudioUri = customUri?.toString() ?: it.customAudioUri
            )
        }
        _exportState.update {
            it.copy(
                musicPreset = preset,
                customAudioUri = customUri?.toString() ?: it.customAudioUri
            )
        }
    }

    fun updateDesiredClipCount(count: Int) = _clipperState.update {
        it.copy(desiredClipCount = count.coerceIn(1, 10))
    }

    fun updateCreatorNotes(notes: String) = _clipperState.update {
        it.copy(creatorNotes = notes)
    }

    fun quickSplitClipsEvenly() {
        val state = _clipperState.value
        val source = state.sourceVideo ?: return
        val count = state.desiredClipCount.coerceIn(1, 10)
        val segLen = (source.durationMs / count).coerceAtLeast(1_500L)
        val generated = (0 until count).map { idx ->
            val start = (idx * segLen).coerceAtMost((source.durationMs - 1_500L).coerceAtLeast(0L))
            val end = if (idx == count - 1) source.durationMs else ((idx + 1) * segLen).coerceAtMost(source.durationMs)
            val pace = if (state.pacingMode == PacingMode.DYNAMIC_MIX) {
                listOf(1.15f, 1.3f, 1.0f, 1.4f, 1.2f)[idx % 5]
            } else state.pacingMode.defaultSpeed
            val relDur = (end - start).coerceAtLeast(1000L)
            VideoClipSegment(
                id = UUID.randomUUID().toString(),
                index = idx + 1,
                title = "Clip #${idx + 1}",
                startMs = start,
                endMs = end,
                speed = pace,
                viralScore = 82 + (idx % 14),
                hookOverlay = "PART ${idx + 1}: WATCH THIS",
                transition = state.transition,
                editStyle = state.editStyle,
                captions = listOf(
                    CaptionCue(0L, relDur / 2, "Key moment #${idx + 1}", "moment"),
                    CaptionCue(relDur / 2, relDur, "Wait for the twist", "twist")
                ),
                isSelectedForExport = true
            )
        }
        _clipperState.update {
            it.copy(
                clips = generated,
                selectedClipId = generated.firstOrNull()?.id,
                aiState = AiOpState.Success("Split into ${generated.size} clips.")
            )
        }
        persistCurrentClipProject()
    }

    fun runAiAutoClipAndCaption() {
        val state = _clipperState.value
        val source = state.sourceVideo ?: return
        val platform = _exportState.value.targetPlatform

        viewModelScope.launch {
            _clipperState.update {
                it.copy(aiState = AiOpState.Loading("Sampling keyframes & planning ${state.desiredClipCount} viral clips with Gemini..."))
            }
            try {
                val uri = Uri.parse(source.uriString)
                val frames = MediaMetadataHelper.extractSampledFrames(
                    context = getApplication(),
                    uri = uri,
                    durationMs = source.durationMs,
                    count = 4
                )
                val plan = aiEngine.planViralClips(
                    videoDurationMs = source.durationMs,
                    desiredClipCount = state.desiredClipCount,
                    niche = state.niche,
                    editStyle = state.editStyle,
                    pacingMode = state.pacingMode,
                    platform = platform,
                    creatorNotes = state.creatorNotes,
                    sampledFrames = frames
                )
                frames.forEach { it.recycle() }

                _clipperState.update {
                    it.copy(
                        clips = plan.clips,
                        selectedClipId = plan.clips.firstOrNull()?.id,
                        platformTitle = plan.platformTitle,
                        hashtags = plan.hashtags,
                        aiState = AiOpState.Success("AI generated ${plan.clips.size} clips with hooks & auto-captions.")
                    )
                }
                persistCurrentClipProject()
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI auto-clip timed out", e)
                _clipperState.update {
                    it.copy(aiState = AiOpState.Error("Gemini clip planning timed out. Please retry."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI auto-clip failed", e)
                _clipperState.update {
                    it.copy(aiState = AiOpState.Error(e.localizedMessage ?: "AI auto-clip failed."))
                }
            }
        }
    }

    fun regenerateClipCaptionsWithAi(clipId: String) {
        val state = _clipperState.value
        val source = state.sourceVideo ?: return
        val clip = state.clips.firstOrNull { it.id == clipId } ?: return
        val platform = _exportState.value.targetPlatform

        viewModelScope.launch {
            _clipperState.update { it.copy(aiState = AiOpState.Loading("Generating AI auto-captions for ${clip.title}...")) }
            try {
                val frame = MediaMetadataHelper.extractSingleFrame(
                    context = getApplication(),
                    uri = Uri.parse(source.uriString),
                    timeMs = (clip.startMs + clip.endMs) / 2
                )
                val (hook, hashtags, cues) = aiEngine.generateAutoCaptionsForClip(
                    clip = clip,
                    niche = state.niche,
                    platform = platform,
                    contextNotes = state.creatorNotes,
                    frameBitmap = frame
                )
                frame?.recycle()

                _clipperState.update { current ->
                    current.copy(
                        hashtags = hashtags,
                        clips = current.clips.map {
                            if (it.id == clipId) it.copy(hookOverlay = hook, captions = cues) else it
                        },
                        aiState = AiOpState.Success("Updated auto-captions for ${clip.title}.")
                    )
                }
                persistCurrentClipProject()
            } catch (e: TimeoutCancellationException) {
                _clipperState.update { it.copy(aiState = AiOpState.Error("Caption generation timed out.")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Caption regeneration failed", e)
                _clipperState.update {
                    it.copy(aiState = AiOpState.Error(e.localizedMessage ?: "Auto-captioning failed."))
                }
            }
        }
    }

    fun selectClip(clipId: String) = _clipperState.update { it.copy(selectedClipId = clipId) }

    fun toggleClipSelectedForExport(clipId: String) {
        _clipperState.update { state ->
            state.copy(
                clips = state.clips.map {
                    if (it.id == clipId) it.copy(isSelectedForExport = !it.isSelectedForExport) else it
                }
            )
        }
        persistCurrentClipProject()
    }

    fun updateClip(updated: VideoClipSegment) {
        _clipperState.update { state ->
            state.copy(clips = state.clips.map { if (it.id == updated.id) updated else it })
        }
        persistCurrentClipProject()
    }

    fun loadSavedClipProject(project: SavedClipProject) {
        _clipperState.update {
            it.copy(
                projectId = project.id,
                sourceVideo = SourceVideoInfo(
                    uriString = project.sourceUri,
                    displayName = project.name,
                    durationMs = project.sourceDurationMs,
                    width = 1080,
                    height = 1920
                ),
                niche = project.niche,
                platformTitle = project.name,
                clips = project.clips,
                selectedClipId = project.clips.firstOrNull()?.id,
                aiState = AiOpState.Idle
            )
        }
    }

    private fun persistCurrentClipProject() {
        val state = _clipperState.value
        val source = state.sourceVideo ?: return
        if (state.clips.isEmpty()) return
        viewModelScope.launch {
            repository.saveClipProject(
                id = state.projectId,
                name = state.platformTitle.ifBlank { source.displayName },
                sourceUri = source.uriString,
                sourceDurationMs = source.durationMs,
                niche = state.niche,
                clips = state.clips
            )
        }
    }

    // --- Scene Studio Actions ---

    fun updateSceneNiche(niche: NicheType) = _sceneState.update { it.copy(niche = niche) }
    fun updateStoryConcept(concept: String) = _sceneState.update { it.copy(storyConcept = concept) }
    fun updateVisualStyleNotes(notes: String) = _sceneState.update { it.copy(visualStyleNotes = notes) }
    fun updateDesiredSceneCount(count: Int) = _sceneState.update { it.copy(desiredSceneCount = count.coerceIn(2, 10)) }
    fun updateSceneAspectRatio(ratio: AspectRatioPreset) {
        _sceneState.update { it.copy(aspectRatio = ratio) }
        _exportState.update { it.copy(aspectRatio = ratio) }
    }
    fun updateSceneCaptionStyle(style: CaptionStyle) {
        _sceneState.update { it.copy(captionStyle = style) }
        _exportState.update { it.copy(captionStyle = style) }
    }
    fun updateSceneMusic(preset: MusicTrackPreset, customUri: Uri? = null) {
        _sceneState.update {
            it.copy(
                musicPreset = preset,
                customAudioUri = customUri?.toString() ?: it.customAudioUri
            )
        }
        _exportState.update {
            it.copy(
                musicPreset = preset,
                customAudioUri = customUri?.toString() ?: it.customAudioUri
            )
        }
    }

    fun updateSceneProjectTitle(title: String) = _sceneState.update { it.copy(projectTitle = title) }

    fun addBlankScene() {
        _sceneState.update { state ->
            if (state.scenes.size >= 10) return@update state
            val nextIdx = state.scenes.size + 1
            val newScene = StoryboardScene(
                id = UUID.randomUUID().toString(),
                index = nextIdx,
                prompt = "",
                captionText = "",
                durationMs = 3500L,
                cameraMotion = CameraMotion.entries[nextIdx % CameraMotion.entries.size],
                transition = TransitionStyle.FLASH_CUT
            )
            state.copy(scenes = state.scenes + newScene)
        }
    }

    fun updateSceneItem(updated: StoryboardScene) {
        _sceneState.update { state ->
            state.copy(scenes = state.scenes.map { if (it.id == updated.id) updated else it })
        }
        persistCurrentSceneProject()
    }

    fun removeSceneItem(sceneId: String) {
        _sceneState.update { state ->
            if (state.scenes.size <= 1) return@update state
            val remaining = state.scenes.filterNot { it.id == sceneId }
                .mapIndexed { idx, s -> s.copy(index = idx + 1) }
            state.copy(scenes = remaining)
        }
        persistCurrentSceneProject()
    }

    fun expandConceptIntoScenesWithAi() {
        val state = _sceneState.value
        if (state.storyConcept.isBlank()) {
            _sceneState.update { it.copy(storyboardAiState = AiOpState.Error("Enter a story or meme concept first.")) }
            return
        }
        viewModelScope.launch {
            _sceneState.update {
                it.copy(storyboardAiState = AiOpState.Loading("Directing ${state.desiredSceneCount} scenes with Gemini..."))
            }
            try {
                val plan = aiEngine.expandPromptToScenes(
                    storyConcept = state.storyConcept,
                    niche = state.niche,
                    sceneCount = state.desiredSceneCount,
                    visualStyleNotes = state.visualStyleNotes
                )
                _sceneState.update {
                    it.copy(
                        projectTitle = plan.projectTitle,
                        scenes = plan.scenes,
                        hashtags = plan.hashtags,
                        storyboardAiState = AiOpState.Success("Generated ${plan.scenes.size} scenes. Render each scene visual or pick images.")
                    )
                }
                persistCurrentSceneProject()
            } catch (e: TimeoutCancellationException) {
                _sceneState.update {
                    it.copy(storyboardAiState = AiOpState.Error("Storyboard generation timed out. Please retry."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scene expansion failed", e)
                _sceneState.update {
                    it.copy(storyboardAiState = AiOpState.Error(e.localizedMessage ?: "Storyboard generation failed."))
                }
            }
        }
    }

    fun generateVisualForScene(sceneId: String) {
        val state = _sceneState.value
        val target = state.scenes.firstOrNull { it.id == sceneId } ?: return
        if (target.prompt.isBlank()) {
            updateSceneItem(target.copy(imageError = "Enter a visual prompt for Scene ${target.index} first."))
            return
        }
        viewModelScope.launch {
            updateSceneItem(target.copy(isGeneratingImage = true, imageError = null))
            try {
                val bitmap = aiEngine.generateSceneFrame(
                    scenePrompt = target.prompt,
                    niche = state.niche,
                    aspectRatio = state.aspectRatio
                )
                val savedPath = MediaMetadataHelper.saveBitmapToSceneFile(getApplication(), bitmap, target.id)
                bitmap.recycle()
                val latest = _sceneState.value.scenes.firstOrNull { it.id == sceneId } ?: target
                updateSceneItem(
                    latest.copy(
                        imagePath = savedPath,
                        isGeneratingImage = false,
                        imageError = null
                    )
                )
            } catch (e: TimeoutCancellationException) {
                val latest = _sceneState.value.scenes.firstOrNull { it.id == sceneId } ?: target
                updateSceneItem(
                    latest.copy(
                        isGeneratingImage = false,
                        imageError = "Image generation timed out after 60s."
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scene image generation failed", e)
                val latest = _sceneState.value.scenes.firstOrNull { it.id == sceneId } ?: target
                updateSceneItem(
                    latest.copy(
                        isGeneratingImage = false,
                        imageError = e.localizedMessage ?: "Scene image generation failed."
                    )
                )
            }
        }
    }

    fun generateAllPendingSceneVisuals() {
        val pending = _sceneState.value.scenes.filter { it.prompt.isNotBlank() && it.imagePath.isNullOrBlank() }
        if (pending.isEmpty()) return
        viewModelScope.launch {
            for (scene in pending) {
                val latest = _sceneState.value.scenes.firstOrNull { it.id == scene.id } ?: continue
                if (!latest.imagePath.isNullOrBlank()) continue
                updateSceneItem(latest.copy(isGeneratingImage = true, imageError = null))
                try {
                    val bitmap = aiEngine.generateSceneFrame(
                        scenePrompt = latest.prompt,
                        niche = _sceneState.value.niche,
                        aspectRatio = _sceneState.value.aspectRatio
                    )
                    val path = MediaMetadataHelper.saveBitmapToSceneFile(getApplication(), bitmap, latest.id)
                    bitmap.recycle()
                    val current = _sceneState.value.scenes.firstOrNull { it.id == scene.id } ?: latest
                    updateSceneItem(current.copy(imagePath = path, isGeneratingImage = false, imageError = null))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Batch scene visual generation failed on scene ${scene.index}", e)
                    val current = _sceneState.value.scenes.firstOrNull { it.id == scene.id } ?: latest
                    updateSceneItem(
                        current.copy(
                            isGeneratingImage = false,
                            imageError = e.localizedMessage ?: "Generation failed."
                        )
                    )
                }
            }
        }
    }

    fun attachPickedImageToScene(sceneId: String, uri: Uri) {
        viewModelScope.launch {
            try {
                val path = MediaMetadataHelper.copyUriToSceneFile(getApplication(), uri, sceneId)
                val latest = _sceneState.value.scenes.firstOrNull { it.id == sceneId } ?: return@launch
                updateSceneItem(latest.copy(imagePath = path, isGeneratingImage = false, imageError = null))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val latest = _sceneState.value.scenes.firstOrNull { it.id == sceneId } ?: return@launch
                updateSceneItem(latest.copy(imageError = e.localizedMessage ?: "Unable to load picked image."))
            }
        }
    }

    fun loadSavedSceneProject(project: SavedSceneProject) {
        _sceneState.update {
            it.copy(
                projectId = project.id,
                projectTitle = project.title,
                niche = project.niche,
                scenes = project.scenes,
                storyboardAiState = AiOpState.Idle
            )
        }
    }

    private fun persistCurrentSceneProject() {
        val state = _sceneState.value
        viewModelScope.launch {
            repository.saveSceneProject(
                id = state.projectId,
                title = state.projectTitle,
                niche = state.niche,
                scenes = state.scenes
            )
        }
    }

    // --- Export Pipeline Actions ---

    fun updateExportPlatform(platform: ExportPlatform) {
        _exportState.update {
            it.copy(
                targetPlatform = platform,
                aspectRatio = platform.defaultAspectRatio
            )
        }
        viewModelScope.launch { repository.savePreferences(platform = platform) }
    }

    fun updateExportAspectRatio(ratio: AspectRatioPreset) =
        _exportState.update { it.copy(aspectRatio = ratio) }

    fun updateExportCaptionStyle(style: CaptionStyle) {
        _exportState.update { it.copy(captionStyle = style) }
        viewModelScope.launch { repository.savePreferences(captionStyle = style) }
    }

    fun updateExportMusic(preset: MusicTrackPreset, customUri: Uri? = null) =
        _exportState.update {
            it.copy(
                musicPreset = preset,
                customAudioUri = customUri?.toString() ?: it.customAudioUri
            )
        }

    fun clearExportFeedback() = _exportState.update { it.copy(errorMessage = null, statusMessage = null) }

    fun exportSelectedClipsBatch() {
        val clipState = _clipperState.value
        val source = clipState.sourceVideo
        if (source == null) {
            _exportState.update { it.copy(errorMessage = "Select a source video in Auto-Clip first.") }
            return
        }
        val selected = clipState.clips.filter { it.isSelectedForExport }
        if (selected.isEmpty()) {
            _exportState.update { it.copy(errorMessage = "Select at least one clip to export.") }
            return
        }
        val exp = _exportState.value
        if (exp.isExporting) return

        viewModelScope.launch {
            _exportState.update {
                it.copy(
                    isExporting = true,
                    totalCount = selected.size,
                    currentIndex = 0,
                    progress = 0f,
                    errorMessage = null,
                    statusMessage = "Rendering ${selected.size} clip(s) for ${exp.targetPlatform.label}..."
                )
            }
            try {
                val sourceUri = Uri.parse(source.uriString)
                val customAudio = exp.customAudioUri?.let { Uri.parse(it) }
                selected.forEachIndexed { idx, clip ->
                    _exportState.update {
                        it.copy(
                            currentIndex = idx + 1,
                            currentTitle = clip.title,
                            progress = 0f
                        )
                    }
                    val exported = Media3ExportEngine.exportClip(
                        context = getApplication(),
                        sourceVideoUri = sourceUri,
                        clip = clip,
                        platform = exp.targetPlatform,
                        aspectRatio = exp.aspectRatio,
                        captionStyle = exp.captionStyle,
                        musicPreset = exp.musicPreset,
                        customAudioUri = customAudio,
                        hashtags = clipState.hashtags.ifBlank { exp.targetPlatform.defaultHashtags },
                        onProgress = { p ->
                            _exportState.update { it.copy(progress = p) }
                        }
                    )
                    repository.recordExportedVideo(exported)
                }
                _exportState.update {
                    it.copy(
                        isExporting = false,
                        progress = 1f,
                        statusMessage = "Exported ${selected.size} formatted MP4 clip(s) ready for ${exp.targetPlatform.label}!"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Batch clip export failed", e)
                _exportState.update {
                    it.copy(
                        isExporting = false,
                        errorMessage = e.localizedMessage ?: "Export failed."
                    )
                }
            }
        }
    }

    fun exportSceneStoryboardVideo() {
        val sceneState = _sceneState.value
        val exp = _exportState.value
        if (exp.isExporting) return

        val readyCount = sceneState.scenes.count { !it.imagePath.isNullOrBlank() }
        if (readyCount == 0) {
            _exportState.update {
                it.copy(errorMessage = "Render or attach at least 1 scene visual in Scene Studio first.")
            }
            return
        }

        viewModelScope.launch {
            _exportState.update {
                it.copy(
                    isExporting = true,
                    totalCount = 1,
                    currentIndex = 1,
                    currentTitle = sceneState.projectTitle,
                    progress = 0f,
                    errorMessage = null,
                    statusMessage = "Assembling $readyCount scene(s) into ${exp.aspectRatio.label} MP4..."
                )
            }
            try {
                val customAudio = (exp.customAudioUri ?: sceneState.customAudioUri)?.let { Uri.parse(it) }
                val exported = Media3ExportEngine.exportSceneStoryboard(
                    context = getApplication(),
                    projectTitle = sceneState.projectTitle,
                    scenes = sceneState.scenes,
                    platform = exp.targetPlatform,
                    aspectRatio = exp.aspectRatio,
                    captionStyle = exp.captionStyle,
                    musicPreset = exp.musicPreset,
                    customAudioUri = customAudio,
                    hashtags = sceneState.hashtags.ifBlank { exp.targetPlatform.defaultHashtags },
                    onProgress = { p ->
                        _exportState.update { it.copy(progress = p) }
                    }
                )
                repository.recordExportedVideo(exported)
                _exportState.update {
                    it.copy(
                        isExporting = false,
                        progress = 1f,
                        statusMessage = "Scene reel '${exported.title}' exported for ${exp.targetPlatform.label}!"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scene storyboard export failed", e)
                _exportState.update {
                    it.copy(
                        isExporting = false,
                        errorMessage = e.localizedMessage ?: "Scene export failed."
                    )
                }
            }
        }
    }

    fun saveExportToGallery(item: ExportedVideoItem) {
        viewModelScope.launch {
            try {
                Media3ExportEngine.saveToDeviceGallery(getApplication(), item.filePath, item.title)
                _exportState.update {
                    it.copy(statusMessage = "Saved '${item.title}' to Movies/ClipForge gallery.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _exportState.update {
                    it.copy(errorMessage = e.localizedMessage ?: "Failed to save to gallery.")
                }
            }
        }
    }

    fun shareExportToPlatform(item: ExportedVideoItem, platform: ExportPlatform) {
        val text = "${item.title}\n\n${item.captionSummary}\n\n${item.hashtags}"
        Media3ExportEngine.shareVideoToPlatform(
            context = getApplication(),
            filePath = item.filePath,
            platform = platform,
            captionWithHashtags = text
        )
    }

    fun copyMetadataToClipboard(item: ExportedVideoItem) {
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = "${item.title}\n${item.captionSummary}\n${item.hashtags}"
        cm.setPrimaryClip(ClipData.newPlainText("ClipForge Caption", text))
        _exportState.update { it.copy(statusMessage = "Copied viral title & hashtags to clipboard.") }
    }

    fun deleteExport(id: String) {
        viewModelScope.launch { repository.deleteExportedVideo(id) }
    }
}
