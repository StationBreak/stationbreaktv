// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore

import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.variant.BuildConfigField
import com.android.build.api.variant.BuiltArtifactsLoader
import com.android.build.api.variant.HostTestBuilder
import org.gradle.api.DefaultTask
import org.gradle.api.attributes.Attribute
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.process.CommandLineArgumentProvider
import tv.stationbreak.buildlogic.EmbyFlagPolicy
import tv.stationbreak.buildlogic.PlayBundleCheck
import tv.stationbreak.buildlogic.PlexDexScan
import tv.stationbreak.buildlogic.PlexFlagPolicy
import tv.stationbreak.buildlogic.ProSalePolicy
import tv.stationbreak.buildlogic.ProUnlockPolicy
import tv.stationbreak.buildlogic.ReleaseVersion
import java.util.zip.ZipFile

plugins {
    // SDK levels, flavors, desugaring, toolchain, Lint, Spotless and detekt: build-logic's AndroidAppPlugin.
    id("stationbreak.android-app")
    id("stationbreak.compose")
    id("stationbreak.licensee")
    // The only module that applies Hilt: `[KMP]` and `[JVM]` modules keep to javax.inject (MODULES.md).
    id("stationbreak.hilt")
    // Typed navigation routes (`@Serializable` route objects).
    alias(libs.plugins.kotlin.serialization)
    // Generates the Baseline Profile into src/main from the benchmark/ module (#416); never runs in a normal build.
    alias(libs.plugins.androidx.baselineprofile)
}

// CI gives its builds a snapshot version (#146, #1323): CI passes the run number in CI_VERSION_CODE, the latest final
// release tag in CI_BASE_TAG and the commit in CI_SHORT_SHA. The code rises with every run, so each CI APK installs over
// the last one on a test device, and the name says what it is based on. A local build has none and keeps 1 and 0.0.1.
// Release builds with RELEASE_VERSION set use that instead (below). Android's limit for versionCode is 2100000000.
val ciVersion: ReleaseVersion? =
    providers.environmentVariable("CI_VERSION_CODE").orNull?.let { raw ->
        val run = raw.toIntOrNull()
        requireNotNull(run) { "CI_VERSION_CODE must be a whole number, not '$raw'" }
        ReleaseVersion.snapshot(
            providers.environmentVariable("CI_BASE_TAG").orNull,
            run,
            providers.environmentVariable("CI_SHORT_SHA").orNull.orEmpty(),
        )
    }

// A release build's version (ADR-0011): the release workflow's build job passes the tag's version, without the `v`, in
// RELEASE_VERSION, and a local or device-test release build can set it too. It is MAJOR.MINOR.PATCH, optionally with
// -beta.N or -rc.N; versionName is that value and versionCode comes from ReleaseVersion (a pre-release always sorts
// below its final). A malformed value fails the build. Without it a release build keeps defaultConfig's 1 and 0.0.1.
val releaseVersion: ReleaseVersion? =
    providers.environmentVariable("RELEASE_VERSION").orNull?.let { ReleaseVersion.parse(it) }

// Where opt-in crash reports go (#96, Q-PRIV-1): the owner's own endpoint, from the CRASH_REPORT_URL environment
// variable or Gradle property. It is empty in the repository and in CI, and then the build has no crash reporting and the
// Settings sheet hides its switch. Only an https URL with no credentials in it is accepted (CrashReportEndpoint checks
// it again at run time); a value is never printed or committed.
val crashReportUrl: String =
    (providers.environmentVariable("CRASH_REPORT_URL").orNull ?: providers.gradleProperty("CRASH_REPORT_URL").orNull)
        .orEmpty()
        .trim()
        .also {
            require(it.isEmpty() || Regex("""https://[^\s"\\@]+""").matches(it)) {
                "CRASH_REPORT_URL must be empty or an https URL with no credentials (user@host) in it"
            }
        }

// The Emby (#43) flag: on by default, it registers the Emby adapter (di/MediaServerModule, di/PlayerModule) in the debug, benchmark and
// release builds. `-Pstationbreak.emby=false` is the off switch for a build that must go without it.
val embyEnabled: Boolean = providers.gradleProperty("stationbreak.emby").map { it.toBoolean() }.getOrElse(true)

