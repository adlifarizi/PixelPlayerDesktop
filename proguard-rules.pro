# ProGuard Configuration for PixelPlayer Desktop

-dontobfuscate
-dontoptimize
# Optional platform integrations and compile-time annotations are absent on the desktop classpath.
-dontwarn android.**
-dontwarn javax.annotation.**
-dontwarn net.jcip.annotations.**
-dontwarn org.bouncycastle.jsse.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn reactor.blockhound.**
-dontwarn com.google.zxing.**
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod

# Entry Point
-keep class MainKt {
    public static void main(java.lang.String[]);
}

# Kotlin Standard Library & Coroutines
-keep class kotlin.** { *; }
-keep class kotlinx.coroutines.** { *; }

# libmpv & JNA (Native Audio Engine)
-keep class com.kayoi.pixelplayerdesktop.data.player.mpv.** { *; }
-keep interface com.kayoi.pixelplayerdesktop.data.player.mpv.** { *; }
-keep class com.sun.jna.** { *; }
-keep interface com.sun.jna.** { *; }
-keepclassmembers class * extends com.sun.jna.Structure { <fields>; }

# SQLite JDBC & SQL
-keep class org.sqlite.** { *; }

# Koin Dependency Injection
-keep class org.koin.** { *; }
-keep class io.insert.koin.** { *; }

# Kotlinx Serialization
-keepclassmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class * implements kotlinx.serialization.KSerializer { *; }
-keep @kotlinx.serialization.Serializable class * { *; }

# Audio Tagging & Formats
-keep class org.jaudiotagger.** { *; }
-keep class org.gagravarr.** { *; }

# Lyrics Romanization & Language Tools
-keep class com.atilika.kuromoji.** { *; }
-keep class com.belerweb.pinyin4j.** { *; }
-keep class net.sourceforge.pinyin4j.** { *; }
-keep class com.ibm.icu.** { *; }

# Dynamic Theming & File Picker
-keep class com.materialkolor.** { *; }
-keep class io.github.vinceglb.filekit.** { *; }

# PixelPlayer Models & Data State
-keep class com.kayoi.pixelplayerdesktop.data.model.** { *; }
-keep class com.kayoi.pixelplayerdesktop.data.preferences.** { *; }
-keep class com.kayoi.pixelplayerdesktop.presentation.viewmodel.** { *; }

# JNI bindings, D-Bus introspection, and JNA interfaces are accessed dynamically.
-keep class it.tdlight.** { *; }
-keep class org.freedesktop.dbus.** { *; }
-keep class com.kayoi.pixelplayerdesktop.platform.mediasession.linux.** { *; }
-keep interface * extends com.sun.jna.Library { *; }
-keep interface * extends com.sun.jna.Callback { *; }
-keep class * implements com.sun.jna.Callback { *; }
-keep class * extends com.sun.jna.Structure { *; }
