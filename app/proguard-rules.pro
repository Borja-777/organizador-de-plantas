# Reglas específicas de la aplicación; se conservan las reglas de consumidor de las bibliotecas.

# Conservar DTOs y serializadores de kotlinx.serialization para Supabase/Edge Functions
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class com.borja.bodegapedidos.data.remote.dto.** {
    *** Companion;
}
-keepclasseswithmembers class com.borja.bodegapedidos.data.remote.dto.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.borja.bodegapedidos.data.remote.dto.** { *; }
-keep class kotlinx.serialization.** { *; }
