# ProGuard / R8 rules for Kiebord

# Keep JNI / Rust NativeEngine methods
-keepclasseswithmembernames class * {
    native <methods>;
}
-keep class com.codepotro.borno.feature.ime.NativeEngine {
    *;
}

# Keep Activities, Services, and components launched by intent or reflection
-keep class com.codepotro.borno.kiebord.MainActivity { *; }
-keep class com.codepotro.borno.feature.ime.KiebordService { *; }
-keep class androidx.emoji2.emojipicker.BundledEmojiListLoader { *; }

# Keep Kotlinx Serialization data models
-keepattributes *Annotation*,InnerClasses
-dontnote kotlinx.serialization.SerializationKt

-keepclassmembers class * {
    *** Companion;
}
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.codepotro.borno.common.model.** { *; }
-keep class com.codepotro.borno.theme.** { *; }
-keep class com.codepotro.borno.data.layout.** { *; }

# ML Kit অনুবাদ (ছোট রিলিজ বিল্ডে কোড-ছাঁটাই যেন এগুলো না ভাঙে)
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.internal.mlkit_translate.** { *; }
-keep class com.google.android.gms.internal.mlkit_common.** { *; }
-keep class com.google.android.gms.tasks.** { *; }
-keep class com.google.firebase.components.** { *; }
-keep class com.google.firebase.encoders.** { *; }
-keep class com.google.android.datatransport.** { *; }
-keep class com.google.android.odml.** { *; }
-keep class com.codepotro.borno.feature.ime.translate.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**


