// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * What the Google Play App Bundle must satisfy (#1457, #1649): the entries and SDK levels `verifyPlayReleaseBundle` checks
 * after `:app:bundlePlayRelease`. The SDK levels are the play release variant's own (AGP's Variant API), the same values
 * AGP writes into the bundle's manifest; reading the bundle's protobuf manifest would need a library that is not in
 * the dependency verification file yet.
 *
 * Native libraries are allowed (AndroidX ships a few) when every 32-bit ABI has its 64-bit twin and each library is 16 KB
 * page-size aligned, as Play requires (https://developer.android.com/guide/practices/page-sizes). The alignment is
 * read from the ELF program headers by [minLoadAlignment]: Android's own tools for it (`zipalign -P 16`, `readelf`)
 * are not in the Gradle build.
 */
object PlayBundleCheck {
    const val MIN_SDK = 25
    const val MIN_TARGET_SDK = 34
    const val PAGE_SIZE_16K = 16384L

    private val twin64 = mapOf("armeabi-v7a" to "arm64-v8a", "x86" to "x86_64")
    private val nativeLibrary = Regex("""^[^/]+/lib/([^/]+)/([^/]+\.so)$""")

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
        found +=
            nativeLibraries(entries)
                .filter { (abi, name) -> twin64[abi]?.let { (it to name) !in nativeLibraries(entries) } == true }
                .map { (abi, name) -> "$name is in $abi but not in ${twin64.getValue(abi)}: a 32-bit library needs its 64-bit twin" }
        return found
    }

    /** The (ABI, file name) pairs of the bundle's native libraries. */
    fun nativeLibraries(entries: List<String>): Set<Pair<String, String>> =
        entries.mapNotNull { nativeLibrary.matchEntire(it)?.destructured?.let { (abi, name) -> abi to name } }.toSet()

    /**
     * The smallest alignment of an ELF file's loadable segments, or null if [elf] is not a little-endian ELF. A library is
     * 16 KB page-size compatible when this is at least [PAGE_SIZE_16K].
     */
    fun minLoadAlignment(elf: ByteArray): Long? {
        if (elf.size < 64 || elf[0] != 0x7f.toByte() || elf[1] != 'E'.code.toByte() || elf[2] != 'L'.code.toByte() ||
            elf[3] != 'F'.code.toByte()
        ) {
            return null
        }
        if (elf[5].toInt() != 1) return null
        val buf = ByteBuffer.wrap(elf).order(ByteOrder.LITTLE_ENDIAN)
        val is64 = elf[4].toInt() == 2
        val phoff = if (is64) buf.getLong(0x20).toInt() else buf.getInt(0x1c)
        val phentsize = buf.getShort(if (is64) 0x36 else 0x2a).toInt()
        val phnum = buf.getShort(if (is64) 0x38 else 0x2c).toInt()
        val aligns =
            (0 until phnum).map { phoff + it * phentsize }.filter { buf.getInt(it) == PT_LOAD }.map {
                if (is64) buf.getLong(it + 0x30) else buf.getInt(it + 0x1c).toLong() and 0xffffffffL
            }
        return aligns.minOrNull()
    }

    private const val PT_LOAD = 1
}
