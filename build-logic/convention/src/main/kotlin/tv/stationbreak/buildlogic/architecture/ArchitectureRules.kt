// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic.architecture

import java.io.Serializable

/** What a module's build file declares it depends on. */
sealed interface Dependency : Serializable {
    /** What an [ArchitectureException] names: the project path or `group:name`. */
    val key: String

    /** A project in this build, by path (`:core:model`). */
    data class OnProject(
        val path: String,
        val testFixtures: Boolean = false,
    ) : Dependency {
        override val key get() = path

        override fun toString() = if (testFixtures) "testFixtures($path)" else path
    }

    /** An external artifact (`androidx.core:core`). */
    data class OnArtifact(
        val group: String,
        val name: String,
    ) : Dependency {
        override val key get() = "$group:$name"

        override fun toString() = key
    }
}

/** One dependency as declared in one configuration of the module. */
data class DeclaredEdge(
    val configuration: String,
    val dependency: Dependency,
) : Serializable

/** A broken rule. [edge] is null when the module itself is the problem (it isn't in MODULES.md). */
data class Violation(
    val module: String,
    val edge: DeclaredEdge?,
    val rule: Rule,
) {
    val message: String
        get() =
            if (edge == null) {
                "$module breaks [${rule.id}]: ${rule.description}"
            } else {
                "$module -> ${edge.dependency} (${edge.configuration}) breaks [${rule.id}]: ${rule.description}"
            }
}

enum class Rule(
    val id: String,
    val description: String,
) {
    NO_ANDROID_IN_PURE_MODULES(
        "no-android-in-pure-modules",
        "a [KMP] or [JVM] module may not depend on an androidx.*, org.jetbrains.androidx.*, com.android.* or " +
            "com.google.android.* artifact, on hilt-android, or on an Android module",
    ),
    FEATURE_ISOLATION("feature-isolation", "feature:* may not depend on data:* or on another feature:*"),
    SCHEDULER_INDEPENDENCE("scheduler-independence", "core:scheduler may not depend on core:engine or core:rules"),
    TESTING_IN_TESTS_ONLY(
        "testing-in-tests-only",
        "core:testing may be used only in test configurations (not main, not testFixtures)",
    ),
    TESTFIXTURES_IN_TESTS_ONLY(
        "testfixtures-in-tests-only",
        "testFixtures (core:domain's port fakes) may be used only in test configurations " +
            "(not main, not testFixtures)",
    ),
    SDK_CONFINED(
        "sdk-confined",
        "only data:jellyfin (and app's instrumented tests) may declare the Jellyfin SDK (org.jellyfin.sdk:*), so no " +
            "SDK type reaches another module (ADR-0005)",
    ),
    OKHTTP_CONFINED(
        "okhttp-confined",
        "a [KMP] or [JVM] module other than data:jellyfin, data:emby, data:plex and data:net may not declare OkHttp " +
            "(com.squareup.okhttp3:*), so no OkHttp type reaches a port signature (ADR-0005)",
    ),
    NO_ROOM_OR_WORK_IN_CORE(
        "no-room-or-work-in-core",
        "no core:* module may declare Room (androidx.room*) or WorkManager (androidx.work*), in any configuration: " +
            "they are Android-only, and the cache and its worker belong to data:library (F0.6)",
    ),
    NO_HTTP_LOGGING(
        "no-http-logging",
        "no module may declare com.squareup.okhttp3:logging-interceptor, in any configuration: its " +
            "HttpLoggingInterceptor prints URLs, headers and tokens (F0.3 R18)",
    ),
    NO_PLAYER_ENGINE_IN_FEATURES(
        "no-player-engine-in-features",
        "a feature:* module may not declare Media3's player engine (media3-exoplayer*, media3-datasource*): it gets its " +
            "player from VideoPlayerFactory, which core:playback owns (ADR-0016). media3-common and media3-ui are " +
            "allowed, for the types a screen draws (captions)",
    ),
    BENCHMARK_FOR_PROFILE_ONLY(
        "benchmark-for-profile-only",
        "benchmark (the Baseline Profile generator, #416) may be named only by app's baselineProfile configuration: " +
            "nothing that ships depends on it",
    ),
    SECURITY_TEST_FOR_KEEP_RULES_ONLY(
        "security-test-for-keep-rules-only",
        "security-minified-test-hilt and security-minified-test-trust (#436) may be named only by app's " +
            "securityTestClasses configuration: nothing that ships depends on them",
    ),
    STORE_SDK_FLAVOR_ONLY(
        "store-sdk-flavor-only",
        "the Amazon Appstore SDK (com.amazon.device:*) may be declared only by app, in an amazon configuration " +
            "(amazonImplementation, ...): the github and play flavors and the shared code carry no proprietary SDK (A-REL-1). " +
            "Google Play Services and Play Billing (com.google.android.gms, com.android.billingclient) are declared " +
            "nowhere until the play flavor's billing (#1458, R-PLAT-3)",
    ),
    NOT_ALLOWLISTED("not-allowlisted", "this edge isn't in MODULES.md's \"Dependency graph (allowed edges)\""),
    UNKNOWN_MODULE("unknown-module", "the module isn't in MODULES.md; add it there and to ArchitectureRules first"),
}

