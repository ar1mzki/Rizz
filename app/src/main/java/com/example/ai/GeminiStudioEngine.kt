package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.domain.AspectRatioPreset
import com.example.domain.CameraMotion
import com.example.domain.CaptionCue
import com.example.domain.EditStyle
import com.example.domain.ExportPlatform
import com.example.domain.NicheType
import com.example.domain.PacingMode
import com.example.domain.StoryboardScene
import com.example.domain.TransitionStyle
import com.example.domain.VideoClipSegment
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "GeminiStudioEngine"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class ViralClipPlanResult(
    val clips: List<VideoClipSegment>,
    val platformTitle: String,
    val hashtags: String
)

data class SceneStoryboardPlanResult(
    val projectTitle: String,
    val scenes: List<StoryboardScene>,
    val hashtags: String
)

class GeminiStudioEngine {

    private val clipPlanSchema = Schema.obj(
        properties = mapOf(
            "platformTitle" to Schema.string("Catchy viral title for TikTok/Shorts/Facebook"),
            "hashtags" to Schema.string("Space-separated trending hashtags"),
            "clips" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string("Short punchy clip name"),
                        "startMs" to Schema.integer("Clip start timestamp in milliseconds"),
                        "endMs" to Schema.integer("Clip end timestamp in milliseconds"),
                        "speed" to Schema.double("Playback speed multiplier between 0.85 and 1.65"),
                        "viralScore" to Schema.integer("Retention score 65 to 99"),
                        "hookOverlay" to Schema.string("Bold 2-6 word on-screen top hook banner"),
                        "transition" to Schema.enumeration(
                            values = TransitionStyle.entries.map { it.name },
                            description = "Transition style entering this clip"
                        ),
                        "captions" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "startOffsetMs" to Schema.integer("Start ms relative to clip start"),
                                    "endOffsetMs" to Schema.integer("End ms relative to clip start"),
                                    "text" to Schema.string("3 to 6 word auto-caption phrase"),
                                    "emphasisWord" to Schema.string("Single highlight word in phrase")
                                )
                            ),
                            description = "Timed auto-caption phrases for this clip"
                        )
                    )
                ),
                description = "List of viral clip segments"
            )
        )
    )

    private val sceneStoryboardSchema = Schema.obj(
        properties = mapOf(
            "projectTitle" to Schema.string("Short catchy video project title"),
            "hashtags" to Schema.string("Space-separated niche hashtags"),
            "scenes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "prompt" to Schema.string("Rich visual prompt for generating this scene frame"),
                        "captionText" to Schema.string("Short punchy subtitle or meme overlay text"),
                        "durationMs" to Schema.integer("Scene display duration in ms (2500 to 6000)"),
                        "cameraMotion" to Schema.enumeration(
                            values = CameraMotion.entries.map { it.name },
                            description = "Ken Burns camera motion for this scene"
                        ),
                        "transition" to Schema.enumeration(
                            values = TransitionStyle.entries.map { it.name },
                            description = "Transition into next scene"
                        )
                    )
                ),
                description = "Ordered scenes for the video"
            )
        )
    )

    private val captionsOnlySchema = Schema.obj(
        properties = mapOf(
            "hookOverlay" to Schema.string("Punchy 3-6 word viral hook text"),
            "hashtags" to Schema.string("Relevant trending hashtags"),
            "captions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "startOffsetMs" to Schema.integer("Start offset ms"),
                        "endOffsetMs" to Schema.integer("End offset ms"),
                        "text" to Schema.string("3 to 6 word caption line"),
                        "emphasisWord" to Schema.string("Key highlighted word")
                    )
                )
            )
        )
    )

    private fun jsonConfig(schema: Schema, level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryClipModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = jsonConfig(clipPlanSchema, ThinkingLevel.LOW)
        )
    }

    private val fallbackClipModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = jsonConfig(clipPlanSchema, ThinkingLevel.MINIMAL)
        )
    }

    private val primarySceneModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = jsonConfig(sceneStoryboardSchema, ThinkingLevel.LOW)
        )
    }

    private val fallbackSceneModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = jsonConfig(sceneStoryboardSchema, ThinkingLevel.MINIMAL)
        )
    }

    private val primaryCaptionModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = jsonConfig(captionsOnlySchema, ThinkingLevel.LOW)
        )
    }

    private val fallbackCaptionModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = jsonConfig(captionsOnlySchema, ThinkingLevel.MINIMAL)
        )
    }

    private fun createImageModel(aspectRatio: AspectRatioPreset): GenerativeModel {
        val ratio = when (aspectRatio) {
            AspectRatioPreset.VERTICAL_9_16 -> AspectRatio.PORTRAIT_9x16
            AspectRatioPreset.PORTRAIT_4_5 -> AspectRatio.PORTRAIT_3x4
            AspectRatioPreset.SQUARE_1_1 -> AspectRatio.SQUARE_1x1
            AspectRatioPreset.LANDSCAPE_16_9 -> AspectRatio.LANDSCAPE_16x9
        }
        return Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(ratio)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun planViralClips(
        videoDurationMs: Long,
        desiredClipCount: Int,
        niche: NicheType,
        editStyle: EditStyle,
        pacingMode: PacingMode,
        platform: ExportPlatform,
        creatorNotes: String,
        sampledFrames: List<Bitmap>
    ): ViralClipPlanResult {
        val safeDuration = videoDurationMs.coerceAtLeast(3_000L)
        val count = desiredClipCount.coerceIn(1, 10)
        val promptText = buildString {
            appendLine("You are an elite short-form viral video editor specializing in ${niche.label} (${niche.promptHint}).")
            appendLine("Plan exactly $count engaging short-form clips from one source video of total duration ${safeDuration}ms.")
            appendLine("Target platform: ${platform.label} (${platform.defaultAspectRatio.label}, max ${platform.maxRecommendedSec}s).")
            appendLine("Edit style: ${editStyle.label} (${editStyle.description}).")
            appendLine("Pacing mode: ${pacingMode.label} (base speed ${pacingMode.defaultSpeed}x; vary speed across clips if Dynamic Mix).")
            if (creatorNotes.isNotBlank()) {
                appendLine("Creator topic/transcript context: $creatorNotes")
            }
            if (sampledFrames.isNotEmpty()) {
                appendLine("Use the attached ${sampledFrames.size} keyframes sampled evenly across the video to tailor hooks, visual transitions, and auto-captions to what is actually shown.")
            }
            appendLine("Constraints:")
            appendLine("- Every clip MUST satisfy 0 <= startMs < endMs <= $safeDuration and (endMs - startMs) >= 1500.")
            appendLine("- Give each clip 3 to 5 timed auto-caption cues inside its relative duration [0, endMs - startMs].")
            appendLine("- Make hookOverlay ultra-punchy (2-6 words, uppercase friendly) for ${editStyle.label}.")
        }

        val inputContent = content {
            sampledFrames.take(4).forEach { frame ->
                image(frame)
            }
            text(promptText)
        }

        val jsonString = runWithFallback(primaryClipModel, fallbackClipModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(inputContent).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            error("Gemini returned an empty clip plan.")
        }

        val root = JSONObject(jsonString)
        val platformTitle = root.optString("platformTitle", "${niche.label} Viral Cut")
        val hashtags = root.optString("hashtags", platform.defaultHashtags)
        val clipsArray = root.getJSONArray("clips")

        val parsedClips = (0 until clipsArray.length()).map { idx ->
            val obj = clipsArray.getJSONObject(idx)
            val rawStart = obj.optLong("startMs", (idx * safeDuration) / count).coerceIn(0L, safeDuration - 1000L)
            val rawEnd = obj.optLong("endMs", ((idx + 1) * safeDuration) / count)
                .coerceIn(rawStart + 1000L, safeDuration)
            val rawSpeed = obj.optDouble("speed", pacingMode.defaultSpeed.toDouble())
                .toFloat()
                .coerceIn(0.75f, 1.8f)
            val transitionName = obj.optString("transition", TransitionStyle.ZOOM_PUNCH.name)
            val transition = runCatching { TransitionStyle.valueOf(transitionName) }
                .getOrDefault(TransitionStyle.ZOOM_PUNCH)

            val captionsJson = obj.optJSONArray("captions")
            val clipRelDur = (rawEnd - rawStart).coerceAtLeast(1000L)
            val captions = if (captionsJson != null) {
                (0 until captionsJson.length()).map { cIdx ->
                    val cObj = captionsJson.getJSONObject(cIdx)
                    val cStart = cObj.optLong("startOffsetMs", (cIdx * clipRelDur) / captionsJson.length().coerceAtLeast(1))
                        .coerceIn(0L, clipRelDur - 200L)
                    val cEnd = cObj.optLong("endOffsetMs", ((cIdx + 1) * clipRelDur) / captionsJson.length().coerceAtLeast(1))
                        .coerceIn(cStart + 200L, clipRelDur)
                    CaptionCue(
                        startOffsetMs = cStart,
                        endOffsetMs = cEnd,
                        text = cObj.optString("text", ""),
                        emphasisWord = cObj.optString("emphasisWord", "")
                    )
                }.filter { it.text.isNotBlank() }
            } else emptyList()

            VideoClipSegment(
                id = UUID.randomUUID().toString(),
                index = idx + 1,
                title = obj.optString("title", "Clip #${idx + 1}"),
                startMs = rawStart,
                endMs = rawEnd,
                speed = rawSpeed,
                viralScore = obj.optInt("viralScore", 88).coerceIn(60, 99),
                hookOverlay = obj.optString("hookOverlay", "WAIT FOR THE END"),
                transition = transition,
                editStyle = editStyle,
                captions = captions,
                isSelectedForExport = true
            )
        }

        return ViralClipPlanResult(
            clips = parsedClips,
            platformTitle = platformTitle,
            hashtags = hashtags
        )
    }

    suspend fun generateAutoCaptionsForClip(
        clip: VideoClipSegment,
        niche: NicheType,
        platform: ExportPlatform,
        contextNotes: String,
        frameBitmap: Bitmap?
    ): Triple<String, String, List<CaptionCue>> {
        val clipDuration = (clip.endMs - clip.startMs).coerceAtLeast(1500L)
        val prompt = buildString {
            appendLine("Generate high-retention AI auto-captions and a viral hook banner for a ${clipDuration}ms ${niche.label} clip titled '${clip.title}' for ${platform.label}.")
            if (contextNotes.isNotBlank()) {
                appendLine("Context / spoken topic: $contextNotes")
            }
            appendLine("Return 4 to 6 short punchy caption lines spanning 0ms to ${clipDuration}ms, each highlighting 1 emphasisWord.")
        }

        val input = content {
            if (frameBitmap != null) image(frameBitmap)
            text(prompt)
        }

        val jsonString = runWithFallback(primaryCaptionModel, fallbackCaptionModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(input).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val root = JSONObject(jsonString)
        val hookOverlay = root.optString("hookOverlay", clip.hookOverlay)
        val hashtags = root.optString("hashtags", platform.defaultHashtags)
        val captionsArray = root.getJSONArray("captions")
        val cues = (0 until captionsArray.length()).map { idx ->
            val cObj = captionsArray.getJSONObject(idx)
            val start = cObj.optLong("startOffsetMs", (idx * clipDuration) / captionsArray.length().coerceAtLeast(1))
                .coerceIn(0L, clipDuration - 200L)
            val end = cObj.optLong("endOffsetMs", ((idx + 1) * clipDuration) / captionsArray.length().coerceAtLeast(1))
                .coerceIn(start + 200L, clipDuration)
            CaptionCue(
                startOffsetMs = start,
                endOffsetMs = end,
                text = cObj.optString("text", ""),
                emphasisWord = cObj.optString("emphasisWord", "")
            )
        }.filter { it.text.isNotBlank() }

        return Triple(hookOverlay, hashtags, cues)
    }

    suspend fun expandPromptToScenes(
        storyConcept: String,
        niche: NicheType,
        sceneCount: Int,
        visualStyleNotes: String
    ): SceneStoryboardPlanResult {
        val count = sceneCount.coerceIn(2, 10)
        val prompt = buildString {
            appendLine("You are a viral short-form storyboard director for ${niche.label} (${niche.promptHint}).")
            appendLine("Turn this creator concept into $count sequential visual scenes ready for AI image generation and video assembly:")
            appendLine("Concept: $storyConcept")
            if (visualStyleNotes.isNotBlank()) {
                appendLine("Visual art style: $visualStyleNotes")
            }
            appendLine("Each scene needs:")
            appendLine("- prompt: vivid, self-contained image prompt describing character, expression, lighting, art style, and framing (no text overlays in the image prompt itself).")
            appendLine("- captionText: short punchy meme caption or animated story subtitle (3-10 words).")
            appendLine("- durationMs: between 2500 and 5000.")
            appendLine("- cameraMotion and transition.")
        }

        val jsonString = runWithFallback(primarySceneModel, fallbackSceneModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            error("Gemini returned an empty storyboard.")
        }

        val root = JSONObject(jsonString)
        val title = root.optString("projectTitle", "AI Scene Reel")
        val hashtags = root.optString("hashtags", "#animation #meme #viral #Shorts")
        val scenesArray = root.getJSONArray("scenes")

        val scenes = (0 until scenesArray.length()).map { idx ->
            val sObj = scenesArray.getJSONObject(idx)
            val motion = runCatching {
                CameraMotion.valueOf(sObj.optString("cameraMotion", CameraMotion.ZOOM_IN.name))
            }.getOrDefault(CameraMotion.ZOOM_IN)
            val transition = runCatching {
                TransitionStyle.valueOf(sObj.optString("transition", TransitionStyle.FLASH_CUT.name))
            }.getOrDefault(TransitionStyle.FLASH_CUT)

            StoryboardScene(
                id = UUID.randomUUID().toString(),
                index = idx + 1,
                prompt = sObj.optString("prompt", ""),
                captionText = sObj.optString("captionText", ""),
                durationMs = sObj.optLong("durationMs", 3500L).coerceIn(2000L, 8000L),
                cameraMotion = motion,
                transition = transition
            )
        }

        return SceneStoryboardPlanResult(
            projectTitle = title,
            scenes = scenes,
            hashtags = hashtags
        )
    }

    suspend fun generateSceneFrame(
        scenePrompt: String,
        niche: NicheType,
        aspectRatio: AspectRatioPreset
    ): Bitmap {
        val styledPrompt = buildString {
            when (niche) {
                NicheType.VIRAL_ANIMATION -> append("Vibrant stylized viral 2D/3D animation frame, expressive lighting, clean cinematic composition, no embedded text or watermarks: ")
                NicheType.MEME_VIDEO -> append("Hilarious expressive viral meme style visual, dramatic comedic framing, crisp detail, no embedded text or watermarks: ")
                else -> append("High-impact viral short-form visual frame, cinematic contrast, no embedded text or watermarks: ")
            }
            append(scenePrompt)
        }

        val model = createImageModel(aspectRatio)
        val response = withTimeout(IMAGE_TIMEOUT_MS) {
            model.generateContent(styledPrompt)
        }
        val bitmap = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()?.image

        return bitmap ?: error("No image frame was returned by Gemini.")
    }
}
