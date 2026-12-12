package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.SavedClipProject
import com.example.data.local.SavedSceneProject
import com.example.domain.ExportedVideoItem
import com.example.domain.NicheType
import com.example.ui.components.SectionLabel
import com.example.ui.components.StatBadge
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.CyberMint
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.ViralAmber

@Composable
fun StudioHomeScreen(
    savedClipProjects: List<SavedClipProject>,
    savedSceneProjects: List<SavedSceneProject>,
    exportedVideos: List<ExportedVideoItem>,
    onOpenClipper: (NicheType?) -> Unit,
    onOpenScenes: (NicheType?) -> Unit,
    onOpenExportHub: () -> Unit,
    onLoadClipProject: (SavedClipProject) -> Unit,
    onLoadSceneProject: (SavedSceneProject) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                HeroStudioCard(
                    onStartAutoClip = { onOpenClipper(NicheType.WHOP_CLIPPING) },
                    onStartSceneReel = { onOpenScenes(NicheType.VIRAL_ANIMATION) }
                )
            }

            item {
                SectionLabel(
                    title = "Creator Workflows",
                    subtitle = "Launch an automated editing pipeline by platform niche"
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    WorkflowQuickCard(
                        title = "10-Clip Whop Cutter",
                        subtitle = "1 video -> 10 paced clips, hooks, music & captions",
                        badge = "AUTO-CLIP",
                        accent = ElectricCoral,
                        icon = Icons.Rounded.ContentCut,
                        onClick = { onOpenClipper(NicheType.WHOP_CLIPPING) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("card_whop_cutter")
                    )
                    WorkflowQuickCard(
                        title = "Prompt-to-Scene",
                        subtitle = "Meme & viral animation prompts -> MP4 reels",
                        badge = "AI SCENES",
                        accent = CyberMint,
                        icon = Icons.Rounded.MovieCreation,
                        onClick = { onOpenScenes(NicheType.VIRAL_ANIMATION) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("card_scene_studio")
                    )
                }
            }

            item {
                SectionLabel(
                    title = "Niche Presets",
                    subtitle = "One-tap style tuning for TikTok, YouTube Shorts & Facebook"
                )
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(NicheType.entries) { niche ->
                        NichePresetCard(
                            niche = niche,
                            onClick = {
                                if (niche == NicheType.VIRAL_ANIMATION || niche == NicheType.MEME_VIDEO) {
                                    onOpenScenes(niche)
                                } else {
                                    onOpenClipper(niche)
                                }
                            }
                        )
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = StudioSurfaceElevated),
                    border = BorderStroke(1.dp, StudioOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenExportHub)
                        .testTag("card_export_vault_summary")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Surface(
                                color = ViralAmber.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Publish,
                                        contentDescription = "Export Hub",
                                        tint = ViralAmber
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Multi-Platform Export Vault",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${exportedVideos.size} rendered MP4 reel(s) ready for TikTok, Shorts & Facebook",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Open Export Hub",
                            tint = ViralAmber
                        )
                    }
                }
            }

            if (savedClipProjects.isNotEmpty() || savedSceneProjects.isNotEmpty()) {
                item {
                    SectionLabel(
                        title = "Recent Projects",
                        subtitle = "Resume your saved clip timelines and scene storyboards"
                    )
                }

                items(savedClipProjects.take(4), key = { "clip_${it.id}" }) { proj ->
                    SavedProjectRow(
                        title = proj.name,
                        meta = "${proj.niche.label} • ${proj.clips.size} clips • ${formatDurationMs(proj.sourceDurationMs)}",
                        badge = "CLIPS",
                        accent = ElectricCoral,
                        onClick = { onLoadClipProject(proj) }
                    )
                }

                items(savedSceneProjects.take(4), key = { "scene_${it.id}" }) { proj ->
                    SavedProjectRow(
                        title = proj.title,
                        meta = "${proj.niche.label} • ${proj.scenes.size} scenes",
                        badge = "SCENES",
                        accent = CyberMint,
                        onClick = { onLoadSceneProject(proj) }
                    )
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun HeroStudioCard(
    onStartAutoClip: () -> Unit,
    onStartSceneReel: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(StudioSurfaceElevated)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_studio_hero_1797061449665),
            contentDescription = "ClipForge Studio Timeline Artwork",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            StudioObsidian.copy(alpha = 0.25f),
                            StudioObsidian.copy(alpha = 0.88f),
                            StudioObsidian.copy(alpha = 0.97f)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatBadge(label = "AI AUTO-CAPTIONS", accent = CyberMint)
                StatBadge(label = "10X CLIPPER", accent = ElectricCoral)
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Turn 1 Video Into 10 Viral Cuts",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Auto-clip long videos, animate scene prompts, burn captions & publish to TikTok, Shorts, and Facebook.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onStartAutoClip,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCoral),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("hero_auto_clip_button")
                ) {
                    Icon(Icons.Rounded.ContentCut, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Auto-Clip Video", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = onStartSceneReel,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberMint,
                        contentColor = StudioObsidian
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("hero_scene_prompt_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Prompt Scenes", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun WorkflowQuickCard(
    title: String,
    subtitle: String,
    badge: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = StudioSurfaceElevated),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.38f)),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatBadge(label = badge, accent = accent)
                Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun NichePresetCard(
    niche: NicheType,
    onClick: () -> Unit
) {
    val accent = when (niche) {
        NicheType.WHOP_CLIPPING -> ElectricCoral
        NicheType.MEME_VIDEO -> ViralAmber
        NicheType.VIRAL_ANIMATION -> CyberMint
        else -> MaterialTheme.colorScheme.primary
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = StudioSurfaceElevated),
        border = BorderStroke(1.dp, StudioOutline),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .width(176.dp)
            .clickable(onClick = onClick)
            .testTag("niche_preset_${niche.name.lowercase()}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            StatBadge(label = niche.badge, accent = accent)
            Spacer(Modifier.height(8.dp))
            Text(text = niche.label, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                text = niche.promptHint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SavedProjectRow(
    title: String,
    meta: String,
    badge: String,
    accent: Color,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = StudioSurfaceElevated),
        border = BorderStroke(1.dp, StudioOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Rounded.VideoLibrary,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            StatBadge(label = badge, accent = accent)
        }
    }
}
