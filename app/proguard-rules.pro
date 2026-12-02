# Zenith.App ProGuard / R8 Rules

# Ktor & Kotlin Serialization
-dontwarn java.lang.management.ManagementFactory
-dontwarn java.lang.management.RuntimeMXBean
-keepattributes *Annotation*, EnclosingMethod, Signature, InnerClasses, RuntimeVisibleAnnotations, AnnotationDefault
-keep class com.pilldev.zenith.data.model.** { *; }
-keep class com.pilldev.zenith.data.api.** { *; }
-keep @kotlinx.serialization.Serializable class * { *; }
-keep,includedescriptorclasses class com.pilldev.zenith.**$$serializer { *; }
-keepclassmembers class com.pilldev.zenith.** {
    *** Companion;
}
-keepclasseswithmembers class com.pilldev.zenith.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Zenith Provider SDK models & contracts (QuickJS serialization bridge)
-keep class com.pilldev.zenith.provider.** { *; }

# Coil Image Loader
-keep class coil3.** { *; }

# DI / kotlin-inject
-keep class *ComponentImpl { *; }

# MPV Player Library
-keep class is.xyz.mpv.** { *; }
-keepclassmembers class is.xyz.mpv.** {
    public native <methods>;
}

# WebView JavaScript Interface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# R8 Optimizations
-optimizations !code/simplification/arithmetic,!field/*,!class/merging/*
-allowaccessmodification
-repackageclasses ''

# Room Database Optimization
-keep class * extends androidx.room.RoomDatabase {
    public <init>();
}
-keep class * implements androidx.room.RoomDatabase$Callback
-keep class * extends androidx.room.Entity { *; }
-keep class * extends androidx.room.Dao
-keep class com.pilldev.zenith.data.local.** { *; }

# Compose Optimization
-keep class androidx.compose.ui.platform.AbstractComposeView { *; }
-keep class androidx.compose.runtime.Recomposer { *; }

# Decompose & Essenty Parcelable
-keep class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}

# QuickJS (Native/JNI)
-keep class com.dokar.quickjs.** { *; }
-keepclassmembers class com.dokar.quickjs.** {
    public native <methods>;
}

# jlibtorrent (Native/JNI)
-keep class com.frostwire.jlibtorrent.** { *; }
-keepclassmembers class com.frostwire.jlibtorrent.** {
    public native <methods>;
}

# JNI general safety rule
-keepclasseswithmembernames class * {
    native <methods>;
}


