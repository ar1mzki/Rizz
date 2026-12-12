package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.AspectRatioPreset
import com.example.domain.CaptionStyle
import com.example.domain.ExportPlatform
import com.example.domain.ExportedVideoItem
import com.example.domain.MusicTrackPreset
import com.example.ui.ExportUiState
import com.example.ui.components.HorizontalOptionChips
import com.example.ui.components.SectionLabel
import com.example.ui.components.StatBadge
import com.example.ui.components.VideoPreviewPlayer
import com.example.ui.components.formatDurationMs
import com.example.ui.components.formatFileSize
import com.example.ui.theme.CyberMint
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.ViralAmber
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportHubScreen(
    exportState: ExportUiState,
    selectedClipsCount: Int,
    readyScenesCount: Int,
    exportedVideos: List<ExportedVideoItem>,
    onPlatformChange: (ExportPlatform) -> Unit,
    onAspectRatioChange: (AspectRatioPreset) -> Unit,
    onCaptionStyleChange: (CaptionStyle) -> Unit,
    onMusicChange: (MusicTrackPreset) -> Unit,
    onExportClipsBatch: () -> Unit,
    onExportSceneReel: () -> Unit,
    onSaveToGallery: (ExportedVideoItem) -> Unit,
    onShareToPlatform: (ExportedVideoItem, ExportPlatform) -> Unit,
    onCopyMetadata: (ExportedVideoItem) -> Unit,
    onDeleteExport: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var previewItem by remember { mutableStateOf<ExportedVideoItem?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionLabel(
                    title = "Export & Formatting Pipeline",
                    subtitle = "Burn AI captions, transitions & music at exact platform aspect ratios"
                )
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = StudioSurfaceElevated),
                    border = BorderStroke(1.dp, StudioOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Target Platform", style = MaterialTheme.typography.titleMedium)
                            StatBadge(
                                label = "${exportState.aspectRatio.label} • ${exportState.aspectRatio.widthPx}x${exportState.aspectRatio.heightPx}",
                                accent = CyberMint
                            )
                        }
                        HorizontalOptionChips(
                            items = ExportPlatform.entries,
                            selected = exportState.targetPlatform,
                            labelProvider = { it.label },
                            onSelect = onPlatformChange,
                            accentColor = ElectricCoral
                        )

                        Text("Aspect Ratio Format", style = MaterialTheme.typography.labelLarge)
                        HorizontalOptionChips(
                            items = AspectRatioPreset.entries,
                            selected = exportState.aspectRatio,
                            labelProvider = { "${it.label} (${it.widthPx}x${it.heightPx})" },
                            onSelect = onAspectRatioChange,
                            accentColor = CyberMint
                        )

                        Text("Burned-in Caption Style", style = MaterialTheme.typography.labelLarge)
                        HorizontalOptionChips(
                            items = CaptionStyle.entries,
                            selected = exportState.captionStyle,
                            labelProvider = { it.label },
                            onSelect = onCaptionStyleChange,
                            accentColor = ViralAmber
                        )

                        Text("Background Music Bed", style = MaterialTheme.typography.labelLarge)
                        HorizontalOptionChips(
                            items = MusicTrackPreset.entries.filter { it != MusicTrackPreset.CUSTOM_AUDIO },
                            selected = exportState.musicPreset,
                            labelProvider = { it.label },
                            onSelect = onMusicChange,
                            accentColor = CyberMint
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onExportClipsBatch,
                                enabled = !exportState.isExporting && selectedClipsCount > 0,
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricCoral),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("export_clips_batch_button")
                            ) {
                                Icon(Icons.Rounded.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export Clips ($selectedClipsCount)")
                            }
                            Button(
                                onClick = onExportSceneReel,
                                enabled = !exportState.isExporting && readyScenesCount > 0,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CyberMint,
                                    contentColor = StudioObsidian
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("export_scene_reel_button")
                            ) {
                                Icon(Icons.Rounded.MovieCreation, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export Scenes ($readyScenesCount)")
                            }
                        }
                    }
                }
            }

            if (exportState.isExporting) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CyberMint.copy(alpha = 0.12f)),
                        border = BorderStroke(1.dp, CyberMint),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Rendering ${exportState.currentIndex}/${exportState.totalCount}: ${exportState.currentTitle}",
                                style = MaterialTheme.typography.titleMedium,
                                color = CyberMint
                            )
                            LinearProgressIndicator(
                                progress = { exportState.progress },
                                color = CyberMint,
                                trackColor = StudioOutline,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                            )
                            Text(
                                text = "${(exportState.progress * 100).toInt()}% • Encoding H.264 / AAC MP4",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (!exportState.errorMessage.isNullOrBlank()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(10.dp))
                            Text(exportState.errorMessage, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }
            }

            if (!exportState.statusMessage.isNullOrBlank()) {
                item {
                    Surface(
                        color = CyberMint.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyberMint.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = CyberMint)
                            Spacer(Modifier.width(10.dp))
                            Text(exportState.statusMessage, color = CyberMint)
                        }
                    }
                }
            }

            item {
                SectionLabel(
                    title = "Rendered Vault (${exportedVideos.size})",
                    subtitle = "Save MP4s to Gallery or publish directly to TikTok, YouTube Shorts & Facebook"
                )
            }

            if (exportedVideos.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = StudioSurfaceElevated),
                        border = BorderStroke(1.dp, StudioOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text("No rendered videos yet", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Auto-clip a video or assemble scenes, then tap Export above.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(exportedVideos, key = { it.id }) { item ->
                    ExportedVideoCard(
                        item = item,
                        onPreview = { previewItem = item },
                        onSaveToGallery = { onSaveToGallery(item) },
                        onCopyMetadata = { onCopyMetadata(item) },
                        onShareTikTok = { onShareToPlatform(item, ExportPlatform.TIKTOK) },
                        onShareShorts = { onShareToPlatform(item, ExportPlatform.YOUTUBE_SHORTS) },
                        onShareFacebook = { onShareToPlatform(item, ExportPlatform.FACEBOOK_REELS) },
                        onDelete = { onDeleteExport(item.id) }
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    previewItem?.let { item ->
        val ratio = item.aspectRatio.widthPx.toFloat() / item.aspectRatio.heightPx.toFloat()
        ModalBottomSheet(
            onDismissRequest = { previewItem = null },
            containerColor = StudioSurfaceElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(item.title, style = MaterialTheme.typography.titleLarge)
                VideoPreviewPlayer(
                    videoUri = Uri.fromFile(File(item.filePath)),
                    aspectRatioValue = ratio,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onShareToPlatform(item, ExportPlatform.TIKTOK) },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCoral),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) { Text("TikTok") }
                    Button(
                        onClick = { onShareToPlatform(item, ExportPlatform.YOUTUBE_SHORTS) },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberMint, contentColor = StudioObsidian),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) { Text("YT Shorts") }
                    Button(
                        onClick = { onShareToPlatform(item, ExportPlatform.FACEBOOK_REELS) },
                        colors = ButtonDefaults.buttonColors(containerColor = ViralAmber, contentColor = StudioObsidian),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) { Text("Facebook") }
                }
            }
        }
    }
}

