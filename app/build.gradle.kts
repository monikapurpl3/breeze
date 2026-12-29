import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

/** local.properties: this computer's own, never in git. */
val local = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

/** The release key: the file named there as breeze.key, or key.properties here. */
val key = Properties().apply {
    rootProject.file(local.getProperty("breeze.key") ?: "key.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

/** -Pabis=x86_64 for an emulator, to wait for one build and not for three. */
val abis = (findProperty("abis") as String? ?: "arm64-v8a,armeabi-v7a,x86_64").split(",")

android {
    namespace = "app.breeze.breeze"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    ndkVersion = "28.2.13676358"

    defaultConfig {
        // As it always was: an update, not another app.
        applicationId = "app.breeze.breeze"
        minSdk = 24
        targetSdk = 37
        versionCode = 29
        versionName = "3.0.0-alpha.0"
        manifestPlaceholders["label"] = "Breeze"
    }

    signingConfigs {
        if (key.isNotEmpty()) create("release") {
            keyAlias = key.getProperty("keyAlias")
            keyPassword = key.getProperty("keyPassword")
            storeFile = file(key.getProperty("storeFile"))
            storePassword = key.getProperty("storePassword")
        }
    }

    // The languages Breeze speaks, and no others: the libraries bring some 90
    // more, and a screen would be half in one and half in another.
    androidResources { localeFilters += listOf("en", "hr", "sr", "sl", "fr", "it", "zh") }

    buildTypes {
        // The same key, so that either goes over the other.
        debug { signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug") }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "keep.pro")
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
        // To try it beside the one that is in use, which it leaves alone.
        create("beside") {
            initWith(getByName("release"))
            matchingFallbacks += "release"
            applicationIdSuffix = ".three"
            manifestPlaceholders["label"] = "Breeze 3"
        }
    }
    buildFeatures { compose = true }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("androidx.activity:activity-compose:1.13.1")
    // A palette from a colour of one's own.
    implementation("com.materialkolor:material-kolor:5.0.1")
    // Only to know where a phone folds.
    implementation("androidx.window:window:1.5.1")
    implementation("androidx.car.app:app:1.7.0")
    implementation("androidx.car.app:app-projected:1.7.0")
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
}

// ---- the core, in Rust ----------------------------------------------------------

abstract class Core @Inject constructor(private val run: ExecOperations) : DefaultTask() {
    @get:InputDirectory @get:PathSensitive(PathSensitivity.RELATIVE) abstract val sources: DirectoryProperty
    @get:Input abstract val abis: ListProperty<String>
    @get:Input abstract val sdk: Property<String>
    @get:Input abstract val ndk: Property<String>
    @get:Input @get:Optional abstract val target: Property<String>
    @get:Input abstract val profile: Property<String>
    @get:OutputDirectory abstract val into: DirectoryProperty

    @TaskAction
    fun build() {
        run.exec {
            workingDir = sources.get().asFile
            environment("ANDROID_HOME", sdk.get())
            environment("ANDROID_NDK_HOME", ndk.get())
            target.orNull?.let { environment("CARGO_TARGET_DIR", it) }
            commandLine(listOf("cargo", "ndk") + abis.get().flatMap { listOf("-t", it) } +
                listOf("-P", "24", "-o", into.get().asFile.path, "build", "--profile", profile.get(), "--quiet"))
        }
    }
}

val core = tasks.register<Core>("core") {
    // It knows best itself what has changed, also in the crates beside it.
    outputs.upToDateWhen { false }
    sources = rootProject.layout.projectDirectory.dir("core")
    abis = project.provider { project.findProperty("abis") as String? ?: "arm64-v8a,armeabi-v7a,x86_64" }.map { it.split(",") }
    sdk = androidComponents.sdkComponents.sdkDirectory.map { it.asFile.path }
    ndk = androidComponents.sdkComponents.ndkDirectory.map { it.asFile.path }
    profile = if (project.hasProperty("quick")) "quick" else "release"
    target = local.getProperty("breeze.target")
}
androidComponents.onVariants { it.sources.jniLibs?.addGeneratedSourceDirectory(core, Core::into) }
