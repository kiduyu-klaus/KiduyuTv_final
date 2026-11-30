##############################################
# Runtime reflection and serialized app models
##############################################

-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*
-keep class kotlin.Metadata { *; }

# Gson and Retrofit inspect model signatures/annotations at runtime. Keep only
# the application's serialized models and API interfaces rather than every
# Gson, Retrofit, or OkHttp implementation class.
-keep class com.kiduyuk.klausk.kiduyutv.data.model.** { *; }
-keep class com.kiduyuk.klausk.kiduyutv.data.api.** { *; }
-keep class com.kiduyuk.klausk.kiduyutv.data.remote.** { *; }
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

##############################################
# Android components and generated database code
##############################################

-keep class androidx.core.app.CoreComponentFactory { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }

##############################################
# WebView bridges
##############################################

-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

##############################################
# Optional classes referenced by SDKs
##############################################

# These libraries probe optional integrations, annotations, or platform
# classes at runtime. Suppress warnings for absent optional classes without
# keeping their entire implementations, so R8 can remove unused code.
-dontwarn com.facebook.**
-dontwarn com.inmobi.**
-dontwarn com.startapp.**
-dontwarn com.unity3d.**
-dontwarn com.wortise.**
-dontwarn com.google.api.client.**
-dontwarn com.google.crypto.tink.**
-dontwarn org.joda.time.**
-dontwarn org.joda.money.**
-dontwarn org.jetbrains.annotations.**
-dontwarn javax.annotation.**
-dontwarn javax.inject.**
-dontwarn sun.misc.**
