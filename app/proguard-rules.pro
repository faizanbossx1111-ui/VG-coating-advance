# VG AI Studio Release R8 / ProGuard Rules

# Preserve Kotlinx Serialization & metadata
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *; }

# Preserve Room entities and generated databases
-keep class com.vg.aistudio.core.database.entity.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }

# Preserve Hilt generated components
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }

# Networking libraries
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-dontwarn io.ktor.**

# AndroidX Security Crypto
-keep class androidx.security.crypto.** { *; }

# Keep Compose line numbers for clean crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
