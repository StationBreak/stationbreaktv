// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore

plugins {
    id("stationbreak.jvm-lib")
    // The Emby adapter's licenses are checked from the first PR, as for every shipped JVM module.
    id("stationbreak.licensee")
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:model"))
    // The pinned client and the shared transport (the TLS trust package); no Jellyfin SDK, no other adapter.
    implementation(project(":data:net"))

    // The media client hands out an OkHttp Call.Factory: this module and data:jellyfin, data:net may declare it.
    implementation(libs.okhttp)

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
}
