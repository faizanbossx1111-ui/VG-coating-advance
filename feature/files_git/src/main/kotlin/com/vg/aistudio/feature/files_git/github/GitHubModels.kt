package com.vg.aistudio.feature.files_git.github

import androidx.compose.runtime.Immutable

@Immutable
data class GitHubRepo(
    val fullName: String,
    val name: String,
    val defaultBranch: String,
    val isPrivate: Boolean
)

@Immutable
data class GitHubCommit(
    val shaShort: String,
    val message: String,
    val author: String
)

@Immutable
data class GitHubWorkflowRun(
    val id: Long,
    val name: String,
    val status: String,
    val conclusion: String?
)

@Immutable
data class SecretLeakFinding(
    val ruleName: String,
    val hindiWarning: String
)

@Immutable
data class WorkflowTemplate(
    val id: String,
    val title: String,
    val filePath: String,
    val description: String,
    val yamlContent: String
)