// The Plex (#1492) flag: `-Pstationbreak.plex=true`, off by default and ignored by every build but debug and benchmark, so no artifact that ships carries it (#1504).
val plexEnabled: Boolean = providers.gradleProperty("stationbreak.plex").map { it.toBoolean() }.getOrElse(false)

// The build types the Baseline Profile plugin generates (#416): (nonMinified, benchmark) x (release, benchmark).
val profileBuildTypes: Set<String> =
    setOf("nonMinifiedRelease", "benchmarkRelease", "nonMinifiedBenchmark", "benchmarkBenchmark", "nonMinifiedMatrix", "benchmarkMatrix")

// AGP builds unit tests for the debug variants only. The manifest tests (BackupRulesTest) must also see the release and
// benchmark manifests, because only the benchmark one may carry the exported PlaybackTestActivity (spec 13). The flavors
// share every source set and dependency, so the github benchmark manifest stands for the amazon one: that one alone is
// left out, which saves a manifest merge and a test run. Amazon's release is kept: it is the one that ships.
androidComponents {
    beforeVariants { variant ->
        val amazonBenchmark =
            variant.buildType == "benchmark" && variant.productFlavors.contains("distribution" to "amazon")
        // The profile build types are measured on a device, never unit-tested: they share every source set with release.
        if (!amazonBenchmark && variant.buildType != "matrix" && variant.buildType !in profileBuildTypes) {
            variant.hostTests[HostTestBuilder.UNIT_TEST_TYPE]?.enable = true
        }
    }
    // kotlinx-coroutines' debug-agent file is for a JVM debugger attaching to the process; a non-debuggable build has no
    // use for it.
    onVariants { variant ->
        val distribution = variant.productFlavors.firstOrNull { it.first == "distribution" }?.second
        // Whether Pro is baked unlocked (#793, ADR-0023): ProUnlockPolicy in build-logic. It fails the build for a store
        // release baked unlocked; the GitHub release is the one deliberate exception (Q-BIZ-1, #119). See di/ProModule
        // and the testAmazonRelease and testGithub guards.
        val proUnlocked = ProUnlockPolicy.unlocked(variant.buildType, distribution)
        variant.buildConfigFields?.put(
            "PRO_UNLOCKED",
            BuildConfigField("boolean", proUnlocked, "StationBreak Pro unlocked (#793); see app/build.gradle.kts"),
        )
        // Whether the Amazon build puts Pro on sale (#99, ADR-0032): ProSalePolicy in build-logic is the owner's switch. Only
        // the amazon flavor has the constant; the github flavor has no store code to read it.
        if (distribution == "amazon") {
            variant.buildConfigFields?.put(
                "PRO_ON_SALE",
                BuildConfigField(
                    "boolean",
                    ProSalePolicy.onSale(variant.buildType, distribution),
                    "Pro on sale in the Appstore (#99); see ProSalePolicy",
                ),
            )
        }
        // The Emby flag (#43): on in a debug, benchmark or release build unless -Pstationbreak.emby=false; every other build type is false.
        variant.buildConfigFields?.put(
            "EMBY_ENABLED",
            BuildConfigField(
                "boolean",
                EmbyFlagPolicy.enabled(variant.buildType, embyEnabled),
                "Emby (#43): on by default in debug, benchmark and release builds; -Pstationbreak.emby=false turns it off",
            ),
        )
        variant.buildConfigFields?.put(
            "PLEX_ENABLED",
            BuildConfigField(
                "boolean",
                PlexFlagPolicy.enabled(variant.buildType, plexEnabled),
                "Plex (#1492): -Pstationbreak.plex=true, debug and benchmark builds only",
            ),
        )
        // Fail closed on the application ID (#416). The Baseline Profile plugin adds a nonMinified* and a benchmark* build
        // type for every non-debuggable one (release and benchmark), four in all. They are release code signed with the
        // debug key: under the production ID they could not install over a store build, so they get their own ID.
        // Names are matched exactly, so any other build type, or a plugin upgrade that adds one, fails the build until
        // its application ID is decided.
        val buildType = checkNotNull(variant.buildType) { "${variant.name} has no build type" }
        if (buildType in profileBuildTypes) {
            // A literal, not a map of the property: a property mapped from itself is a circular evaluation.
            variant.applicationId.set("tv.stationbreak.app.baseline")
        } else if (buildType !in setOf("debug", "release", "benchmark", "matrix")) {
            throw GradleException("Unknown build type '$buildType' (${variant.name}): decide its application ID first")
        }
        if (variant.buildType != "debug") {
            variant.packaging.resources.excludes
                .add("DebugProbesKt.bin")
        }
        // RELEASE_VERSION wins on a release build; otherwise a CI build gets its snapshot version.
        val version = if (variant.buildType == "release") releaseVersion ?: ciVersion else ciVersion
        if (version != null) {
            variant.outputs.forEach {
                it.versionCode.set(version.code)
                it.versionName.set(version.name)
            }
        }
    }
}

