# Keep Kotlin Serialization generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.pixelglass.launcher.data.model.**$$serializer { *; }
-keepclassmembers class com.pixelglass.launcher.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.pixelglass.launcher.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
