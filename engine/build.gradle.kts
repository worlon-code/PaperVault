import javax.inject.Inject
import org.gradle.process.ExecOperations

plugins {
    alias(libs.plugins.android.library)
}

// The Rust half is the cargo workspace in this folder. It comes from Artefact; see README.md.
val rustChannel = "1.99.0" // rust-toolchain.toml
val minApi = 29
val ndk = "28.2.13676358"
val cargoNdk = "4.1.2"

/** `CARGO`, else the pinned toolchain under `RUSTUP_HOME`, else `cargo` on the path. */
fun findCargo(): String {
    System.getenv("CARGO")?.let { return it }
    val exe = if (System.getProperty("os.name").startsWith("Windows")) "cargo.exe" else "cargo"
    // Used directly rather than through rustup's proxy, which cannot be installed on exFAT.
    System.getenv("RUSTUP_HOME")?.let { home ->
        File(home, "toolchains").listFiles()
            ?.filter { it.name.startsWith("$rustChannel-") }
            ?.map { File(it, "bin/$exe") }
            ?.firstOrNull { it.isFile }
            ?.let { return it.absolutePath }
    }
    return exe
}

/** The pinned NDK in the SDK, else the one the environment names. */
fun findNdk(sdk: File): String =
    File(sdk, "ndk/$ndk").takeIf { it.isDirectory }?.absolutePath
        ?: listOf("ANDROID_NDK_HOME", "ANDROID_NDK_ROOT", "ANDROID_NDK_LATEST_HOME")
            .firstNotNullOfOrNull { System.getenv(it)?.takeIf { path -> File(path).isDirectory } }
        ?: throw GradleException("The document engine needs Android NDK $ndk (see engine/README.md).")

/** Runs cargo with its own folder and `CARGO_HOME/bin` first on the path. */
abstract class CargoTask : DefaultTask() {
    @get:Inject abstract val execOperations: ExecOperations
    // Where tools are differs between machines; what they are is in the other inputs.
    @get:Internal abstract val cargo: Property<String>
    @get:Internal abstract val workspace: DirectoryProperty

    /** The Rust side of the folder: what the built library depends on. */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    @get:IgnoreEmptyDirectories
    @get:NormalizeLineEndings
    abstract val sources: ConfigurableFileCollection

    @get:Input abstract val toolVersions: Property<String>
    @get:OutputDirectory abstract val outputDir: DirectoryProperty

    protected fun cargo(args: List<String>, env: Map<String, String> = emptyMap()) {
        val tool = File(cargo.get())
        val extra = listOfNotNull(tool.parentFile?.absolutePath, System.getenv("CARGO_HOME")?.let { "$it/bin" })
        val path = (extra + System.getenv("PATH").orEmpty()).joinToString(File.pathSeparator)
        try {
            execOperations.exec {
                workingDir(workspace.get().asFile)
                environment("PATH", path)
                if (tool.parentFile != null) {
                    environment("CARGO", tool.absolutePath)
                    val rustc = File(tool.parentFile, tool.name.replace("cargo", "rustc"))
                    if (rustc.isFile) environment("RUSTC", rustc.absolutePath)
                }
                env.forEach { (k, v) -> environment(k, v) }
                commandLine(listOf(tool.path) + args)
            }
        } catch (e: Exception) {
            throw GradleException(
                "The document engine needs Rust (rust-toolchain.toml), the Android targets and cargo-ndk " +
                    "(see engine/README.md). cargo ${args.first()} failed: ${e.message}",
                e,
            )
        }
    }
}

/** Builds `libartefact.so` for each ABI with cargo-ndk. */
@CacheableTask
abstract class CargoNdkBuild : CargoTask() {
    @get:Internal abstract val ndkDir: Property<String>
    @get:Input abstract val abis: ListProperty<String>
    @get:Input abstract val apiLevel: Property<Int>

