// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore

plugins {
    id("stationbreak.jvm-lib")
    // The `@BaseHttpClient` qualifier: the javax.inject annotations only, `app` does the wiring.
    id("stationbreak.jvm-inject")
    // The OkHttp and SDK licenses are checked from the first PR, as for every shipped JVM module.
    id("stationbreak.licensee")
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:model"))

    // The pinned client is an OkHttpClient: the adapters (data:jellyfin, data:emby) and this module are the only ones that may declare it.
    implementation(libs.okhttp)

    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.okhttp.tls)
}
