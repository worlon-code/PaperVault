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

// On the owner's PC each track has its own Gradle folder. One build cache for all of them, so
// that the engine's Rust is compiled once, not once per track (see engine/README.md).
System.getenv("PPV_BUILD")?.let { track ->
    buildCache { local { directory = File(track).resolveSibling("common/build-cache") } }
}
