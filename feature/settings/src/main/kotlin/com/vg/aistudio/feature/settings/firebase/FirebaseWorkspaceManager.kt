package com.vg.aistudio.feature.settings.firebase

import androidx.compose.runtime.Immutable
import com.vg.aistudio.core.security.SecureVault
import org.json.JSONObject
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Immutable
data class FirebaseValidationResult(
    val isValid: Boolean,
    val inputType: String, // "google-services.json", "Firebase URL", "Invalid"
    val projectId: String? = null,
    val packageName: String? = null,
    val databaseUrl: String? = null,
    val storageBucket: String? = null,
    val hasApiKey: Boolean = false,
    val errors: List<String> = emptyList(),
    val warnings: List<String> = emptyList()
)

@Immutable
data class FirebaseWorkspaceConfig(
    val deviceWorkspaceId: String,
    val isCloudSyncEnabled: Boolean,
    val isStorageEnabled: Boolean,
    val isAppCheckEnabled: Boolean,
    val hasSavedConfig: Boolean,
    val databaseUrl: String,
    val gcpProjectId: String,
    val gcpRegion: String,
    val isGeminiKeySet: Boolean,
    val isDevToolsEnabled: Boolean
)

/**
 * Zero-login Firebase & Google Ecosystem manager.
 * Uses an anonymous local device workspace ID and stores all optional configs
 * encrypted inside SecureVault (Android Keystore / EncryptedSharedPreferences).
 */
