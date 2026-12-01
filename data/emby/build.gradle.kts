// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore

plugins {
    id("stationbreak.jvm-lib")
    // The Emby adapter's licenses are checked from the first PR, as for every shipped JVM module.
    id("stationbreak.licensee")
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:model"))
    // The pinned client and the shared transport (the TLS trust package); no Jellyfin SDK, no other adapter.
    implementation(project(":data:net"))

    // The media client hands out an OkHttp Call.Factory: this module and data:jellyfin, data:net may declare it.
    implementation(libs.okhttp)
    implementation(libs.kotlinx.coroutines.core)
    // The probe and the sign-in answer are decoded here (kotlinx.serialization; only the password body is by hand).
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
}
