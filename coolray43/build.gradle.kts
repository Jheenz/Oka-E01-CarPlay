import java.util.Properties

plugins { id("com.android.application") }
val wiredEnabled = providers.gradleProperty("okavangoAuthorizedWired").orNull == "true"
val phase3bValidationEnabled = providers.gradleProperty("okavangoPhase3bValidation").orNull == "true"
val authentication = if (wiredEnabled) {
    providers.environmentVariable("COORLAY_AUTH_ASSETS_DIR").orNull
        ?.let { file(it).canonicalFile }
        ?: error("Set COORLAY_AUTH_ASSETS_DIR to the approved accessory inputs for this build.")
} else null
val wiredCurrent = if (wiredEnabled) {
    providers.gradleProperty("okavangoWiredCurrentMilliAmps").orNull?.toIntOrNull()
        ?.takeIf { it in 0..65535 }
        ?: error("Set okavangoWiredCurrentMilliAmps to the approved Okavango iAP2 current advertisement.")
} else 0
val authenticationAssetNames = listOf("offline-mfi/identity.pk8", "offline-mfi/certificate.p7b")
val stagedAuthentication = layout.buildDirectory.dir("generated/okavango-auth-assets")
val signingStore = providers.environmentVariable("COORLAY_SIGNING_STORE_FILE").orNull
    ?.let { file(it).canonicalFile }
    ?: rootProject.file("build-inputs/signing/okavango-dev.keystore").canonicalFile
// storePassword, keyAlias and keyPassword of the keystore; without this file the debug-keystore defaults apply.
val signingProperties = (providers.environmentVariable("COORLAY_SIGNING_PROPERTIES").orNull
    ?.let { file(it).canonicalFile }
    ?: rootProject.file("build-inputs/signing/signing.properties").canonicalFile)
    .takeIf { it.isFile }
    ?.let { Properties().apply { it.inputStream().use { input -> load(input) } } }
android {
    namespace = "com.coorlay.coolray"
    compileSdk = 37
    buildToolsVersion = "37.0.0"
    ndkVersion = "23.2.8568313"
    buildFeatures { buildConfig = true }
    useLibrary("android.test.runner")
    useLibrary("android.test.base")
    defaultConfig {
        applicationId = "com.okavango.carplay.dev"
        minSdk = 22
        targetSdk = 22
        // Future wired updates must succeed the diagnostic package’s version code.
        versionCode = if (phase3bValidationEnabled) 14 else if (wiredEnabled) 13 else 12
        versionName = if (phase3bValidationEnabled) "1.0.4-2-okavango-transport-validation"
            else if (wiredEnabled) "1.0.4-2-okavango-dev"
            else "1.0.4-2-okavango-diagnostics"
        multiDexEnabled = true
        // ClusterMediaTest's relay runs in the test package's own process, which loads only the main DEX.
        multiDexKeepProguard = file("multidex-test-keep.pro")
        buildConfigField("boolean", "DETAILED_LOGS_DEFAULT", "true")
        buildConfigField("boolean", "WIRED_ENABLED", wiredEnabled.toString())
        buildConfigField("int", "WIRED_CURRENT_MILLIAMPS", wiredCurrent.toString())
        buildConfigField("boolean", "COOLRAY_INTEGRATION_ENABLED", "false")
        buildConfigField("boolean", "AUTOMATIC_CONNECTION_ENABLED", "false")
        buildConfigField("boolean", "WIRELESS_ENABLED", "false")
        buildConfigField("boolean", "PHASE3B_VALIDATION_ENABLED", phase3bValidationEnabled.toString())
        manifestPlaceholders["launcherActivity"] =
            if (wiredEnabled || phase3bValidationEnabled) ".CoolrayActivity" else ".OkavangoDiagnosticsActivity"
        manifestPlaceholders["wiredEnabled"] = (wiredEnabled || phase3bValidationEnabled).toString()
        testInstrumentationRunner = "com.coorlay.coolray.CoolrayTestRunner"
        ndk { abiFilters += "armeabi-v7a" }
    }
    if (wiredEnabled) {
        sourceSets.getByName("main").assets.directories += stagedAuthentication.get().asFile.absolutePath
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        isCoreLibraryDesugaringEnabled = true
    }
    signingConfigs.getByName("debug") {
        storeFile = signingStore
        signingProperties?.let {
            storePassword = it.getProperty("storePassword")
            keyAlias = it.getProperty("keyAlias")
            keyPassword = it.getProperty("keyPassword")
        }
        enableV1Signing = true; enableV2Signing = true
    }
    buildTypes.getByName("release") {
        // Debug and release variants use the isolated Okavango development key.
        isMinifyEnabled = true
        signingConfig = signingConfigs.getByName("debug")
        proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        // A release writes nothing to logcat: the firmware's logTool.sh copies logcat to the flash all the time.
        if (!defaultConfig.versionName.orEmpty().endsWith("-debug")) proguardFiles("proguard-nolog.pro")
    }
    // Factory API-18 installation, not a Play Store publication.
    lint { abortOnError = true; disable += "ExpiredTargetSdkVersion" }
}
dependencies {
    implementation(project(":legacy-core"))
    implementation("androidx.multidex:multidex:2.0.1")
    // 2.5.2 supports API 9+. Later releases require newer Android than the Coolray's API 18.
    implementation("org.conscrypt:conscrypt-android:2.5.2")
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.0.4")
    testImplementation(libs.junit)
    testImplementation("org.robolectric:robolectric:4.17")
}
val verifyDevelopmentInputs by tasks.registering {
    doLast {
        check(signingStore.isFile) { "APK signing keystore is missing: $signingStore" }
        if (authentication != null) {
            check(authenticationAssetNames.all {
                authentication.resolve(it).let { path -> path.isFile && path.length() > 0 }
            }) { "Approved MFi accessory inputs are missing." }
        }
    }
}
tasks.named("preBuild") { dependsOn(verifyDevelopmentInputs) }
if (authentication != null) {
    val stageAuthentication by tasks.registering(Sync::class) {
        dependsOn(verifyDevelopmentInputs)
        from(authentication) { include(authenticationAssetNames) }
        into(stagedAuthentication)
    }
    tasks.named("preBuild") { dependsOn(stageAuthentication) }
}
