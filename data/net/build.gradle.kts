// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore

plugins {
    id("stationbreak.jvm-lib")
    // The `@BaseHttpClient` qualifier: the javax.inject annotations only, `app` does the wiring.
    id("stationbreak.jvm-inject")
    // The OkHttp and SDK licenses are checked from the first PR, as for every shipped JVM module.
    id("stationbreak.licensee")
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:model"))

    // The pinned client is an OkHttpClient, so OkHttp is in this module's API. It stays `implementation` on purpose:
    // only the allowlisted modules may declare OkHttp, so each adapter (data:jellyfin, data:emby) declares it itself,
    // and a new adapter module needs adding to OKHTTP_MODULES in ArchitectureRules.
    implementation(libs.okhttp)
    // The shared probe's `await` and dispatcher.
    implementation(libs.kotlinx.coroutines.core)
    // The playback answer both adapters decode ([PlaybackWire]).
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.okhttp.tls)
}
