package com.vg.aistudio.feature.files_git.github

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.vg.aistudio.core.database.dao.BuildLogDao
import com.vg.aistudio.core.database.entity.BuildLogEntity
import com.vg.aistudio.core.designsystem.components.GlowingActionButton
import com.vg.aistudio.core.designsystem.components.LiquidGlassCard
import com.vg.aistudio.core.designsystem.components.VgStatusChip
import com.vg.aistudio.core.designsystem.theme.LocalVgPalette
import com.vg.aistudio.core.designsystem.theme.VgAmber
import com.vg.aistudio.core.designsystem.theme.VgConsoleTextStyle
import com.vg.aistudio.core.designsystem.theme.VgCoral
import com.vg.aistudio.core.designsystem.theme.VgEmerald
import com.vg.aistudio.core.security.SecureVault
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GitHubControlUiState(
    val patInput: String = "",
    val repos: List<GitHubRepo> = emptyList(),
    val selectedRepo: GitHubRepo? = null,
    val branches: List<String> = emptyList(),
    val selectedBranch: String = "main",
    val commits: List<GitHubCommit> = emptyList(),
    val workflowRuns: List<GitHubWorkflowRun> = emptyList(),
    val newRepoName: String = "",
    val pushFilePath: String = "README.md",
    val pushContent: String = "# Updated via VG AI Studio\n",
    val pushMessage: String = "Update from VG AI Studio",
    val leakFindings: List<SecretLeakFinding> = emptyList(),
    val pendingPushWorkflow: WorkflowTemplate? = null,
    val isLoading: Boolean = false,
    val statusMessage: String? = null
)

