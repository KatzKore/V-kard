# Keep kotlinx.serialization serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.katzkore.vkard.domain.model.**$$serializer { *; }
-keepclassmembers class com.katzkore.vkard.domain.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.katzkore.vkard.domain.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
