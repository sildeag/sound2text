# Preserve implementations of FeatureModuleProvider from R8 tree-shaking
-keepclassmembers class * implements com.sildeag.wac2wav.di.FeatureModuleProvider {
    public <init>();
}
-keeppackagenames META-INF.services
