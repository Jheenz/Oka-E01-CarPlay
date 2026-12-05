import java.util.Properties

plugins { id("com.android.application") }

val signingStore = providers.environmentVariable("COORLAY_SIGNING_STORE_FILE").orNull
    ?.let(::file) ?: rootProject.file("build-inputs/signing/okavango-dev.keystore")
val signingProperties = (providers.environmentVariable("COORLAY_SIGNING_PROPERTIES").orNull
    ?.let(::file) ?: rootProject.file("build-inputs/signing/signing.properties"))
    .takeIf { it.isFile }
    ?.let { path -> Properties().apply { path.inputStream().use(::load) } }

android {
    namespace = "com.coorlay.coolray"
    compileSdk = 37
    buildToolsVersion = "37.0.0"
    ndkVersion = "23.2.8568313"

    defaultConfig {
        applicationId = "com.okavango.carplay.dev"
        minSdk = 22
        targetSdk = 22
        versionCode = 12
        versionName = "1.0.4-2-okavango-diagnostics.3"
        ndk { abiFilters += "armeabi-v7a" }
        externalNativeBuild { ndkBuild { arguments += "APP_PLATFORM=android-22" } }
    }

    externalNativeBuild { ndkBuild { path = file("src/main/jni/Android.mk") } }
    androidResources { noCompress += "mp4" }
    signingConfigs.getByName("debug") {
        storeFile = signingStore
        signingProperties?.let {
            storePassword = it.getProperty("storePassword")
            keyAlias = it.getProperty("keyAlias")
            keyPassword = it.getProperty("keyPassword")
        }
        enableV1Signing = true
        enableV2Signing = true
    }
    lint { disable += "ExpiredTargetSdkVersion" }
}
