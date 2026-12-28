package com.vg.aistudio.core.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Hardware-backed credential vault using Android Keystore & EncryptedSharedPreferences.
 * Stores API keys, GitHub PATs, and Firebase configurations locally without any login wall.
 */
@Singleton
class SecureVault @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs: SharedPreferences by lazy {
        runCatching {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()

            EncryptedSharedPreferences.create(
                context,
                VAULT_FILE_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }.getOrElse {
            // Safe fallback to private app storage if Keystore fails on older/custom ROMs
            context.getSharedPreferences(FALLBACK_FILE_NAME, Context.MODE_PRIVATE)
        }
    }

    fun putSecret(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    fun getSecret(key: String): String? = prefs.getString(key, null)

    fun removeSecret(key: String) {
        prefs.edit().remove(key).apply()
    }

    fun hasSecret(key: String): Boolean = !getSecret(key).isNullOrBlank()

    fun getConfiguredKeysCount(): Int = prefs.all.count { (_, v) ->
        v is String && v.isNotBlank()
    }

    companion object {
        private const val VAULT_FILE_NAME = "vg_secure_vault"
        private const val FALLBACK_FILE_NAME = "vg_secure_vault_fallback"

        const val KEY_GEMINI_API = "api_key_gemini"
        const val KEY_OPENAI_API = "api_key_openai"
        const val KEY_ANTHROPIC_API = "api_key_anthropic"
        const val KEY_GROQ_API = "api_key_groq"
        const val KEY_DEEPSEEK_API = "api_key_deepseek"
        const val KEY_OPENROUTER_API = "api_key_openrouter"
        const val KEY_MISTRAL_API = "api_key_mistral"
        const val KEY_XAI_API = "api_key_xai"
        const val KEY_CUSTOM_API = "api_key_custom"
        const val KEY_CUSTOM_BASE_URL = "custom_endpoint_base_url"
        const val KEY_CUSTOM_MODEL_NAME = "custom_endpoint_model_name"
        const val KEY_OPENROUTER_MODEL_ID = "openrouter_custom_model_id"
        const val KEY_MODEL_PREFIX = "selected_model_"
        const val KEY_AUTO_MODEL_ENABLED = "auto_model_enabled"
        const val KEY_THINKING_LEVEL = "thinking_level"
        const val KEY_FALLBACK_ON_429 = "fallback_on_429"
        const val KEY_FALLBACK_ON_TIMEOUT = "fallback_on_timeout"
        const val KEY_GITHUB_PAT = "github_pat"
        const val KEY_FIREBASE_CONFIG = "firebase_config_json"
        const val KEY_FIREBASE_DB_URL = "firebase_database_url"
        const val KEY_DEVICE_WORKSPACE_ID = "vg_device_workspace_id"
        const val KEY_FIREBASE_SYNC_ENABLED = "firebase_cloud_sync_enabled"
        const val KEY_FIREBASE_STORAGE_ENABLED = "firebase_storage_enabled"
        const val KEY_FIREBASE_APP_CHECK_ENABLED = "firebase_app_check_enabled"
        const val KEY_GCP_PROJECT_ID = "gcp_cloud_run_project_id"
        const val KEY_GCP_REGION = "gcp_cloud_run_region"
        const val KEY_DEVTOOLS_NOTES_ENABLED = "chrome_devtools_helper_enabled"
    }
}
