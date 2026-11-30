# kotlinx.serialization: keep generated serializers of @Serializable classes (DTOs, models, routes).
-keepattributes *Annotation*, InnerClasses, Signature, Exceptions
-dontnote kotlinx.serialization.**
-keepclassmembers @kotlinx.serialization.Serializable class ** {
    *** Companion;
    static ** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class **$$serializer { *; }
-keep,includedescriptorclasses class com.speedrunmobile.**$$serializer { *; }

# Retrofit service interfaces with suspend functions and generic envelopes.
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-keep class com.speedrunmobile.core.network.dto.** { *; }
-keep interface com.speedrunmobile.core.network.SpeedrunApi { *; }

# OkHttp / Okio optional platform classes.
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