@Singleton
class FirebaseWorkspaceManager @Inject constructor(
    private val secureVault: SecureVault
) {
    fun getOrCreateWorkspaceId(): String {
        val existing = secureVault.getSecret(SecureVault.KEY_DEVICE_WORKSPACE_ID)
        if (!existing.isNullOrBlank()) return existing
        val created = "vg_ws_${UUID.randomUUID().toString().take(12)}"
        secureVault.putSecret(SecureVault.KEY_DEVICE_WORKSPACE_ID, created)
        return created
    }

    fun loadConfig(): FirebaseWorkspaceConfig = FirebaseWorkspaceConfig(
        deviceWorkspaceId = getOrCreateWorkspaceId(),
        isCloudSyncEnabled = secureVault.getSecret(SecureVault.KEY_FIREBASE_SYNC_ENABLED)?.toBooleanStrictOrNull() ?: false,
        isStorageEnabled = secureVault.getSecret(SecureVault.KEY_FIREBASE_STORAGE_ENABLED)?.toBooleanStrictOrNull() ?: false,
        isAppCheckEnabled = secureVault.getSecret(SecureVault.KEY_FIREBASE_APP_CHECK_ENABLED)?.toBooleanStrictOrNull() ?: true,
        hasSavedConfig = secureVault.hasSecret(SecureVault.KEY_FIREBASE_CONFIG) || secureVault.hasSecret(SecureVault.KEY_FIREBASE_DB_URL),
        databaseUrl = secureVault.getSecret(SecureVault.KEY_FIREBASE_DB_URL).orEmpty(),
        gcpProjectId = secureVault.getSecret(SecureVault.KEY_GCP_PROJECT_ID).orEmpty(),
        gcpRegion = secureVault.getSecret(SecureVault.KEY_GCP_REGION)?.takeIf { it.isNotBlank() } ?: "us-east1",
        isGeminiKeySet = secureVault.hasSecret(SecureVault.KEY_GEMINI_API),
        isDevToolsEnabled = secureVault.getSecret(SecureVault.KEY_DEVTOOLS_NOTES_ENABLED)?.toBooleanStrictOrNull() ?: true
    )

    fun setCloudSyncEnabled(enabled: Boolean) {
        secureVault.putSecret(SecureVault.KEY_FIREBASE_SYNC_ENABLED, enabled.toString())
    }

    fun setStorageEnabled(enabled: Boolean) {
        secureVault.putSecret(SecureVault.KEY_FIREBASE_STORAGE_ENABLED, enabled.toString())
    }

    fun setAppCheckEnabled(enabled: Boolean) {
        secureVault.putSecret(SecureVault.KEY_FIREBASE_APP_CHECK_ENABLED, enabled.toString())
    }

    fun saveFirebaseConfigJson(rawJson: String) {
        secureVault.putSecret(SecureVault.KEY_FIREBASE_CONFIG, rawJson.trim())
    }

    fun saveFirebaseDatabaseUrl(url: String) {
        secureVault.putSecret(SecureVault.KEY_FIREBASE_DB_URL, url.trim())
    }

    fun saveGcpConfig(projectId: String, region: String) {
        secureVault.putSecret(SecureVault.KEY_GCP_PROJECT_ID, projectId.trim())
        secureVault.putSecret(SecureVault.KEY_GCP_REGION, region.trim().ifBlank { "us-east1" })
    }

    fun setDevToolsEnabled(enabled: Boolean) {
        secureVault.putSecret(SecureVault.KEY_DEVTOOLS_NOTES_ENABLED, enabled.toString())
    }

    fun clearFirebaseConfig() {
        secureVault.removeSecret(SecureVault.KEY_FIREBASE_CONFIG)
        secureVault.removeSecret(SecureVault.KEY_FIREBASE_DB_URL)
        secureVault.putSecret(SecureVault.KEY_FIREBASE_SYNC_ENABLED, "false")
        secureVault.putSecret(SecureVault.KEY_FIREBASE_STORAGE_ENABLED, "false")
    }

    fun validateInput(rawInput: String): FirebaseValidationResult {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return FirebaseValidationResult(
                isValid = false,
                inputType = "Invalid",
                errors = listOf("Please paste google-services.json content or a Firebase Database URL.")
            )
        }

        // Case 1: Firebase Realtime DB / Firestore URL
        if (trimmed.startsWith("https://") &&
            (trimmed.contains("firebaseio.com") || trimmed.contains("firebasedatabase.app") || trimmed.contains("firebaseapp.com"))
        ) {
            return FirebaseValidationResult(
                isValid = true,
                inputType = "Firebase URL",
                databaseUrl = trimmed,
                warnings = listOf("URL validated. Remember to also configure Firestore/RTDB Security Rules in Firebase Console.")
            )
        }

        // Case 2: google-services.json payload
        if (trimmed.startsWith("{")) {
            return runCatching {
                val root = JSONObject(trimmed)
                val projectInfo = root.optJSONObject("project_info")
                val projectId = projectInfo?.optString("project_id")?.takeIf { it.isNotBlank() }
                val dbUrl = projectInfo?.optString("firebase_url")?.takeIf { it.isNotBlank() }
                val storageBucket = projectInfo?.optString("storage_bucket")?.takeIf { it.isNotBlank() }

                val clients = root.optJSONArray("client")
                val firstClient = if (clients != null && clients.length() > 0) clients.optJSONObject(0) else null
                val packageName = firstClient
                    ?.optJSONObject("client_info")
                    ?.optJSONObject("android_client_info")
                    ?.optString("package_name")
                    ?.takeIf { it.isNotBlank() }

                val apiKeys = firstClient?.optJSONArray("api_key")
                val hasApiKey = apiKeys != null && apiKeys.length() > 0

                val errors = buildList {
                    if (projectId == null) add("Missing project_info.project_id")
                    if (packageName == null) add("Missing client[0].client_info.android_client_info.package_name")
                    if (!hasApiKey) add("Missing client[0].api_key entry")
                }

                val warnings = buildList {
                    if (storageBucket == null) add("storage_bucket not set (optional unless using Firebase Storage).")
                    if (dbUrl == null) add("firebase_url not set (only needed for Realtime Database).")
                    add("Never commit google-services.json to a public GitHub repository.")
                }

                FirebaseValidationResult(
                    isValid = errors.isEmpty(),
                    inputType = "google-services.json",
                    projectId = projectId,
                    packageName = packageName,
                    databaseUrl = dbUrl,
                    storageBucket = storageBucket,
                    hasApiKey = hasApiKey,
                    errors = errors,
                    warnings = warnings
                )
            }.getOrElse { ex ->
                FirebaseValidationResult(
                    isValid = false,
                    inputType = "Invalid",
                    errors = listOf("JSON parse error: ${ex.message ?: "malformed JSON"}")
                )
            }
        }

        return FirebaseValidationResult(
            isValid = false,
            inputType = "Invalid",
            errors = listOf("Input must be a valid google-services.json object or an https://...firebaseio.com / .firebasedatabase.app URL.")
        )
    }
}
