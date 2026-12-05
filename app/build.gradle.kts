plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
val testAppId = "ca-app-pub-3940256099942544~3347511713"
val testBannerId = "ca-app-pub-3940256099942544/6300978111"
val testRewardId = "ca-app-pub-3940256099942544/5224354917"
val testNativeId = "ca-app-pub-3940256099942544/2247696110"
val testInterstitialId = "ca-app-pub-3940256099942544/1033173712"
val liveAds = providers.gradleProperty("admobLive").orNull == "true"
fun adId(property: String, fallback: String, app: Boolean = false): String {
    if (!liveAds) return fallback
    val value = providers.gradleProperty(property).orNull ?: error("Missing " + property)
    require(value.matches(Regex(if (app) "ca-app-pub-[0-9]{16}~[0-9]{10}" else "ca-app-pub-[0-9]{16}/[0-9]{10}")) && !value.startsWith("ca-app-pub-3940256099942544")) { "Invalid live " + property }
    return value
}
android {
    namespace = "com.recoverchat.app"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.recoverchat.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 8
        versionName = "2.5.1"
        buildConfigField("boolean", "ADS_AVAILABLE", "false")
        buildConfigField("boolean", "ADS_TEST", "true")
        buildConfigField("String", "AD_BANNER", "\""+testBannerId+"\"")
        buildConfigField("String", "AD_REWARD", "\""+testRewardId+"\"")
        buildConfigField("String", "AD_NATIVE", "\""+testNativeId+"\"")
        buildConfigField("String", "AD_INTERSTITIAL", "\""+testInterstitialId+"\"")
    }
    buildTypes {
        getByName("debug") { buildConfigField("boolean", "ADS_AVAILABLE", "true") }
        create("commercial") {
            initWith(getByName("release"))
            matchingFallbacks += listOf("release")
            buildConfigField("boolean", "ADS_AVAILABLE", "true")
            buildConfigField("boolean", "ADS_TEST", (!liveAds).toString())
            manifestPlaceholders["admobAppId"] = adId("admobAppId",testAppId,true)
            buildConfigField("String","AD_BANNER","\""+adId("admobBannerId",testBannerId)+"\"")
            buildConfigField("String","AD_REWARD","\""+adId("admobRewardedId",testRewardId)+"\"")
            buildConfigField("String","AD_NATIVE","\""+adId("admobNativeId",testNativeId)+"\"")
            buildConfigField("String","AD_INTERSTITIAL","\""+adId("admobInterstitialId",testInterstitialId)+"\"")
        }
    }
    sourceSets.getByName("commercial").java.srcDir("src/debug/java")
    buildFeatures { compose = true; buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.04.01"))
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.fragment:fragment-ktx:1.8.6")
    implementation("androidx.documentfile:documentfile:1.0.1")
    implementation("androidx.work:work-runtime-ktx:2.10.1")
    add("commercialImplementation","com.android.billingclient:billing:8.1.0")
    add("commercialImplementation","com.google.android.gms:play-services-ads:24.2.0")
    add("commercialImplementation","com.google.android.ump:user-messaging-platform:3.2.0")
    debugImplementation("com.android.billingclient:billing:8.1.0")
    debugImplementation("com.google.android.gms:play-services-ads:24.2.0")
    debugImplementation("com.google.android.ump:user-messaging-platform:3.2.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
}
