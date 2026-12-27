# CineDex R8 / ProGuard keep rules for release builds

# --- Kotlinx Serialization ---
# Keep @Serializable DTOs and their compiler-generated $$serializer / Companion classes
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class io.github.johndoe3141.cinedex.data.remote.**$$serializer { *; }
-keepclassmembers class io.github.johndoe3141.cinedex.data.remote.** {
    *** Companion;
}
-keepclasseswithmembers class io.github.johndoe3141.cinedex.data.remote.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# --- Retrofit 2 ---
# Keep Retrofit service interfaces and method parameter annotations used at runtime
-keepattributes Signature, Exceptions, RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keep,allowobfuscation,allowshrinking interface io.github.johndoe3141.cinedex.data.remote.TmdbApiService { *; }
-keep,allowobfuscation,allowshrinking interface io.github.johndoe3141.cinedex.data.remote.TmdbV4ApiService { *; }
