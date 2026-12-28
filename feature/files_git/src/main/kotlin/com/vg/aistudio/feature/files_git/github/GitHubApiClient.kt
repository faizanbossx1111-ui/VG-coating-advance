package com.vg.aistudio.feature.files_git.github

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Lightweight GitHub REST API client authenticated via encrypted Personal Access Token (PAT).
 * Zero OAuth login wall required.
 */
@Singleton
class GitHubApiClient @Inject constructor(
    private val okHttpClient: OkHttpClient
) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private fun requestBuilder(url: String, pat: String): Request.Builder =
        Request.Builder()
            .url(url)
            .addHeader("Accept", "application/vnd.github+json")
            .addHeader("X-GitHub-Api-Version", "2022-11-28")
            .apply {
                if (pat.isNotBlank()) addHeader("Authorization", "Bearer $pat")
            }

    suspend fun listRepos(pat: String): Result<List<GitHubRepo>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = requestBuilder("https://api.github.com/user/repos?sort=updated&per_page=25", pat).get().build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}: PAT चेक करें।")
                val arr = JSONArray(resp.body?.string().orEmpty())
                (0 until arr.length()).map { idx ->
                    val o = arr.getJSONObject(idx)
                    GitHubRepo(
                        fullName = o.optString("full_name"),
                        name = o.optString("name"),
                        defaultBranch = o.optString("default_branch", "main"),
                        isPrivate = o.optBoolean("private", false)
                    )
                }
            }
        }
    }

    suspend fun createRepo(pat: String, name: String, isPrivate: Boolean): Result<GitHubRepo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = JSONObject()
                    .put("name", name.trim())
                    .put("private", isPrivate)
                    .put("auto_init", true)
                    .toString()
                    .toRequestBody(jsonMedia)
                val req = requestBuilder("https://api.github.com/user/repos", pat).post(body).build()
                okHttpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}: Repo नहीं बन सकी।")
                    val o = JSONObject(resp.body?.string().orEmpty())
                    GitHubRepo(
                        fullName = o.optString("full_name"),
                        name = o.optString("name"),
                        defaultBranch = o.optString("default_branch", "main"),
                        isPrivate = o.optBoolean("private", false)
                    )
                }
            }
        }

    suspend fun listBranches(pat: String, fullName: String): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = requestBuilder("https://api.github.com/repos/$fullName/branches", pat).get().build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}: Branches load नहीं हुईं।")
                val arr = JSONArray(resp.body?.string().orEmpty())
                (0 until arr.length()).map { arr.getJSONObject(it).optString("name") }
            }
        }
    }

    suspend fun listCommits(pat: String, fullName: String, branch: String): Result<List<GitHubCommit>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = requestBuilder("https://api.github.com/repos/$fullName/commits?sha=$branch&per_page=10", pat).get().build()
                okHttpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}: Commits नहीं मिले।")
                    val arr = JSONArray(resp.body?.string().orEmpty())
                    (0 until arr.length()).map { idx ->
                        val o = arr.getJSONObject(idx)
                        val commitObj = o.optJSONObject("commit")
                        GitHubCommit(
                            shaShort = o.optString("sha").take(7),
                            message = commitObj?.optString("message")?.lineSequence()?.firstOrNull().orEmpty(),
                            author = commitObj?.optJSONObject("author")?.optString("name").orEmpty()
                        )
                    }
                }
            }
        }

    suspend fun pushFile(
        pat: String,
        fullName: String,
        branch: String,
        filePath: String,
        content: String,
        commitMessage: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanPath = filePath.trim().trimStart('/')
            val encodedContent = Base64.encodeToString(content.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

            // Look up existing SHA if updating an existing file
            val existingSha = runCatching {
                val getReq = requestBuilder("https://api.github.com/repos/$fullName/contents/$cleanPath?ref=$branch", pat).get().build()
                okHttpClient.newCall(getReq).execute().use { r ->
                    if (r.isSuccessful) JSONObject(r.body?.string().orEmpty()).optString("sha").takeIf { it.isNotBlank() }
                    else null
                }
            }.getOrNull()

            val payload = JSONObject()
                .put("message", commitMessage.ifBlank { "Update $cleanPath via VG AI Studio" })
                .put("content", encodedContent)
                .put("branch", branch)
                .apply { if (existingSha != null) put("sha", existingSha) }
                .toString()
                .toRequestBody(jsonMedia)

            val putReq = requestBuilder("https://api.github.com/repos/$fullName/contents/$cleanPath", pat).put(payload).build()
            okHttpClient.newCall(putReq).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}: File push fail हुआ।")
                "Pushed $cleanPath → $fullName ($branch)"
            }
        }
    }

    suspend fun listWorkflowRuns(pat: String, fullName: String): Result<List<GitHubWorkflowRun>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = requestBuilder("https://api.github.com/repos/$fullName/actions/runs?per_page=8", pat).get().build()
                okHttpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}: Actions runs नहीं मिले।")
                    val root = JSONObject(resp.body?.string().orEmpty())
                    val arr = root.optJSONArray("workflow_runs") ?: JSONArray()
                    (0 until arr.length()).map { idx ->
                        val o = arr.getJSONObject(idx)
                        GitHubWorkflowRun(
                            id = o.optLong("id"),
                            name = o.optString("name", "Workflow"),
                            status = o.optString("status", "unknown"),
                            conclusion = o.optString("conclusion").takeIf { it.isNotBlank() && it != "null" }
                        )
                    }
                }
            }
        }
}
