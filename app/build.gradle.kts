import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

fun properties(file: File) = Properties().apply { file.inputStream().use { load(it) } }

val version = properties(rootProject.file("version.properties"))
// The signing file lives outside the repo. Without it, release builds stay unsigned.
val signing = System.getenv("PPDF_KEY_PROPERTIES")?.let(::File)?.takeIf { it.isFile }?.let(::properties)

android {
    namespace = "com.worloncode.papervault"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.worloncode.papervault"
        minSdk = 29
        targetSdk = 36
        versionCode = version.getProperty("versionCode").toInt()
        versionName = version.getProperty("versionName")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (signing != null) create("release") {
            storeFile = file(signing.getProperty("storeFile"))
            storePassword = signing.getProperty("storePassword")
            keyAlias = signing.getProperty("keyAlias")
            keyPassword = signing.getProperty("keyPassword")
        }
    }

    buildTypes {
        debug { ndk { abiFilters += listOf("arm64-v8a", "x86_64") } }
        release {
            signingConfig = signingConfigs.findByName("release")
            ndk { abiFilters += "arm64-v8a" }
        }
    }

    buildFeatures { compose = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":core-ui"))
    debugImplementation(libs.androidx.fragment)
    implementation(project(":core-data"))
    implementation(project(":core-backup"))
    implementation(project(":engine"))
    implementation(project(":feature-backup"))
    implementation(project(":feature-lock"))
    implementation(project(":feature-settings"))
    implementation(project(":feature-passwords"))
    implementation(project(":feature-files"))
    implementation(project(":feature-library"))
    implementation(project(":feature-reader"))
    implementation(project(":feature-tools"))
    implementation(project(":feature-scan"))
    implementation(project(":feature-office"))
    implementation(project(":feature-extras"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
