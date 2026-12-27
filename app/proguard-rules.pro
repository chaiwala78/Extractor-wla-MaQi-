# ==============================================================================
# ProGuard Configuration for Release Hardening
# ==============================================================================

# Preserve Activities, Application, and Android OS entry points
-keep public class com.example.MainActivity { *; }
-keep public class com.example.MaQiApplication { *; }
-keep public class com.maqi.app.MaQiApplication { *; }
-keep public class * extends android.app.Activity { *; }
-keep public class * extends android.app.Application { *; }
-keep public class * extends android.app.Service { *; }
-keep public class * extends android.content.BroadcastReceiver { *; }
-keep public class * extends android.content.ContentProvider { *; }

# Keep standard Kotlin and reflection metadata
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile
-keepattributes SourceFile,LineNumberTable

# Strip android.util.Log verbose, debug, and info logs in release build
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Preserve all @JavascriptInterface methods and bridges
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keep class com.example.ui.screens.AndroidPlayerBridge { *; }
-keep class com.example.ui.screens.StreamJsInterface { *; }
-keep class com.example.ui.screens.*$StreamJsInterface* { *; }

# Moshi / Retrofit / OkHttp models and generated JsonAdapters
-keep class com.example.data.api.** { *; }
-keep class com.example.data.model.** { *; }
-keep class com.example.data.local.** { *; }
-keep class * extends com.squareup.moshi.JsonAdapter { *; }
-keep class com.squareup.moshi.** { *; }
-keepnames class * { @com.squareup.moshi.JsonClass *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}
-keep @com.squareup.moshi.JsonQualifier public @interface *

# Retrofit & OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }
-keep class retrofit2.** { *; }
-keep interface retrofit2.** { *; }
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}

# Room Database, DAOs, and Entities
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class * extends androidx.room.RoomDatabase$Callback { *; }
-keep class * extends androidx.room.migration.Migration { *; }
-keep class androidx.room.** { *; }
-dontwarn androidx.room.**
-keep interface com.example.data.local.AnimeDao { *; }

# Firebase (Auth, Firestore, Realtime Database, AppCheck, Messaging, RemoteConfig, Analytics, Crashlytics, Perf)
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.android.gms.**

# Jetpack Compose runtime & icons
-keep class androidx.compose.** { *; }
-dontwarn androidx.compose.**
-keep class androidx.compose.material.icons.** { *; }

# ViewModels constructors
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}

# Credential Manager & Google ID
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Image & Animation libraries
-keep class coil.** { *; }
-keep class com.airbnb.lottie.** { *; }

# App Updates and Security components
-keep class com.example.data.security.AppSecurityUtil { *; }
-keep class com.example.data.AppUpdateService { *; }
-keep class com.example.data.AppUpdateInfo { *; }
-keep class com.example.data.DownloadProgressState { *; }
