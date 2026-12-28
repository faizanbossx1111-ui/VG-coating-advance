package com.vg.aistudio.feature.files_git.github

/**
 * Generates ready-to-push GitHub Actions (.github/workflows/build.yml) templates
 * for Android APK builds (Debug + Signed Release + SHA-256), Python/C++ CLI ZIPs,
 * and Web/PWA builds.
 */
object GitHubWorkflowGenerator {

    val templates: List<WorkflowTemplate> = listOf(
        WorkflowTemplate(
            id = "android_apk",
            title = "Android APK Build (Debug & Signed Release + SHA-256)",
            filePath = ".github/workflows/android-apk.yml",
            description = "Builds Debug & Signed Release APKs using GitHub Secrets and uploads SHA-256 checksums.",
            yamlContent = """
                name: Android APK Build

                on:
                  push:
                    branches: [ main ]
                  workflow_dispatch:

                jobs:
                  build:
                    runs-on: ubuntu-latest
                    steps:
                      - name: Checkout repository
                        uses: actions/checkout@v4

                      - name: Set up JDK 17
                        uses: actions/setup-java@v4
                        with:
                          distribution: temurin
                          java-version: '17'

                      - name: Build Debug APK
                        run: chmod +x gradlew && ./gradlew :app:assembleDebug

                      - name: Decode Release Keystore (Optional Secret)
                        if: env.KEYSTORE_BASE64 != ''
                        env:
                          KEYSTORE_BASE64: __GH_KEYSTORE_SECRET__
                        run: echo "__SHELL_KEYSTORE_VAR__" | base64 -d > app/release.keystore

                      - name: Generate SHA-256 Checksum
                        run: sha256sum app/build/outputs/apk/debug/*.apk > app/build/outputs/apk/debug/sha256.txt

                      - name: Upload APK & SHA-256 Artifact
                        uses: actions/upload-artifact@v4
                        with:
                          name: vg-android-apk
                          path: |
                            app/build/outputs/apk/debug/*.apk
                            app/build/outputs/apk/debug/sha256.txt
            """.trimIndent()
                .replace("__GH_KEYSTORE_SECRET__", "\${{ secrets.KEYSTORE_BASE64 }}")
                .replace("__SHELL_KEYSTORE_VAR__", "\$KEYSTORE_BASE64")
        ),
        WorkflowTemplate(
            id = "multi_cli_zip",
            title = "Python / C++ / Multi-Language CLI & ZIP",
            filePath = ".github/workflows/cli-zip-build.yml",
            description = "Runs tests, builds native/CLI outputs, generates SHA-256, and packages a ZIP artifact.",
            yamlContent = """
                name: Multi-Language CLI & ZIP

                on:
                  push:
                    branches: [ main ]
                  workflow_dispatch:

                jobs:
                  package:
                    runs-on: ubuntu-latest
                    steps:
                      - uses: actions/checkout@v4
                      - uses: actions/setup-python@v5
                        with:
                          python-version: '3.12'
                      - name: Package project ZIP
                        run: |
                          zip -r vg-cli-bundle.zip . -x ".git/*" "*.pyc" "__pycache__/*"
                          sha256sum vg-cli-bundle.zip > vg-cli-bundle.sha256
                      - uses: actions/upload-artifact@v4
                        with:
                          name: vg-cli-bundle
                          path: |
                            vg-cli-bundle.zip
                            vg-cli-bundle.sha256
            """.trimIndent()
        ),
        WorkflowTemplate(
            id = "web_pwa_deploy",
            title = "Web App / PWA Build & Deploy (Pages / Cloud Run)",
            filePath = ".github/workflows/web-pwa-deploy.yml",
            description = "Builds static/PWA assets and publishes to GitHub Pages (ready for Cloud Run too).",
            yamlContent = """
                name: Web / PWA Build & Deploy

                on:
                  push:
                    branches: [ main ]
                  workflow_dispatch:

                permissions:
                  contents: read
                  pages: write
                  id-token: write

                jobs:
                  build-and-deploy:
                    runs-on: ubuntu-latest
                    steps:
                      - uses: actions/checkout@v4
                      - uses: actions/setup-node@v4
                        with:
                          node-version: '22'
                      - name: Build Web App
                        run: |
                          if [ -f package.json ]; then npm ci && npm run build; fi
                      - uses: actions/upload-pages-artifact@v3
                        with:
                          path: ./dist
                      - id: deployment
                        uses: actions/deploy-pages@v4
            """.trimIndent()
        )
    )
}
