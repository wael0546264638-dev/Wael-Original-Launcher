# Keep attributes and annotation metadata intact
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,Exceptions

# Keep 100% native home/screensaver views and helpers
-keep class com.wael.tvlauncher.screensaver.** { *; }
-keep class com.wael.tvlauncher.NativeHomeViews { *; }
-keep class com.wael.tvlauncher.NativeHomeViews$* { *; }
-keep class com.wael.tvlauncher.ColorEngine { *; }
-keep class com.wael.tvlauncher.SmartNotificationEngine { *; }
-keep class com.wael.tvlauncher.screensaver.NativeScreensaverWeather { *; }
-keep class com.wael.tvlauncher.screensaver.NativeScreensaverInfoBar { *; }
-keep class com.wael.tvlauncher.screensaver.NativeScreensaverAdhkar { *; }
-keep class com.wael.tvlauncher.screensaver.NativeScreensaverTicker { *; }
-keep class com.wael.tvlauncher.screensaver.ScreensaverNativeController { *; }
-keep class com.wael.tvlauncher.shared.NativeResourcePool { *; }
-keep class com.wael.tvlauncher.shared.NativeDataEngine { *; }
-keep class com.wael.tvlauncher.shared.NativeDataEngine$* { *; }
-keep class com.wael.tvlauncher.shared.NativeEventsHelper { *; }
-keep class com.wael.tvlauncher.shared.AnalogClockView { *; }
-keep class com.wael.tvlauncher.shared.NativeClockWidget { *; }
-keep class com.wael.tvlauncher.shared.NativeClockWidget$* { *; }
-keep class com.wael.tvlauncher.shared.NativeCenterCardView { *; }
-keep class com.wael.tvlauncher.shared.NativeCenterCardView$* { *; }

# Keep Android entry points referenced by AndroidManifest.xml and reflection
-keep public class * extends android.app.Activity
-keep public class * extends android.app.Service
-keep public class * extends android.content.BroadcastReceiver
-keep public class * extends android.content.ContentProvider
-keep public class * extends android.accessibilityservice.AccessibilityService
-keep public class * extends android.service.dreams.DreamService

# Keep core app models, shared store, updater, prayer, setup, apps, and athan classes referenced dynamically
-keep class com.wael.tvlauncher.shared.** { *; }
-keep class com.wael.tvlauncher.updater.** { *; }
-keep class com.wael.tvlauncher.setup.** { *; }
-keep class com.wael.tvlauncher.athan.** { *; }
-keep class com.wael.tvlauncher.prayer.** { *; }
-keep class com.wael.tvlauncher.dock.** { *; }
-keep class com.wael.tvlauncher.apps.** { *; }
-keep class com.wael.tvlauncher.DockIconCache { *; }
-keep class com.wael.tvlauncher.FocusEngine { *; }
-keep class com.wael.tvlauncher.FocusEngine$* { *; }

# Keep profileinstaller and org.json compatibility
-keep class androidx.profileinstaller.** { *; }
-keep class org.json.** { *; }
-dontwarn androidx.profileinstaller.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn javax.naming.**

# Keep custom View constructors for XML/reflection inflation
-keepclasseswithmembers class * extends android.view.View {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}

# Preserve Parcelable creators and enums
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep line numbers for crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
