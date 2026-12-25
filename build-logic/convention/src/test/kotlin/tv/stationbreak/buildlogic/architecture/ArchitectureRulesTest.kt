// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic.architecture

import tv.stationbreak.buildlogic.architecture.Dependency.OnArtifact
import tv.stationbreak.buildlogic.architecture.Dependency.OnProject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ArchitectureRulesTest {
    private fun project(
        configuration: String,
        path: String,
        testFixtures: Boolean = false,
    ) = DeclaredEdge(configuration, OnProject(path, testFixtures))

    private fun artifact(
        configuration: String,
        coordinates: String,
    ) = DeclaredEdge(configuration, coordinates.split(":").let { (group, name) -> OnArtifact(group, name) })

    private fun rulesBroken(
        module: String,
        vararg edges: DeclaredEdge,
    ): List<Rule> = ArchitectureRules.violations(module, edges.toList()).map { it.rule }

    // The Baseline Profile generator (#416): only the app's profile configuration names it.

    @Test
    fun appMayNameBenchmarkInItsBaselineProfileConfiguration() {
        assertEquals(emptyList(), rulesBroken(":app", project("baselineProfile", ":benchmark")))
    }

    @Test
    fun appMayNotShipBenchmark() {
        assertEquals(
            listOf(Rule.BENCHMARK_FOR_PROFILE_ONLY),
            rulesBroken(":app", project("implementation", ":benchmark")),
        )
    }

    @Test
    fun benchmarkMayTargetTheAppAsItsTestedApk() {
        assertEquals(emptyList(), rulesBroken(":benchmark", project("testedApks", ":app")))
    }

    @Test
    fun benchmarkMayNotDependOnTheAppOtherwise() {
        assertEquals(
            listOf(Rule.NOT_ALLOWLISTED),
            rulesBroken(":benchmark", project("implementation", ":app")),
        )
    }

    @Test
    fun aFeatureMayNotDependOnBenchmark() {
        assertEquals(
            listOf(Rule.BENCHMARK_FOR_PROFILE_ONLY),
            rulesBroken(":feature:guide", project("implementation", ":benchmark")),
        )
    }

    @Test
    fun aFeatureMayNotUseBenchmarkAsItsProfileEither() {
        assertEquals(
            listOf(Rule.BENCHMARK_FOR_PROFILE_ONLY),
            rulesBroken(":feature:guide", project("baselineProfile", ":benchmark")),
        )
    }

    @Test
    fun appMayNameBenchmarkInAVariantProfileConfiguration() {
        assertEquals(emptyList(), rulesBroken(":app", project("githubReleaseBaselineProfile", ":benchmark")))
    }

    @Test
    fun aTestConfigurationMayNotNameBenchmark() {
        assertEquals(
            listOf(Rule.BENCHMARK_FOR_PROFILE_ONLY),
            rulesBroken(":app", project("androidTestImplementation", ":benchmark")),
        )
    }

    @Test
    fun aConfigurationOnlyContainingTheWordDoesNotCount() {
        assertEquals(
            listOf(Rule.BENCHMARK_FOR_PROFILE_ONLY),
            rulesBroken(":app", project("notABaselineProfileThing", ":benchmark")),
        )
    }

    // The security test module (#436): a test module whose classes only app's keep-rule wiring reads.

    @Test
    fun appMayNameTheSecurityTestModuleInItsClassesConfiguration() {
        assertEquals(emptyList(), rulesBroken(":app", project("securityTestClasses", ":security-minified-test-hilt")))
    }

    @Test
    fun nothingElseMayNameTheSecurityTestModule() {
        assertEquals(
            listOf(Rule.SECURITY_TEST_FOR_KEEP_RULES_ONLY),
            rulesBroken(":app", project("implementation", ":security-minified-test-hilt")),
        )
        assertEquals(
            listOf(Rule.SECURITY_TEST_FOR_KEEP_RULES_ONLY),
            rulesBroken(":feature:guide", project("securityTestClasses", ":security-minified-test-hilt")),
        )
    }

    @Test
    fun theSecurityTestModuleMayTargetTheAppAndUseWhatTheTestsUse() {
        assertEquals(
            emptyList(),
            rulesBroken(
                ":security-minified-test-hilt",
                project("testedApks", ":app"),
                project("compileOnly", ":app"),
                project("securityTargetClasses", ":app"),
                project("implementation", ":data:jellyfin"),
                project("implementation", ":data:net"),
                project("implementation", ":feature:guide"),
                DeclaredEdge("implementation", Dependency.OnProject(":core:domain", testFixtures = true)),
            ),
        )
    }

    @Test
    fun theTrustTestModuleIsTheSmallEndAndHasNoFeatureOrHiltReach() {
        assertEquals(
            emptyList(),
            rulesBroken(
                ":security-minified-test-trust",
                project("testedApks", ":app"),
                project("compileOnly", ":app"),
                project("implementation", ":data:jellyfin"),
                project("implementation", ":data:net"),
            ),
        )
        assertEquals(
            listOf(Rule.NOT_ALLOWLISTED),
            rulesBroken(":security-minified-test-trust", project("implementation", ":feature:guide")),
        )
        assertEquals(
            listOf(Rule.SECURITY_TEST_FOR_KEEP_RULES_ONLY),
            rulesBroken(":app", project("implementation", ":security-minified-test-trust")),
        )
    }

    @Test
    fun theBenchmarkModuleMayNotCompileAgainstTheApp() {
        assertEquals(listOf(Rule.NOT_ALLOWLISTED), rulesBroken(":benchmark", project("compileOnly", ":app")))
    }

    // [KMP]/[JVM] modules: no Android dependencies.

    @Test
    fun kmpModuleMayNotDependOnAnAndroidxArtifact() {
        assertEquals(
            listOf(Rule.NO_ANDROID_IN_PURE_MODULES),
            rulesBroken(":core:model", artifact("commonMainImplementation", "androidx.collection:collection")),
        )
    }

    @Test
    fun jvmModuleMayNotDependOnAComAndroidArtifact() {
        assertEquals(
            listOf(Rule.NO_ANDROID_IN_PURE_MODULES),
            rulesBroken(":core:domain", artifact("implementation", "com.android.billingclient:billing")),
        )
    }

    @Test
    fun jvmModuleMayNotDependOnAComGoogleAndroidArtifact() {
        assertEquals(
            listOf(Rule.NO_ANDROID_IN_PURE_MODULES),
            rulesBroken(":data:jellyfin", artifact("implementation", "com.google.android.material:material")),
        )
    }

    @Test
    fun pureModuleMayNotDependOnAJetBrainsAndroidxArtifact() {
        assertEquals(
            listOf(Rule.NO_ANDROID_IN_PURE_MODULES),
            rulesBroken(":core:model", artifact("commonMainImplementation", "org.jetbrains.androidx.lifecycle:lifecycle-viewmodel")),
        )
    }

    @Test
    fun pureModuleMayNotDependOnHiltAndroid() {
        assertEquals(
            listOf(Rule.NO_ANDROID_IN_PURE_MODULES),
            rulesBroken(":data:jellyfin", artifact("implementation", "com.google.dagger:hilt-android")),
        )
    }

    @Test
    fun pureModuleMayStillUseNonAndroidDagger() {
        assertEquals(emptyList(), rulesBroken(":data:jellyfin", artifact("implementation", "com.google.dagger:dagger")))
    }

    @Test
    fun androidArtifactRuleCoversTestConfigurationsToo() {
        assertEquals(
            listOf(Rule.NO_ANDROID_IN_PURE_MODULES),
            rulesBroken(":core:scheduler", artifact("jvmTestImplementation", "androidx.test:core")),
        )
    }

    @Test
    fun kmpModuleMayNotDependOnAnAndroidProject() {
        assertEquals(
            listOf(Rule.NO_ANDROID_IN_PURE_MODULES),
            rulesBroken(":core:engine", project("commonMainImplementation", ":core:ui")),
        )
    }

    @Test
    fun jvmModuleMayNotDependOnAnAndroidProject() {
        assertEquals(
            listOf(Rule.NO_ANDROID_IN_PURE_MODULES),
            rulesBroken(":core:domain", project("implementation", ":core:ui")),
        )
    }

    // feature:* isolation.

    @Test
    fun featureMayNotDependOnData() {
        assertEquals(
            listOf(Rule.FEATURE_ISOLATION),
            rulesBroken(":feature:live", project("implementation", ":data:jellyfin")),
        )
    }

    @Test
    fun featureMayNotDependOnAnotherFeature() {
        assertEquals(
            listOf(Rule.FEATURE_ISOLATION),
            rulesBroken(":feature:guide", project("implementation", ":feature:live")),
        )
    }

    // Spec 26: feature:settings consumes core:domain's ports and core:ui only; it plays nothing.
    @Test
    fun featureSettingsMayUseDomainModelAndUi_butNotPlayback() {
        val allowed = listOf(":core:domain", ":core:model", ":core:ui").map { project("implementation", it) }
        assertEquals(emptyList(), rulesBroken(":feature:settings", *allowed.toTypedArray()))
        assertEquals(
            listOf(Rule.NOT_ALLOWLISTED),
            rulesBroken(":feature:settings", project("implementation", ":core:playback")),
        )
        assertEquals(
            listOf(Rule.FEATURE_ISOLATION),
            rulesBroken(":feature:settings", project("implementation", ":data:settings")),
        )
    }

    @Test
    fun androidFeatureModuleMayUseHiltAndItsNavigationAndViewModelLibraries() {
        // F0.5: an Android feature:* module may apply stationbreak.hilt for @HiltViewModel. The pure modules still may not.
        assertEquals(
            emptyList(),
            rulesBroken(
                ":feature:onboarding",
                artifact("implementation", "com.google.dagger:hilt-android"),
                artifact("implementation", "androidx.hilt:hilt-navigation-compose"),
                artifact("implementation", "androidx.lifecycle:lifecycle-viewmodel-compose"),
                project("implementation", ":core:domain"),
                project("implementation", ":core:model"),
                project("implementation", ":core:ui"),
                project("testImplementation", ":core:domain", testFixtures = true),
            ),
        )
    }

    // core:scheduler needs only core:model.

    @Test
    fun schedulerMayNotDependOnEngineOrRules() {
        assertEquals(
            listOf(Rule.SCHEDULER_INDEPENDENCE, Rule.SCHEDULER_INDEPENDENCE),
            rulesBroken(
                ":core:scheduler",
                project("commonMainImplementation", ":core:engine"),
                project("commonMainImplementation", ":core:rules"),
            ),
        )
    }

    // data:library's tests may build days with the real scheduler (spec 09 task 2.11), and nothing else may.

    @Test
    fun dataLibraryTestsMayUseTheScheduler() {
        for (configuration in listOf("testImplementation", "androidTestImplementation", "testDebugImplementation")) {
            val broken = rulesBroken(":data:library", project(configuration, ":core:scheduler"))
            assertEquals(emptyList(), broken, configuration)
        }
    }

    @Test
    fun dataLibraryMainCodeMayNotUseTheScheduler() {
        for (configuration in listOf("implementation", "api", "debugImplementation")) {
            assertEquals(
                listOf(Rule.NOT_ALLOWLISTED),
                rulesBroken(":data:library", project(configuration, ":core:scheduler")),
                configuration,
            )
        }
    }

    @Test
    fun otherDataModulesTestsMayNotUseTheScheduler() {
        assertEquals(
            listOf(Rule.NOT_ALLOWLISTED),
            rulesBroken(":data:settings", project("testImplementation", ":core:scheduler")),
        )
    }

    // core:testing only in tests.

    @Test
    fun coreTestingMayNotBeUsedOutsideTests() {
        assertEquals(
            listOf(Rule.TESTING_IN_TESTS_ONLY),
            rulesBroken(":core:domain", project("implementation", ":core:testing")),
        )
    }

    @Test
    fun coreTestingMayNotBeUsedInTestFixtures() {
        assertEquals(
            listOf(Rule.TESTING_IN_TESTS_ONLY),
            rulesBroken(":core:domain", project("testFixturesImplementation", ":core:testing")),
        )
    }

    @Test
    fun coreTestingIsAllowedInEveryKindOfTestConfiguration() {
        val testConfigurations =
            listOf(
                "commonTestImplementation",
                "jvmTestImplementation",
                "linuxX64TestImplementation",
                "testImplementation",
                "testDebugImplementation",
                "androidTestImplementation",
                "githubDebugAndroidTestImplementation",
            )
        for (configuration in testConfigurations) {
            assertEquals(
                emptyList(),
                rulesBroken(":core:scheduler", project(configuration, ":core:testing")),
                configuration,
            )
        }
    }

    // The Jellyfin SDK stays inside data:jellyfin and OkHttp inside data:jellyfin and data:net (ADR-0005, F0.3 D10).

    @Test
    fun coreDomainMayNotDeclareTheJellyfinSdk() {
        assertEquals(
            listOf(Rule.SDK_CONFINED),
            rulesBroken(":core:domain", artifact("implementation", "org.jellyfin.sdk:jellyfin-core")),
        )
    }

    @Test
    fun appMayNotDeclareTheJellyfinSdk() {
        assertEquals(
            listOf(Rule.SDK_CONFINED),
            rulesBroken(":app", artifact("implementation", "org.jellyfin.sdk:jellyfin-api-okhttp")),
        )
    }

    // The one carve-out: app's instrumented tests may use the SDK's own client, to pin the SLF4J binding it needs
    // (ADR-0006). Nothing the APK ships can.
    @Test
    fun appMayDeclareTheJellyfinSdkInItsInstrumentedTestsOnly() {
        for (configuration in listOf("androidTestImplementation", "githubDebugAndroidTestImplementation")) {
            assertEquals(
                emptyList(),
                rulesBroken(":app", artifact(configuration, "org.jellyfin.sdk:jellyfin-core")),
                configuration,
            )
        }
        for (configuration in listOf("implementation", "runtimeOnly", "debugImplementation", "testFixturesApi")) {
            assertEquals(
                listOf(Rule.SDK_CONFINED),
                rulesBroken(":app", artifact(configuration, "org.jellyfin.sdk:jellyfin-core")),
                configuration,
            )
        }
    }

    @Test
    fun noOtherModuleMayDeclareTheJellyfinSdkInATest() {
        assertEquals(
            listOf(Rule.SDK_CONFINED),
            rulesBroken(":core:domain", artifact("testImplementation", "org.jellyfin.sdk:jellyfin-core")),
        )
    }

    @Test
    fun theSdkIsConfinedToDataJellyfinSoDataNetMayNotDeclareIt() {
        for (configuration in listOf("implementation", "api", "testImplementation")) {
            assertEquals(
                listOf(Rule.SDK_CONFINED),
                rulesBroken(":data:net", artifact(configuration, "org.jellyfin.sdk:jellyfin-core")),
                configuration,
            )
        }
    }

    @Test
    fun onlyTheAdaptersAndDataNetMayDeclareOkHttpOfTheJvmModules() {
        for (module in listOf(":data:jellyfin", ":data:emby", ":data:plex", ":data:net")) {
            assertEquals(
                emptyList(),
                rulesBroken(module, artifact("implementation", "com.squareup.okhttp3:okhttp")),
                module,
            )
        }
        for (module in listOf(":core:domain", ":core:model", ":core:engine")) {
            assertEquals(
                listOf(Rule.OKHTTP_CONFINED),
                rulesBroken(module, artifact("implementation", "com.squareup.okhttp3:okhttp")),
                module,
            )
        }
    }

    // The Emby adapter (#43): same shape as data:jellyfin without the SDK, and no other adapter.
    @Test
    fun dataEmbyMayNotDeclareTheJellyfinSdk() {
        for (configuration in listOf("implementation", "api", "testImplementation")) {
            assertEquals(
                listOf(Rule.SDK_CONFINED),
                rulesBroken(":data:emby", artifact(configuration, "org.jellyfin.sdk:jellyfin-core")),
                configuration,
            )
        }
    }

    @Test
    fun dataEmbyDependsOnTheDomainModelAndNetOnlyAndNothingElseMayDependOnIt() {
        for (target in listOf(":core:domain", ":core:model", ":data:net")) {
            assertEquals(emptyList(), rulesBroken(":data:emby", project("implementation", target)), target)
        }
        assertEquals(listOf(Rule.NOT_ALLOWLISTED), rulesBroken(":data:emby", project("implementation", ":data:jellyfin")))
        assertEquals(listOf(Rule.NOT_ALLOWLISTED), rulesBroken(":data:jellyfin", project("implementation", ":data:emby")))
        assertEquals(listOf(Rule.NOT_ALLOWLISTED), rulesBroken(":data:net", project("implementation", ":data:emby")))
        assertEquals(listOf(Rule.NOT_ALLOWLISTED), rulesBroken(":core:domain", project("implementation", ":data:emby")))
        assertEquals(listOf(Rule.NOT_ALLOWLISTED), rulesBroken(":core:model", project("implementation", ":data:emby")))
        assertEquals(listOf(Rule.FEATURE_ISOLATION), rulesBroken(":feature:live", project("implementation", ":data:emby")))
        assertEquals(emptyList(), rulesBroken(":app", project("implementation", ":data:emby")))
    }

    // The Plex skeleton (#1492): same shape as data:emby.
    @Test
    fun dataPlexMayNotDeclareTheJellyfinSdk() {
        assertEquals(
            listOf(Rule.SDK_CONFINED),
            rulesBroken(":data:plex", artifact("implementation", "org.jellyfin.sdk:jellyfin-core")),
        )
    }

    @Test
    fun dataPlexDependsOnTheDomainModelAndNetOnlyAndOnlyAppDependsOnIt() {
        for (target in listOf(":core:domain", ":core:model", ":data:net")) {
            assertEquals(emptyList(), rulesBroken(":data:plex", project("implementation", target)), target)
        }
        for (other in listOf(":data:jellyfin", ":data:emby")) {
            assertEquals(listOf(Rule.NOT_ALLOWLISTED), rulesBroken(":data:plex", project("implementation", other)), other)
            assertEquals(listOf(Rule.NOT_ALLOWLISTED), rulesBroken(other, project("implementation", ":data:plex")), other)
        }
        assertEquals(listOf(Rule.NOT_ALLOWLISTED), rulesBroken(":data:net", project("implementation", ":data:plex")))
        assertEquals(listOf(Rule.NOT_ALLOWLISTED), rulesBroken(":core:domain", project("implementation", ":data:plex")))
        assertEquals(listOf(Rule.FEATURE_ISOLATION), rulesBroken(":feature:live", project("implementation", ":data:plex")))
        assertEquals(emptyList(), rulesBroken(":app", project("implementation", ":data:plex")))
    }

    @Test
    fun aLookalikeModuleNameIsAnUnknownModule() {
        // It fails the module check before any OkHttp rule runs; the allowlist itself is pinned below.
        assertEquals(
            listOf(Rule.UNKNOWN_MODULE),
            rulesBroken(":data:network", artifact("implementation", "com.squareup.okhttp3:okhttp")),
        )
    }

    @Test
    fun theOkHttpAllowlistIsAnExactSetNotAPrefix() {
        listOf(":data:net", ":data:jellyfin", ":data:emby", ":data:plex").forEach {
            assertTrue(ArchitectureRules.mayDeclareOkHttp(it), it)
        }
        listOf(":data:network", ":data:netx", ":data:jellyfin2", ":data:emby-extra", ":data:plex-extra", ":data", ":app").forEach {
            assertFalse(ArchitectureRules.mayDeclareOkHttp(it), it)
        }
    }

    @Test
    fun dataNetDependsOnCoreModelAndDomainOnlyAndNothingCoreOrFeatureMayDependOnIt() {
        assertEquals(emptyList(), rulesBroken(":data:net", project("implementation", ":core:model")))
        assertEquals(emptyList(), rulesBroken(":data:net", project("implementation", ":core:domain")))
        assertEquals(listOf(Rule.NOT_ALLOWLISTED), rulesBroken(":data:net", project("implementation", ":core:engine")))
        assertEquals(listOf(Rule.NOT_ALLOWLISTED), rulesBroken(":data:net", project("implementation", ":data:jellyfin")))
        assertEquals(emptyList(), rulesBroken(":data:jellyfin", project("implementation", ":data:net")))
        assertEquals(listOf(Rule.NOT_ALLOWLISTED), rulesBroken(":core:domain", project("implementation", ":data:net")))
        assertEquals(listOf(Rule.FEATURE_ISOLATION), rulesBroken(":feature:live", project("implementation", ":data:net")))
    }

    @Test
    fun coreModelMayNotDeclareOkHttp() {
        assertEquals(
            listOf(Rule.OKHTTP_CONFINED),
            rulesBroken(":core:model", artifact("commonMainImplementation", "com.squareup.okhttp3:okhttp")),
        )
    }

    @Test
    fun coreDomainMayNotDeclareOkHttpEvenInTests() {
        assertEquals(
            listOf(Rule.OKHTTP_CONFINED),
            rulesBroken(":core:domain", artifact("testImplementation", "com.squareup.okhttp3:mockwebserver3")),
        )
    }

    @Test
    fun noModuleMayDeclareOkHttpsLoggingInterceptor() {
        // R18: it would print URLs, headers and tokens. Debug builds included, so the configuration doesn't matter.
        for (module in listOf(":data:jellyfin", ":app", ":core:domain", ":feature:player")) {
            for (configuration in listOf("implementation", "debugImplementation", "testImplementation")) {
                assertEquals(
                    listOf(Rule.NO_HTTP_LOGGING),
                    rulesBroken(module, artifact(configuration, "com.squareup.okhttp3:logging-interceptor")),
                    "$module $configuration",
                )
            }
        }
    }

    @Test
    fun aFeatureMayNotDeclareMedia3sPlayerEngineButMayDrawItsTypes() {
        for (name in listOf("media3-exoplayer", "media3-exoplayer-hls", "media3-datasource-okhttp")) {
            assertEquals(
                listOf(Rule.NO_PLAYER_ENGINE_IN_FEATURES),
                rulesBroken(":feature:live", artifact("implementation", "androidx.media3:$name")),
                name,
            )
        }
        for (name in listOf("media3-ui", "media3-common")) {
            assertEquals(emptyList(), rulesBroken(":feature:live", artifact("implementation", "androidx.media3:$name")), name)
        }
        // core:playback owns the engine.
        assertEquals(emptyList(), rulesBroken(":core:playback", artifact("implementation", "androidx.media3:media3-exoplayer")))
    }

    @Test
    fun theAmazonSdkIsDeclaredOnlyByAppInAnAmazonConfiguration() {
        val sdk = "com.amazon.device:amazon-appstore-sdk"
        for (configuration in listOf("amazonImplementation", "amazonReleaseImplementation", "testAmazonDebugImplementation")) {
            assertEquals(emptyList(), rulesBroken(":app", artifact(configuration, sdk)), configuration)
        }
        for (configuration in listOf("implementation", "api", "githubImplementation", "releaseImplementation", "debugImplementation")) {
            assertEquals(listOf(Rule.STORE_SDK_FLAVOR_ONLY), rulesBroken(":app", artifact(configuration, sdk)), configuration)
        }
        for (module in listOf(":core:domain", ":data:settings", ":feature:channels", ":core:ui")) {
            assertEquals(
                listOf(Rule.STORE_SDK_FLAVOR_ONLY),
                rulesBroken(module, artifact("amazonImplementation", sdk)),
                module,
            )
        }
    }

    @Test
    fun noModuleDeclaresPlayServicesOrPlayBilling() {
        for (coordinates in listOf(
            "com.google.android.gms:play-services-base",
            "com.android.billingclient:billing-ktx",
            "com.android.vending:billing",
        )) {
            for (configuration in listOf("implementation", "amazonImplementation", "githubImplementation")) {
                assertEquals(
                    listOf(Rule.STORE_SDK_FLAVOR_ONLY),
                    rulesBroken(":app", artifact(configuration, coordinates)),
                    "$coordinates $configuration",
                )
            }
        }
    }

    @Test
    fun dataJellyfinMayDeclareTheSdkAndOkHttp() {
        assertEquals(
            emptyList(),
            rulesBroken(
                ":data:jellyfin",
                artifact("implementation", "org.jellyfin.sdk:jellyfin-core"),
                artifact("implementation", "org.jellyfin.sdk:jellyfin-api-okhttp"),
                artifact("implementation", "com.squareup.okhttp3:okhttp"),
            ),
        )
    }

    @Test
    fun dataJellyfinTestConfigurationsMayDeclareOkHttpHelpers() {
        assertEquals(
            emptyList(),
            rulesBroken(
                ":data:jellyfin",
                artifact("testImplementation", "com.squareup.okhttp3:mockwebserver3"),
                artifact("testImplementation", "com.squareup.okhttp3:okhttp-tls"),
            ),
        )
    }

    @Test
    fun appMayDeclareOkHttp() {
        assertEquals(emptyList(), rulesBroken(":app", artifact("implementation", "com.squareup.okhttp3:okhttp")))
    }

    // Room and WorkManager belong to data:library (F0.6, T20). core:* stays portable.

    @Test
    fun coreModuleMayNotDeclareRoom() {
        assertEquals(
            listOf(Rule.NO_ROOM_OR_WORK_IN_CORE),
            rulesBroken(":core:domain", artifact("implementation", "androidx.room:room-runtime")),
        )
        assertEquals(
            listOf(Rule.NO_ROOM_OR_WORK_IN_CORE),
            rulesBroken(":core:model", artifact("commonMainImplementation", "androidx.room:room-common")),
        )
        assertEquals(
            listOf(Rule.NO_ROOM_OR_WORK_IN_CORE),
            rulesBroken(":core:engine", artifact("ksp", "androidx.room:room-compiler")),
        )
    }

    @Test
    fun coreModuleMayNotDeclareRoom3() {
        assertEquals(
            listOf(Rule.NO_ROOM_OR_WORK_IN_CORE),
            rulesBroken(":core:scheduler", artifact("implementation", "androidx.room3:room3-runtime")),
        )
    }

    @Test
    fun coreModuleMayNotDeclareWorkManager() {
        assertEquals(
            listOf(Rule.NO_ROOM_OR_WORK_IN_CORE),
            rulesBroken(":core:domain", artifact("implementation", "androidx.work:work-runtime")),
        )
        assertEquals(
            listOf(Rule.NO_ROOM_OR_WORK_IN_CORE),
            rulesBroken(":core:ui", artifact("implementation", "androidx.work:work-runtime-ktx")),
        )
    }

    @Test
    fun coreModuleTestsMayNotDeclareRoomEither() {
        assertEquals(
            listOf(Rule.NO_ROOM_OR_WORK_IN_CORE),
            rulesBroken(":core:rules", artifact("jvmTestImplementation", "androidx.room:room-testing")),
        )
    }

    @Test
    fun dataLibraryMayDeclareRoomAndWorkManager() {
        assertEquals(
            emptyList(),
            rulesBroken(
                ":data:library",
                artifact("implementation", "androidx.room:room-runtime"),
                artifact("ksp", "androidx.room:room-compiler"),
                artifact("implementation", "androidx.work:work-runtime"),
                project("implementation", ":core:domain"),
                project("implementation", ":core:model"),
            ),
        )
    }

    // The allowlist.

    @Test
    fun playbackMayUseTheModelAndTheDomainPorts() {
        assertEquals(
            emptyList(),
            rulesBroken(
                ":core:playback",
                project("implementation", ":core:model"),
                project("implementation", ":core:domain"),
                artifact("implementation", "com.squareup.okhttp3:okhttp"),
            ),
        )
    }

    @Test
    fun playbackMayNotReachTheAdapterOrTheRulesLayers() {
        for (target in listOf(":data:jellyfin", ":core:engine", ":core:scheduler", ":core:ui")) {
            assertEquals(
                listOf(Rule.NOT_ALLOWLISTED),
                rulesBroken(":core:playback", project("implementation", target)),
                target,
            )
        }
    }

    @Test
    fun allowedEdgesPass() {
        assertEquals(
            emptyList(),
            rulesBroken(
                ":core:domain",
                project("implementation", ":core:engine"),
                project("implementation", ":core:scheduler"),
                project("implementation", ":core:model"),
                artifact("implementation", "javax.inject:javax.inject"),
            ),
        )
        assertEquals(emptyList(), rulesBroken(":data:settings", project("implementation", ":core:rules")))
        assertEquals(emptyList(), rulesBroken(":feature:live", project("implementation", ":core:ui")))
        assertEquals(emptyList(), rulesBroken(":core:ui", artifact("implementation", "androidx.tv:tv-material")))
    }

    @Test
    fun appMayDependOnAnyModule() {
        assertEquals(
            emptyList(),
            rulesBroken(
                ":app",
                project("implementation", ":data:jellyfin"),
                project("implementation", ":core:scheduler"),
                project("implementation", ":feature:live"),
            ),
        )
    }

    @Test
    fun testsMayUseCoreDomainTestFixtures() {
        assertEquals(
            emptyList(),
            rulesBroken(":data:jellyfin", project("testImplementation", ":core:domain", testFixtures = true)),
        )
    }

    @Test
    fun coreDomainTestFixturesMayNotBeUsedOutsideTests() {
        for (configuration in listOf("implementation", "api", "testFixturesImplementation")) {
            assertEquals(
                listOf(Rule.TESTFIXTURES_IN_TESTS_ONLY),
                rulesBroken(":data:jellyfin", project(configuration, ":core:domain", testFixtures = true)),
                configuration,
            )
        }
        assertEquals(
            listOf(Rule.TESTFIXTURES_IN_TESTS_ONLY),
            rulesBroken(":app", project("implementation", ":core:domain", testFixtures = true)),
        )
    }

    @Test
    fun anEdgeNotOnTheAllowlistFails() {
        assertEquals(
            listOf(Rule.NOT_ALLOWLISTED),
            rulesBroken(":data:jellyfin", project("implementation", ":core:engine")),
        )
    }

    @Test
    fun testConfigurationsGetNoExtraProjectEdges() {
        assertEquals(
            listOf(Rule.NOT_ALLOWLISTED),
            rulesBroken(":core:model", project("commonTestImplementation", ":core:rules")),
        )
    }

    @Test
    fun aModuleMissingFromModulesMdFails() {
        assertEquals(listOf(Rule.UNKNOWN_MODULE), rulesBroken(":core:common"))
        assertEquals(
            listOf(Rule.UNKNOWN_MODULE),
            rulesBroken(":core:domain", project("implementation", ":data:xmltv")),
        )
    }

    // Reporting.

    @Test
    fun aViolationNamesTheModuleTheDependencyAndTheRule() {
        val message =
            ArchitectureRules
                .violations(":core:scheduler", listOf(project("commonMainImplementation", ":core:engine")))
                .single()
                .message
        assertTrue(":core:scheduler" in message, message)
        assertTrue(":core:engine" in message, message)
        assertTrue("commonMainImplementation" in message, message)
        assertTrue(Rule.SCHEDULER_INDEPENDENCE.id in message, message)
    }

    @Test
    fun anExceptionMustNameTheModuleAndDependencyExactly() {
        val edge = artifact("implementation", "androidx.annotation:annotation")
        val exception =
            ArchitectureException(":core:domain", "androidx.annotation:annotation", "reason: test only")
        assertEquals(emptyList(), ArchitectureRules.violations(":core:domain", listOf(edge), listOf(exception)))
        assertEquals(1, ArchitectureRules.violations(":data:jellyfin", listOf(edge), listOf(exception)).size)
    }

    @Test
    fun theProjectHasNoExceptions() {
        assertEquals(emptyList(), ArchitectureRules.EXCEPTIONS)
    }
}
