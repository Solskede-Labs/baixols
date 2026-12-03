# BaiXols R8 / ProGuard rules
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# youtubedl-android / Jackson mapping
-keep class com.yausername.youtubedl_android.** { *; }
-keep class com.yausername.youtubedl_common.** { *; }
-keep class com.yausername.ffmpeg.** { *; }
-keepclassmembers class * {
    @com.fasterxml.jackson.annotation.* <fields>;
    @com.fasterxml.jackson.annotation.* <methods>;
}
-dontwarn com.fasterxml.jackson.**
-dontwarn org.apache.commons.io.**

# Commons Compress registers ZIP extra fields reflectively in ExtraFieldUtils.
# R8 must retain concrete implementations and their public no-arg constructors.
# Otherwise engine extraction fails with "AsiExtraField is not a concrete class".
-keep class org.apache.commons.compress.archivers.zip.** { *; }
