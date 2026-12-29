# Nexora R8 / ProGuard optimization rules

# Preserve source file name and line numbers for readable release stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve Compose / Kotlin metadata & runtime essentials
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,Signature,InnerClasses,EnclosingMethod

# Media3 / ExoPlayer AudioProcessor, MediaSessionService, and reflection-instantiated extractors
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**
-keep class com.example.audio.PlaybackService
-keep class com.example.audio.VelvetDspAudioProcessor
-keep class com.example.audio.VelvetAudioProcessorChain

# Room database & DAO generated implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# DataStore Preferences
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# AndroidX Lifecycle & SavedState ViewModels
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    <init>(android.app.Application);
}
