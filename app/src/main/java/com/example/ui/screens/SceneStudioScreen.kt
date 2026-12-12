package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.AspectRatioPreset
import com.example.domain.CameraMotion
import com.example.domain.CaptionStyle
import com.example.domain.MusicTrackPreset
import com.example.domain.NicheType
import com.example.domain.StoryboardScene
import com.example.domain.TransitionStyle
import com.example.ui.AiOpState
import com.example.ui.SceneStudioUiState
import com.example.ui.components.AiStatusBanner
import com.example.ui.components.HorizontalOptionChips
import com.example.ui.components.SectionLabel
import com.example.ui.components.StatBadge
import com.example.ui.theme.CyberMint
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.ViralAmber
import java.io.File
import kotlin.math.roundToInt

@Composable
fun SceneStudioScreen(
    state: SceneStudioUiState,
    onNicheChange: (NicheType) -> Unit,
    onTitleChange: (String) -> Unit,
    onConceptChange: (String) -> Unit,
    onVisualStyleChange: (String) -> Unit,
    onSceneCountChange: (Int) -> Unit,
    onAspectRatioChange: (AspectRatioPreset) -> Unit,
    onCaptionStyleChange: (CaptionStyle) -> Unit,
    onMusicChange: (MusicTrackPreset, Uri?) -> Unit,
    onExpandScenesWithAi: () -> Unit,
    onAddBlankScene: () -> Unit,
    onUpdateScene: (StoryboardScene) -> Unit,
    onRemoveScene: (String) -> Unit,
    onGenerateSceneVisual: (String) -> Unit,
    onGenerateAllVisuals: () -> Unit,
    onAttachSceneImage: (String, Uri) -> Unit,
    onExportSceneVideo: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingPickSceneId by remember { mutableStateOf<String?>(null) }
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            val targetId = pendingPickSceneId
            if (uri != null && targetId != null) {
                onAttachSceneImage(targetId, uri)
            }
            pendingPickSceneId = null
        }
    )

    val readySceneCount = state.scenes.count { !it.imagePath.isNullOrBlank() }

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
                    title = "Scene-by-Scene Video Studio",
                    subtitle = "Send a prompt per scene for memes, viral animations & any niche — then render to MP4"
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
                        Text("Niche & Visual Mode", style = MaterialTheme.typography.labelLarge)
                        HorizontalOptionChips(
                            items = NicheType.entries,
                            selected = state.niche,
                            labelProvider = { it.label },
                            onSelect = onNicheChange,
                            accentColor = CyberMint
                        )

                        OutlinedTextField(
                            value = state.projectTitle,
                            onValueChange = onTitleChange,
                            label = { Text("Reel Title / Top Hook") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("scene_project_title_input")
                        )

                        OutlinedTextField(
                            value = state.storyConcept,
                            onValueChange = onConceptChange,
                            label = { Text("Idea or Prompt (AI expands into scenes automatically)") },
                            placeholder = { Text("e.g. A dramatic 2D anime cat realizing it pushed a bug to prod on Friday...") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("scene_concept_input"),
                            maxLines = 3
                        )

                        OutlinedTextField(
                            value = state.visualStyleNotes,
                            onValueChange = onVisualStyleChange,
                            label = { Text("Art Style (optional)") },
                            placeholder = { Text("e.g. Stylized anime cel-shading, neon cyberpunk, deep-fried meme") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Scenes to Plan: ${state.desiredSceneCount}",
                                style = MaterialTheme.typography.labelLarge
                            )
                            StatBadge(label = "${state.desiredSceneCount} SCENES", accent = CyberMint)
                        }
                        Slider(
                            value = state.desiredSceneCount.toFloat(),
                            onValueChange = { onSceneCountChange(it.roundToInt()) },
                            valueRange = 2f..10f,
                            steps = 7,
                            colors = SliderDefaults.colors(
                                thumbColor = CyberMint,
                                activeTrackColor = CyberMint
                            )
                        )

                        Text("Target Aspect Ratio", style = MaterialTheme.typography.labelLarge)
                        HorizontalOptionChips(
                            items = AspectRatioPreset.entries,
                            selected = state.aspectRatio,
                            labelProvider = { it.label },
                            onSelect = onAspectRatioChange,
                            accentColor = ElectricCoral
                        )

                        Text("Caption Overlay Style", style = MaterialTheme.typography.labelLarge)
                        HorizontalOptionChips(
                            items = CaptionStyle.entries,
                            selected = state.captionStyle,
                            labelProvider = { it.label },
                            onSelect = onCaptionStyleChange,
                            accentColor = ViralAmber
                        )

                        Text("Background Music", style = MaterialTheme.typography.labelLarge)
                        HorizontalOptionChips(
                            items = MusicTrackPreset.entries.filter { it != MusicTrackPreset.CUSTOM_AUDIO },
                            selected = state.musicPreset,
                            labelProvider = { it.label },
                            onSelect = { onMusicChange(it, null) },
                            accentColor = CyberMint
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onExpandScenesWithAi,
                                enabled = state.storyboardAiState !is AiOpState.Loading,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CyberMint,
                                    contentColor = StudioObsidian
                                ),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(48.dp)
                                    .testTag("ai_expand_scenes_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("AI Plan Scenes")
                            }
                            OutlinedButton(
                                onClick = onAddBlankScene,
                                enabled = state.scenes.size < 10,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("add_blank_scene_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Scene")
                            }
                        }
                    }
                }
            }

            item {
                AiStatusBanner(state = state.storyboardAiState)
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onGenerateAllVisuals,
                        enabled = state.scenes.any { it.prompt.isNotBlank() && it.imagePath.isNullOrBlank() },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("generate_all_scene_visuals_button")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Render All Visuals")
                    }
                    Button(
                        onClick = onExportSceneVideo,
                        enabled = readySceneCount > 0,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCoral),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("assemble_scene_video_button")
                    ) {
                        Icon(Icons.Rounded.MovieCreation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Make Video ($readySceneCount)")
                    }
                }
            }

            items(state.scenes, key = { it.id }) { scene ->
                SceneEditorCard(
                    scene = scene,
                    aspectRatio = state.aspectRatio,
                    canDelete = state.scenes.size > 1,
                    onUpdate = onUpdateScene,
                    onDelete = { onRemoveScene(scene.id) },
                    onGenerateVisual = { onGenerateSceneVisual(scene.id) },
                    onPickLocalImage = {
                        pendingPickSceneId = scene.id
                        imagePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SceneEditorCard(
    scene: StoryboardScene,
    aspectRatio: AspectRatioPreset,
    canDelete: Boolean,
    onUpdate: (StoryboardScene) -> Unit,
    onDelete: () -> Unit,
    onGenerateVisual: () -> Unit,
    onPickLocalImage: () -> Unit
) {
    val previewRatio = when (aspectRatio) {
        AspectRatioPreset.VERTICAL_9_16 -> 9f / 14f
        AspectRatioPreset.PORTRAIT_4_5 -> 4f / 5f
        AspectRatioPreset.SQUARE_1_1 -> 1f
        AspectRatioPreset.LANDSCAPE_16_9 -> 16f / 9f
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = StudioSurfaceElevated),
        border = BorderStroke(1.dp, StudioOutline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("scene_card_${scene.index}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatBadge(label = "SCENE ${scene.index}", accent = CyberMint)
                    Text(
                        text = "${String.format("%.1f", scene.durationMs / 1000f)}s • ${scene.cameraMotion.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (canDelete) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete scene",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(StudioObsidian),
                contentAlignment = Alignment.Center
            ) {
                when {
                    scene.isGeneratingImage -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = CyberMint, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Generating Scene ${scene.index} visual (up to 60s)...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CyberMint
                            )
                        }
                    }
                    !scene.imagePath.isNullOrBlank() && File(scene.imagePath).exists() -> {
                        AsyncImage(
                            model = File(scene.imagePath),
                            contentDescription = "Scene ${scene.index} frame",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .aspectRatio(previewRatio)
                                .fillMaxSize()
                        )
                    }
                    else -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Image,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Write a scene prompt below and tap Render Visual or Pick Image",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (!scene.imageError.isNullOrBlank()) {
                Text(
                    text = scene.imageError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Medium
                )
            }

            OutlinedTextField(
                value = scene.prompt,
                onValueChange = { onUpdate(scene.copy(prompt = it, imageError = null)) },
                label = { Text("Scene ${scene.index} Visual Prompt") },
                placeholder = { Text("Describe character, action, lighting, meme template...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("scene_prompt_input_${scene.index}"),
                maxLines = 3
            )

            OutlinedTextField(
                value = scene.captionText,
                onValueChange = { onUpdate(scene.copy(captionText = it)) },
                label = { Text("Burned-in Caption / Meme Text") },
                placeholder = { Text("e.g. POV: YOU CHECK THE GROUP CHAT AT 3AM") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("scene_caption_input_${scene.index}"),
                maxLines = 2
            )

            Text("Camera Motion", style = MaterialTheme.typography.labelMedium)
            HorizontalOptionChips(
                items = CameraMotion.entries,
                selected = scene.cameraMotion,
                labelProvider = { it.label },
                onSelect = { onUpdate(scene.copy(cameraMotion = it)) },
                accentColor = ViralAmber
            )

            Text("Transition", style = MaterialTheme.typography.labelMedium)
            HorizontalOptionChips(
                items = TransitionStyle.entries,
                selected = scene.transition,
                labelProvider = { it.label },
                onSelect = { onUpdate(scene.copy(transition = it)) },
                accentColor = ElectricCoral
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onGenerateVisual,
                    enabled = !scene.isGeneratingImage,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberMint,
                        contentColor = StudioObsidian
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("render_scene_visual_${scene.index}")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (scene.imagePath == null) "Render Visual" else "Regenerate")
                }
                OutlinedButton(
                    onClick = onPickLocalImage,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pick_scene_image_${scene.index}")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pick Image")
                }
            }
        }
    }
}
