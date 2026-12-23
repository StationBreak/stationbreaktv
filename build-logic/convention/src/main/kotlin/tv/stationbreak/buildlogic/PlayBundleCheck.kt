// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic

/**
 * What the Google Play App Bundle must satisfy (#1457, #1649): the entries and SDK levels `verifyPlayReleaseBundle` checks
 * after `:app:bundlePlayRelease`. The SDK levels are the play release variant's own (AGP's Variant API), the same values
 * AGP writes into the bundle's manifest; reading the bundle's protobuf manifest would need a library that is not in
 * the dependency verification file yet.
 */
object PlayBundleCheck {
    const val MIN_SDK = 25
    const val MIN_TARGET_SDK = 34

    /** One message per problem; empty when the bundle passes. [entries] are the bundle zip's entry names. */
    fun violations(
        entries: List<String>,
        minSdk: Int,
        targetSdk: Int,
    ): List<String> {
        val found = mutableListOf<String>()
        if (minSdk != MIN_SDK) found += "minSdk must be $MIN_SDK, not $minSdk"
        if (targetSdk < MIN_TARGET_SDK) found += "targetSdk must be $MIN_TARGET_SDK or higher (Play, new Android TV apps), not $targetSdk"
        if ("base/manifest/AndroidManifest.xml" !in entries) found += "the scan read no bundle: no base manifest"
        val native = entries.filter { it.endsWith(".so") }
        if (native.isNotEmpty()) found += "the bundle holds native libraries (check 64-bit and 16 KB alignment): $native"
        return found
    }
}