/** A named, reasoned exception to the rules for one module and one dependency (`:core:x` or `group:name`). */
data class ArchitectureException(
    val module: String,
    val dependency: String,
    val reason: String,
)

/**
 * MODULES.md's dependency rules as an allowlist keyed by module kind. A module's kind and platform come from its
 * path (this table), never from inspecting another project, so the check stays isolated-projects safe.
 */
object ArchitectureRules {
    /** Every exception needs a reason. Empty on day one. */
    val EXCEPTIONS: List<ArchitectureException> = emptyList()

    private enum class Platform { ANDROID, PURE }

    /** A module's platform and the modules it may depend on; [allowed] null means any (`app`). */
    private class ModuleSpec(
        val platform: Platform,
        val allowed: Set<String>?,
    )

    private const val APP = ":app"
    private const val BENCHMARK = ":benchmark"
    private const val SECURITY_TEST = ":security-minified-test-hilt"
    private const val SECURITY_TEST_TRUST = ":security-minified-test-trust"
    private val SECURITY_TESTS = setOf(SECURITY_TEST, SECURITY_TEST_TRUST)

    // The dependency-scope configuration in app that names the security test modules (declareSecurityTestClasses);
    // `securityTestClassesPath` is the resolvable one that reads it.
    const val SECURITY_TEST_CLASSES = "securityTestClasses"
    private const val FEATURE_PREFIX = ":feature:"
    private const val DATA_PREFIX = ":data:"

