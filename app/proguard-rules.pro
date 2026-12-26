# KothaKey ProGuard / R8 Rules (Play Store Release Hardened)

# Keep AndroidManifest entry points
-keep class io.github.saidur1004.kothakey.MainActivity { *; }
-keep class io.github.saidur1004.kothakey.ime.KothaKeyInputMethodService { *; }
-keep class io.github.saidur1004.kothakey.ime.VoiceBridgeActivity { *; }

# Keep Room database, entities, DAOs & generated implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class io.github.saidur1004.kothakey.core.data.db.** { *; }

# Keep DataStore & Kotlin coroutines metadata used by reflection/Preferences
-keep class androidx.datastore.preferences.** { *; }
-dontwarn java.lang.instrument.ClassFileTransformer
-dontwarn sun.misc.SignalHandler
-dontwarn java.lang.instrument.Instrumentation
-dontwarn java.lang.management.**

# Keep custom Views instantiated or measured by Android framework
-keep class io.github.saidur1004.kothakey.ime.KothaKeyImeHostView { *; }
-keep class io.github.saidur1004.kothakey.ime.KothaKeyCanvasView { *; }

# Strip debug Log.d / Log.v in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
