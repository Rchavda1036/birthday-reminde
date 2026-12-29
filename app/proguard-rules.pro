# Keep Room & SQLCipher classes
-keep class net.zetetic.database.** { *; }
-keep class net.zetetic.database.sqlcipher.** { *; }
-keep class androidx.room.** { *; }
-keep class * extends androidx.room.RoomDatabase
-dontwarn net.zetetic.**

# Keep WorkManager CoroutineWorker subclasses & constructors
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class com.birthdayheadsup.app.notifications.** { *; }

# Keep Jetpack Glance AppWidget & Receiver
-keep class com.birthdayheadsup.app.widget.** { *; }
-keep class androidx.glance.** { *; }

# Keep Kotlinx Serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class com.birthdayheadsup.app.backup.** {
    *** Companion;
}
-keepclasseswithmembers class com.birthdayheadsup.app.backup.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Avoid harmless warnings from optional transitive deps
-dontwarn org.slf4j.**
-dontwarn javax.annotation.**