    // MODULES.md's module tree with its "Dependency graph (allowed edges)" and "Also allowed". [KMP] and [JVM] are
    // both PURE here. Any module's tests may also use core:testing and core:domain's testFixtures; those are handled
    // in [checkProjectEdge].
    private val MODULES =
        mapOf(
            APP to ModuleSpec(Platform.ANDROID, null),
            // A test module that drives the app on a device; it depends on no other project module (it targets :app
            // through targetProjectPath, which is not a dependency edge).
            BENCHMARK to ModuleSpec(Platform.ANDROID, emptySet()),
            // A test module: its whole source is the security tests that run against the minified app (#436). Its
            // Hilt test component is the app's graph, so it names the modules that graph needs (data:net too: the app binds
            // its `@BaseHttpClient` source and `AdapterLog`); nothing depends on it but app's R8 wiring.
            // The two trust tests need no Hilt runner, so they have a module without Hilt: the small end of the graph.
            SECURITY_TEST_TRUST to ModuleSpec(Platform.ANDROID, setOf(":core:model", ":core:domain", ":data:jellyfin", ":data:net")),
            SECURITY_TEST to
                ModuleSpec(
                    Platform.ANDROID,
                    setOf(
                        ":core:model",
                        ":core:domain",
                        ":core:playback",
                        ":core:ui",
                        ":data:jellyfin",
                        ":data:net",
                        ":data:settings",
                        ":data:library",
                        ":feature:live",
                        ":feature:guide",
                        ":feature:channels",
                        ":feature:ondemand",
                        ":feature:onboarding",
                        ":feature:settings",
                    ),
                ),
            ":core:model" to ModuleSpec(Platform.PURE, emptySet()),
            ":core:rules" to ModuleSpec(Platform.PURE, setOf(":core:model")),
            ":core:engine" to ModuleSpec(Platform.PURE, setOf(":core:rules", ":core:model")),
            ":core:scheduler" to ModuleSpec(Platform.PURE, setOf(":core:model")),
            ":core:testing" to ModuleSpec(Platform.PURE, setOf(":core:model", ":core:rules")),
            ":core:domain" to ModuleSpec(Platform.PURE, setOf(":core:engine", ":core:scheduler", ":core:model")),
            ":core:ui" to ModuleSpec(Platform.ANDROID, setOf(":core:model")),
            ":core:playback" to ModuleSpec(Platform.ANDROID, setOf(":core:model", ":core:domain")),
            ":data:net" to ModuleSpec(Platform.PURE, setOf(":core:domain", ":core:model")),
            ":data:jellyfin" to ModuleSpec(Platform.PURE, setOf(":core:domain", ":core:model", ":data:net")),
            ":data:emby" to ModuleSpec(Platform.PURE, setOf(":core:domain", ":core:model", ":data:net")),
            ":data:plex" to ModuleSpec(Platform.PURE, setOf(":core:domain", ":core:model", ":data:net")),
            ":data:library" to ModuleSpec(Platform.ANDROID, setOf(":core:domain", ":core:model")),
            ":data:settings" to ModuleSpec(Platform.ANDROID, setOf(":core:domain", ":core:model", ":core:rules")),
        )

    // Edges that only a module's tests may have, beyond its allowlist: data:library's edit-cutoff property test builds
    // days with the real scheduler (spec 09 task 2.11). Its main code reaches the scheduler only through core:domain.
    // core:engine's audit tests (the lineup gate, #1035) cut pools by the epoch with the scheduler's own function.
    private val TEST_ONLY_EDGES = mapOf(":data:library" to setOf(":core:scheduler"), ":core:engine" to setOf(":core:scheduler"))

    // Every feature:* module (all Android), matched by prefix.
    private val FEATURE =
        ModuleSpec(Platform.ANDROID, setOf(":core:domain", ":core:ui", ":core:playback", ":core:model"))

    // Feature modules with a narrower allowlist than [FEATURE]'s. feature:settings (spec 26) consumes core:domain's
    // ports and core:ui only: it plays nothing, so no core:playback.
    private val NARROWER_FEATURES =
        mapOf(":feature:settings" to ModuleSpec(Platform.ANDROID, setOf(":core:domain", ":core:ui", ":core:model")))

    private const val CORE_PREFIX = ":core:"
    private val ROOM_OR_WORK_GROUPS = listOf("androidx.room", "androidx.room3", "androidx.work")

    private const val DATA_JELLYFIN = ":data:jellyfin"

    // The only [KMP] or [JVM] modules that may declare OkHttp: the adapters and the shared TLS pinning (data:net).
    private val OKHTTP_MODULES = setOf(DATA_JELLYFIN, ":data:emby", ":data:plex", ":data:net")
    private const val SDK_GROUP = "org.jellyfin.sdk"
    private const val OKHTTP_GROUP = "com.squareup.okhttp3"
    private const val MEDIA3_GROUP = "androidx.media3"

    // media3-exoplayer, media3-exoplayer-hls and media3-datasource* (the OkHttp one too): the engine that plays.
    private val MEDIA3_ENGINES = listOf("media3-exoplayer", "media3-datasource")
    private const val OKHTTP_LOGGING = "com.squareup.okhttp3:logging-interceptor"

