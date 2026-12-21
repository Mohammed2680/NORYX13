# Add project specific ProGuard rules here.

# Preserve annotations, generics, and inner class metadata needed by Kotlinx Serialization,
# Compose, and Media3 under R8 optimization.
-keepattributes *Annotation*, InnerClasses, Signature, RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepattributes EnclosingMethod

# Kotlinx Serialization: keep serializers and companion objects for app models.
-dontwarn kotlinx.serialization.**
-keep,includedescriptorclasses class com.videomix.android.**$$serializer { *; }
-keepclassmembers class com.videomix.android.** {
    *** Companion;
}
-keepclasseswithmembers class com.videomix.android.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Google Play In-App Updates (app-update / app-update-ktx), In-App Review
# (review / review-ktx), Google Mobile Ads (play-services-ads), Media3,
# and Lottie ship built-in consumer R8/ProGuard rules inside their AARs,
# automatically merged when isMinifyEnabled = true. If third-party AdMob
# mediation adapters are added later, append each network SDK's required
# keep rules below.
