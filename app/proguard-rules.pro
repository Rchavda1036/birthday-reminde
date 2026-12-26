# Keep Room & SQLCipher classes
-keep class net.zetetic.database.** { *; }
-keep class net.zetetic.database.sqlcipher.** { *; }
-keep class androidx.room.** { *; }
-keep class * extends androidx.room.RoomDatabase
-dontwarn net.zetetic.**

# Keep Kotlinx Serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class com.birthdayheadsup.app.backup.** {
    *** Companion;
}
-keepclasseswithmembers class com.birthdayheadsup.app.backup.** {
    kotlinx.serialization.KSerializer serializer(...);
}
