// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.attributes.Attribute
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.register
import org.gradle.language.base.plugins.LifecycleBasePlugin
import tv.stationbreak.buildlogic.architecture.ArchitecturePlugin
import tv.stationbreak.buildlogic.architecture.LintSecurityCheck
import tv.stationbreak.buildlogic.architecture.LintSecurityRules
import tv.stationbreak.buildlogic.architecture.R8ConfigCheck

/** The Android application: SDK levels, the distribution flavors, desugaring, the JDK 21 toolchain and Lint. */
class AndroidAppPlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            // AGP 9 compiles Kotlin itself; the Kotlin version is pinned in the root build.
            pluginManager.apply("com.android.application")
            pluginManager.apply(QualityPlugin::class.java)
            pluginManager.apply(ArchitecturePlugin::class.java)
            declareSecurityTestClasses()

            extensions.configure<ApplicationExtension> {
                configureAndroidCommon(this)
                defaultConfig.targetSdk = libs.intVersion("targetSdk")

                flavorDimensions += "distribution"
                productFlavors {
                    create("amazon") { dimension = "distribution" }
                    create("github") { dimension = "distribution" }
                    create("play") { dimension = "distribution" }
                }
            }

            // #138: Lint's Security issues all fatal. The lint-checks version comes from the AGP version
            // ([LintSecurityRules.lintChecksVersion]); the artifacts are the ones `lint` already resolves. The view is
            // lenient so a version that does not resolve fails in the task, with a message that says how to fix it.
            val lintVersion = LintSecurityRules.lintChecksVersion(libs.version("agp"))
            val lintChecks =
                configurations
                    .detachedConfiguration(dependencies.create("com.android.tools.lint:lint-checks:$lintVersion"))
                    // A detached configuration gets none of a module's constraints (#1906).
                    .also { it.dependencyConstraints.addAll(bouncyCastle.map(dependencies.constraints::create)) }
                    .incoming
                    .artifactView { isLenient = true }
                    .files
            val checkLintSecurity =
                tasks.register<LintSecurityCheck>("checkLintSecurity") {
                    group = LifecycleBasePlugin.VERIFICATION_GROUP
                    description = "Fails if a Lint Security issue is not raised to fatal in config/lint/lint.xml."
                    lintClasspath.from(lintChecks)
                    lintChecksVersion.set(lintVersion)
                    lintConfig.set(repoRoot.file("config/lint/lint.xml"))
                    report.set(layout.buildDirectory.file("reports/lint-security/missing.txt"))
                }
            checkDependsOn(checkLintSecurity.name)

            // #437: the merged R8 configuration of every minified variant is scanned right after R8 writes it, so the
            // `assemble` of a release or benchmark build (CI's Assemble job) fails on a risky consumer rule.
            extensions.configure<ApplicationAndroidComponentsExtension> {
                onVariants { variant ->
                    if (!variant.isMinifyEnabled) return@onVariants
                    val capitalised = variant.name.replaceFirstChar { it.uppercase() }
                    val consumerRules =
                        variant.runtimeConfiguration.incoming
                            .artifactView {
                                isLenient = true
                                attributes {
                                    attribute(
                                        Attribute.of("artifactType", String::class.java),
                                        "android-filtered-proguard-rules",
                                    )
                                }
                            }.files
                    val defaultRules =
                        extensions.getByType(ApplicationExtension::class.java).getDefaultProguardFile("proguard-android-optimize.txt")
                    // Only the minified security test run (#436) has generated keep rules; the guard trusts that one file.
                    val generatedRules = minifiedSecurityKeepRules(variant)
                    val guard =
                        tasks.register<R8ConfigCheck>("checkR8Config$capitalised") {
                            generatedRules?.let { this.generatedRules.set(it) }
                            group = LifecycleBasePlugin.VERIFICATION_GROUP
                            description = "Fails if the merged R8 configuration of $capitalised has a risky rule."
                            // AGP writes configuration.txt beside mapping.txt.
                            configuration.set(layout.buildDirectory.file("outputs/mapping/${variant.name}/configuration.txt"))
                            report.set(layout.buildDirectory.file("reports/r8/${variant.name}.txt"))
                            appRules.set(
                                layout.projectDirectory
                                    .file("proguard-rules.pro")
                                    .asFile.absolutePath,
                            )
                            // The set AGP feeds R8, as read in AGP 9.5.1 (ProguardConfigurableTask, #963): the runtime
                            // classpath's *filtered* consumer rules, plus the default file the app lists in proguardFiles. The
                            // R8 task's own input (`configurationFiles`) is internal, so the artifact type is repeated here.
                            // AGP's other inputs (AAPT2's rules, src/*/keepRules) print under other headers, so fail closed.
                            rulesGivenToR8.from(consumerRules, defaultRules)
                            dependsOn("minify${capitalised}WithR8")
                        }
                    tasks.named { it == "minify${capitalised}WithR8" }.configureEach { finalizedBy(guard) }
                }
            }

            // `lint` checks only the default variant (amazonDebug); lint the github and play flavors too.
            checkDependsOn("lintAmazonDebug", "lintGithubDebug", "lintPlayDebug", "lintPlayRelease")

            // Licensee hooks itself into `check`; listing it keeps the gate if a plugin update stops doing so.
            pluginManager.withPlugin("app.cash.licensee") { checkDependsOn("licensee") }
        }
}
