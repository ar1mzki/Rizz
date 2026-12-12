package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.domain.SourceVideoInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object MediaMetadataHelper {

    suspend fun inspectVideo(context: Context, uri: Uri): SourceVideoInfo = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 15_000L
            val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 1080
            val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 1920
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                ?.toIntOrNull() ?: 0

            val (effW, effH) = if (rotation == 90 || rotation == 270) height to width else width to height
            val displayName = resolveDisplayName(context, uri) ?: "source_video.mp4"

            SourceVideoInfo(
                uriString = uri.toString(),
                displayName = displayName,
                durationMs = durationMs.coerceAtLeast(1_500L),
                width = effW,
                height = effH
            )
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun extractSampledFrames(
        context: Context,
        uri: Uri,
        durationMs: Long,
        count: Int = 4
    ): List<Bitmap> = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        val frames = mutableListOf<Bitmap>()
        try {
            retriever.setDataSource(context, uri)
            val safeCount = count.coerceIn(1, 4)
            for (i in 0 until safeCount) {
                val fraction = (i + 0.5) / safeCount.toDouble()
                val timeUs = (durationMs * fraction * 1000.0).toLong().coerceAtLeast(0L)
                val raw = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (raw != null) {
                    val scaled = downscaleBitmap(raw, maxDim = 480)
                    if (scaled !== raw) raw.recycle()
                    frames.add(scaled)
                }
            }
        } catch (_: Exception) {
            // Best-effort frame sampling; text-based planning still proceeds if frame extraction fails
        } finally {
            runCatching { retriever.release() }
        }
        frames
    }

    suspend fun extractSingleFrame(
        context: Context,
        uri: Uri,
        timeMs: Long
    ): Bitmap? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val raw = retriever.getFrameAtTime(timeMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: return@withContext null
            val scaled = downscaleBitmap(raw, maxDim = 512)
            if (scaled !== raw) raw.recycle()
            scaled
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun saveBitmapToSceneFile(
        context: Context,
        bitmap: Bitmap,
        sceneId: String
    ): String = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "scenes").apply { mkdirs() }
        val file = File(dir, "scene_${sceneId}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        file.absolutePath
    }

    suspend fun copyUriToSceneFile(
        context: Context,
        uri: Uri,
        sceneId: String
    ): String = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "scenes").apply { mkdirs() }
        val file = File(dir, "scene_pick_${sceneId}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(file).use { output ->
                input.copyTo(output)
            }
        } ?: error("Unable to open selected image.")
        file.absolutePath
    }

    private fun downscaleBitmap(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= maxDim && h <= maxDim) return src
        val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
        val newW = (w * ratio).toInt().coerceAtLeast(1)
        val newH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, newW, newH, true)
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        if (uri.scheme == "file") return uri.lastPathSegment
        return context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
    }
}
