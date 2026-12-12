package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Publish
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.configureAppCheck
import com.example.ui.ClipForgeViewModel
import com.example.ui.screens.AutoClipperScreen
import com.example.ui.screens.ExportHubScreen
import com.example.ui.screens.SceneStudioScreen
import com.example.ui.screens.StudioHomeScreen
import com.example.ui.theme.ClipForgeTheme
import com.example.ui.theme.CyberMint
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import kotlinx.serialization.Serializable

@Serializable
object StudioRoute

@Serializable
object AutoClipperRoute

@Serializable
object SceneStudioRoute

@Serializable
object ExportHubRoute

private data class NavDestinationItem(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_ITEMS = listOf(
    NavDestinationItem(
        route = StudioRoute,
        label = "Studio",
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_studio"
    ),
    NavDestinationItem(
        route = AutoClipperRoute,
        label = "Auto-Clip",
        selectedIcon = Icons.Rounded.ContentCut,
        unselectedIcon = Icons.Outlined.ContentCut,
        testTag = "nav_auto_clip"
    ),
    NavDestinationItem(
        route = SceneStudioRoute,
        label = "Scenes",
        selectedIcon = Icons.Rounded.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_scenes"
    ),
    NavDestinationItem(
        route = ExportHubRoute,
        label = "Export",
        selectedIcon = Icons.Rounded.Publish,
        unselectedIcon = Icons.Outlined.Publish,
        testTag = "nav_export"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            ClipForgeTheme {
                ClipForgeApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClipForgeApp(
    viewModel: ClipForgeViewModel = viewModel()
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val clipperState by viewModel.clipperState.collectAsStateWithLifecycle()
    val sceneState by viewModel.sceneState.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val savedClipProjects by viewModel.savedClipProjects.collectAsStateWithLifecycle()
    val savedSceneProjects by viewModel.savedSceneProjects.collectAsStateWithLifecycle()
    val exportedVideos by viewModel.exportedVideos.collectAsStateWithLifecycle()

    fun navigateTo(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = StudioObsidian,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "ClipForge",
                            style = MaterialTheme.typography.headlineSmall
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = StudioObsidian,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(containerColor = StudioSurface) {
                        NAV_ITEMS.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricCoral,
                                    selectedTextColor = ElectricCoral,
                                    indicatorColor = ElectricCoral.copy(alpha = 0.16f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = StudioSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CyberMint,
                                    selectedTextColor = CyberMint,
                                    indicatorColor = CyberMint.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = StudioRoute
                    ) {
                        composable<StudioRoute> {
                            StudioHomeScreen(
                                savedClipProjects = savedClipProjects,
                                savedSceneProjects = savedSceneProjects,
                                exportedVideos = exportedVideos,
                                onOpenClipper = { niche ->
                                    niche?.let { viewModel.updateClipperNiche(it) }
                                    navigateTo(AutoClipperRoute)
                                },
                                onOpenScenes = { niche ->
                                    niche?.let { viewModel.updateSceneNiche(it) }
                                    navigateTo(SceneStudioRoute)
                                },
                                onOpenExportHub = { navigateTo(ExportHubRoute) },
                                onLoadClipProject = { proj ->
                                    viewModel.loadSavedClipProject(proj)
                                    navigateTo(AutoClipperRoute)
                                },
                                onLoadSceneProject = { proj ->
                                    viewModel.loadSavedSceneProject(proj)
                                    navigateTo(SceneStudioRoute)
                                }
                            )
                        }

                        composable<AutoClipperRoute> {
                            AutoClipperScreen(
                                state = clipperState,
                                onPickVideo = viewModel::selectSourceVideo,
                                onNicheChange = viewModel::updateClipperNiche,
                                onEditStyleChange = viewModel::updateClipperEditStyle,
                                onPacingChange = viewModel::updateClipperPacing,
                                onTransitionChange = viewModel::updateClipperTransition,
                                onCaptionStyleChange = viewModel::updateClipperCaptionStyle,
                                onMusicChange = viewModel::updateClipperMusic,
                                onClipCountChange = viewModel::updateDesiredClipCount,
                                onCreatorNotesChange = viewModel::updateCreatorNotes,
                                onAiAutoClip = viewModel::runAiAutoClipAndCaption,
                                onQuickSplit = viewModel::quickSplitClipsEvenly,
                                onSelectClip = viewModel::selectClip,
                                onToggleClipExport = viewModel::toggleClipSelectedForExport,
                                onUpdateClip = viewModel::updateClip,
                                onRegenerateCaptions = viewModel::regenerateClipCaptionsWithAi,
                                onGoToExport = { navigateTo(ExportHubRoute) }
                            )
                        }

                        composable<SceneStudioRoute> {
                            SceneStudioScreen(
                                state = sceneState,
                                onNicheChange = viewModel::updateSceneNiche,
                                onTitleChange = viewModel::updateSceneProjectTitle,
                                onConceptChange = viewModel::updateStoryConcept,
                                onVisualStyleChange = viewModel::updateVisualStyleNotes,
                                onSceneCountChange = viewModel::updateDesiredSceneCount,
                                onAspectRatioChange = viewModel::updateSceneAspectRatio,
                                onCaptionStyleChange = viewModel::updateSceneCaptionStyle,
                                onMusicChange = viewModel::updateSceneMusic,
                                onExpandScenesWithAi = viewModel::expandConceptIntoScenesWithAi,
                                onAddBlankScene = viewModel::addBlankScene,
                                onUpdateScene = viewModel::updateSceneItem,
                                onRemoveScene = viewModel::removeSceneItem,
                                onGenerateSceneVisual = viewModel::generateVisualForScene,
                                onGenerateAllVisuals = viewModel::generateAllPendingSceneVisuals,
                                onAttachSceneImage = viewModel::attachPickedImageToScene,
                                onExportSceneVideo = {
                                    viewModel.exportSceneStoryboardVideo()
                                    navigateTo(ExportHubRoute)
                                }
                            )
                        }

                        composable<ExportHubRoute> {
                            ExportHubScreen(
                                exportState = exportState,
                                selectedClipsCount = clipperState.clips.count { it.isSelectedForExport },
                                readyScenesCount = sceneState.scenes.count { !it.imagePath.isNullOrBlank() },
                                exportedVideos = exportedVideos,
                                onPlatformChange = viewModel::updateExportPlatform,
                                onAspectRatioChange = viewModel::updateExportAspectRatio,
                                onCaptionStyleChange = viewModel::updateExportCaptionStyle,
                                onMusicChange = viewModel::updateExportMusic,
                                onExportClipsBatch = viewModel::exportSelectedClipsBatch,
                                onExportSceneReel = viewModel::exportSceneStoryboardVideo,
                                onSaveToGallery = viewModel::saveExportToGallery,
                                onShareToPlatform = viewModel::shareExportToPlatform,
                                onCopyMetadata = viewModel::copyMetadataToClipboard,
                                onDeleteExport = viewModel::deleteExport
                            )
                        }
                    }
                }
            }
        }
    }
}
