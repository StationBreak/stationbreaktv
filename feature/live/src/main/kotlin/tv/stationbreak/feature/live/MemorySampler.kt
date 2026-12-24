// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.live

import android.os.Debug

/** Reads the memory the `mem flip` line reports; a port, so the line's value type holds no device call (#636). */
fun interface MemorySampler {
    fun sample(): TuneReport.Memory
}

/** The device's memory: the Java heap in use and its limit, and the native heap allocated, in KiB. */
object DeviceMemory : MemorySampler {
    private const val KIB = 1_024L

    override fun sample(): TuneReport.Memory {
        val runtime = Runtime.getRuntime()
        val native = runCatching { Debug.getNativeHeapAllocatedSize() }.getOrDefault(0L)
        return TuneReport.Memory(
            (runtime.totalMemory() - runtime.freeMemory()) / KIB,
            runtime.maxMemory() / KIB,
            native / KIB,
        )
    }
}
