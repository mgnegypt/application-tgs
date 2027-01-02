# Keep Lottie models & Compose classes
-keep class com.airbnb.lottie.** { *; }
-dontwarn com.airbnb.lottie.**

# Keep Rust JNI Native Bridge entry points
-keepclasseswithmembernames class * {
    native <methods>;
}
-keep class com.mgneg.tgsstudio.engine.TgradishNativeBridge { *; }