// The root NOTICE (Apache-2.0 attribution for the Android TV ratings table, #987) ships in every APK as
// assets/notices/NOTICE, next to the Apache-2.0 text in src/main/assets/notices (#1129). The root file stays the one copy.
abstract class StageNotice : DefaultTask() {
    @get:InputFile
    abstract val notice: RegularFileProperty

    @get:OutputDirectory
    abstract val out: DirectoryProperty

    @TaskAction
    fun stage() {
        val dir =
            out
                .get()
                .asFile
                .resolve("notices")
                .apply { mkdirs() }
        notice.get().asFile.copyTo(dir.resolve("NOTICE"), overwrite = true)
    }
}

// Fails the build when a variant's merged assets lack the NOTICE or the Apache-2.0 text it points to.
abstract class VerifyNotice : DefaultTask() {
    @get:InputDirectory
    abstract val assets: DirectoryProperty

    @get:InputFile
    abstract val notice: RegularFileProperty

    @TaskAction
    fun verify() {
        val notices = assets.get().asFile.resolve("notices")
        check(notices.resolve("NOTICE").readText() == notice.get().asFile.readText()) {
            "assets/notices/NOTICE is missing or differs from the root NOTICE"
        }
        check("Apache License" in notices.resolve("Apache-2.0.txt").readText()) { "assets/notices/Apache-2.0.txt is missing" }
    }
}

// #1504: fails the build when the final dex of a shipping variant defines a Plex adapter class. The flag (PlexFlagPolicy) and the debug-and-benchmark-only
// `:data:plex` dependency keep the unfinished adapter out; this reads the packaged result, so a keep rule or a stray reference cannot ship it
// unseen. The scan itself is PlexDexScan in build-logic (ADR-0036).
abstract class VerifyNoPlexInDex : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val apkDir: DirectoryProperty

    @get:Internal
    abstract val loader: Property<BuiltArtifactsLoader>

    @TaskAction
    fun verify() {
        val built = checkNotNull(loader.get().load(apkDir.get())) { "no APK was built in ${apkDir.get().asFile}" }
        val dexName = Regex("classes\\d*\\.dex")
        val defined = mutableListOf<String>()
        built.elements.forEach { element ->
            ZipFile(File(element.outputFile)).use { zip ->
                zip.entries().asSequence().filter { dexName.matches(it.name) }.forEach { entry ->
                    defined += PlexDexScan.definedClasses(zip.getInputStream(entry).readBytes())
                }
            }
        }
        // A scan that read nothing must not pass: the app's own classes have to be there.
        check("tv.stationbreak.app.MainActivity" in defined) { "no app class found in the dex: the scan read nothing" }
        val offenders = PlexDexScan.offenders(defined)
        check(offenders.isEmpty()) { "The Plex adapter is in the shipped dex (#1504): ${offenders.distinct().sorted().joinToString()}" }
    }
}

