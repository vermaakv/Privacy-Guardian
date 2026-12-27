plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("io.gitlab.arturbosch.detekt")
}

android {
    namespace = "com.vermaakv.privacyguardian"
    compileSdk = 37

    defaultConfig {
        // Never change applicationId: it is what lets each new APK update the installed app.
        applicationId = "com.vermaakv.privacyguardian"
        minSdk = 31          // Android 12
        targetSdk = 35
        // Every GitHub build gets a higher number, so each new APK installs over the old one.
        val build = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 0
        versionCode = 100 + build
        versionName = "1.4.$build"
    }

    // One fixed signing key (kept in GitHub Secrets, never in the code) so updates install over
    // the previous version and keep the user's settings. Without it, the debug key is used.
    val ksPath = System.getenv("PG_KEYSTORE_FILE")
    signingConfigs {
        if (ksPath != null && file(ksPath).exists()) {
            create("guardian") {
                storeFile = file(ksPath)
                storePassword = System.getenv("PG_KEY_PASSWORD")
                keyAlias = "guardian"
                keyPassword = System.getenv("PG_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("guardian") ?: signingConfigs.getByName("debug")
            // Code shrinking (R8) is off: v1.0.8 closed on start on a real phone, and shrinking is the
            // main difference from Ashok's working Sanatana app. Size without it is still far below 25 MB.
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }

    // Small, safe size trims (R8 stays off, see above): leave out files the app never reads at run time.
    packaging {
        // Store the code compressed inside the APK (Android 9+ otherwise keeps it uncompressed):
        // a much smaller download, same app once installed.
        dex { useLegacyPackaging = true }
        resources {
            excludes += setOf(
                "META-INF/*.version", "META-INF/*.kotlin_module", "META-INF/LICENSE*", "META-INF/NOTICE*",
                "DebugProbesKt.bin", "META-INF/com/android/build/gradle/*",
            )
        }
    }
    // The app speaks English and Hindi only: drop the other languages' texts that libraries bring along.
    androidResources {
        localeFilters += listOf("en", "hi")
    }
    // Dependency list block is only read by Google Play; the APK is shared directly.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    // SOP: lint must pass. Any NEW issue stops the build.
    lint {
        abortOnError = true
        checkReleaseBuilds = true
        baseline = file("lint-baseline.xml")
    }
}

// SOP: detekt code-smell check. New findings fail the build.
detekt {
    buildUponDefaultConfig = true
    parallel = true
    source.setFrom("src/main/java")
    baseline = file("detekt-baseline.xml")
    config.setFrom(rootProject.file("config/detekt.yml"))
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.09.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    // Only the small core icon set: the extended set is about 25 MB without code shrinking.
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("androidx.work:work-runtime-ktx:2.12.0")
    // Google's own QR scanner (runs inside Play services, needs no camera permission) for Link check.
    implementation("com.google.android.gms:play-services-code-scanner:16.1.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
}

// detekt 1.23.8 is built with Kotlin 2.0.21; keep its own tool classpath on that version.
configurations.matching { it.name == "detekt" }.all {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.jetbrains.kotlin") useVersion("2.0.21")
    }
}
