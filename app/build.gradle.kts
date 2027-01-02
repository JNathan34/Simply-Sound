plugins {
    alias(libs.plugins.downtify.android.application)
    alias(libs.plugins.downtify.android.compose)
    alias(libs.plugins.downtify.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.henriquesebastiao.downtify"

    defaultConfig {
        applicationId = "uk.plexpoint.puffdeck"
        versionCode = 137
        versionName = "0.11.69"
        // A test channel must match the installed package and signing certificate.
        val metaId = providers.gradleProperty("mwdat_application_id").orNull?.ifBlank { null } ?: "0"
        val metaToken = providers.gradleProperty("mwdat_client_token").orNull?.ifBlank { null } ?: "0"
        require((metaId == "0") == (metaToken == "0")) { "Configure both Meta beta values or neither" }
        manifestPlaceholders["datAppId"] = metaId
        manifestPlaceholders["datClientToken"] = metaToken
        buildConfigField("boolean", "META_BETA", (metaId != "0").toString())
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // The release key comes from the environment (the GitHub Actions release workflow sets these;
    // see .github/workflows/release.yml). Without it — a local `assembleRelease` — the APK is signed
    // with the debug key: it installs, but can't be updated by a release signed with the real key.
    val releaseKeystore = providers.environmentVariable("DOWNTIFY_KEYSTORE_FILE").orNull
    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = providers.environmentVariable("DOWNTIFY_KEYSTORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("DOWNTIFY_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("DOWNTIFY_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }

    buildFeatures {
        buildConfig = true
    }

    androidResources {
        // The languages of the Downtify web app. Keep this and the values-* folders in step; the list also
        // feeds the per-app language picker in Android 13+ (res/resources.properties names the default).
        localeFilters += listOf("bg", "el", "en", "es", "fr", "hu", "pt-rBR", "tr")
        generateLocaleConfig = true
    }

    packaging {
        resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}", "/META-INF/versions/9/OSGI-INF/MANIFEST.MF")
    }
}

dependencies {
    implementation(projects.core.designsystem)
    implementation(projects.core.data)
    implementation(projects.core.player)

    implementation("androidx.browser:browser:1.10.0")
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)
    implementation(libs.work.runtime)
    implementation(libs.androidx.palette)
    implementation(libs.compose.material3.navigation.suite)
    implementation(libs.coil.compose)
    implementation("io.coil-kt.coil3:coil-gif:${libs.versions.coil.get()}")
    implementation(libs.coil.network.okhttp)
    implementation(libs.kotlinx.coroutines.guava)
    implementation("com.google.android.gms:play-services-code-scanner:16.1.0")

    implementation("com.meta.wearable:mwdat-core:1.2.0")
    debugImplementation("com.meta.wearable:mwdat-mockdevice:1.2.0")

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.mockk)
    testImplementation(libs.media3.exoplayer)
    testImplementation(libs.robolectric)
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.junit)
    debugImplementation(libs.compose.ui.test.manifest)

    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.compose.ui.test.junit4)
}
