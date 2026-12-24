// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic

import com.android.aapt.Resources
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlayBundleCheckTest {
    private val good = listOf("base/manifest/AndroidManifest.xml", "base/dex/classes.dex", "BundleConfig.pb")

    @Test
    fun `a bundle with the right levels and no native library passes`() {
        assertEquals(emptyList(), PlayBundleCheck.violations(good, 25, 34))
        assertEquals(emptyList(), PlayBundleCheck.violations(good, 25, 36))
    }

    @Test
    fun `a minSdk other than 25 fails`() {
        for (min in listOf(24, 26)) {
            assertTrue(PlayBundleCheck.violations(good, min, 34).single().contains("minSdk"), "$min")
        }
    }

    @Test
    fun `a targetSdk below 34 fails`() {
        assertTrue(PlayBundleCheck.violations(good, 25, 33).single().contains("targetSdk"))
    }

    @Test
    fun `native libraries pass when every 32-bit ABI has its 64-bit twin`() {
        val libs = listOf("armeabi-v7a", "arm64-v8a", "x86", "x86_64").map { "base/lib/$it/libx.so" }
        assertEquals(emptyList(), PlayBundleCheck.violations(good + libs, 25, 34))
    }

    @Test
    fun `a 32-bit library with no 64-bit twin fails`() {
        val found =
            PlayBundleCheck.violations(
                good + "base/lib/armeabi-v7a/libx.so" + "base/lib/x86/liby.so" + "base/lib/x86_64/libz.so",
                25,
                34,
            )
        assertEquals(2, found.size)
        assertTrue(found.any { it.contains("libx.so") && it.contains("arm64-v8a") })
        assertTrue(found.any { it.contains("liby.so") && it.contains("x86_64") })
    }

    @Test
    fun `a library of one ABI whose twin has another name fails`() {
        val found = PlayBundleCheck.violations(good + "base/lib/armeabi-v7a/libx.so" + "base/lib/arm64-v8a/liby.so", 25, 34)
        assertTrue(found.single().contains("libx.so"))
    }

    @Test
    fun `the alignment is the smallest loadable segment's`() {
        assertEquals(16384L, PlayBundleCheck.minLoadAlignment(elf(is64 = true, 16384, 65536)))
        assertEquals(4096L, PlayBundleCheck.minLoadAlignment(elf(is64 = true, 16384, 4096)))
        assertEquals(4096L, PlayBundleCheck.minLoadAlignment(elf(is64 = false, 4096, 4096)))
        assertEquals(16384L, PlayBundleCheck.minLoadAlignment(elf(is64 = false, 16384)))
    }

    @Test
    fun `a truncated ELF has no alignment instead of throwing`() {
        assertEquals(null, PlayBundleCheck.minLoadAlignment(elf(is64 = true, 16384).copyOf(70).also { it[0x38] = 5 }))
    }

    @Test
    fun `a file that is not a little-endian ELF has no alignment`() {
        assertEquals(null, PlayBundleCheck.minLoadAlignment(ByteArray(100)))
    }

    // A minimal ELF: the header and one PT_LOAD program header per alignment.
    private fun elf(
        is64: Boolean,
        vararg aligns: Long,
    ): ByteArray {
        val headerSize = if (is64) 64 else 52
        val entry = if (is64) 56 else 32
        val buf =
            java.nio.ByteBuffer
                .allocate(headerSize + entry * aligns.size)
                .order(java.nio.ByteOrder.LITTLE_ENDIAN)
        buf
            .put(0, 0x7f)
            .put(1, 'E'.code.toByte())
            .put(2, 'L'.code.toByte())
            .put(3, 'F'.code.toByte())
        buf.put(4, if (is64) 2 else 1).put(5, 1)
        if (is64) {
            buf.putLong(0x20, headerSize.toLong()).putShort(0x36, entry.toShort()).putShort(0x38, aligns.size.toShort())
        } else {
            buf.putInt(0x1c, headerSize).putShort(0x2a, entry.toShort()).putShort(0x2c, aligns.size.toShort())
        }
        aligns.forEachIndexed { i, a ->
            val at = headerSize + i * entry
            buf.putInt(at, 1)
            if (is64) buf.putLong(at + 0x30, a) else buf.putInt(at + 0x1c, a.toInt())
        }
        return buf.array()
    }

    @Test
    fun `a zip with no base manifest fails, so a scan that read nothing cannot pass`() {
        assertTrue(PlayBundleCheck.violations(listOf("BundleConfig.pb"), 25, 34).single().contains("no base manifest"))
    }

    @Test
    fun `the levels are read from the bundle's protobuf manifest`() {
        assertEquals(25 to 34, PlayBundleCheck.sdkLevels(manifest(compiledMin = 25, compiledTarget = 34)))
        assertEquals(25 to 36, PlayBundleCheck.sdkLevels(manifest(stringMin = "25", stringTarget = "36")))
    }

    @Test
    fun `a manifest with no uses-sdk, or missing a level, reads as null and fails the check`() {
        assertEquals(null to null, PlayBundleCheck.sdkLevels(manifestWithoutUsesSdk()))
        val (min, target) = PlayBundleCheck.sdkLevels(manifest(compiledMin = 25))
        assertEquals(25 to null, min to target)
        assertTrue(PlayBundleCheck.violations(good, min, target).single().contains("targetSdkVersion"))
        assertTrue(PlayBundleCheck.violations(good, null, 34).single().contains("minSdkVersion"))
    }

    private fun attribute(
        name: String,
        compiled: Int? = null,
        string: String? = null,
    ): Resources.XmlAttribute =
        Resources.XmlAttribute
            .newBuilder()
            .setName(name)
            .apply {
                if (compiled != null) {
                    setCompiledItem(Resources.Item.newBuilder().setPrim(Resources.Primitive.newBuilder().setIntDecimalValue(compiled)))
                }
                if (string != null) setValue(string)
            }.build()

    private fun manifest(
        compiledMin: Int? = null,
        compiledTarget: Int? = null,
        stringMin: String? = null,
        stringTarget: String? = null,
    ): ByteArray {
        val usesSdk = Resources.XmlElement.newBuilder().setName("uses-sdk")
        listOf(
            attribute("minSdkVersion", compiledMin, stringMin),
            attribute("targetSdkVersion", compiledTarget, stringTarget),
        ).filter { it.hasCompiledItem() || it.value.isNotEmpty() }.forEach { usesSdk.addAttribute(it) }
        val root =
            Resources.XmlElement
                .newBuilder()
                .setName("manifest")
                .addChild(Resources.XmlNode.newBuilder().setElement(usesSdk))
        return Resources.XmlNode
            .newBuilder()
            .setElement(root)
            .build()
            .toByteArray()
    }

    private fun manifestWithoutUsesSdk(): ByteArray =
        Resources.XmlNode
            .newBuilder()
            .setElement(Resources.XmlElement.newBuilder().setName("manifest"))
            .build()
            .toByteArray()

    @Test
    fun `every problem is reported`() {
        assertEquals(4, PlayBundleCheck.violations(listOf("base/lib/x86/a.so"), 24, 30).size)
    }

    // verifyBundle is what the verifyPlayReleaseBundle task runs: these read a real zip, as the task does.
    private fun bundle(
        manifest: ByteArray?,
        libraries: Map<String, ByteArray> = emptyMap(),
    ): File {
        val file = File.createTempFile("bundle", ".aab").apply { deleteOnExit() }
        ZipOutputStream(file.outputStream()).use { zip ->
            val entries = (if (manifest == null) emptyMap() else mapOf("base/manifest/AndroidManifest.xml" to manifest)) + libraries
            entries.forEach { (name, bytes) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        return file
    }

    private val goodManifest get() = manifest(compiledMin = 25, compiledTarget = 34)
    private val aligned get() = elf(is64 = true, 16384)

    @Test
    fun `a bundle zip with the right levels and aligned libraries passes`() {
        val libs = mapOf("base/lib/arm64-v8a/libx.so" to aligned, "base/lib/armeabi-v7a/libx.so" to elf(is64 = false, 16384))
        assertEquals(emptyList(), PlayBundleCheck.verifyBundle(bundle(goodManifest, libs)))
    }

    @Test
    fun `a bundle zip with a targetSdk of 33 fails`() {
        val found = PlayBundleCheck.verifyBundle(bundle(manifest(compiledMin = 25, compiledTarget = 33)))
        assertTrue(found.single().contains("targetSdkVersion"))
    }

    @Test
    fun `a bundle zip with a library aligned to 4 KB, or not an ELF, fails`() {
        val found =
            PlayBundleCheck.verifyBundle(
                bundle(
                    goodManifest,
                    mapOf(
                        "base/lib/arm64-v8a/liba.so" to elf(is64 = true, 4096),
                        "base/lib/arm64-v8a/libb.so" to byteArrayOf(1),
                    ),
                ),
            )
        assertEquals(2, found.size)
        assertTrue(found.any { it.contains("liba.so") && it.contains("4096") })
        assertTrue(found.any { it.contains("libb.so") && it.contains("null") })
    }

    @Test
    fun `a bundle zip with a 32-bit library and no 64-bit twin fails`() {
        val found = PlayBundleCheck.verifyBundle(bundle(goodManifest, mapOf("base/lib/x86/libx.so" to elf(is64 = false, 16384))))
        assertTrue(found.single().contains("x86_64"))
    }

    @Test
    fun `a bundle zip with no manifest fails`() {
        assertTrue(PlayBundleCheck.verifyBundle(bundle(null)).any { it.contains("no base manifest") })
    }

    // The aapt2-proto the manifest is read with must come from the AGP the build runs: its version is "<agp>-<build>".
    @Test
    fun `the aapt2-proto version tracks the Android Gradle plugin version`() {
        val toml = File("../../gradle/libs.versions.toml").readText()
        val agp = Regex("""(?m)^agp = "([^"]+)"""").find(toml)!!.groupValues[1]
        val proto = Regex("""android-aapt2Proto = \{[^}]*version = "([^"]+)"""").find(toml)!!.groupValues[1]
        assertTrue(proto.startsWith("$agp-"), "aapt2-proto $proto must be built for AGP $agp: update it in libs.versions.toml")
    }
}
