# Room
-keep class androidx.room.** { *; }
-dontwarn androidx.room.**

# Retrofit
-keepattributes Signature
-keepattributes Annotation*
-dontwarn sun.misc.**
-keep class retrofit2.** { *; }
-keepclasseswithmembers class * {
  @retrofit2.http.* <methods>;
}
-keepclasseswithmembers class * {
  @okhttp3.authenticator.Authenticator <methods>;
}

# Gson
-keep attributes *Annotation*
-keepclassmembers,allowobfuscation interface * {
  @com.google.gson.annotations.SerializedName <fields>;
}

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames,allowoptimization class kotlinx.coroutines.CoroutineExceptionHandler$Key { volatile java.lang.Object value; }

# Hilt
-keep class dagger.hilt.** { *; }
-dont Warn dagger.hilt.**
