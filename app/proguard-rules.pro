# Kotlin / Serialization
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.AnnotationsKt

# Socket.IO / OkHttp
-dontwarn okio.**
-dontwarn okhttp3.**
-keep class io.socket.** { *; }
-keep class io.engineio.** { *; }
