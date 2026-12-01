// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore

plugins {
    id("stationbreak.jvm-lib")
    // The OkHttp and SDK licenses are checked from the first PR, as for every shipped JVM module.
    id("stationbreak.licensee")
}

dependencies {
    implementation(project(":core:model"))

    // The pinned client is an OkHttpClient: this module and data:jellyfin are the only ones that may declare it.
    implementation(libs.okhttp)

    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.okhttp.tls)
}
