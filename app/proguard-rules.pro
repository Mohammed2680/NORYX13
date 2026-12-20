# Add project specific ProGuard rules here.
-keepattributes *Annotation*, Signature
-dontwarn kotlinx.serialization.**

# Google Play In-App Updates (app-update / app-update-ktx), In-App Review
# (review / review-ktx), and Google Mobile Ads (play-services-ads) ship
# built-in consumer R8/ProGuard rules inside their AARs, automatically merged
# when isMinifyEnabled = true. If third-party AdMob mediation adapters are
# added later, append each network SDK's required keep rules below.
