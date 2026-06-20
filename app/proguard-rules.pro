# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# Retrofit and OkHttp metadata used for reflective service proxies.
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations
-dontwarn javax.annotation.**
-dontwarn kotlin.Unit
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-keep class retrofit2.** { *; }
-keep interface retrofit2.** { *; }

# Gson DTOs are package-scoped to remote contracts; keep fields for JSON mapping.
-keepclassmembers class com.indianservers.busdriver.data.remote.dto.** {
    <fields>;
}
-keep class com.indianservers.busdriver.data.remote.dto.** { *; }

# Room and WorkManager use generated/reflected entry points.
-keep class androidx.room.RoomDatabase { *; }
-keep class * extends androidx.room.RoomDatabase
-keep class com.indianservers.busdriver.data.local.entity.** { *; }
-keep class com.indianservers.busdriver.data.local.dao.** { *; }
-keep class * extends androidx.work.CoroutineWorker { *; }
-keep class com.indianservers.busdriver.worker.** { *; }
