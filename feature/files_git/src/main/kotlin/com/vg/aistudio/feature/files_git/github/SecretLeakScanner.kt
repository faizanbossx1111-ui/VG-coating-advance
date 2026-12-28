package com.vg.aistudio.feature.files_git.github

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Scans outgoing file paths and commit contents before pushing to GitHub
 * to prevent accidental leaks of API keys, PATs, keystores, or google-services.json.
 */
@Singleton
class SecretLeakScanner @Inject constructor() {

    private val blockedFileNames = setOf(
        "google-services.json",
        "local.properties",
        ".env",
        "keystore.jks",
        "release.keystore"
    )

    private val secretPatterns = listOf(
        "GitHub PAT" to Regex("(ghp_[A-Za-z0-9]{20,}|github_pat_[A-Za-z0-9_]{20,})"),
        "Google / Gemini API Key" to Regex("AIza[0-9A-Za-z\\-_]{35}"),
        "OpenAI / Sk Key" to Regex("sk-[A-Za-z0-9\\-_]{20,}"),
        "Anthropic API Key" to Regex("sk-ant-[A-Za-z0-9\\-_]{20,}"),
        "Private Key Block" to Regex("-----BEGIN [A-Z ]*PRIVATE KEY-----")
    )

    fun scan(filePath: String, content: String): List<SecretLeakFinding> {
        val findings = mutableListOf<SecretLeakFinding>()
        val fileName = filePath.substringAfterLast('/').lowercase()

        if (fileName in blockedFileNames || fileName.endsWith(".jks") || fileName.endsWith(".keystore")) {
            findings.add(
                SecretLeakFinding(
                    ruleName = "Sensitive File: $fileName",
                    hindiWarning = "चेतावनी: '$fileName' एक संवेदनशील फ़ाइल है। इसे कभी भी public GitHub repo में push न करें!"
                )
            )
        }

        secretPatterns.forEach { (label, regex) ->
            if (regex.containsMatchIn(content)) {
                findings.add(
                    SecretLeakFinding(
                        ruleName = label,
                        hindiWarning = "सुरक्षा चेतावनी: फ़ाइल के अंदर '$label' मिला है! Push करने से पहले इसे हटाएँ या GitHub Secrets का इस्तेमाल करें।"
                    )
                )
            }
        }

        return findings
    }
}