val rootNotice = rootProject.layout.projectDirectory.file("NOTICE")
androidComponents.onVariants { variant ->
    val cap = variant.name.replaceFirstChar { it.uppercase() }
    val stage = tasks.register<StageNotice>("stage${cap}Notice") { notice.set(rootNotice) }
    variant.sources.assets?.addGeneratedSourceDirectory(stage, StageNotice::out)
    val verify =
        tasks.register<VerifyNotice>("verify${cap}Notice") {
            assets.set(variant.artifacts.get(SingleArtifact.ASSETS))
            notice.set(rootNotice)
        }
    // The variants that ship (amazon store build, github release, play bundle); the rest share the same source sets.
    if (variant.name == "amazonRelease" || variant.name == "githubRelease" || variant.name == "playRelease") {
        val noPlex =
            tasks.register<VerifyNoPlexInDex>("verify${cap}NoPlexInDex") {
                apkDir.set(variant.artifacts.get(SingleArtifact.APK))
                loader.set(variant.artifacts.getBuiltArtifactsLoader())
            }
        tasks.named("check") { dependsOn(verify) }
        // After the release APK is built, not in `check`: the CI and release workflows both run `assemble<Variant>Release`,
        // and putting it in `check` would build both release variants (R8) in every pull request's `check` (#1344).
        // The bundle and package tasks too: a pipeline that builds an AAB or only packages must not skip it (ADR-0036).
        val shipping = setOf("assemble$cap", "bundle$cap", "package$cap")
        tasks.matching { it.name in shipping }.configureEach { finalizedBy(noPlex) }
    }
}

// #1457: fails the build when the Play App Bundle's own manifest has SDK levels Play would not take, a 32-bit native library with no 64-bit twin,
// or a library that is not 16 KB page-size aligned (PlayBundleCheck in build-logic holds the rules and their tests, #1649).
// The bundle holds AndroidX's graphics-path and datastore libraries, in all four ABIs and 16 KB aligned (checked 2026-12-23).
abstract class VerifyPlayBundle : DefaultTask() {
    @get:InputFile
    abstract val bundle: RegularFileProperty

    @TaskAction
    fun verify() {
        ZipFile(bundle.get().asFile).use { zip ->
            val entries = zip.stream().map { it.name }.toList()
            val manifest = zip.getEntry("base/manifest/AndroidManifest.xml")
            val (minSdk, targetSdk) =
                if (manifest == null) null to null else PlayBundleCheck.sdkLevels(zip.getInputStream(manifest).use { it.readBytes() })
            val found = PlayBundleCheck.violations(entries, minSdk, targetSdk).toMutableList()
            entries.filter { it.endsWith(".so") }.forEach { name ->
                val alignment = PlayBundleCheck.minLoadAlignment(zip.getInputStream(zip.getEntry(name)).use { it.readBytes() })
                if (alignment == null ||
                    alignment < PlayBundleCheck.PAGE_SIZE_16K
                ) {
                    found += "$name is not 16 KB page-size aligned ($alignment)"
                }
            }
            check(found.isEmpty()) { "The Play bundle fails its checks (#1457): ${found.joinToString("; ")}" }
        }
    }
}

androidComponents.onVariants(androidComponents.selector().withName("playRelease")) { variant ->
    tasks.register<VerifyPlayBundle>("verifyPlayReleaseBundle") {
        bundle.set(variant.artifacts.get(SingleArtifact.BUNDLE))
    }
}

// Runs after the bundle is built. `named` fails the configuration if AGP ever renames the task, so the check cannot detach in silence.
afterEvaluate { tasks.named("bundlePlayRelease") { finalizedBy("verifyPlayReleaseBundle") } }

// The GitHub and Play releases' runtime classpaths, handed to ProGithubUnlockTest (#1072) and PlayIsolationTest (#1457):
// the unit-test classpath is not what ships, so the "no Amazon SDK" scan reads this one. Only those release unit tests get
// it; every other variant scans its own classpath, and the Amazon guard (ProReleaseGuardTest) reads BuildConfig only.
class ShippedClasspath(
    @get:InputFiles @get:PathSensitive(PathSensitivity.NONE) val files: FileCollection,
) : CommandLineArgumentProvider {
    override fun asArguments(): Iterable<String> = listOf("-Dstationbreak.shippedClasspath=${files.files.joinToString(File.pathSeparator)}")
}

for (flavor in listOf("github", "play")) {
    val unitTest = "test${flavor.replaceFirstChar { it.uppercase() }}ReleaseUnitTest"
    androidComponents.onVariants(androidComponents.selector().withName("${flavor}Release")) { variant ->
        // The variant's own runtime configuration: a plain configuration lookup cannot choose between the flavors. Each
        // library arrives as its classes jar, so the scan reads the same bytes the APK is built from.
        val shipped =
            variant.runtimeConfiguration.incoming
                .artifactView {
                    attributes.attribute(Attribute.of("artifactType", String::class.java), "android-classes-jar")
                }.files
        tasks.withType<Test>().matching { it.name == unitTest }.configureEach {
            jvmArgumentProviders.add(ShippedClasspath(shipped))
        }
    }
}