    private val SCHEDULER_FORBIDDEN = setOf(":core:engine", ":core:rules")

    private val ANDROID_GROUPS = listOf("androidx", "org.jetbrains.androidx", "com.android", "com.google.android")

    // Android-only artifacts in groups that are otherwise plain JVM.
    private val ANDROID_ARTIFACTS = setOf("com.google.dagger:hilt-android")

    // commonTest*, jvmTest*, linuxX64Test*, test*, androidTest* and their variant forms (testDebug…,
    // githubDebugAndroidTest…). testFixtures* is not a test configuration.
    private val TEST_CONFIGURATION = Regex("^test(?!Fixtures)|[a-z0-9]Test(?!Fixtures)(?=[A-Z]|$)")

    // `baselineProfile`, and its per-variant forms such as `githubReleaseBaselineProfile`.
    private fun isProfileConfiguration(name: String): Boolean = name == "baselineProfile" || name.endsWith("BaselineProfile")

    fun isTestConfiguration(name: String): Boolean = TEST_CONFIGURATION.containsMatchIn(name)

    // An exact match against the set, never a prefix: `:data:network` is a different module.
    internal fun mayDeclareOkHttp(module: String): Boolean = module in OKHTTP_MODULES

    // data:jellyfin, and app's instrumented tests, which use the SDK's own client to pin the SLF4J binding it needs
    // (ADR-0006). Nothing the APK ships may declare it.
    private fun mayDeclareSdk(
        module: String,
        configuration: String,
    ): Boolean = module == DATA_JELLYFIN || (module == APP && isTestConfiguration(configuration))

    fun violations(
        module: String,
        edges: List<DeclaredEdge>,
        exceptions: List<ArchitectureException> = EXCEPTIONS,
    ): List<Violation> {
        val spec = specOf(module) ?: return listOf(Violation(module, null, Rule.UNKNOWN_MODULE))
        return edges
            .filterNot { edge -> exceptions.any { it.module == module && it.dependency == edge.dependency.key } }
            .mapNotNull { edge -> check(module, spec, edge)?.let { Violation(module, edge, it) } }
    }

    private val AMAZON_SDK_GROUP = "com.amazon.device"
    private val PLAY_GROUPS = listOf("com.google.android.gms", "com.android.billingclient", "com.android.vending")

    // An amazon configuration: amazonImplementation, amazonReleaseImplementation, testAmazonDebugImplementation, ...
    private val AMAZON_CONFIGURATION = Regex("""^(test|androidTest)?[Aa]mazon.*""")

    private fun brokenStoreSdk(
        module: String,
        group: String,
        configuration: String,
    ): Boolean =
        when {
            group == AMAZON_SDK_GROUP || group.startsWith("$AMAZON_SDK_GROUP.") -> {
                module != APP || !AMAZON_CONFIGURATION.matches(configuration)
            }

            else -> {
                PLAY_GROUPS.any { group == it || group.startsWith("$it.") }
            }
        }

    private fun specOf(path: String): ModuleSpec? = if (isFeature(path)) NARROWER_FEATURES[path] ?: FEATURE else MODULES[path]

    private fun isFeature(path: String): Boolean = path.startsWith(FEATURE_PREFIX) && path.count { it == ':' } == 2

