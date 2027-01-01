pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        // Only the OCR library (track 09) comes from JitPack.
        exclusiveContent {
            forRepository { maven { url = uri("https://jitpack.io") } }
            filter { includeGroup("cz.adaptech.tesseract4android") }
        }
        google()
        mavenCentral()
    }
}

rootProject.name = "PaperVault"

// Every module is declared here from the start, so a track never has to edit this file.
include(":app", ":backdrop")
include(":core-model", ":core-backup", ":core-design", ":core-ui", ":core-data", ":engine")
include(":feature-backup", ":feature-lock", ":feature-settings", ":feature-passwords", ":feature-files", ":feature-library", ":feature-reader", ":feature-tools", ":feature-scan", ":feature-office", ":feature-extras")