android {
    namespace = "tv.stationbreak.app"

    defaultConfig {
        applicationId = "tv.stationbreak.app"
        versionCode = 1
        versionName = "0.0.1"
        buildConfigField("String", "CRASH_REPORT_URL", "\"$crashReportUrl\"")
        // Hilt's test application replaces ours in instrumented tests.
        testInstrumentationRunner = "tv.stationbreak.app.HiltTestRunner"
    }

    // The providers log timings through android.util.Log and read Process and Debug (LineupModule); a wiring test that
    // builds through them gets their defaults, as in :data:library and :core:playback.
    testOptions.unitTests.isReturnDefaultValues = true

    // BuildConfig.DEBUG guards the debug-only lineup timing probe (LineupTimingProbe).
    buildFeatures {
        buildConfig = true
    }

    // Debug builds use Android's per-machine debug key. CI re-signs its debug APK with the CI debug key in a separate
    // step, outside Gradle, so no build code ever sees that key (ADR-0011, amended 2026-10-18).
    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            isDebuggable = true
            // The warm standby's log.tag.SBWARM switches are read (di/WarmModule); never in release.
            buildConfigField("boolean", "WARM_SWITCHES", "true")
            // The gate harness skips Stan's opening with an intent extra (OpeningLaunch): debug and benchmark only.
            buildConfigField("boolean", "OPENING_SKIPPABLE", "true")
        }
        release {
            // No signing config, ever: Gradle never sees the release key. The release workflow signs the unsigned APK
            // in a separate job with no checkout (ADR-0011, S4.1.1).
            isDebuggable = false
            buildConfigField("boolean", "WARM_SWITCHES", "false")
            buildConfigField("boolean", "OPENING_SKIPPABLE", "false")
            // R8 shrinks and optimises what ships; ADR-0008's SP-2 frame numbers were measured with it on. Class and
            // method names stay readable (-dontobfuscate in proguard-rules.pro), so logs that print class simple names
            // need nothing more (#331). A stack trace's line numbers and inlined frames need the build's mapping.txt.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        // The playback matrix build (spec 13): release code, with the benchmark-only PlaybackTestActivity (src/benchmark)
        // that plays items on a real device and reports JSON lines. Not debuggable, so it measures what ships. It is
        // signed with the per-machine debug key (never a protected one) so it installs with a plain `adb install`; its
        // own application ID keeps it beside the debug and release builds. Never published: the stores build release
        // only. CI builds debug and release, and on main also builds this one and signs it with the CI debug key, for
        // device measurement (#392).
        // initWith copies release's minify and shrink settings: keep them that way, or it measures code that is not shipped.
        create("benchmark") {
            initWith(getByName("release"))
            isDebuggable = false
            // Release code, but measured on a device: the warm switches are read here (like debug).
            buildConfigField("boolean", "WARM_SWITCHES", "true")
            buildConfigField("boolean", "OPENING_SKIPPABLE", "true")
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
            applicationIdSuffix = ".benchmark"
        }
        // The playback matrix's own install (#1454): the benchmark build under its own application ID, so a run never
        // touches the signed-in benchmark the family uses. It compiles the benchmark source sets (below).
        create("matrix") {
            initWith(getByName("benchmark"))
            applicationIdSuffix = ".matrix"
            matchingFallbacks += listOf("benchmark", "release")
        }
    }

    // The debug and benchmark builds share the ADB commands in src/nonRelease (#812); no release build compiles it.
    // Each of the two manifests declares the receiver, so the release manifest cannot. After buildTypes: a build
    // type's source set exists once it is declared.
    sourceSets {
        getByName("debug").kotlin.directories.add("src/nonRelease/kotlin")
        getByName("benchmark").kotlin.directories.add("src/nonRelease/kotlin")
        // The Emby factory and its binding (#43): compiled only where :data:emby is on the classpath (debug, benchmark, release).
        getByName("debug").kotlin.directories.add("src/embyAdapters/kotlin")
        getByName("benchmark").kotlin.directories.add("src/embyAdapters/kotlin")
        getByName("release").kotlin.directories.add("src/embyAdapters/kotlin")
        // The Plex factory and its binding (#1492): only where :data:plex is on the classpath (debug and benchmark).
        getByName("debug").kotlin.directories.add("src/plexAdapters/kotlin")
        getByName("benchmark").kotlin.directories.add("src/plexAdapters/kotlin")
        // The matrix build type reads the benchmark sources: the same test activities, no copy (#1454).
        getByName("matrix").apply {
            kotlin.directories.addAll(listOf("src/nonRelease/kotlin", "src/benchmark/kotlin"))
            res.directories.add("src/benchmark/res")
            manifest.srcFile("src/benchmark/AndroidManifest.xml")
        }
        // The security tests and their helpers are compiled here and by :security-minified-test-hilt (#436): one copy.
        getByName(
            "androidTest",
        ).kotlin.directories.addAll(listOf("src/androidTest/securityTest/hilt/kotlin", "src/androidTest/securityTest/trust/kotlin"))
        getByName("androidTest").assets.directories.add("src/androidTest/securityTest/trust/assets")
    }
}