    private fun check(
        module: String,
        spec: ModuleSpec,
        edge: DeclaredEdge,
    ): Rule? =
        when (val dependency = edge.dependency) {
            is Dependency.OnArtifact -> {
                val android =
                    ANDROID_GROUPS.any { dependency.group == it || dependency.group.startsWith("$it.") } ||
                        dependency.key in ANDROID_ARTIFACTS
                when {
                    dependency.key == OKHTTP_LOGGING -> {
                        Rule.NO_HTTP_LOGGING
                    }

                    module.startsWith(CORE_PREFIX) && dependency.group in ROOM_OR_WORK_GROUPS -> {
                        Rule.NO_ROOM_OR_WORK_IN_CORE
                    }

                    spec.platform == Platform.PURE && android -> {
                        Rule.NO_ANDROID_IN_PURE_MODULES
                    }

                    isFeature(module) && dependency.group == MEDIA3_GROUP && MEDIA3_ENGINES.any { dependency.name.startsWith(it) } -> {
                        Rule.NO_PLAYER_ENGINE_IN_FEATURES
                    }

                    brokenStoreSdk(module, dependency.group, edge.configuration) -> {
                        Rule.STORE_SDK_FLAVOR_ONLY
                    }

                    dependency.group == SDK_GROUP && !mayDeclareSdk(module, edge.configuration) -> {
                        Rule.SDK_CONFINED
                    }

                    dependency.group == OKHTTP_GROUP && spec.platform == Platform.PURE && !mayDeclareOkHttp(module) -> {
                        Rule.OKHTTP_CONFINED
                    }

                    else -> {
                        null
                    }
                }
            }

            is Dependency.OnProject -> {
                checkProjectEdge(module, spec, dependency, edge.configuration)
            }
        }

    // The specific rules come first, so a violation names the rule MODULES.md states rather than "not-allowlisted".
    private fun checkProjectEdge(
        module: String,
        spec: ModuleSpec,
        dependency: Dependency.OnProject,
        configuration: String,
    ): Rule? {
        val target = dependency.path
        val targetSpec = specOf(target)
        // Every configuration of the security test module is a test one: all its source is tests (#436).
        val isTest = isTestConfiguration(configuration) || module in SECURITY_TESTS
        return when {
            targetSpec == null -> {
                Rule.UNKNOWN_MODULE
            }

            target == module -> {
                null
            }

            // AGP records a test module's targetProjectPath as a `testedApks` edge: the app it drives, not a dependency.
            (module == BENCHMARK || module in SECURITY_TESTS) && target == APP && configuration == "testedApks" -> {
                null
            }

            // The security tests compile against the app's classes (AGP's `compileOnly` edge to it): they reach its
            // internals, as app's own androidTest does (#436).
            // ... and read the app's R8 input classes, to fail if their APK carries a copy of one (#436).
            module in SECURITY_TESTS && target == APP && configuration in setOf("compileOnly", "securityTargetClasses") -> {
                null
            }

            target == BENCHMARK && !(module == APP && isProfileConfiguration(configuration)) -> {
                Rule.BENCHMARK_FOR_PROFILE_ONLY
            }

            // The app names the security test module only to read its classes for R8's keep rules (#436).
            target in SECURITY_TESTS && !(module == APP && configuration == SECURITY_TEST_CLASSES) -> {
                Rule.SECURITY_TEST_FOR_KEEP_RULES_ONLY
            }

            target == ":core:testing" -> {
                if (isTest) null else Rule.TESTING_IN_TESTS_ONLY
            }

            spec.platform == Platform.PURE && targetSpec.platform == Platform.ANDROID -> {
                Rule.NO_ANDROID_IN_PURE_MODULES
            }

            isFeature(module) && (target.startsWith(DATA_PREFIX) || target.startsWith(FEATURE_PREFIX)) -> {
                Rule.FEATURE_ISOLATION
            }

            module == ":core:scheduler" && target in SCHEDULER_FORBIDDEN -> {
                Rule.SCHEDULER_INDEPENDENCE
            }

            dependency.testFixtures && !isTest -> {
                Rule.TESTFIXTURES_IN_TESTS_ONLY
            }

            dependency.testFixtures && target == ":core:domain" -> {
                null
            }

            isTest && target in TEST_ONLY_EDGES[module].orEmpty() -> {
                null
            }

            spec.allowed == null || target in spec.allowed -> {
                null
            }

            else -> {
                Rule.NOT_ALLOWLISTED
            }
        }
    }
}
