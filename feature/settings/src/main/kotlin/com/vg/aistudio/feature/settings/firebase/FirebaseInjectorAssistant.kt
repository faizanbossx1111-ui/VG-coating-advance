package com.vg.aistudio.feature.settings.firebase

import androidx.compose.runtime.Immutable
import javax.inject.Inject
import javax.inject.Singleton

@Immutable
data class FirebaseInjectionGuide(
    val placementPath: String,
    val gradleSnippet: String,
    val firestoreRulesTemplate: String,
    val storageRulesTemplate: String,
    val hindiChecklist: List<String>
)

/**
 * Generates placement instructions, Gradle dependencies, hardened Firestore/Storage
 * security rules templates, and simple Hindi setup guidance for the user's target app.
 */
@Singleton
class FirebaseInjectorAssistant @Inject constructor() {

    fun generateGuide(validation: FirebaseValidationResult): FirebaseInjectionGuide {
        val projectLabel = validation.projectId ?: "<YOUR_PROJECT_ID>"
        val pkgLabel = validation.packageName ?: "com.example.myapp"

        val gradleSnippet = """
            // 1. Project root build.gradle.kts
            plugins {
                id("com.google.gms.google-services") version "4.4.2" apply false
            }

            // 2. Module app/build.gradle.kts
            plugins {
                id("com.google.gms.google-services")
            }

            dependencies {
                implementation(platform("com.google.firebase:firebase-bom:33.12.0"))
                implementation("com.google.firebase:firebase-firestore")
                implementation("com.google.firebase:firebase-storage")
                implementation("com.google.firebase:firebase-appcheck-playintegrity")
            }
        """.trimIndent()

        val firestoreRules = """
            rules_version = '2';
            service cloud.firestore {
              match /databases/{database}/documents {
                // Default deny everything not explicitly allowed
                match /{document=**} {
                  allow read, write: if false;
                }

                // Example workspace/user scoped collection (prefer Auth or verified App Check)
                match /workspaces/{workspaceId}/items/{itemId} {
                  allow read, write: if request.auth != null
                    && request.auth.uid == workspaceId;
                }
              }
            }
        """.trimIndent()

        val storageRules = """
            rules_version = '2';
            service firebase.storage {
              match /b/{bucket}/o {
                match /artifacts/{userId}/{allPaths=**} {
                  allow read, write: if request.auth != null
                    && request.auth.uid == userId
                    && request.resource.size < 25 * 1024 * 1024;
                }
              }
            }
        """.trimIndent()

        val hindiChecklist = listOf(
            "1. 'google-services.json' फ़ाइल को अपने target Android project के 'app/google-services.json' में रखें। (Package name match होना चाहिए: $pkgLabel)",
            "2. Firebase Console (Project: $projectLabel) → Build → Firestore Database / Storage में जाकर database और bucket चालू करें।",
            "3. Firebase Console → App Check में जाकर Play Integrity (Android) चालू करें ताकि आपका API सुरक्षित रहे।",
            "4. ऊपर दिए गए Gradle dependencies को 'app/build.gradle.kts' में जोड़ें और Gradle Sync करें।",
            "5. ऊपर दिए गए Security Rules को Firebase Console → Rules tab में paste करके Publish करें — कभी भी public 'allow read, write: if true' इस्तेमाल न करें।",
            "6. जरूरी सुरक्षा नियम: 'google-services.json' और API keys को हमेशा '.gitignore' में रखें, कभी public GitHub repo में commit न करें।"
        )

        return FirebaseInjectionGuide(
            placementPath = "app/google-services.json",
            gradleSnippet = gradleSnippet,
            firestoreRulesTemplate = firestoreRules,
            storageRulesTemplate = storageRules,
            hindiChecklist = hindiChecklist
        )
    }
}
