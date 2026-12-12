package com.example.media

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.Brightness
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.SpeedChangeEffect
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.example.domain.AspectRatioPreset
import com.example.domain.CameraMotion
import com.example.domain.CaptionStyle
import com.example.domain.EditStyle
import com.example.domain.ExportPlatform
import com.example.domain.ExportedVideoItem
import com.example.domain.MusicTrackPreset
import com.example.domain.StoryboardScene
import com.example.domain.TransitionStyle
import com.example.domain.VideoClipSegment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.sin

object Media3ExportEngine {

    suspend fun exportClip(
        context: Context,
        sourceVideoUri: Uri,
        clip: VideoClipSegment,
        platform: ExportPlatform,
        aspectRatio: AspectRatioPreset,
        captionStyle: CaptionStyle,
        musicPreset: MusicTrackPreset,
        customAudioUri: Uri?,
        hashtags: String,
        onProgress: (Float) -> Unit
    ): ExportedVideoItem {
        val bgmUri = SynthesizedMusicGenerator.getOrGenerateBgmUri(context, musicPreset, customAudioUri)
        val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
        val outputFile = File(exportsDir, "clip_${clip.index}_${System.currentTimeMillis()}.mp4")
        if (outputFile.exists()) outputFile.delete()

        val captionSummary = clip.captions.joinToString(" • ") { it.text }
            .ifBlank { clip.hookOverlay.ifBlank { clip.title } }
        val primaryCaptionText = clip.captions.firstOrNull()?.text ?: ""

        val overlayBitmap = if (clip.hookOverlay.isNotBlank() || primaryCaptionText.isNotBlank()) {
            OverlayBitmapRenderer.renderOverlayBitmap(
                aspectRatio = aspectRatio,
                hookBanner = if (clip.editStyle == EditStyle.VIRAL_EDIT) clip.hookOverlay else "",
                captionText = primaryCaptionText,
                captionStyle = captionStyle
            )
        } else null

        val videoEffects = buildList<Effect> {
            add(
                Presentation.createForWidthAndHeight(
                    aspectRatio.widthPx,
                    aspectRatio.heightPx,
                    Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
                )
            )
            addTransitionEffect(clip.transition)?.let { add(it) }
            if (kotlin.math.abs(clip.speed - 1.0f) > 0.02f) {
                add(SpeedChangeEffect(clip.speed))
            }
            if (overlayBitmap != null) {
                add(OverlayEffect(listOf(BitmapOverlay.createStaticBitmapOverlay(overlayBitmap))))
            }
        }

        val audioProcessors = buildList {
            if (kotlin.math.abs(clip.speed - 1.0f) > 0.02f) {
                add(SonicAudioProcessor().apply { setSpeed(clip.speed) })
            }
        }

        val mediaItem = MediaItem.Builder()
            .setUri(sourceVideoUri)
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(clip.startMs.coerceAtLeast(0L))
                    .setEndPositionMs(clip.endMs.coerceAtLeast(clip.startMs + 800L))
                    .build()
            )
            .build()

        val editedVideoItem = EditedMediaItem.Builder(mediaItem)
            .setEffects(Effects(audioProcessors, videoEffects))
            .build()

        val videoSequence = EditedMediaItemSequence.withAudioAndVideoFrom(listOf(editedVideoItem))
        val composition = if (bgmUri != null) {
            val bgmItem = MediaItem.Builder().setUri(bgmUri).build()
            val bgmEdited = EditedMediaItem.Builder(bgmItem).build()
            val bgmSequence = EditedMediaItemSequence.withAudioFrom(listOf(bgmEdited))
                .buildUpon()
                .setIsLooping(true)
                .build()
            Composition.Builder(videoSequence, bgmSequence).build()
        } else {
            Composition.Builder(videoSequence).build()
        }

        val result = runTransformer(context, composition, outputFile.absolutePath, onProgress)
        overlayBitmap?.recycle()

