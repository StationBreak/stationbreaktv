// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * The release check for #1344: no Emby adapter class may be defined in the dex of a variant that ships. The flag
 * (`EmbyFlagPolicy`) keeps the adapter unreferenced and R8 drops it; this reads the result, so a keep rule or a stray
 * reference that holds a class shows up as a failed build instead of a shipped adapter.
 */
object EmbyDexScan {
    private const val ADAPTER_PACKAGE = "tv.stationbreak.data.emby."
    private val ADAPTER_CLASSES = setOf("tv.stationbreak.app.di.EmbyServerFactory")

    /** True for a class that must not ship: anything in the adapter module's package, or the app's factory for it. */
    fun isEmbyClass(name: String): Boolean = name.startsWith(ADAPTER_PACKAGE) || name in ADAPTER_CLASSES

    /** The Emby classes among [classNames], in order. */
    fun offenders(classNames: Iterable<String>): List<String> = classNames.filter(::isEmbyClass)

    /**
     * The names (`a.b.C`) of the classes a dex file defines, from its class_defs table. Types a class only refers to are
     * not listed: a reference alone does not put the class in the app.
     */
    fun definedClasses(dex: ByteArray): List<String> {
        val buf = ByteBuffer.wrap(dex).order(ByteOrder.LITTLE_ENDIAN)
        require(dex.size >= HEADER && String(dex, 0, 3, Charsets.US_ASCII) == "dex") { "not a dex file" }
        val stringIds = buf.getInt(STRING_IDS_OFF)
        val typeIds = buf.getInt(TYPE_IDS_OFF)
        val classDefsSize = buf.getInt(CLASS_DEFS_SIZE)
        val classDefs = buf.getInt(CLASS_DEFS_OFF)
        return (0 until classDefsSize).map { i ->
            val typeIdx = buf.getInt(classDefs + i * CLASS_DEF_BYTES)
            val stringIdx = buf.getInt(typeIds + typeIdx * 4)
            descriptorToName(readString(buf, buf.getInt(stringIds + stringIdx * 4)))
        }
    }

    private fun descriptorToName(descriptor: String): String = descriptor.removePrefix("L").removeSuffix(";").replace('/', '.')

    // string_data_item: a ULEB128 length in UTF-16 units, then the MUTF-8 bytes up to a zero. Class descriptors are ASCII
    // in practice; a non-ASCII byte is kept as it is, which never matches the Emby prefixes.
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
