package com.example.ui.components

import android.net.Uri
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.domain.CaptionCue
import com.example.domain.CaptionStyle
import com.example.ui.theme.CyberMint
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.ViralAmber
import kotlinx.coroutines.delay

@Composable
fun VideoPreviewPlayer(
    videoUri: Uri,
    startMs: Long? = null,
    endMs: Long? = null,
    playbackSpeed: Float = 1.0f,
    hookOverlay: String = "",
    captions: List<CaptionCue> = emptyList(),
    captionStyle: CaptionStyle = CaptionStyle.HORMOZI_POP,
    aspectRatioValue: Float = 9f / 16f,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val player = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            playWhenReady = true
        }
    }

    var currentOffsetMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(videoUri, startMs, endMs, playbackSpeed) {
        val builder = MediaItem.Builder().setUri(videoUri)
        if (startMs != null && endMs != null && endMs > startMs) {
            builder.setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(startMs.coerceAtLeast(0L))
                    .setEndPositionMs(endMs)
                    .build()
            )
        }
        player.setMediaItem(builder.build())
        player.setPlaybackSpeed(playbackSpeed.coerceIn(0.5f, 2.0f))
        player.prepare()
        player.play()
    }

    LaunchedEffect(player) {
        while (true) {
            currentOffsetMs = player.currentPosition.coerceAtLeast(0L)
            delay(120L)
        }
    }

    DisposableEffect(player) {
        onDispose {
            player.release()
        }
    }

    val activeCue = remember(currentOffsetMs, captions) {
        captions.firstOrNull { currentOffsetMs in it.startOffsetMs..it.endOffsetMs }
            ?: captions.firstOrNull()
    }

    Box(
        modifier = modifier
            .aspectRatio(aspectRatioValue.coerceIn(0.45f, 1.85f))
            .clip(RoundedCornerShape(20.dp))
            .background(StudioObsidian)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = true
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        if (hookOverlay.isNotBlank()) {
            Surface(
                color = ElectricCoral.copy(alpha = 0.92f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 14.dp, start = 16.dp, end = 16.dp)
            ) {
                Text(
                    text = hookOverlay.uppercase(),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        if (activeCue != null && activeCue.text.isNotBlank()) {
            val (bgColor, textColor, borderColor) = when (captionStyle) {
                CaptionStyle.HORMOZI_POP -> Triple(Color.Black.copy(alpha = 0.72f), ViralAmber, Color.Transparent)
                CaptionStyle.MEME_IMPACT -> Triple(Color.Black.copy(alpha = 0.55f), Color.White, Color.White.copy(alpha = 0.25f))
                CaptionStyle.CYBER_NEON -> Triple(StudioObsidian.copy(alpha = 0.85f), CyberMint, CyberMint)
                CaptionStyle.MINIMAL_CLEAN -> Triple(StudioObsidian.copy(alpha = 0.75f), Color.White, Color.Transparent)
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 48.dp, start = 16.dp, end = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    color = bgColor,
                    shape = RoundedCornerShape(12.dp),
                    modifier = if (borderColor != Color.Transparent) {
                        Modifier.border(1.5.dp, borderColor, RoundedCornerShape(12.dp))
                    } else Modifier
                ) {
                    Text(
                        text = if (captionStyle == CaptionStyle.HORMOZI_POP || captionStyle == CaptionStyle.MEME_IMPACT) {
                            activeCue.text.uppercase()
                        } else activeCue.text,
                        color = textColor,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.65f),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = "${String.format("%.2f", playbackSpeed)}x",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyberMint,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}
