// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore

plugins {
    id("stationbreak.android-lib")
    // Room's processor runs through KSP, not kapt: AGP 9's built-in Kotlin doesn't support kapt.
    alias(libs.plugins.ksp)
}

android {
    namespace = "tv.stationbreak.data.library"

    testOptions {
        // Room's JVM tests build a Context stand-in; the stubbed android.jar must answer instead of throwing.
        unitTests.isReturnDefaultValues = true
    }
}

// Room's MigrationTestHelper reads the exported schemas from the test APK's assets (spec 18). Test APK only.
androidComponents {
    onVariants { variant ->
        variant.deviceTests.values.forEach { it.sources.assets?.addStaticSourceDirectory("$projectDir/schemas") }
    }
}

ksp {
    // The schema is versioned and exported so a change shows in review (spec 06, Unit 2).
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:model"))
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    constraints {
        // Room's compiler brings Guava 33.2.1-jre to the processor classpath: GHSA-xxph-c9ww-hj94 (#1468).
        for (processors in listOf("ksp", "kspTest")) {
            add(processors, libs.guava.android) { because("GHSA-xxph-c9ww-hj94 is fixed in 33.7.2 (#1468)") }
        }
    }
    // The first-sync worker (spec 06 task 3.0). Never in core:* (checkArchitecture).
    implementation(libs.androidx.work.runtime)

    testImplementation(testFixtures(project(":core:domain")))
    // The generated library the cache tests write (F0.6). Test sources only (checkArchitecture).
    testImplementation(project(":core:testing"))
    // The edit-cutoff property test builds real days from the as-of read (spec 09 task 2.11). Test only (checkArchitecture).
    testImplementation(project(":core:scheduler"))
    testImplementation(libs.kotlinx.coroutines.test)
    // The audit exporter's fidelity test reads the fixture files as JSON (test only).
    testImplementation(libs.kotlinx.serialization.json)
    // The JVM build of the bundled SQLite driver: Room runs on the host in unit tests (test only, never in an APK).
    testImplementation(libs.androidx.sqlite.bundled.jvm)
    // One test class declares a second schema, to prove a different schema is dropped and rebuilt (CacheRebuildTest).
    kspTest(libs.androidx.room.compiler)

    androidTestImplementation(libs.kotlinx.coroutines.core)
    // The real WorkManager's test driver, for the stay-current work tests on the emulator (test only).
    androidTestImplementation(libs.androidx.work.testing)
    // The heap test on the emulator pages the generated library through the scripted server (test sources only).
    androidTestImplementation(testFixtures(project(":core:domain")))
    androidTestImplementation(project(":core:testing"))
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    // The migration test on the platform SQLite (spec 18): Room's MigrationTestHelper. Test only, never in an APK.
    androidTestImplementation(libs.androidx.room.testing)
}

// SchemaFile and CacheRebuildTest read the exported schema straight off disk, so Gradle must see it as an input.
tasks.withType<Test>().configureEach {
    inputs
        .dir("schemas")
        .withPropertyName("exportedSchemas")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}

// The lineup audit exporter's fixtures (tools/audit-export/fixtures): the rows and the snapshot its fidelity test compares.
val auditExportFixtures = rootProject.layout.projectDirectory.dir("tools/audit-export/fixtures")

tasks.withType<Test>().configureEach {
    systemProperty("auditExport.fixtures", auditExportFixtures.asFile.absolutePath)
    inputs.files(auditExportFixtures.asFileTree).withPropertyName("auditExportFixtures").withPathSensitivity(PathSensitivity.RELATIVE)
}
