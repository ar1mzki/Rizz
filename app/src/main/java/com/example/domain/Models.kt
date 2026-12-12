package com.example.domain

import kotlinx.serialization.Serializable

@Serializable
enum class NicheType(val label: String, val badge: String, val promptHint: String) {
    WHOP_CLIPPING("Whop Clipping", "WHOP", "High-retention podcast, streamer, or course soundbites with punchy hooks"),
    MEME_VIDEO("Meme Video", "MEME", "Absurd comedy timing, relatable captions, fast reaction cuts"),
    VIRAL_ANIMATION("Viral Animation", "ANIM", "Stylized animated storytelling, expressive characters, dramatic pacing"),
    FINANCE_TECH("Tech & Hustle", "TECH", "Sharp insights, bold stats overlays, high-tempo edits"),
    ANY_NICHE("Custom Niche", "ANY", "Adaptive viral pacing tailored to any custom creator prompt")
}

@Serializable
enum class EditStyle(val label: String, val description: String) {
    SIMPLE_CLEAN("Simple Clean", "Crisp cuts, readable lower-third captions, minimal zoom"),
    VIRAL_EDIT("Viral Edit", "Kinetic zoom punches, bold hook banners, dynamic speed & flash cuts")
}

@Serializable
enum class PacingMode(val label: String, val defaultSpeed: Float) {
    STEADY("Steady 1.0x", 1.0f),
    WHOP_PUNCH("Whop Punch 1.2x", 1.2f),
    HYPER_MEME("Hyper Meme 1.4x", 1.4f),
    DYNAMIC_MIX("Dynamic Mix", 1.15f)
}

@Serializable
enum class TransitionStyle(val label: String) {
    CLEAN_CUT("Clean Cut"),
    ZOOM_PUNCH("Zoom Punch"),
    FLASH_CUT("Flash Cut"),
    WHIP_PAN("Whip Slide"),
    GLITCH_PULSE("Glitch Pulse")
}

@Serializable
enum class CaptionStyle(val label: String, val previewTag: String) {
    HORMOZI_POP("Hormozi Pop", "BOLD HIGHLIGHT"),
    MEME_IMPACT("Meme Impact", "TOP / BOTTOM"),
    CYBER_NEON("Cyber Neon", "GLOW PILL"),
    MINIMAL_CLEAN("Minimal Clean", "SOFT BAR")
}

@Serializable
enum class ExportPlatform(
    val label: String,
    val defaultAspectRatio: AspectRatioPreset,
    val maxRecommendedSec: Int,
    val defaultHashtags: String
) {
    TIKTOK(
        label = "TikTok",
        defaultAspectRatio = AspectRatioPreset.VERTICAL_9_16,
        maxRecommendedSec = 60,
        defaultHashtags = "#fyp #viral #clipping #tiktok"
    ),
    YOUTUBE_SHORTS(
        label = "YouTube Shorts",
        defaultAspectRatio = AspectRatioPreset.VERTICAL_9_16,
        maxRecommendedSec = 60,
        defaultHashtags = "#Shorts #viral #trending"
    ),
    FACEBOOK_REELS(
        label = "Facebook Reels",
        defaultAspectRatio = AspectRatioPreset.VERTICAL_9_16,
        maxRecommendedSec = 90,
        defaultHashtags = "#Reels #animation #viral"
    ),
    FACEBOOK_FEED(
        label = "Facebook Feed",
        defaultAspectRatio = AspectRatioPreset.SQUARE_1_1,
        maxRecommendedSec = 180,
        defaultHashtags = "#meme #animation #facebookvideo"
    )
}

@Serializable
enum class AspectRatioPreset(
    val label: String,
    val widthPx: Int,
    val heightPx: Int
) {
    VERTICAL_9_16("9:16", 1080, 1920),
    PORTRAIT_4_5("4:5", 1080, 1350),
    SQUARE_1_1("1:1", 1080, 1080),
    LANDSCAPE_16_9("16:9", 1920, 1080)
}

@Serializable
enum class MusicTrackPreset(val label: String, val bpm: Int, val mood: String) {
    NONE("Original Audio Only", 0, "No BGM"),
    PHONK_DRIVE("Phonk Pulse", 132, "High-energy clipping bass"),
    MEME_BOUNCE("Meme Bounce", 118, "Playful synth plucks"),
    CINEMATIC_RISE("Anime Tension", 96, "Dramatic viral animation pad"),
    LOFI_CHILL("Creator Lo-Fi", 85, "Warm clean commentary bed"),
    CUSTOM_AUDIO("Custom Audio File", 0, "User picked track")
}

@Serializable
enum class CameraMotion(val label: String) {
    ZOOM_IN("Zoom In"),
    ZOOM_OUT("Zoom Out"),
    PAN_LEFT("Pan Left"),
    PAN_RIGHT("Pan Right"),
    STATIC("Static")
}

@Serializable
data class CaptionCue(
    val startOffsetMs: Long,
    val endOffsetMs: Long,
    val text: String,
    val emphasisWord: String = ""
)

@Serializable
data class VideoClipSegment(
    val id: String,
    val index: Int,
    val title: String,
    val startMs: Long,
    val endMs: Long,
    val speed: Float = 1.0f,
    val viralScore: Int = 85,
    val hookOverlay: String = "",
    val transition: TransitionStyle = TransitionStyle.ZOOM_PUNCH,
    val editStyle: EditStyle = EditStyle.VIRAL_EDIT,
    val captions: List<CaptionCue> = emptyList(),
    val isSelectedForExport: Boolean = true
) {
    val durationMs: Long get() = ((endMs - startMs).coerceAtLeast(500L) / speed.coerceAtLeast(0.5f)).toLong()
}

@Serializable
data class StoryboardScene(
    val id: String,
    val index: Int,
    val prompt: String,
    val captionText: String,
    val durationMs: Long = 3500L,
    val cameraMotion: CameraMotion = CameraMotion.ZOOM_IN,
    val transition: TransitionStyle = TransitionStyle.FLASH_CUT,
    val imagePath: String? = null,
    val isGeneratingImage: Boolean = false,
    val imageError: String? = null
)

@Serializable
data class SourceVideoInfo(
    val uriString: String,
    val displayName: String,
    val durationMs: Long,
    val width: Int,
    val height: Int
)

@Serializable
data class ExportedVideoItem(
    val id: String,
    val title: String,
    val filePath: String,
    val platform: ExportPlatform,
    val aspectRatio: AspectRatioPreset,
    val durationMs: Long,
    val fileSizeBytes: Long,
    val captionSummary: String,
    val hashtags: String,
    val createdAtMs: Long
)