        return ExportedVideoItem(
            id = UUID.randomUUID().toString(),
            title = clip.title,
            filePath = outputFile.absolutePath,
            platform = platform,
            aspectRatio = aspectRatio,
            durationMs = if (result.durationMs > 0) result.durationMs else clip.durationMs,
            fileSizeBytes = outputFile.length(),
            captionSummary = captionSummary,
            hashtags = hashtags.ifBlank { platform.defaultHashtags },
            createdAtMs = System.currentTimeMillis()
        )
    }

    suspend fun exportSceneStoryboard(
        context: Context,
        projectTitle: String,
        scenes: List<StoryboardScene>,
        platform: ExportPlatform,
        aspectRatio: AspectRatioPreset,
        captionStyle: CaptionStyle,
        musicPreset: MusicTrackPreset,
        customAudioUri: Uri?,
        hashtags: String,
        onProgress: (Float) -> Unit
    ): ExportedVideoItem {
        val readyScenes = scenes.filter { !it.imagePath.isNullOrBlank() && File(it.imagePath).exists() }
        require(readyScenes.isNotEmpty()) { "Generate or pick at least one scene image before exporting." }

        val bgmUri = SynthesizedMusicGenerator.getOrGenerateBgmUri(context, musicPreset, customAudioUri)
        val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
        val outputFile = File(exportsDir, "scenes_${System.currentTimeMillis()}.mp4")
        if (outputFile.exists()) outputFile.delete()

        val overlayBitmaps = mutableListOf<android.graphics.Bitmap>()
        val editedScenes = readyScenes.map { scene ->
            val sceneUri = Uri.fromFile(File(scene.imagePath!!))
            val mediaItem = MediaItem.Builder()
                .setUri(sceneUri)
                .setImageDurationMs(scene.durationMs.coerceIn(1500L, 10_000L))
                .build()

            val overlayBitmap = if (scene.captionText.isNotBlank()) {
                OverlayBitmapRenderer.renderOverlayBitmap(
                    aspectRatio = aspectRatio,
                    hookBanner = if (scene.index == 1) projectTitle else "",
                    captionText = scene.captionText,
                    captionStyle = captionStyle
                ).also { overlayBitmaps.add(it) }
            } else null

            val effects = buildList<Effect> {
                add(
                    Presentation.createForWidthAndHeight(
                        aspectRatio.widthPx,
                        aspectRatio.heightPx,
                        Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
                    )
                )
                addCameraMotionEffect(scene.cameraMotion, scene.durationMs)?.let { add(it) }
                addTransitionEffect(scene.transition)?.let { add(it) }
                if (overlayBitmap != null) {
                    add(OverlayEffect(listOf(BitmapOverlay.createStaticBitmapOverlay(overlayBitmap))))
                }
            }

            EditedMediaItem.Builder(mediaItem)
                .setFrameRate(30)
                .setEffects(Effects(emptyList(), effects))
                .build()
        }

        val videoSequence = EditedMediaItemSequence.withVideoFrom(editedScenes)
        val composition = if (bgmUri != null) {
            val bgmItem = MediaItem.Builder().setUri(bgmUri).build()
            val bgmEdited = EditedMediaItem.Builder(bgmItem).build()
            val bgmSequence = EditedMediaItemSequence.withAudioFrom(listOf(bgmEdited))
                .buildUpon()
                .setIsLooping(true)
                .build()
            Composition.Builder(videoSequence, bgmSequence).build()
        } else {
            Composition.Builder(videoSequence).build()
        }

        val result = runTransformer(context, composition, outputFile.absolutePath, onProgress)
        overlayBitmaps.forEach { it.recycle() }

        val totalDur = readyScenes.sumOf { it.durationMs }
        return ExportedVideoItem(
            id = UUID.randomUUID().toString(),
            title = projectTitle.ifBlank { "AI Scene Video" },
            filePath = outputFile.absolutePath,
            platform = platform,
            aspectRatio = aspectRatio,
            durationMs = if (result.durationMs > 0) result.durationMs else totalDur,
            fileSizeBytes = outputFile.length(),
            captionSummary = readyScenes.joinToString(" • ") { it.captionText },
            hashtags = hashtags.ifBlank { platform.defaultHashtags },
            createdAtMs = System.currentTimeMillis()
        )
    }

    private fun addTransitionEffect(transition: TransitionStyle): Effect? = when (transition) {
        TransitionStyle.CLEAN_CUT -> null
        TransitionStyle.ZOOM_PUNCH -> MatrixTransformation { presentationTimeUs ->
            val matrix = Matrix()
            val progress = (presentationTimeUs / 350_000f).coerceIn(0f, 1f)
            val scale = 1.28f - 0.28f * progress
            matrix.postScale(scale, scale)
            matrix
        }
        TransitionStyle.WHIP_PAN -> MatrixTransformation { presentationTimeUs ->
            val matrix = Matrix()
            val progress = (presentationTimeUs / 260_000f).coerceIn(0f, 1f)
            val tx = (1f - progress) * 0.45f
            matrix.postTranslate(tx, 0f)
            matrix.postScale(1.08f - 0.08f * progress, 1.08f - 0.08f * progress)
            matrix
        }
        TransitionStyle.FLASH_CUT -> Brightness(0.08f)
        TransitionStyle.GLITCH_PULSE -> MatrixTransformation { presentationTimeUs ->
            val matrix = Matrix()
            if (presentationTimeUs < 280_000L) {
                val jitter = sin(presentationTimeUs / 18_000.0).toFloat() * 0.04f
                matrix.postScale(1.06f, 1.06f)
                matrix.postTranslate(jitter, -jitter * 0.5f)
            }
            matrix
        }
    }

    private fun addCameraMotionEffect(motion: CameraMotion, durationMs: Long): Effect? {
        val durUs = (durationMs * 1000L).coerceAtLeast(1_000_000L).toFloat()
        return when (motion) {
            CameraMotion.STATIC -> null
            CameraMotion.ZOOM_IN -> MatrixTransformation { timeUs ->
                val p = (timeUs / durUs).coerceIn(0f, 1f)
                val s = 1.0f + 0.16f * p
                Matrix().apply { postScale(s, s) }
            }
            CameraMotion.ZOOM_OUT -> MatrixTransformation { timeUs ->
                val p = (timeUs / durUs).coerceIn(0f, 1f)
                val s = 1.18f - 0.16f * p
                Matrix().apply { postScale(s, s) }
            }
            CameraMotion.PAN_LEFT -> MatrixTransformation { timeUs ->
                val p = (timeUs / durUs).coerceIn(0f, 1f)
                Matrix().apply {
                    postScale(1.14f, 1.14f)
                    postTranslate(0.06f - 0.12f * p, 0f)
                }
            }
            CameraMotion.PAN_RIGHT -> MatrixTransformation { timeUs ->
                val p = (timeUs / durUs).coerceIn(0f, 1f)
                Matrix().apply {
                    postScale(1.14f, 1.14f)
                    postTranslate(-0.06f + 0.12f * p, 0f)
                }
            }
        }
    }

    private suspend fun runTransformer(
        context: Context,
        composition: Composition,
        outputPath: String,
        onProgress: (Float) -> Unit
    ): ExportResult = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { cont ->
            val handler = Handler(Looper.getMainLooper())
            val progressHolder = ProgressHolder()
            var isDone = false

            val transformer = Transformer.Builder(context)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        isDone = true
                        onProgress(1f)
                        if (cont.isActive) cont.resume(exportResult)
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) {
                        isDone = true
                        if (cont.isActive) cont.resumeWithException(exportException)
                    }
                })
                .build()

            val poller = object : Runnable {
                override fun run() {
                    if (isDone || !cont.isActive) return
                    val state = transformer.getProgress(progressHolder)
                    if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                        onProgress((progressHolder.progress / 100f).coerceIn(0f, 0.99f))
                    }
                    handler.postDelayed(this, 200L)
                }
            }

            cont.invokeOnCancellation {
                isDone = true
                handler.removeCallbacks(poller)
                handler.post { transformer.cancel() }
            }

            transformer.start(composition, outputPath)
            handler.postDelayed(poller, 200L)
        }
    }

    suspend fun saveToDeviceGallery(context: Context, filePath: String, title: String): Uri =
        withContext(Dispatchers.IO) {
            val source = File(filePath)
            require(source.exists()) { "Exported video file not found." }
            val safeName = title.replace(Regex("[^A-Za-z0-9_\\-]"), "_").take(32)
                .ifBlank { "ClipForge" }
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, "${safeName}_${System.currentTimeMillis()}.mp4")
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/ClipForge")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val itemUri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create MediaStore entry.")
            resolver.openOutputStream(itemUri)?.use { out ->
                FileInputStream(source).use { input ->
                    input.copyTo(out)
                }
            } ?: error("Failed to write video to gallery.")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
            }
            itemUri
        }

    fun shareVideoToPlatform(
        context: Context,
        filePath: String,
        platform: ExportPlatform,
        captionWithHashtags: String
    ) {
        val file = File(filePath)
        if (!file.exists()) return
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, contentUri)
            putExtra(Intent.EXTRA_TEXT, captionWithHashtags)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val candidatePackages = when (platform) {
            ExportPlatform.TIKTOK -> listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill")
            ExportPlatform.YOUTUBE_SHORTS -> listOf("com.google.android.youtube")
            ExportPlatform.FACEBOOK_REELS, ExportPlatform.FACEBOOK_FEED -> listOf("com.facebook.katana")
        }

        val pm = context.packageManager
        val matchedPackage = candidatePackages.firstOrNull { pkg ->
            val targeted = Intent(baseIntent).setPackage(pkg)
            targeted.resolveActivity(pm) != null
        }

        val launchIntent = if (matchedPackage != null) {
            Intent(baseIntent).setPackage(matchedPackage)
        } else {
            Intent.createChooser(baseIntent, "Publish to ${platform.label}")
        }
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launchIntent)
    }
}
