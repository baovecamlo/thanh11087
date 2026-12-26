# Keep Android entry points referenced by AndroidManifest.xml and ADB commands
-keep class com.example.MainActivity { *; }
-keep class com.example.service.RemoteAccessibilityService { *; }

# Keep Compose ViewModel constructors instantiated by ViewModelProvider
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(android.app.Application);
}

# Remove verbose debug/info log calls in release builds
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
    public static int i(...);
}
