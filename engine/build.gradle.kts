plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.worloncode.papervault.engine"
    compileSdk = 36
    defaultConfig { minSdk = 29 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    api(project(":core-model"))
}
