package com.vg.aistudio.feature.files_git

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Defensive App Security Hardener utility strictly for protecting the USER'S OWN apps:
 * - SHA-256 signing certificate fingerprint verification
 * - Runtime integrity / tamper-detection templates (Kotlin & Java)
 * - R8 / ProGuard obfuscation, resource shrinking & debug-flag blocking rules
 */
@Singleton
class AppSecurityHardener @Inject constructor() {

    fun verifyFingerprint(actualSha256: String, expectedSha256: String): Boolean {
        val normActual = actualSha256.replace(":", "").trim().uppercase()
        val normExpected = expectedSha256.replace(":", "").trim().uppercase()
        return normActual.isNotEmpty() && normActual == normExpected
    }

    val templates: List<HardeningTemplate> = listOf(
        HardeningTemplate(
            id = "kotlin_sig_guard",
            title = "Runtime SHA-256 Integrity Check (Kotlin)",
            language = "Kotlin",
            description = "Verify your own app's signing certificate at startup to detect unauthorized repackaging.",
            code = """
                import android.content.Context
                import android.content.pm.PackageManager
                import android.os.Build
                import java.security.MessageDigest

                fun verifyAppSignature(context: Context, expectedSha256: String): Boolean {
                    val pm = context.packageManager
                    val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        PackageManager.GET_SIGNING_CERTIFICATES
                    } else {
                        @Suppress("DEPRECATION")
                        PackageManager.GET_SIGNATURES
                    }
                    val info = pm.getPackageInfo(context.packageName, flags)
                    val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        info.signingInfo?.apkContentsSigners
                    } else {
                        @Suppress("DEPRECATION")
                        info.signatures
                    } ?: return false

                    val digest = MessageDigest.getInstance("SHA-256")
                    return signatures.any { sig ->
                        val hex = digest.digest(sig.toByteArray())
                            .joinToString(":") { "%02X".format(it) }
                        hex.equals(expectedSha256.trim(), ignoreCase = true)
                    }
                }
            """.trimIndent()
        ),
        HardeningTemplate(
            id = "debug_blocker",
            title = "Debug Flag & Tamper Blocker",
            language = "Kotlin",
            description = "Check FLAG_DEBUGGABLE in release builds to guard your own production APK.",
            code = """
                import android.content.Context
                import android.content.pm.ApplicationInfo

                fun isUnexpectedDebuggableBuild(context: Context, isReleaseBuild: Boolean): Boolean {
                    if (!isReleaseBuild) return false
                    return (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
                }
            """.trimIndent()
        ),
        HardeningTemplate(
            id = "r8_proguard_hardening",
            title = "R8 / ProGuard Hardening Rules",
            language = "ProGuard",
            description = "Enable obfuscation, strip verbose Log.d/Log.v calls, and shrink unused resources.",
            code = """
                # Enable strict release shrinking & obfuscation
                -repackageclasses 'o'
                -allowaccessmodification
                -optimizationpasses 5

                # Strip verbose debug logs in release builds
                -assumenosideeffects class android.util.Log {
                    public static int v(...);
                    public static int d(...);
                }

                # Keep stack trace line numbers for crash debugging
                -keepattributes SourceFile,LineNumberTable
                -renamesourcefileattribute SourceFile
            """.trimIndent()
        )
    )
}
