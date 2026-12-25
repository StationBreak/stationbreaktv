// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic

import com.android.build.api.artifact.ScopedArtifact
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.android.build.api.variant.ApplicationVariant
import com.android.build.api.variant.ScopedArtifacts
import com.android.build.api.variant.TestAndroidComponentsExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.Configuration
import org.gradle.api.attributes.Usage
import org.gradle.api.file.RegularFile
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.named
import org.gradle.kotlin.dsl.register
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

// #436: the security tests run against the R8-minified app from a small test APK (`:security-minified-test-hilt`). The app's
// R8 run for that build keeps what the test APK references, found by R8's own `tracereferences`, and nothing else.
// This is only on when the build is asked for it: `-Pstationbreak.minifiedSecurityTest=true`.
private const val MINIFIED_SECURITY_PROPERTY = "stationbreak.minifiedSecurityTest"
private const val MINIFIED_VARIANT = "githubBenchmark"
private val TEST_PROJECTS = listOf(":security-minified-test-hilt", ":security-minified-test-trust")
private const val CLASSES_USAGE = "stationbreak-security-test-classes"
private const val TARGET_USAGE = "stationbreak-security-target-classes"

/** Only the value `true` turns the minified security run on; `=false`, or any other text, leaves the build as it is. */
internal fun minifiedSecurityRequested(value: String?): Boolean = value.toBoolean()

/**
 * The minified security run's version name. Its app has the timing APK's ID and path, so the name says which it is.
 */
fun securityRunVersionName(base: String?): String = "${checkNotNull(base) { "the app has no version name" }}-sectest"

fun Project.minifiedSecurityTestOn(): Boolean =
    providers.gradleProperty(MINIFIED_SECURITY_PROPERTY).map(::minifiedSecurityRequested).getOrElse(false)

/**
 * For `:security-minified-test-hilt`: hands its classes, and everything its test APK carries, to the app as a jar, so the
 * app can trace what they reference. Only the variant that targets the minified app has one.
 */
class SecurityTestClassesPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            val classesJar =
                tasks.register<ClassesJar>("securityTestClassesJar") {
                    description = "Packs the security test APK's classes for tracereferences (#436)."
                    output.set(layout.buildDirectory.file("security-test/classes.jar"))
                }
            configurations.consumable("securityTestClasses") {
                attributes.attribute(Usage.USAGE_ATTRIBUTE, objects.named(CLASSES_USAGE))
                outgoing.artifact(classesJar.flatMap { it.output })
            }
            // The security tests reach a few `internal` app types (AndroidSystemTrust, StationBreakApp.AppStartEntryPoint,
            // resumeSelection), as the app's own androidTest does: the app's classes are these modules' friend. The path
            // is taken from this module, not from project(":app"), which isolated projects forbid. If the app's build
            // directory moves, the compile fails saying so.
            val appBuild =
                layout.projectDirectory
                    .dir("../app/build")
                    .asFile
                    .toPath()
            tasks.withType<KotlinCompile>().configureEach {
                val appClasses = libraries.filter { it.toPath().startsWith(appBuild) }
                friendPaths.from(appClasses)
                doFirst { check(!appClasses.isEmpty) { "No app classes under $appBuild: where does :app build now?" } }
            }
            if (minifiedSecurityTestOn()) {
                // AGP makes the test module's Java compile wait for `checkTestedAppObfuscation`, which reads the app's
                // finished R8 output. With the app's R8 reading this module's classes that is a cycle. With AGP 9.5.1
                // nothing else depends on the check, so it then never runs, and it cannot: it fails on any mapping file
                // from the app, which R8 writes here.
                // Decided (#1681): these modules need no check of their own. Every name they reference is in the
                // tracereferences `-keep` rules, which also stop renaming, so obfuscating the app would not move those
                // names; a name reached only by a string would fail its test. The app's `-dontobfuscate` (which
                // R8ConfigCheck lets only the app's own rules set) is for readable traces, not for these tests.
                // After AGP has made its tasks and wired them.
                afterEvaluate {
                    tasks.named("compile${MINIFIED_VARIANT.replaceFirstChar { c -> c.uppercase() }}JavaWithJavac") {
                        setDependsOn(dependsOn.filterNot { "checkTestedAppObfuscation" in it.toString() })
                    }
                }
            }
            pluginManager.withPlugin("com.android.test") {
                val components = extensions.getByType(TestAndroidComponentsExtension::class.java)
                // Only the variant that instruments the minified app is built, and only in the minified security run:
                // otherwise the shrunk benchmark app (#970) makes AGP's checkTestedAppObfuscation fail the assemble.
                val on = minifiedSecurityTestOn()
                components.beforeVariants { it.enable = on && it.name == MINIFIED_VARIANT }
                components.onVariants(components.selector().withName(MINIFIED_VARIANT)) { variant ->
                    variant.artifacts
                        .forScope(ScopedArtifacts.Scope.ALL)
                        .use(classesJar)
                        .toGet(ScopedArtifact.CLASSES, ClassesJar::jars, ClassesJar::dirs)
                    if (minifiedSecurityTestOn()) registerOverlapCheck(variant)
                }
            }
        }
    }
}

