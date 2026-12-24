// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipFile

/**
 * The release check for #1504: no Plex adapter class may be defined in the dex of a variant that ships (Emby ships
 * since #1580, so only Plex is checked). The flag (`PlexFlagPolicy`) keeps the adapter unreferenced and R8 drops it;
 * this reads the result, so a keep rule or a stray reference that holds a class shows up as a failed build instead of
 * a shipped adapter.
 *
 * Why a small reader and not a library (ADR-0036): AGP exposes no public dex reader, the dex tools (`d8`, `dexdump`) are not on
 * build-logic's classpath, and all this needs is the class_defs table of the app's own build output. It reads names, so
 * it relies on the release build keeping them (`-dontobfuscate`, guarded by `R8ConfigRules`); a truncated file is an
 * `IllegalArgumentException`, never a pass. Look at a library again if AGP ever exposes a dex reader.
 */
object PlexDexScan {
    private const val ADAPTER_PACKAGE = "tv.stationbreak.data.plex."
    private const val ADAPTER_FACTORY = "tv.stationbreak.app.di.PlexServerFactory"

    /** A packaged APK's dex entries, at the top of the zip. */
    val APK_DEX = Regex("classes\\d*\\.dex")

    /** An App Bundle's dex entries: the base module's (`base/dex/classes.dex`, `classes2.dex`, ...). */
    val BUNDLE_DEX = Regex("base/dex/classes\\d*\\.dex")

    private const val APP_CLASS = "tv.stationbreak.app.MainActivity"

    /** True for a class that must not ship: anything in the Plex module's package, or the app's factory for it. */
    fun isPlexClass(name: String): Boolean = name.startsWith(ADAPTER_PACKAGE) || name == ADAPTER_FACTORY

    /** The Plex adapter classes among [classNames], in order. */
    fun offenders(classNames: Iterable<String>): List<String> = classNames.filter(::isPlexClass)

    /** The classes defined by every entry of [zip] whose name matches [dexEntry] ([APK_DEX] or [BUNDLE_DEX]). */
    fun definedClasses(
        zip: ZipFile,
        dexEntry: Regex,
    ): List<String> =
        zip
            .entries()
            .asSequence()
            .filter { dexEntry.matches(it.name) }
            .flatMap { entry -> definedClasses(zip.getInputStream(entry).use { it.readBytes() }) }
            .toList()

    /**
     * Why a shipped build fails the check, or null when it passes. A scan that read nothing must not pass: the app's own
     * classes have to be among the [defined] ones.
     */
    fun failure(defined: List<String>): String? {
        if (APP_CLASS !in defined) return "no app class found in the dex: the scan read nothing"
        val found = offenders(defined).distinct().sorted()
        return if (found.isEmpty()) null else "The Plex adapter is in the shipped dex (#1504): ${found.joinToString()}"
    }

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