    @TaskAction
    fun build() {
        val out = outputDir.get().asFile
        out.deleteRecursively()
        cargo(
            listOf("ndk") + abis.get().flatMap { listOf("-t", it) } +
                listOf(
                    "--platform", apiLevel.get().toString(), "-o", out.absolutePath,
                    "build", "--release", "--locked", "-p", "artefact-mobile", "--lib",
                ),
            mapOf("ANDROID_NDK_HOME" to ndkDir.get()),
        )
        // cargo-ndk also copies dependencies' dylib builds; the engine links them statically.
        out.walk().filter { it.isFile && it.name != "libartefact.so" }.forEach { it.delete() }
        out.walk().filter { it.isFile }.forEach {
            logger.lifecycle("engine ${it.parentFile.name}: ${it.length() / 1024} KB")
        }
    }
}

/** Generates the Kotlin bindings from the built library. */
@CacheableTask
abstract class UniffiBindgen : CargoTask() {
    @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE) abstract val libraries: DirectoryProperty

    @TaskAction
    fun generate() {
        val out = outputDir.get().asFile
        out.deleteRecursively()
        out.mkdirs()
        val library = libraries.get().asFile.walk().first { it.name == "libartefact.so" }
        cargo(
            listOf(
                "run", "--quiet", "--locked", "-p", "artefact-mobile-bindgen", "--",
                "generate", library.absolutePath, "--language", "kotlin", "--out-dir", out.absolutePath, "--no-format",
            ),
        )
    }
}

// Not the Kotlin side, not what Git ignores, not what has no part in the build.
val rustSources = fileTree(layout.projectDirectory) {
    exclude("src/**", "build/**", "target/**", "tool/**", "**/*.p12")
    exclude("build.gradle.kts", "consumer-rules.pro", "README.md", ".gitignore", ".gitattributes")
}
val versions = "rust $rustChannel, cargo-ndk $cargoNdk, ndk $ndk"

android {
    namespace = "com.worloncode.papervault.engine"
    compileSdk = 36
    ndkVersion = ndk
    defaultConfig {
        minSdk = 29
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

androidComponents {
    onVariants { variant ->
        val name = variant.name.replaceFirstChar { it.uppercase() }
        // Releases ship arm64 only (docs/RELEASE.md); debug adds x86_64 for the emulator.
        val abiList = providers.gradleProperty("papervault.abis").orNull?.split(',')
            ?: if (variant.buildType == "release") listOf("arm64-v8a") else listOf("arm64-v8a", "x86_64")
        // A release is always compiled here, never taken from the cache.
        val release = variant.buildType == "release"
        val native = tasks.register<CargoNdkBuild>("cargoBuild$name") {
            sources.from(rustSources)
            toolVersions.set(versions)
            cargo.set(findCargo())
            workspace.set(layout.projectDirectory)
            // AGP's ndkDirectory fails outright where the pinned NDK is missing (a CI runner).
            ndkDir.set(androidComponents.sdkComponents.sdkDirectory.map { findNdk(it.asFile) })
            abis.set(abiList)
            apiLevel.set(minApi)
            outputs.cacheIf { !release }
            if (release) outputs.upToDateWhen { false }
        }
        val bindings = tasks.register<UniffiBindgen>("uniffiBindgen$name") {
            sources.from(rustSources)
            toolVersions.set(versions)
            outputs.cacheIf { !release }
            cargo.set(findCargo())
            workspace.set(layout.projectDirectory)
            libraries.set(native.flatMap { it.outputDir })
        }
        variant.sources.jniLibs?.addGeneratedSourceDirectory(native, CargoNdkBuild::outputDir)
        variant.sources.java?.addGeneratedSourceDirectory(bindings, UniffiBindgen::outputDir)
    }
}

dependencies {
    api(project(":core-model"))
    implementation(libs.jna) { artifact { type = "aar" } }
    implementation(libs.kotlinx.coroutines.android)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.junit)
}