// Android loads the instrumentation APK first: a class in both it and the app would run unminified from the test APK.
// The module's `assemble` fails if its APK holds any class of the app's R8 input (CheckTestApkOverlap).
private fun Project.registerOverlapCheck(variant: com.android.build.api.variant.TestVariant) {
    val declared = configurations.dependencyScope("securityTargetClasses")
    val target =
        configurations.resolvable("securityTargetClassesPath") {
            extendsFrom(declared.get())
            attributes.attribute(Usage.USAGE_ATTRIBUTE, objects.named(TARGET_USAGE))
        }
    dependencies { add("securityTargetClasses", project(":app")) }
    val check =
        tasks.register<CheckTestApkOverlap>("checkSecurityTestApkOverlap") {
            description = "Fails if the test APK carries a class the minified app also has (#436)."
            group = org.gradle.language.base.plugins.LifecycleBasePlugin.VERIFICATION_GROUP
            apkDir.set(variant.artifacts.get(com.android.build.api.artifact.SingleArtifact.APK))
            appClasses.from(target)
            report.set(layout.buildDirectory.file("reports/security-test/apk-overlap.txt"))
        }
    // So a one-step connected run cannot skip the check. An `am instrument` by hand needs an APK Gradle assembled.
    tasks
        .matching { task -> task.name != check.name && usesSecurityTestApk(task.name) }
        .configureEach { dependsOn(check) }
}

/** Whether a task builds, installs or runs the security test APK, a Gradle Managed Device's included. */
fun usesSecurityTestApk(task: String): Boolean {
    val variant = MINIFIED_VARIANT.replaceFirstChar { c -> c.uppercase() }
    return listOf("assemble", "connected", "install", "device").any { task.startsWith("$it$variant") } ||
        // `<device>GithubBenchmarkAndroidTest` and `<group>GroupGithubBenchmarkAndroidTest`.
        task.endsWith("${variant}AndroidTest") ||
        task in setOf("connectedAndroidTest", "deviceAndroidTest", "assembleAndroidTest", "connectedCheck", "allDevicesCheck")
}

/**
 * For the app: names the security test modules, in every build, so `checkArchitecture` sees the edge. Nothing resolves
 * it unless [minifiedSecurityKeepRules] does.
 */
internal fun Project.declareSecurityTestClasses() {
    // The one configuration the architecture check lets name the test modules.
    configurations.dependencyScope("securityTestClasses")
    dependencies { TEST_PROJECTS.forEach { add("securityTestClasses", project(it)) } }
}

/**
 * For the app: the keep rules `tracereferences` writes for [variant], or null when this build is not the minified
 * security test run. They are added to the variant's R8 configuration and handed back so the R8 config guard can
 * trust that one file (R8ConfigRules).
 */
internal fun Project.minifiedSecurityKeepRules(variant: ApplicationVariant): Provider<RegularFile>? {
    if (variant.name != MINIFIED_VARIANT || !minifiedSecurityTestOn()) return null
    // Declared in `securityTestClasses` (declareSecurityTestClasses), read through the resolvable one beside it.
    val declared = configurations.named("securityTestClasses")
    val testClasses: Configuration =
        configurations
            .resolvable("securityTestClassesPath") {
                extendsFrom(declared.get())
                attributes.attribute(Usage.USAGE_ATTRIBUTE, objects.named(CLASSES_USAGE))
            }.get()
    val r8Declared = configurations.dependencyScope("r8Tool")
    val r8: Configuration =
        configurations
            .resolvable("r8ToolPath") {
                extendsFrom(r8Declared.get())
                isTransitive = false
            }.get()
    dependencies {
        // AGP runs this jar's R8; tracereferences must read the same R8's view of the app.
        add("r8Tool", "com.android.tools.build:builder:${libs.version("agp")}")
    }
    val appClasses =
        tasks.register<ClassesJar>("securityTargetClasses") {
            description = "Packs the R8 input of $MINIFIED_VARIANT: what the security test APK may reference (#436)."
            output.set(layout.buildDirectory.file("security-test/app-classes.jar"))
        }
    variant.artifacts
        .forScope(ScopedArtifacts.Scope.ALL)
        .use(appClasses)
        .toGet(ScopedArtifact.CLASSES, ClassesJar::jars, ClassesJar::dirs)
    // The test modules compare their APKs with this same jar (CheckTestApkOverlap).
    configurations.consumable("securityTargetClassesElements") {
        attributes.attribute(Usage.USAGE_ATTRIBUTE, objects.named(TARGET_USAGE))
        outgoing.artifact(appClasses.flatMap { it.output })
    }
    val bootClasspath =
        extensions
            .getByType(ApplicationAndroidComponentsExtension::class.java)
            .sdkComponents.bootClasspath
    val trace =
        tasks.register<TraceReferencesKeepRules>("traceSecurityTestReferences") {
            description = "Writes the keep rules for what the security test APK references in $MINIFIED_VARIANT (#436)."
            this.r8.from(r8)
            source.from(testClasses)
            target.set(appClasses.flatMap { it.output })
            libraries.from(bootClasspath)
            keepRules.set(layout.buildDirectory.file("security-test/keep-rules.pro"))
        }
    val rules = trace.flatMap { it.keepRules }
    variant.proguardFiles.add(rules)
    return rules
}
