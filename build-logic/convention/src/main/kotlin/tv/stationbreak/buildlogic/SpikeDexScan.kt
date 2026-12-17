// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * The release check for #1344 (Emby) and #1504 (Plex): no spike adapter class may be defined in the dex of a variant
 * that ships. The flag
 * (`SpikeFlagPolicy`) keeps the adapter unreferenced and R8 drops it; this reads the result, so a keep rule or a stray
 * reference that holds a class shows up as a failed build instead of a shipped adapter.
 *
 * Why a small reader and not a library (ADR-0036): AGP exposes no public dex reader, the dex tools (`d8`, `dexdump`) are not on
 * build-logic's classpath, and all this needs is the class_defs table of the app's own build output. It reads names, so
 * it relies on the release build keeping them (`-dontobfuscate`, guarded by `R8ConfigRules`); a truncated file is an
 * `IllegalArgumentException`, never a pass. Look at a library again if AGP ever exposes a dex reader.
 */
object SpikeDexScan {
    private val ADAPTER_PACKAGES = listOf("tv.stationbreak.data.emby.", "tv.stationbreak.data.plex.")
    private val ADAPTER_CLASSES = setOf("tv.stationbreak.app.di.EmbyServerFactory", "tv.stationbreak.app.di.PlexServerFactory")

    /** True for a class that must not ship: anything in a spike adapter module's package, or the app's factory for it. */
    fun isSpikeClass(name: String): Boolean = ADAPTER_PACKAGES.any(name::startsWith) || name in ADAPTER_CLASSES

    /** The spike adapter classes among [classNames], in order. */
    fun offenders(classNames: Iterable<String>): List<String> = classNames.filter(::isSpikeClass)

    /**
     * The names (`a.b.C`) of the classes a dex file defines, from its class_defs table. Types a class only refers to are
     * not listed: a reference alone does not put the class in the app.
     */
    fun definedClasses(dex: ByteArray): List<String> =
        try {
            readDefinedClasses(dex)
        } catch (e: IndexOutOfBoundsException) {
            throw IllegalArgumentException("truncated or malformed dex", e)
        }

    private fun readDefinedClasses(dex: ByteArray): List<String> {
        val buf = ByteBuffer.wrap(dex).order(ByteOrder.LITTLE_ENDIAN)
        require(dex.size >= HEADER && String(dex, 0, 3, Charsets.US_ASCII) == "dex") { "not a dex file" }
        val stringIds = buf.getInt(STRING_IDS_OFF)
        val typeIds = buf.getInt(TYPE_IDS_OFF)
        val classDefsSize = buf.getInt(CLASS_DEFS_SIZE)
        require(classDefsSize >= 0) { "malformed dex" }
        val classDefs = buf.getInt(CLASS_DEFS_OFF)
        return (0 until classDefsSize).map { i ->
            val typeIdx = buf.getInt(classDefs + i * CLASS_DEF_BYTES)
            val stringIdx = buf.getInt(typeIds + typeIdx * 4)
            descriptorToName(readString(buf, buf.getInt(stringIds + stringIdx * 4)))
        }
    }

    private fun descriptorToName(descriptor: String): String = descriptor.removePrefix("L").removeSuffix(";").replace('/', '.')

    // string_data_item: a ULEB128 length in UTF-16 units, then the MUTF-8 bytes up to a zero. Class descriptors are ASCII
    // in practice; a non-ASCII byte is kept as it is, which never matches the adapter prefixes.
    private fun readString(
        buf: ByteBuffer,
        start: Int,
    ): String {
        var p = start
        while (buf.get(p).toInt() and 0x80 != 0) p++
        p++
        val out = StringBuilder()
        while (buf.get(p).toInt() != 0) out.append((buf.get(p++).toInt() and 0xFF).toChar())
        return out.toString()
    }

    private const val HEADER = 0x70
    private const val STRING_IDS_OFF = 0x3C
    private const val TYPE_IDS_OFF = 0x44
    private const val CLASS_DEFS_SIZE = 0x60
    private const val CLASS_DEFS_OFF = 0x64
    private const val CLASS_DEF_BYTES = 32
}
