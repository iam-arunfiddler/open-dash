# Preserve Room entities and generated DAOs
-keep class androidx.room.** { *; }
-dontwarn androidx.room.**
-keep class com.opendash.browser.data.db.** { *; }

# Preserve WebView JavascriptInterface methods (Auto-Fullscreen cinema bridge)
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Preserve annotations
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Silence harmless optional Media3 warnings
-dontwarn androidx.media3.**
