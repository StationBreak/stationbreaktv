// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic

import com.android.aapt.Resources
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipFile

/**
 * What the Google Play App Bundle must satisfy (#1457, #1649): the entries and SDK levels `verifyPlayReleaseBundle` checks
 * after `:app:bundlePlayRelease`. The SDK levels are read from the bundle's own manifest (`base/manifest/AndroidManifest.xml`,
 * aapt2's protobuf XML), the same levels `bundletool dump manifest` shows.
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

    /** The (minSdkVersion, targetSdkVersion) in a bundle's protobuf manifest; either is null when the manifest has none. */
    fun sdkLevels(manifest: ByteArray): Pair<Int?, Int?> {
        val root = Resources.XmlNode.parseFrom(manifest).element
        val usesSdk = root.childList.map { it.element }.firstOrNull { it.name == "uses-sdk" } ?: return null to null

        fun level(name: String): Int? =
            usesSdk.attributeList.firstOrNull { it.name == name }?.let {
                if (it.hasCompiledItem() && it.compiledItem.hasPrim()) it.compiledItem.prim.intDecimalValue else it.value.toIntOrNull()
            }
        return level("minSdkVersion") to level("targetSdkVersion")
    }

    /**
     * One message per problem; empty when the bundle passes. [entries] are the bundle zip's entry names, [minSdk] and
     * [targetSdk] the levels in its manifest ([sdkLevels]).
     */
    fun violations(
        entries: List<String>,
        minSdk: Int?,
        targetSdk: Int?,
    ): List<String> {
        val found = mutableListOf<String>()
        if (minSdk != MIN_SDK) found += "the manifest's minSdkVersion must be $MIN_SDK, not $minSdk"
        if (targetSdk == null || targetSdk < MIN_TARGET_SDK) {
            found += "the manifest's targetSdkVersion must be $MIN_TARGET_SDK or higher (Play, new Android TV apps), not $targetSdk"
        }
        if ("base/manifest/AndroidManifest.xml" !in entries) found += "the scan read no bundle: no base manifest"
        val libraries = nativeLibraries(entries)
        found +=
            libraries
                .filter { (abi, name) -> twin64[abi]?.let { (it to name) !in libraries } == true }
                .map { (abi, name) -> "$name is in $abi but not in ${twin64.getValue(abi)}: a 32-bit library needs its 64-bit twin" }
        return found
    }

    /**
     * Every problem in the bundle zip at [bundle], empty when it passes: [violations] on its entries and the levels in
     * its own manifest, plus the 16 KB alignment of each `.so` ([minLoadAlignment]). `verifyPlayReleaseBundle` runs this.
     */
    fun verifyBundle(bundle: File): List<String> =
        ZipFile(bundle).use { zip ->
            val entries = zip.stream().map { it.name }.toList()
            val manifest = zip.getEntry("base/manifest/AndroidManifest.xml")
            val (minSdk, targetSdk) =
                if (manifest == null) null to null else sdkLevels(zip.getInputStream(manifest).use { it.readBytes() })
            val found = violations(entries, minSdk, targetSdk).toMutableList()
            entries.filter { it.endsWith(".so") }.forEach { name ->
                val alignment = minLoadAlignment(zip.getInputStream(zip.getEntry(name)).use { it.readBytes() })
                if (alignment == null || alignment < PAGE_SIZE_16K) found += "$name is not 16 KB page-size aligned ($alignment)"
            }
            found
        }

    /** The (ABI, file name) pairs of the bundle's native libraries. */
    fun nativeLibraries(entries: List<String>): Set<Pair<String, String>> =
        entries.mapNotNull { nativeLibrary.matchEntire(it)?.destructured?.let { (abi, name) -> abi to name } }.toSet()

    /**
     * The smallest alignment of an ELF file's loadable segments, or null if [elf] is not a little-endian ELF or is
     * truncated. A library is 16 KB page-size compatible when this is at least [PAGE_SIZE_16K].
     */
    fun minLoadAlignment(elf: ByteArray): Long? =
        try {
            readMinLoadAlignment(elf)
        } catch (_: IndexOutOfBoundsException) {
            null
        }

    private fun readMinLoadAlignment(elf: ByteArray): Long? {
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