@Composable
private fun ExportedVideoCard(
    item: ExportedVideoItem,
    onPreview: () -> Unit,
    onSaveToGallery: () -> Unit,
    onCopyMetadata: () -> Unit,
    onShareTikTok: () -> Unit,
    onShareShorts: () -> Unit,
    onShareFacebook: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = StudioSurfaceElevated),
        border = BorderStroke(1.dp, StudioOutline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("exported_card_${item.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.platform.label} • ${item.aspectRatio.label} • ${formatDurationMs(item.durationMs)} • ${formatFileSize(item.fileSizeBytes)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = onPreview, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Preview video", tint = CyberMint)
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete export", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }

            if (item.hashtags.isNotBlank()) {
                Text(
                    text = item.hashtags,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CyberMint,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSaveToGallery,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("save_gallery_${item.id}")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Save MP4")
                }
                OutlinedButton(
                    onClick = onCopyMetadata,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("copy_hashtags_${item.id}")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy Tags")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onShareTikTok,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCoral),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("share_tiktok_${item.id}")
                ) {
                    Text("TikTok", maxLines = 1)
                }
                Button(
                    onClick = onShareShorts,
                    colors = ButtonDefaults.buttonColors(containerColor = CyberMint, contentColor = StudioObsidian),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("share_shorts_${item.id}")
                ) {
                    Text("Shorts", maxLines = 1)
                }
                Button(
                    onClick = onShareFacebook,
                    colors = ButtonDefaults.buttonColors(containerColor = ViralAmber, contentColor = StudioObsidian),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("share_facebook_${item.id}")
                ) {
                    Text("Facebook", maxLines = 1)
                }
            }
        }
    }
}