dependencies {
    constraints {
        // Every Media3 module brings Guava; the APK's copy must be the fixed one (GHSA-xxph-c9ww-hj94, #539), whatever
        // path pulls it in. core:playback declares the same.
        implementation(libs.guava.android) {
            because("GHSA-xxph-c9ww-hj94 is fixed in 33.7.2 (#539)")
        }
    }
    // ADR-0004: app consumes the KMP shared core through Gradle's jvm variant.
    implementation(project(":core:model"))
    implementation(project(":core:domain"))
    // The Media3 player, the capability probe and the tune controller (spec 13), wired in di/PlaybackModule.
    implementation(project(":core:playback"))
    // The adapter behind the MediaServer port, bound in di/MediaServerModule. Nothing else imports it.
    implementation(project(":data:jellyfin"))
    // The Emby adapter (#43), in the debug, benchmark and release builds, registered unless -Pstationbreak.emby=false. The matrix build does not
    // have it; the Baseline Profile build types share release's sources but keep the flag off.
    debugImplementation(project(":data:emby"))
    "benchmarkImplementation"(project(":data:emby"))
    releaseImplementation(project(":data:emby"))
    // The Plex adapter (#1492): in the debug and benchmark builds only, registered when the default-off stationbreak.plex flag is on. No other build type
    // has it on its classpath, so a release dex holds no Plex class (#1504).
    debugImplementation(project(":data:plex"))
    "benchmarkImplementation"(project(":data:plex"))
    // The TLS pinning (PinnedHttpClients, PinRegistry, SystemTrust), bound in di/MediaServerModule.
    implementation(project(":data:net"))
    // The Keystore-backed SecretStore, bound in di/MediaServerModule. Nothing else imports it.
    implementation(project(":data:settings"))
    // The Room-backed LibraryRepository (F0.6), bound in di/LibraryModule. Nothing else imports it.
    implementation(project(":data:library"))
    // The base OkHttpClient is built here (ADR-0005); data:jellyfin keeps OkHttp to itself otherwise.
    implementation(libs.okhttp)
    // Opt-in crash reports (#96, Q-PRIV-1): ACRA's core collects, the app's own sender (app/crash) posts through OkHttp.
    implementation(libs.acra.core)
    // The Amazon Appstore SDK (in-app purchasing, #99, ADR-0032): the `amazon` flavor only, so the github variants never
    // resolve it. Only app/src/amazon names its types (FlavorIsolationRules, ProGithubUnlockTest).
    "amazonImplementation"(libs.amazon.appstore.sdk)
    implementation(libs.kotlinx.serialization.json)
    // The player reads media through the credentialed OkHttp client; the app wraps it in this data source and hands it
    // over (ADR-0016, 9), so core:playback needs no HTTP client of its own.
    implementation(libs.androidx.media3.datasource.okhttp)
    implementation(project(":core:ui"))
    // The screens. Their ViewModels get the MediaServer port through Hilt, wired in di/.
    implementation(project(":feature:live"))
    implementation(project(":feature:guide"))
    implementation(project(":feature:channels"))
    implementation(project(":feature:onboarding"))
    // Settings, Libraries (spec 26): the guide's Libraries slot, filled in nav/AppNavHost.
    implementation(project(":feature:settings"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    // ProcessLifecycleOwner: the app coming to the foreground starts the quiet library sync (spec 06 task 4.0).
    implementation(libs.androidx.lifecycle.process)
    // The Jellyfin SDK logs through SLF4J and without a binding its first request crashes on Android (ADR-0006).
    // A no-op until S3.6.1 builds the redacting logger.
    runtimeOnly(libs.slf4j.nop)

    // The API 25 plaintext-marker test (F0.3 task 1.16) runs data:jellyfin's classifier on the emulator.
    androidTestImplementation(project(":data:jellyfin"))
    androidTestImplementation(project(":data:net"))
    // The test makes its own https call; data:jellyfin keeps OkHttp to itself.
    androidTestImplementation(libs.okhttp)
    androidTestImplementation(project(":core:domain"))
    // The secret-storage tests (spec 04) restore a session against the port's scripted fake.
    androidTestImplementation(testFixtures(project(":core:domain")))
    // The SDK-binding test (F0.3 task 3.13, ADR-0006) makes one request through the SDK's own client.
    androidTestImplementation(libs.jellyfin.sdk.core)
    androidTestImplementation(libs.jellyfin.sdk.api.okhttp)
    // The adapter smoke test (F0.3 task 2.13): the adapter's own types, and runBlocking to call it.
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    // The pinned-trust tests (spec 05, Unit 3) run local TLS servers with generated test certificates on the emulator.
    androidTestImplementation(libs.okhttp.mockwebserver)
    androidTestImplementation(libs.okhttp.tls)

    // The pin-sync tests (spec 05, Unit 3) use the in-memory settings fake and the pinned client's JVM seams.
    testImplementation(testFixtures(project(":core:domain")))
    // The benchmark playback run (src/benchmark) is tested with virtual time.
    testImplementation(libs.kotlinx.coroutines.test)
    // The benchmark's JSON lines (src/benchmark/.../JsonLine.kt) are encoded by kotlinx.serialization (#822). It is
    // already on every variant's runtime classpath through data:jellyfin; this only lets the benchmark compile against it.
    "benchmarkImplementation"(libs.kotlinx.serialization.json)
    // The module whose scenarios record the profile (#416).
    baselineProfile(project(":benchmark"))
}

baselineProfile {
    // Never in a normal build: the profile is recorded on a device by hand and committed (docs/MODULES.md, benchmark).
    automaticGenerationDuringBuild = false
    // The profile merges into the one hand-written file's place; the app has one src/main profile for both flavors.
    mergeIntoMain = true
}

// The manifest and XML-rule tests (BackupRulesTest, NetworkSecurityConfigTest) read these files straight off disk, so
// Gradle must see them as inputs. Without that, a loosened rule file leaves the test task up to date and unrun.
tasks.withType<Test>().configureEach {
    inputs
        .files(fileTree("src") { include("**/AndroidManifest.xml", "**/res/xml/**", "**/res/raw/**") })
        .withPropertyName("manifestAndXmlRules")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}

// BackupRulesTest also reads the merged manifest of the variant under test: a library's manifest could merge in a
// backupAgent or loosen a backup attribute, and only the merge shows it. The unit test task for each variant depends on
// that variant's manifest merge and gets the merged file's path.
tasks.withType<Test>().configureEach {
    val variant = name.removePrefix("test").removeSuffix("UnitTest")
    if (variant.isNotEmpty() && variant != name) {
        val mergeTask = tasks.named("process${variant}MainManifest")
        val merged =
            layout.buildDirectory.file(
                "intermediates/merged_manifest/${variant.replaceFirstChar { it.lowercase() }}/" +
                    "process${variant}MainManifest/AndroidManifest.xml",
            )
        dependsOn(mergeTask)
        inputs.file(merged).withPropertyName("mergedManifest").withPathSensitivity(PathSensitivity.NONE)
        systemProperty("mergedManifest", merged.get().asFile.absolutePath)
    }
}
