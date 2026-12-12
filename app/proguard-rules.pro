# TextMate relies on reflection (Gson models, Joni encodings loaded by class name).
-keep class io.github.rosemoe.sora.** { *; }
-keep class org.eclipse.tm4e.** { *; }
-keep class org.joni.** { *; }
-keep class org.jcodings.** { *; }
-keepattributes Signature,*Annotation*
-dontwarn org.eclipse.**
-dontwarn org.joni.**
-dontwarn org.jcodings.**
