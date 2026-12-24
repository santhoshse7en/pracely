# Keep Hilt / Room / Serialization
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends androidx.room.RoomDatabase
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-dontwarn okhttp3.**
-dontwarn retrofit2.**

# MapLibre Native
-keep class org.maplibre.** { *; }
-dontwarn org.maplibre.**
-dontwarn com.google.gson.**
