# Rasteh KMP — Android Release R8 / ProGuard Rules (Phase 14)

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.kazemieh.**$$serializer { *; }
-keepclassmembers class com.kazemieh.** {
    *** Companion;
}
-keepclasseswithmembers class com.kazemieh.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Ktor Client
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**

# Koin DI
-keep class org.koin.** { *; }
-dontwarn org.koin.**

# Keep coroutines internals safe
-dontwarn kotlinx.coroutines.**
