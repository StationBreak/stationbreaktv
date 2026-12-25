// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore

import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.api.tasks.testing.logging.TestLogEvent

plugins {
    id("stationbreak.jvm-lib")
    id("stationbreak.jvm-inject")
    // The SDK's licenses are checked from the first PR, not only once `app` depends on this module (F0.3, D5).
    id("stationbreak.licensee")
    // contractTest: the suite against real servers in Docker. `check` compiles it and never runs it (F0.3 D7).
    id("stationbreak.contract-test")
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:model"))
    // The pinned client and the pin registry the adapter is built on (the TLS trust package).
    implementation(project(":data:net"))

    implementation(libs.jellyfin.sdk.core)
    implementation(libs.jellyfin.sdk.api.okhttp)
    // The pins that match the SDK (see the catalog).
    implementation(libs.okhttp)
    implementation(libs.kotlinx.coroutines.core)
    // The probe decodes /System/Info/Public itself (see ServerProbe).
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.okhttp.tls)
    // The generated library the paging tests serve (F0.6). Test sources only (checkArchitecture).
    testImplementation(project(":core:testing"))
}

// Test only: the contract suite starts the server (and a subpath proxy) with Testcontainers.
dependencies {
    "contractTestImplementation"(libs.testcontainers)
}

// A failed contract case prints its message in the job log. The harness's messages carry a step name and a status code
// only (`harness step 'x' got HTTP 409`): no request, body or token (ADR-0009).
tasks.named<Test>("contractTest") {
    // The synthetic media script is copied into the server container from the repository, wherever Gradle runs from.
    systemProperty("stationbreak.repoDir", rootProject.projectDir.absolutePath)
    testLogging {
        events(TestLogEvent.FAILED)
        exceptionFormat = TestExceptionFormat.FULL
    }
    // The #351 probe's answers (format, codec and container names only) are the one thing printed besides failures.
    addTestOutputListener { _, event ->
        event.message
            .lineSequence()
            .filter { it.startsWith("FINDING: 351 ") }
            .forEach { logger.lifecycle(it) }
    }
}

// The lineup audit exporter's fixtures (tools/audit-export/fixtures): the answers its stage-one test decodes.
val auditExportFixtures = rootProject.layout.projectDirectory.dir("tools/audit-export/fixtures")

// The secret opt-in scan reads every module's sources and build files, so a change to any of them must rerun the tests
// instead of reusing a cached result.
val scannedSources =
    fileTree(rootProject.layout.projectDirectory) {
        include("**/src/**/*.kt", "**/*.gradle.kts", "**/*.gradle", "**/gradle.properties")
        exclude("**/build/**", "**/.gradle/**", "**/.claude/**")
    }

tasks.named<Test>("test") {
    inputs.files(scannedSources).withPropertyName("scannedSources").withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("auditExport.fixtures", auditExportFixtures.asFile.absolutePath)
    inputs.files(auditExportFixtures.asFileTree).withPropertyName("auditExportFixtures").withPathSensitivity(PathSensitivity.RELATIVE)
}
