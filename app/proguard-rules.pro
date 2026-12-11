# ProGuard / R8 rules for GameHub RTSS

# Keep line numbers for crash diagnostics
-keepattributes SourceFile,LineNumberTable
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations

# Keep Moshi generated JSON adapters and serialized data models
-keep class com.example.model.** { *; }
-keep class com.example.managers.CustomFontRegistry { *; }
-keep class com.example.managers.PresetCollection { *; }
-keep class * extends com.squareup.moshi.JsonAdapter { *; }
-keep @com.squareup.moshi.JsonClass class * { *; }

# Keep Kotlin reflection metadata used by Moshi fallback if needed
-keep class kotlin.Metadata { *; }

# Keep Foreground Overlay Service component
-keep class com.example.overlay.OverlayService { *; }
