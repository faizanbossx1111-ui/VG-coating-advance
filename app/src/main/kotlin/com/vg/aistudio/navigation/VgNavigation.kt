package com.vg.aistudio.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.vg.aistudio.core.designsystem.components.LiquidGlassBottomBar
import com.vg.aistudio.core.designsystem.components.LiquidGlassTopBar
import com.vg.aistudio.core.designsystem.components.VgAmbientBackdrop
import com.vg.aistudio.core.designsystem.theme.LocalGlassConfig
import com.vg.aistudio.core.designsystem.theme.LocalVgPalette
import com.vg.aistudio.feature.actions.ActionsScreen
import com.vg.aistudio.feature.chat.ChatScreen
import com.vg.aistudio.feature.chat.voice.VoiceTtsSettingsScreen
import com.vg.aistudio.feature.files_git.FilesGitScreen
import com.vg.aistudio.feature.files_git.github.GitHubControlPanelScreen
import com.vg.aistudio.feature.models.ModelsRouterScreen
import com.vg.aistudio.feature.models.screens.AiProvidersScreen
import com.vg.aistudio.feature.models.screens.AutoRouterSettingsScreen
import com.vg.aistudio.feature.models.screens.LocalModelsScreen
import com.vg.aistudio.feature.settings.SettingsScreen
import com.vg.aistudio.feature.settings.firebase.FirebaseEcosystemScreen
import com.vg.aistudio.feature.terminal.TerminalScreen

enum class VgTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    CHAT("chat", "AI Chat", Icons.Rounded.AutoAwesome),
    ACTIONS("actions", "Actions", Icons.Rounded.Bolt),
    TERMINAL("terminal", "Terminal", Icons.Rounded.Terminal),
    FILES_GIT("files_git", "Files & Git", Icons.Rounded.FolderSpecial),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings)
}

@Composable
fun VgStudioShell() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val palette = LocalVgPalette.current
    val glassConfig = LocalGlassConfig.current

    var isVoiceActive by remember { mutableStateOf(false) }
    var voiceLevel by remember { mutableFloatStateOf(0f) }

    VgAmbientBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Box(modifier = Modifier.statusBarsPadding()) {
                    LiquidGlassTopBar(
                        title = "VG AI Studio",
                        subtitle = "${glassConfig.themeId.displayName} • ${glassConfig.mode.displayName}",
                        statuses = listOf(
                            "AI" to true,
                            "GH" to false,
                            "TX" to true,
                            "SH" to false,
                            "RT" to false
                        ),
                        isVoiceActive = isVoiceActive,
                        voiceLevel = voiceLevel
                    )
                }
            },
            bottomBar = {
                Box(modifier = Modifier.navigationBarsPadding()) {
                    LiquidGlassBottomBar {
                        VgTab.entries.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (selected) palette.primary.copy(alpha = 0.22f)
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = if (selected) palette.primary else palette.textMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = tab.label,
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) palette.primary else palette.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = VgTab.CHAT.route
                ) {
                    composable(VgTab.CHAT.route) {
                        ChatScreen(
                            onVoiceActivityChanged = { active, level ->
                                isVoiceActive = active
                                voiceLevel = level
                            }
                        )
                    }
                    composable(VgTab.ACTIONS.route) { ActionsScreen() }
                    composable(VgTab.TERMINAL.route) { TerminalScreen() }
                    composable(VgTab.FILES_GIT.route) { FilesGitScreen() }
                    composable(VgTab.SETTINGS.route) {
                        SettingsScreen(
                            onOpenModelsRouter = { navController.navigate("models_router") },
                            onOpenAiProviders = { navController.navigate("ai_providers") },
                            onOpenLocalModels = { navController.navigate("local_models") },
                            onOpenAutoRouter = { navController.navigate("auto_router") },
                            onOpenVoiceSettings = { navController.navigate("voice_tts_settings") },
                            onOpenFirebaseEcosystem = { navController.navigate("firebase_ecosystem") },
                            onOpenGitHubControl = { navController.navigate("github_control") }
                        )
                    }
                    composable("models_router") {
                        ModelsRouterScreen(onBack = { navController.popBackStack() })
                    }
                    composable("ai_providers") {
                        AiProvidersScreen(onBack = { navController.popBackStack() })
                    }
                    composable("local_models") {
                        LocalModelsScreen(onBack = { navController.popBackStack() })
                    }
                    composable("auto_router") {
                        AutoRouterSettingsScreen(onBack = { navController.popBackStack() })
                    }
                    composable("voice_tts_settings") {
                        VoiceTtsSettingsScreen(onBack = { navController.popBackStack() })
                    }
                    composable("firebase_ecosystem") {
                        FirebaseEcosystemScreen(
                            onBack = { navController.popBackStack() },
                            onOpenAiProviders = { navController.navigate("ai_providers") }
                        )
                    }
                    composable("github_control") {
                        GitHubControlPanelScreen(onBack = { navController.popBackStack() })
                    }
                }
            }
        }
    }
}
