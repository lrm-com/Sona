import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val releaseKeystorePropertiesFile = rootProject.file(".artifacts/signing/keystore.properties")
val releaseKeystoreProperties = Properties().apply {
    if (releaseKeystorePropertiesFile.isFile) {
        releaseKeystorePropertiesFile.inputStream().use { load(it) }
    }
}
val kugouGatewayUrl = providers.gradleProperty("KUGOU_GATEWAY_URL").orElse("").get()

android {
    namespace = "com.sona.music"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.sona.music"
        minSdk = 26
        targetSdk = 35
        versionCode = 35
        versionName = "1.0.0-dev.35"
        buildConfigField(
            "String",
            "KUGOU_GATEWAY_URL",
            "\"${kugouGatewayUrl.replace("\\", "\\\\").replace("\"", "\\\"")}\"",
        )

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            if (releaseKeystorePropertiesFile.isFile) {
                signingConfig = signingConfigs.create("release") {
                    storeFile = rootProject.file(releaseKeystoreProperties.getProperty("storeFile"))
                    storePassword = releaseKeystoreProperties.getProperty("storePassword")
                    keyAlias = releaseKeystoreProperties.getProperty("keyAlias")
                    keyPassword = releaseKeystoreProperties.getProperty("keyPassword")
                }
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.maxHeapSize = "2g"
            it.maxParallelForks = 1
            it.systemProperty("robolectric.enabledSdks", providers.gradleProperty("robolectricSdks").orElse("30,31").get())
            it.jvmArgs("--add-opens=java.base/java.lang=ALL-UNNAMED", "--add-opens=java.base/java.lang.reflect=ALL-UNNAMED")
        }
    }

    packaging {
        // Apache-2.0 §4 要求分发时附带许可证副本（GPL-3.0 §6 同理）。原先这里把
        // META-INF/AL2.0 与 META-INF/LGPL2.1 直接 exclude，等于把 AndroidX / OkHttp
        // 等依赖的许可文本从 APK 里删掉；多个 jar 提供同名文件时用 merges 合并，
        // 既避免 duplicate file 冲突，又保留正文。
        resources.merges += setOf("/META-INF/AL2.0", "/META-INF/LGPL2.1")
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.security:security-crypto:1.1.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.palette:palette-ktx:1.0.0")

    implementation("androidx.compose.ui:ui:1.7.6")
    implementation("androidx.compose.ui:ui-tooling-preview:1.7.6")
    implementation("androidx.compose.foundation:foundation:1.7.6")
    implementation("androidx.compose.material3:material3:1.4.0-alpha17")
    implementation("androidx.compose.material:material-icons-extended:1.7.6")
    // RippleConfiguration 的 rippleAlpha 用的是 material.ripple.RippleAlpha（不是 material3
    // 自己的类型）。material3 会传递进来，但这里显式声明，避免哪天传递依赖收紧就断编译。
    implementation("androidx.compose.material:material-ripple:1.7.6")

    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-session:1.5.1")
    implementation("androidx.media3:media3-common:1.5.1")
    implementation("androidx.media3:media3-ui:1.5.1")

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.google.zxing:core:3.5.3")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    debugImplementation("androidx.compose.ui:ui-tooling:1.7.6")
    debugImplementation("androidx.compose.ui:ui-test-manifest:1.7.6")

    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4:1.7.6")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")
    testImplementation("org.robolectric:robolectric:4.16.1")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation("androidx.compose.ui:ui-test-junit4:1.7.6")
    testImplementation("org.json:json:20240303")
}
