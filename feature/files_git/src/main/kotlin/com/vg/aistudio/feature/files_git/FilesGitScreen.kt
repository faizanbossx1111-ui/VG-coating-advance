package com.vg.aistudio.feature.files_git

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vg.aistudio.core.designsystem.components.GlowingActionButton
import com.vg.aistudio.core.designsystem.components.LiquidGlassCard
import com.vg.aistudio.core.designsystem.components.VgScreenHeader
import com.vg.aistudio.core.designsystem.components.VgStatusChip
import com.vg.aistudio.core.designsystem.theme.LocalVgPalette
import com.vg.aistudio.core.designsystem.theme.VgAmber
import com.vg.aistudio.core.designsystem.theme.VgConsoleTextStyle
import com.vg.aistudio.core.designsystem.theme.VgCoral
import com.vg.aistudio.core.designsystem.theme.VgEmerald

@Composable
fun FilesGitScreen(
    viewModel: FilesGitViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalVgPalette.current

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.attachFile(uri)
    }

    val shaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.computeFingerprintFromFile(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        VgScreenHeader(
            title = "Files & Git",
            subtitle = "File Drop, Path Scanner, Diff & Security Guard",
            icon = Icons.Rounded.FolderSpecial,
            badgeText = "${state.attachments.size} attached",
            badgeColor = palette.primary
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilesGitTab.entries.forEach { tab ->
                FilterChip(
                    selected = state.selectedTab == tab,
                    onClick = { viewModel.selectTab(tab) },
                    label = { Text(tab.label) }
                )
            }
        }

        state.statusMessage?.let { msg ->
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = msg, style = MaterialTheme.typography.labelSmall, color = palette.accent)
        }

        Spacer(modifier = Modifier.height(8.dp))
        when (state.selectedTab) {
            FilesGitTab.DROP_SCAN -> DropAndScanTab(
                state = state,
                onPickFile = { filePicker.launch(arrayOf("*/*")) },
                onRemoveAttachment = viewModel::removeAttachment,
                onPathChange = viewModel::updatePathInput,
                onScanPath = viewModel::scanPath
            )
            FilesGitTab.DIFF_PATCH -> DiffAndPatchTab(
                patch = state.activePatch,
                onApply = viewModel::applyActivePatch,
                onRevert = viewModel::revertActivePatch,
                onExportZip = viewModel::exportModifiedZip
            )
            FilesGitTab.SECURITY -> SecurityGuardTab(
                state = state,
                templates = viewModel.securityHardener.templates,
                onPickFileForSha = { shaPicker.launch(arrayOf("*/*")) },
                onExpectedShaChange = viewModel::updateExpectedSha256
            )
            FilesGitTab.GIT -> com.vg.aistudio.feature.files_git.github.GitHubControlPanelScreen()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DropAndScanTab(
    state: FilesGitUiState,
    onPickFile: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onPathChange: (String) -> Unit,
    onScanPath: () -> Unit
) {
    val palette = LocalVgPalette.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            GlowingActionButton(
                text = "Attach Any File (Code / ZIP / APK / Media / Config)",
                onClick = onPickFile,
                icon = Icons.Rounded.UploadFile,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (state.attachments.isNotEmpty()) {
            item {
                LiquidGlassCard {
                    Text("Attached Files (${state.attachments.size})", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    state.attachments.forEach { file ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(file.name, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                                Text(
                                    text = "${file.category.displayName} • ${file.sizeBytes / 1024} KB${if (file.sha256Prefix.isNotBlank()) " • SHA ${file.sha256Prefix}" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                            IconButton(onClick = { onRemoveAttachment(file.id) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = palette.textMuted)
                            }
                        }
                    }
                }
            }
        }

        item {
            LiquidGlassCard {
                Text("Path-Based Project Scanner", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = state.pathInput,
                    onValueChange = onPathChange,
                    placeholder = { Text("/storage/emulated/0/Projects/MyApp") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                GlowingActionButton(
                    text = if (state.isScanning) "Scanning..." else "Scan & Index Project",
                    onClick = onScanPath,
                    icon = Icons.Rounded.Search,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        state.scanResult?.let { scan ->
            item {
                LiquidGlassCard(borderColor = if (scan.error == null) VgEmerald.copy(alpha = 0.5f) else VgCoral.copy(alpha = 0.5f)) {
                    Text(
                        text = scan.error ?: "Scan Complete • ${scan.totalFiles} files indexed",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (scan.error == null) VgEmerald else VgCoral
                    )
                    if (scan.frameworksDetected.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            scan.frameworksDetected.forEach { fw -> VgStatusChip(label = fw, color = palette.primary) }
                        }
                    }
                    if (scan.buildScripts.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Build Scripts:", style = MaterialTheme.typography.labelSmall, color = palette.accent)
                        scan.buildScripts.forEach { Text("• $it", style = VgConsoleTextStyle, color = palette.textSecondary) }
                    }
                }
            }
        }

        if (state.bookmarks.isNotEmpty()) {
            item {
                LiquidGlassCard {
                    Text("Saved Path Bookmarks", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    state.bookmarks.forEach { bm ->
                        Text(
                            text = "📁 ${bm.label} — ${bm.absolutePath}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPathChange(bm.absolutePath) }
                                .padding(vertical = 4.dp)
                        )
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun DiffAndPatchTab(
    patch: PatchProposal?,
    onApply: () -> Unit,
    onRevert: () -> Unit,
    onExportZip: () -> Unit
) {
    val palette = LocalVgPalette.current
    if (patch == null) return

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            LiquidGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Visual Diff: ${patch.fileName}", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    VgStatusChip(
                        label = if (patch.isApplied) "Applied" else "Pending",
                        color = if (patch.isApplied) VgEmerald else VgAmber
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                patch.diffLines.forEach { line ->
                    val bg = when (line.type) {
                        DiffLineType.ADDED -> VgEmerald.copy(alpha = 0.16f)
                        DiffLineType.REMOVED -> VgCoral.copy(alpha = 0.16f)
                        DiffLineType.CONTEXT -> Color.Transparent
                    }
                    val prefix = when (line.type) {
                        DiffLineType.ADDED -> "+"
                        DiffLineType.REMOVED -> "-"
                        DiffLineType.CONTEXT -> " "
                    }
                    val fg = when (line.type) {
                        DiffLineType.ADDED -> VgEmerald
                        DiffLineType.REMOVED -> VgCoral
                        DiffLineType.CONTEXT -> palette.textSecondary
                    }
                    Text(
                        text = "$prefix ${line.lineNumber} | ${line.text}",
                        style = VgConsoleTextStyle,
                        color = fg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(bg)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onApply, modifier = Modifier.weight(1f)) { Text("Apply Patch") }
                OutlinedButton(onClick = onRevert, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.History, contentDescription = null)
                    Text(" Revert")
                }
            }
        }
        item {
            GlowingActionButton(
                text = "Export Modified ZIP",
                onClick = onExportZip,
                icon = Icons.Rounded.Archive,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun SecurityGuardTab(
    state: FilesGitUiState,
    templates: List<HardeningTemplate>,
    onPickFileForSha: () -> Unit,
    onExpectedShaChange: (String) -> Unit
) {
    val palette = LocalVgPalette.current
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            LiquidGlassCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = VgEmerald)
                    Text("App Security Hardener (Your Own Apps)", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Generate & verify SHA-256 signing fingerprints and add defensive tamper protection to your own apps.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                GlowingActionButton(
                    text = "Compute SHA-256 From File / APK",
                    onClick = onPickFileForSha,
                    icon = Icons.Rounded.Security,
                    modifier = Modifier.fillMaxWidth()
                )
                if (state.computedSha256.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Computed SHA-256:", style = MaterialTheme.typography.labelSmall, color = VgEmerald)
                    Text(state.computedSha256, style = VgConsoleTextStyle, color = palette.textPrimary)
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = state.expectedSha256,
                    onValueChange = onExpectedShaChange,
                    label = { Text("Expected SHA-256 (Verify Match)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                state.shaVerifyMatch?.let { matched ->
                    Spacer(modifier = Modifier.height(6.dp))
                    VgStatusChip(
                        label = if (matched) "SHA-256 MATCHED" else "MISMATCH",
                        color = if (matched) VgEmerald else VgCoral
                    )
                }
            }
        }

        items(templates, key = { it.id }) { tpl ->
            LiquidGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tpl.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text(tpl.description, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                    OutlinedButton(onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText(tpl.title, tpl.code))
                    }) {
                        Text("Copy")
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(tpl.code, style = VgConsoleTextStyle, color = palette.accent)
            }
        }
        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}
