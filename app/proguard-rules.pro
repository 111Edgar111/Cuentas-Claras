# R8 / ProGuard rules for Cuentas Claras (Release optimization + store compliance)

-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep our serialized DTOs, Room entities, and Backup models
-keep class com.example.data.remote.** { *; }
-keep class com.example.data.update.** { *; }
-keep class com.example.data.backup.** { *; }
-keep class com.example.data.local.** { *; }

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.**$$serializer { *; }
-keepclassmembers class com.example.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Moshi (JSON manual backup)
-keep class com.squareup.moshi.** { *; }
-keep @com.squareup.moshi.JsonClass class * { *; }

# Supabase & Ktor
-keep class io.github.jan.supabase.** { *; }
-dontwarn io.ktor.**
-dontwarn org.slf4j.**
-dontwarn java.lang.management.**

# Android Credential Manager & Google ID
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Vendored BitChord / Kyant0 Liquid Glass AGSL Backdrop
-keep class com.example.ui.components.backdrop.** { *; }
-keep class androidx.compose.animation.SharedTransitionScope** { *; }
