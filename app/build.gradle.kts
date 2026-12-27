plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

abstract class PrepareRuffleTask : Exec() {
    @get:OutputDirectory abstract val outputDirectory: DirectoryProperty
}

val prepareRuffle = tasks.register<PrepareRuffleTask>("prepareRuffle") {
    workingDir(rootDir)
    commandLine("python", "tools/prepare_ruffle.py")
    inputs.files(rootProject.file("tools/prepare_ruffle.py"), rootProject.file("tools/ruffle_archive.py"),
        rootProject.file("third-party/ruffle.json"), rootProject.file("third-party/ruffle-loader-fix.json"),
        rootProject.file("third-party/patches/ruffle-loader-image-cancel.patch"))
    inputs.file(rootProject.file(".cache/ruffle-patched.xpi"))
    outputDirectory.set(layout.buildDirectory.dir("generated/ruffleAssets"))
}

android {
    namespace = "io.github.coderleexl.rocoapp"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    defaultConfig {
        applicationId = "io.github.coderleexl.rocoapp"
        minSdk = 26
        targetSdk = 35
        versionCode = 33
        versionName = "0.2.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildTypes {
        debug {
            ndk { abiFilters += listOf("arm64-v8a", "x86_64") }
        }
        release {
            ndk { abiFilters += listOf("arm64-v8a") }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    // AAPT's default <dir>_* filter removes WebExtension _locales.
    // Keep upstream extension directories; APK verification checks every file.
    androidResources {
        ignoreAssetsPattern = "!.svn:!.git:!.ds_store:!*.scc:.*:!CVS:!thumbs.db:!picasa.ini:!*~"
    }
    buildFeatures {
        buildConfig = true
        compose = true
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
        jniLibs.useLegacyPackaging = true
    }
    lint { abortOnError = true }
}
androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(prepareRuffle) { it.outputDirectory }
    }
}
dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.05.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-ktx:1.10.1")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.1")
    implementation("org.java-websocket:Java-WebSocket:1.6.0")
    implementation("org.mozilla.geckoview:geckoview:158.0.20261007201254")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:rules:1.6.1")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}