@HiltViewModel
class GitHubControlViewModel @Inject constructor(
    private val secureVault: SecureVault,
    private val apiClient: GitHubApiClient,
    private val leakScanner: SecretLeakScanner,
    private val buildLogDao: BuildLogDao
) : ViewModel() {

    val workflowTemplates: List<WorkflowTemplate>
        get() = GitHubWorkflowGenerator.templates

    private val _state = MutableStateFlow(
        GitHubControlUiState(patInput = secureVault.getSecret(SecureVault.KEY_GITHUB_PAT).orEmpty())
    )
    val state: StateFlow<GitHubControlUiState> = _state.asStateFlow()

    fun updatePat(value: String) = _state.update { it.copy(patInput = value) }
    fun savePat() {
        secureVault.putSecret(SecureVault.KEY_GITHUB_PAT, _state.value.patInput.trim())
        _state.update { it.copy(statusMessage = "GitHub PAT Keystore Vault में सुरक्षित save हो गया।") }
    }

    fun updateNewRepoName(value: String) = _state.update { it.copy(newRepoName = value) }
    fun updatePushPath(value: String) = _state.update { it.copy(pushFilePath = value) }
    fun updatePushContent(value: String) = _state.update { it.copy(pushContent = value) }
    fun updatePushMessage(value: String) = _state.update { it.copy(pushMessage = value) }

    fun refreshRepos() {
        val pat = _state.value.patInput.trim()
        if (pat.isBlank()) {
            _state.update { it.copy(statusMessage = "कृपया पहले GitHub PAT डालें।") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, statusMessage = "Repos load हो रही हैं...") }
            apiClient.listRepos(pat).onSuccess { list ->
                val first = _state.value.selectedRepo ?: list.firstOrNull()
                _state.update {
                    it.copy(
                        isLoading = false,
                        repos = list,
                        selectedRepo = first,
                        selectedBranch = first?.defaultBranch ?: "main",
                        statusMessage = "${list.size} repos मिलीं।"
                    )
                }
                if (first != null) selectRepo(first)
            }.onFailure { ex ->
                _state.update { it.copy(isLoading = false, statusMessage = ex.message ?: "Repo load fail हुआ।") }
            }
        }
    }

    fun createRepo() {
        val pat = _state.value.patInput.trim()
        val name = _state.value.newRepoName.trim()
        if (pat.isBlank() || name.isBlank()) {
            _state.update { it.copy(statusMessage = "PAT और नया repo नाम ज़रूरी है।") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            apiClient.createRepo(pat, name, isPrivate = true).onSuccess { repo ->
                _state.update {
                    it.copy(
                        isLoading = false,
                        newRepoName = "",
                        repos = listOf(repo) + it.repos,
                        selectedRepo = repo,
                        selectedBranch = repo.defaultBranch,
                        statusMessage = "Repo '${repo.fullName}' बन गई!"
                    )
                }
            }.onFailure { ex ->
                _state.update { it.copy(isLoading = false, statusMessage = ex.message ?: "Repo नहीं बन सकी।") }
            }
        }
    }

    fun selectRepo(repo: GitHubRepo) {
        val pat = _state.value.patInput.trim()
        _state.update { it.copy(selectedRepo = repo, selectedBranch = repo.defaultBranch) }
        viewModelScope.launch {
            apiClient.listBranches(pat, repo.fullName).onSuccess { branches ->
                _state.update { it.copy(branches = branches) }
            }
            apiClient.listCommits(pat, repo.fullName, repo.defaultBranch).onSuccess { commits ->
                _state.update { it.copy(commits = commits) }
            }
            pollWorkflowRuns()
        }
    }

    fun selectBranch(branch: String) {
        val repo = _state.value.selectedRepo ?: return
        val pat = _state.value.patInput.trim()
        _state.update { it.copy(selectedBranch = branch) }
        viewModelScope.launch {
            apiClient.listCommits(pat, repo.fullName, branch).onSuccess { commits ->
                _state.update { it.copy(commits = commits) }
            }
        }
    }

    fun tryQuickFilePush(bypassWarning: Boolean = false) {
        val s = _state.value
        val repo = s.selectedRepo ?: run {
            _state.update { it.copy(statusMessage = "कृपया पहले कोई repo चुनें।") }
            return
        }
        if (!bypassWarning) {
            val leaks = leakScanner.scan(s.pushFilePath, s.pushContent)
            if (leaks.isNotEmpty()) {
                _state.update { it.copy(leakFindings = leaks) }
                return
            }
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, leakFindings = emptyList()) }
            apiClient.pushFile(
                pat = s.patInput.trim(),
                fullName = repo.fullName,
                branch = s.selectedBranch,
                filePath = s.pushFilePath,
                content = s.pushContent,
                commitMessage = s.pushMessage
            ).onSuccess { msg ->
                buildLogDao.insertLog(
                    BuildLogEntity(
                        taskName = ":github:push",
                        level = "SUCCESS",
                        message = msg,
                        source = "GITHUB_ACTIONS"
                    )
                )
                _state.update { it.copy(isLoading = false, statusMessage = msg) }
            }.onFailure { ex ->
                _state.update { it.copy(isLoading = false, statusMessage = ex.message ?: "Push fail हुआ।") }
            }
        }
    }

    fun dismissLeakWarning() = _state.update { it.copy(leakFindings = emptyList()) }

    fun pushWorkflowTemplate(template: WorkflowTemplate) {
        val s = _state.value
        val repo = s.selectedRepo ?: run {
            _state.update { it.copy(statusMessage = "Workflow push करने के लिए पहले repo चुनें।") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            apiClient.pushFile(
                pat = s.patInput.trim(),
                fullName = repo.fullName,
                branch = s.selectedBranch,
                filePath = template.filePath,
                content = template.yamlContent,
                commitMessage = "Add ${template.title} workflow via VG AI Studio"
            ).onSuccess { msg ->
                buildLogDao.insertLog(
                    BuildLogEntity(
                        taskName = ":github:workflow",
                        level = "INFO",
                        message = "Workflow pushed: ${template.filePath} → Actions tab ready.",
                        source = "GITHUB_ACTIONS"
                    )
                )
                _state.update { it.copy(isLoading = false, statusMessage = msg) }
            }.onFailure { ex ->
                _state.update { it.copy(isLoading = false, statusMessage = ex.message ?: "Workflow push fail हुआ।") }
            }
        }
    }

    fun pollWorkflowRuns() {
        val repo = _state.value.selectedRepo ?: return
        val pat = _state.value.patInput.trim()
        if (pat.isBlank()) return
        viewModelScope.launch {
            apiClient.listWorkflowRuns(pat, repo.fullName).onSuccess { runs ->
                _state.update {
                    it.copy(
                        workflowRuns = runs,
                        statusMessage = "Actions status synced (${runs.size} runs streamed to Actions tab)."
                    )
                }
                runs.take(3).forEach { run ->
                    buildLogDao.insertLog(
                        BuildLogEntity(
                            taskName = ":actions:${run.name}",
                            level = when (run.conclusion) {
                                "success" -> "SUCCESS"
                                "failure" -> "ERROR"
                                else -> "INFO"
                            },
                            message = "Run #${run.id} (${run.status}/${run.conclusion ?: "running"}) on ${repo.fullName}",
                            source = "GITHUB_ACTIONS"
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun GitHubControlPanelScreen(
    onBack: (() -> Unit)? = null,
    viewModel: GitHubControlViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalVgPalette.current
    var showPat by remember { mutableStateOf(false) }

    // Secret Leak Scanner Hindi Warning Dialog
    if (state.leakFindings.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = viewModel::dismissLeakWarning,
            icon = { Icon(Icons.Rounded.Security, contentDescription = null, tint = VgCoral) },
            title = { Text("Secret Leak चेतावनी!") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.leakFindings.forEach { finding ->
                        Text("• ${finding.hindiWarning}", style = MaterialTheme.typography.bodyMedium, color = VgCoral)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.tryQuickFilePush(bypassWarning = true) },
                    colors = ButtonDefaults.buttonColors(containerColor = VgCoral)
                ) {
                    Text("फिर भी Push करें")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissLeakWarning) {
                    Text("रोकें (सुरक्षित)")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (onBack != null) 16.dp else 0.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (onBack != null) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                    }
                    Column {
                        Text("GitHub & CI/CD Control Panel", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                        Text("PAT auth • Secret Leak Scanner • Actions YAML", style = MaterialTheme.typography.labelSmall, color = palette.accent)
                    }
                }
            }
        }

        // PAT Card
        item {
            LiquidGlassCard {
                Text("GitHub PAT (Encrypted — No OAuth Login)", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = state.patInput,
                    onValueChange = viewModel::updatePat,
                    label = { Text("Personal Access Token (ghp_...)") },
                    singleLine = true,
                    visualTransformation = if (showPat) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPat = !showPat }) {
                            Icon(if (showPat) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = null)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = viewModel::savePat, modifier = Modifier.weight(1f)) { Text("Save PAT") }
                    OutlinedButton(onClick = viewModel::refreshRepos, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Text(" Refresh Repos")
                    }
                }
            }
        }

        state.statusMessage?.let { msg ->
            item {
                Text(msg, style = MaterialTheme.typography.labelSmall, color = palette.accent)
            }
        }

        // New Repo Card
        item {
            LiquidGlassCard {
                Text("New Repository", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.newRepoName,
                        onValueChange = viewModel::updateNewRepoName,
                        placeholder = { Text("my-awesome-app") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = viewModel::createRepo) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Text(" Create")
                    }
                }
            }
        }

        // Repos & Branches & Commits
        if (state.repos.isNotEmpty()) {
            item {
                LiquidGlassCard {
                    Text("Repositories (${state.repos.size})", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.repos.forEach { repo ->
                            FilterChip(
                                selected = state.selectedRepo?.fullName == repo.fullName,
                                onClick = { viewModel.selectRepo(repo) },
                                label = { Text(repo.name) }
                            )
                        }
                    }
                    if (state.branches.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Branches:", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            state.branches.forEach { branch ->
                                FilterChip(
                                    selected = state.selectedBranch == branch,
                                    onClick = { viewModel.selectBranch(branch) },
                                    label = { Text(branch) }
                                )
                            }
                        }
                    }
                    if (state.commits.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Recent Commits:", style = MaterialTheme.typography.labelSmall, color = palette.accent)
                        state.commits.take(4).forEach { c ->
                            Text("• ${c.shaShort} — ${c.message}", style = VgConsoleTextStyle, color = palette.textSecondary, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Quick File Push + Secret Leak Scanner
        item {
            LiquidGlassCard {
                Text("Quick File Push (Secret Leak Scanner ON)", style = MaterialTheme.typography.titleMedium, color = palette.primary)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = state.pushFilePath,
                    onValueChange = viewModel::updatePushPath,
                    label = { Text("File Path (e.g. docs/notes.md)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = state.pushMessage,
                    onValueChange = viewModel::updatePushMessage,
                    label = { Text("Commit Message") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = state.pushContent,
                    onValueChange = viewModel::updatePushContent,
                    label = { Text("File Content") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                GlowingActionButton(
                    text = "Scan & Push File",
                    onClick = { viewModel.tryQuickFilePush(bypassWarning = false) },
                    icon = Icons.Rounded.CloudUpload,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // One-Tap GitHub Actions Workflow Generator
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("One-Tap Actions Workflows", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                OutlinedButton(onClick = viewModel::pollWorkflowRuns) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Text(" Poll Logs")
                }
            }
        }

        items(viewModel.workflowTemplates, key = { it.id }) { tpl ->
            LiquidGlassCard {
                Text(tpl.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Text(tpl.filePath, style = MaterialTheme.typography.labelSmall, color = palette.accent)
                Spacer(modifier = Modifier.height(4.dp))
                Text(tpl.description, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = { viewModel.pushWorkflowTemplate(tpl) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.CloudUpload, contentDescription = null)
                    Text(" Push Workflow YAML")
                }
            }
        }

        // Live Actions Runs List
        if (state.workflowRuns.isNotEmpty()) {
            item {
                LiquidGlassCard(borderColor = VgEmerald.copy(alpha = 0.45f)) {
                    Text("Latest GitHub Actions Runs (Synced → Actions Tab)", style = MaterialTheme.typography.titleMedium, color = VgEmerald)
                    Spacer(modifier = Modifier.height(6.dp))
                    state.workflowRuns.take(5).forEach { run ->
                        val chipColor = when (run.conclusion) {
                            "success" -> VgEmerald
                            "failure" -> VgCoral
                            else -> VgAmber
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${run.name} #${run.id}", style = VgConsoleTextStyle, color = palette.textPrimary, modifier = Modifier.weight(1f))
                            VgStatusChip(label = run.conclusion ?: run.status, color = chipColor)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}
