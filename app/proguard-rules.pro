# ──────────────────────────────────────────────────────────────────────────────
# Tuition Fee Manager — ProGuard / R8 rules
# ──────────────────────────────────────────────────────────────────────────────

# ── Kotlin ────────────────────────────────────────────────────────────────────
-keepattributes *Annotation*, InnerClasses
-keepattributes Signature, Exceptions, SourceFile, LineNumberTable, EnclosingMethod

# Kotlin serialization and coroutines
-keep class kotlin.** { *; }
-keep class kotlinx.coroutines.** { *; }
-dontwarn kotlinx.coroutines.**

# ── Room ──────────────────────────────────────────────────────────────────────
# Keep all Room entities, DAOs, and the database class
-keep class com.tuition.feemanager.data.** { *; }

# Room uses reflection to instantiate DAOs
-keep @androidx.room.Database class * { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase {
    public static <fields>;
}

# ── WorkManager ───────────────────────────────────────────────────────────────
-keep class * extends androidx.work.Worker { *; }
-keep class * extends androidx.work.CoroutineWorker { *; }
-keepclassmembers class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# ── Jetpack Compose ───────────────────────────────────────────────────────────
-keep class androidx.compose.** { *; }
-keepclassmembers class * {
    @androidx.compose.runtime.Composable *;
}
-dontwarn androidx.compose.**

# ── AndroidX Core ────────────────────────────────────────────────────────────
-keep class androidx.core.app.NotificationCompat { *; }

# ── General Android ──────────────────────────────────────────────────────────
-keepattributes *Annotation*
-dontwarn sun.misc.**
-dontwarn java.lang.invoke.**
