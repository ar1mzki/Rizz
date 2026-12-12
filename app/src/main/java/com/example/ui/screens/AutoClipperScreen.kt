package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.CaptionCue
import com.example.domain.CaptionStyle
import com.example.domain.EditStyle
import com.example.domain.MusicTrackPreset
import com.example.domain.NicheType
import com.example.domain.PacingMode
import com.example.domain.TransitionStyle
import com.example.domain.VideoClipSegment
import com.example.ui.AiOpState
import com.example.ui.ClipperUiState
import com.example.ui.components.AiStatusBanner
import com.example.ui.components.HorizontalOptionChips
import com.example.ui.components.SectionLabel
import com.example.ui.components.StatBadge
import com.example.ui.components.VideoPreviewPlayer
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.CyberMint
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.ViralAmber
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoClipperScreen(
    state: ClipperUiState,
    onPickVideo: (Uri) -> Unit,
    onNicheChange: (NicheType) -> Unit,
    onEditStyleChange: (EditStyle) -> Unit,
    onPacingChange: (PacingMode) -> Unit,
    onTransitionChange: (TransitionStyle) -> Unit,
    onCaptionStyleChange: (CaptionStyle) -> Unit,
    onMusicChange: (MusicTrackPreset, Uri?) -> Unit,
    onClipCountChange: (Int) -> Unit,
    onCreatorNotesChange: (String) -> Unit,
    onAiAutoClip: () -> Unit,
    onQuickSplit: () -> Unit,
    onSelectClip: (String) -> Unit,
    onToggleClipExport: (String) -> Unit,
    onUpdateClip: (VideoClipSegment) -> Unit,
    onRegenerateCaptions: (String) -> Unit,
    onGoToExport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> uri?.let(onPickVideo) }
    )
    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                onMusicChange(MusicTrackPreset.CUSTOM_AUDIO, uri)
            }
        }
    )

    var editingClip by remember { mutableStateOf<VideoClipSegment?>(null) }
    val activeClip = remember(state.clips, state.selectedClipId) {
        state.clips.firstOrNull { it.id == state.selectedClipId } ?: state.clips.firstOrNull()
    }
    val selectedExportCount = state.clips.count { it.isSelectedForExport }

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
                    title = "Multi-Clip Auto-Editor",
                    subtitle = "Split 1 video into up to 10 paced viral clips with music, transitions & AI captions"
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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.sourceVideo?.displayName ?: "No source video loaded",
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = state.sourceVideo?.let {
                                        "${formatDurationMs(it.durationMs)} • ${it.width}x${it.height}"
                                    } ?: "Pick any video from your gallery using Android Photo Picker",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Button(
                                onClick = {
                                    videoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricCoral),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("pick_source_video_button")
                            ) {
                                Icon(Icons.Rounded.VideoFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (state.sourceVideo == null) "Pick Video" else "Change")
                            }
                        }

                        if (state.sourceVideo != null) {
                            val previewUri = remember(state.sourceVideo.uriString) {
                                Uri.parse(state.sourceVideo.uriString)
                            }
                            VideoPreviewPlayer(
                                videoUri = previewUri,
                                startMs = activeClip?.startMs,
                                endMs = activeClip?.endMs,
                                playbackSpeed = activeClip?.speed ?: state.pacingMode.defaultSpeed,
                                hookOverlay = if (state.editStyle == EditStyle.VIRAL_EDIT) {
                                    activeClip?.hookOverlay.orEmpty()
                                } else "",
                                captions = activeClip?.captions.orEmpty(),
                                captionStyle = state.captionStyle,
                                aspectRatioValue = 9f / 14f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(280.dp)
                            )
                        }
                    }
                }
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
                            Text(
                                text = "Clip Count: ${state.desiredClipCount} clip(s) from 1 video",
                                style = MaterialTheme.typography.titleMedium
                            )
                            StatBadge(label = "${state.desiredClipCount}X CUT", accent = ElectricCoral)
                        }
                        Slider(
                            value = state.desiredClipCount.toFloat(),
                            onValueChange = { onClipCountChange(it.roundToInt()) },
                            valueRange = 1f..10f,
                            steps = 8,
                            colors = SliderDefaults.colors(
                                thumbColor = ElectricCoral,
                                activeTrackColor = ElectricCoral
                            ),
                            modifier = Modifier.testTag("clip_count_slider")
                        )

                        Text("Niche", style = MaterialTheme.typography.labelLarge)
                        HorizontalOptionChips(
                            items = NicheType.entries,
                            selected = state.niche,
                            labelProvider = { it.label },
                            onSelect = onNicheChange,
                            accentColor = ElectricCoral
                        )

                        Text("Edit Style", style = MaterialTheme.typography.labelLarge)
                        HorizontalOptionChips(
                            items = EditStyle.entries,
                            selected = state.editStyle,
                            labelProvider = { it.label },
                            onSelect = onEditStyleChange,
                            accentColor = CyberMint
                        )

                        Text("Pacing & Speed", style = MaterialTheme.typography.labelLarge)
                        HorizontalOptionChips(
                            items = PacingMode.entries,
                            selected = state.pacingMode,
                            labelProvider = { it.label },
                            onSelect = onPacingChange,
                            accentColor = ViralAmber
                        )

                        Text("Trending Transition", style = MaterialTheme.typography.labelLarge)
                        HorizontalOptionChips(
                            items = TransitionStyle.entries,
                            selected = state.transition,
                            labelProvider = { it.label },
                            onSelect = onTransitionChange,
                            accentColor = ElectricCoral
                        )

                        Text("Auto-Caption Style", style = MaterialTheme.typography.labelLarge)
                        HorizontalOptionChips(
                            items = CaptionStyle.entries,
                            selected = state.captionStyle,
                            labelProvider = { it.label },
                            onSelect = onCaptionStyleChange,
                            accentColor = CyberMint
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Background Music", style = MaterialTheme.typography.labelLarge)
                            OutlinedButton(
                                onClick = { audioPicker.launch(arrayOf("audio/*")) },
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("pick_custom_music_button")
                            ) {
                                Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Custom Audio")
                            }
                        }
                        HorizontalOptionChips(
                            items = MusicTrackPreset.entries.filter { it != MusicTrackPreset.CUSTOM_AUDIO },
                            selected = state.musicPreset,
                            labelProvider = { it.label },
                            onSelect = { onMusicChange(it, null) },
                            accentColor = ViralAmber
                        )

                        OutlinedTextField(
                            value = state.creatorNotes,
                            onValueChange = onCreatorNotesChange,
                            label = { Text("Topic / Transcript Context (optional for smarter AI hooks)") },
                            placeholder = { Text("e.g. Podcast clip about how I scaled to 10k/mo on Whop...") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("creator_notes_input"),
                            maxLines = 3
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onAiAutoClip,
                                enabled = state.sourceVideo != null && state.aiState !is AiOpState.Loading,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CyberMint,
                                    contentColor = StudioObsidian
                                ),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(48.dp)
                                    .testTag("ai_auto_split_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("AI Auto-Split (${state.desiredClipCount})")
                            }
                            OutlinedButton(
                                onClick = onQuickSplit,
                                enabled = state.sourceVideo != null,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("quick_split_button")
                            ) {
                                Icon(Icons.Rounded.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Quick Split")
                            }
                        }
                    }
                }
            }

            item {
                AiStatusBanner(state = state.aiState)
            }

            if (state.clips.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionLabel(
                            title = "Generated Clips (${state.clips.size})",
                            subtitle = "Tap a clip to preview, edit captions, or toggle export",
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = onGoToExport,
                            enabled = selectedExportCount > 0,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCoral),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("send_clips_to_export_button")
                        ) {
                            Icon(Icons.Rounded.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export ($selectedExportCount)")
                        }
                    }
                }

                items(state.clips, key = { it.id }) { clip ->
                    ClipSegmentCard(
                        clip = clip,
                        isActive = clip.id == activeClip?.id,
                        onSelect = { onSelectClip(clip.id) },
                        onToggleExport = { onToggleClipExport(clip.id) },
                        onEdit = { editingClip = clip },
                        onRegenerateCaptions = { onRegenerateCaptions(clip.id) }
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    editingClip?.let { target ->
        ModalBottomSheet(
            onDismissRequest = { editingClip = null },
            containerColor = StudioSurfaceElevated
        ) {
            ClipEditorSheetContent(
                clip = target,
                maxSourceDurationMs = state.sourceVideo?.durationMs ?: target.endMs,
                onSave = { updated ->
                    onUpdateClip(updated)
                    editingClip = null
                },
                onDismiss = { editingClip = null }
            )
        }
    }
}

@Composable
private fun ClipSegmentCard(
    clip: VideoClipSegment,
    isActive: Boolean,
    onSelect: () -> Unit,
    onToggleExport: () -> Unit,
    onEdit: () -> Unit,
    onRegenerateCaptions: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = StudioSurfaceElevated),
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) CyberMint else StudioOutline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .testTag("clip_card_${clip.index}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(
                        onClick = onToggleExport,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("toggle_clip_export_${clip.index}")
                    ) {
                        Icon(
                            imageVector = if (clip.isSelectedForExport) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = "Include clip in export",
                            tint = if (clip.isSelectedForExport) CyberMint else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column {
                        Text(
                            text = "${clip.index}. ${clip.title}",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${formatDurationMs(clip.startMs)} - ${formatDurationMs(clip.endMs)} • ${String.format("%.2f", clip.speed)}x • ${clip.transition.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                StatBadge(label = "SCORE ${clip.viralScore}", accent = ViralAmber)
            }

            if (clip.hookOverlay.isNotBlank()) {
                Text(
                    text = "Hook: ${clip.hookOverlay}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ElectricCoral,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (clip.captions.isNotEmpty()) {
                Text(
                    text = clip.captions.joinToString(" / ") { it.text },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("edit_clip_${clip.index}")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit Trim & Pace")
                }
                OutlinedButton(
                    onClick = onRegenerateCaptions,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("ai_caption_clip_${clip.index}")
                ) {
                    Icon(Icons.Rounded.Subtitles, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("AI Captions")
                }
            }
        }
    }
}

@Composable
private fun ClipEditorSheetContent(
    clip: VideoClipSegment,
    maxSourceDurationMs: Long,
    onSave: (VideoClipSegment) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(clip.title) }
    var hookOverlay by remember { mutableStateOf(clip.hookOverlay) }
    var captionLine by remember { mutableStateOf(clip.captions.joinToString(" | ") { it.text }) }
    var speed by remember { mutableFloatStateOf(clip.speed) }
    var transition by remember { mutableStateOf(clip.transition) }
    var startMs by remember { mutableFloatStateOf(clip.startMs.toFloat()) }
    var endMs by remember { mutableFloatStateOf(clip.endMs.toFloat()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Edit Clip #${clip.index}", style = MaterialTheme.typography.headlineSmall)

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Clip Title") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = hookOverlay,
            onValueChange = { hookOverlay = it },
            label = { Text("Top Viral Hook Banner") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = captionLine,
            onValueChange = { captionLine = it },
            label = { Text("Auto-Captions (separated by | )") },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 3
        )

        Text(
            text = "Trim: ${formatDurationMs(startMs.toLong())} -> ${formatDurationMs(endMs.toLong())}",
            style = MaterialTheme.typography.labelLarge
        )
        Slider(
            value = startMs,
            onValueChange = { v -> startMs = v.coerceAtMost(endMs - 1000f) },
            valueRange = 0f..maxSourceDurationMs.toFloat().coerceAtLeast(2000f)
        )
        Slider(
            value = endMs,
            onValueChange = { v -> endMs = v.coerceAtLeast(startMs + 1000f) },
            valueRange = 1000f..maxSourceDurationMs.toFloat().coerceAtLeast(2000f)
        )

        Text("Pace Speed: ${String.format("%.2f", speed)}x", style = MaterialTheme.typography.labelLarge)
        Slider(
            value = speed,
            onValueChange = { speed = it },
            valueRange = 0.75f..1.8f
        )

        HorizontalOptionChips(
            items = TransitionStyle.entries,
            selected = transition,
            labelProvider = { it.label },
            onSelect = { transition = it },
            accentColor = CyberMint
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = {
                    val parts = captionLine.split("|").map { it.trim() }.filter { it.isNotBlank() }
                    val dur = (endMs.toLong() - startMs.toLong()).coerceAtLeast(1000L)
                    val newCues = if (parts.isEmpty()) emptyList() else parts.mapIndexed { idx, txt ->
                        CaptionCue(
                            startOffsetMs = (idx * dur) / parts.size,
                            endOffsetMs = ((idx + 1) * dur) / parts.size,
                            text = txt
                        )
                    }
                    onSave(
                        clip.copy(
                            title = title,
                            hookOverlay = hookOverlay,
                            speed = speed,
                            transition = transition,
                            startMs = startMs.toLong(),
                            endMs = endMs.toLong(),
                            captions = newCues
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCoral),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text("Save Changes")
            }
        }
    }
}
