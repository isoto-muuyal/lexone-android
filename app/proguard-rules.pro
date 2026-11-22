# LexOne ProGuard / R8 Rules

# Preserve line numbers for crash reporting
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Suppress warnings for optional 3rd party library dependencies
-dontwarn android.net.http.AndroidHttpClient
-dontwarn org.apache.http.**
-dontwarn com.github.nkzawa.**
-dontwarn com.google.crypto.tink.**
-dontwarn javax.naming.**
-dontwarn org.bouncycastle.**
-dontwarn com.nimbusds.**

# Preserve LexOne Data Models & API Data Classes
-keep class com.app.lexone.model.** { *; }
-keep class com.app.lexone.api.** { *; }
-keep class com.app.lexone.eventbus.** { *; }

# EventBus
-keepattributes *Annotation*
-keepclassmembers class * {
    @org.greenrobot.eventbus.Subscribe <methods>;
}
-keep enum org.greenrobot.eventbus.ThreadMode { *; }

# Retrofit & Gson
-keepattributes Signature
-keepattributes InnerClasses
-keep class com.google.gson.** { *; }
-keep class retrofit2.** { *; }

# Glide
-keep public class * extends com.bumptech.glide.module.AppGlideModule
-keep class * implements com.bumptech.glide.module.GlideModule

# Stripe
-keep class com.stripe.** { *; }
