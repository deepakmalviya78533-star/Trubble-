# ==============================================================================
# Trubble Production R8 / ProGuard Obfuscation & Optimization Rules
# ==============================================================================

# Obfuscation hardening: hide original source file names & repackage obfuscated classes
-renamesourcefileattribute SourceFile
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# Strip all verbose, debug, and info Android Log calls completely from release bytecode
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Preserve WebView @JavascriptInterface bridge methods used by HiddenYoutubeAudioBridge
-keepclassmembers class com.example.player.HiddenYoutubeAudioBridge$JsBridge {
    @android.webkit.JavascriptInterface <methods>;
}
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Preserve Application, Activities, Services, Workers, and ViewModels referenced by manifest / reflection
-keep public class com.example.TrubbleApplication
-keep public class com.example.MainActivity
-keep public class com.example.player.TrubblePlaybackService
-keep public class com.example.notifications.MusicReminderWorker {
    <init>(...);
}
-keep class * extends androidx.work.ListenableWorker {
    <init>(...);
}
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keep class * extends androidx.lifecycle.AndroidViewModel {
    <init>(...);
}

# Media3 / ExoPlayer & MediaSession
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Room Database Entities, DAOs, and Generated Implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.example.data.local.** { *; }

# DataStore & Preferences
-keep class androidx.datastore.** { *; }

# OkHttp & Okio
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Coil Image Loader
-keep class coil.** { *; }
-dontwarn coil.**

# Firebase Auth & Realtime Database
-keep class com.google.firebase.** { *; }
-keep class com.example.integrations.AuthenticatedUser { *; }
-keep class com.example.integrations.CloudUserSnapshot { *; }
-keep class com.example.data.model.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.**
