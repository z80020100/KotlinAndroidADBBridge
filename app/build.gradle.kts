import com.android.build.api.dsl.ApkSigningConfig
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// Signing credentials load from an env var or the gitignored keystore.properties so no secret enters git.
val keystoreProperties = Properties().apply {
    rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
val signingSecret: (String) -> String? = { name -> System.getenv(name) ?: keystoreProperties.getProperty(name) }
val loadSigning: ApkSigningConfig.(String) -> Unit = { prefix ->
    val keystore = signingSecret("${prefix}_STORE_FILE")?.let { rootProject.file(it) }
    if (keystore?.exists() == true) {
        storeFile = keystore
        storePassword = signingSecret("${prefix}_STORE_PASSWORD")
        keyAlias = signingSecret("${prefix}_KEY_ALIAS")
        keyPassword = signingSecret("${prefix}_KEY_PASSWORD")
    }
}

android {
    namespace = "com.example.adbbridge"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.example.adbbridge"
        minSdk = 30
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        getByName("debug") { loadSigning("DEBUG") }
        create("release") { loadSigning("RELEASE") }
    }

    buildTypes {
        release {
            signingConfigs.getByName("release").takeIf { it.storeFile != null }?.let { signingConfig = it }
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.dadb) {
        // dadb declares junit-platform-native at runtime scope (upstream packaging bug) which drags
        // JUnit 5 into the app's runtime classpath; exclude the group to keep it out of the APK
        exclude(group = "org.graalvm.buildtools")
    }
    implementation(libs.kotlinx.coroutines.android)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
