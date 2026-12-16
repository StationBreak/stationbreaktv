// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore

plugins {
    id("stationbreak.jvm-lib")
    // The Plex adapter's licenses are checked from the first PR, as for every shipped JVM module.
    id("stationbreak.licensee")
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:model"))
    // The pinned client and the shared transport (the TLS trust package); no Jellyfin SDK, no other adapter.
    implementation(project(":data:net"))

    // The media client hands out an OkHttp Call.Factory: the adapters and data:net may declare it.
    implementation(libs.okhttp)
    implementation(libs.kotlinx.coroutines.core)
    // The PIN and item answers are decoded here (kotlinx.serialization).
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
}
