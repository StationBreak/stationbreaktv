// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The tube geometry in [TubeKind] is the design pack's `tube-manifest.json`, and the frame images are what the pack
 * and the spec say: lossless WebP, xhdpi only, at the manifest's size (SPEC §3.1, assets/README.md).
 */
class TubeAssetsTest {
    // Gradle runs a module's unit tests with the module directory as the working directory.
    private val module = File(".")
    private val manifest =
        Json
            .parseToJsonElement(File(module, "../../docs/design/the-set-r8/assets/tube/tube-manifest.json").readText())
            .jsonObject["frames"]!!
            .jsonObject
    private val res = File(module, "src/main/res")

    private fun JsonObject.num(vararg path: String): Float {
        var node: JsonObject = this
        for (key in path.dropLast(1)) node = node[key]!!.jsonObject
        return node[path.last()]!!.jsonPrimitive.content.toFloat()
    }

    private fun frame(kind: TubeKind) = manifest[kind.name.lowercase()]!!.jsonObject

    @Test
    fun theGeometryIsTheManifests() {
        for (kind in TubeKind.entries) {
            val m = frame(kind)
            assertEquals(kind.name, m.num("outer_box", "w"), kind.outerWidth, 0f)
            assertEquals(kind.name, m.num("outer_box", "h"), kind.outerHeight, 0f)
            assertEquals(kind.name, m.num("shadow_padding"), kind.shadowPad, 0f)
            assertEquals(kind.name, m.num("picture_opening_in_outer_box", "x"), kind.openingX, 0.001f)
            assertEquals(kind.name, m.num("picture_opening_in_outer_box", "y"), kind.openingY, 0.001f)
            assertEquals(kind.name, m.num("picture_opening_in_outer_box", "w"), kind.openingWidth, 0.001f)
            assertEquals(kind.name, m.num("picture_opening_in_outer_box", "h"), kind.openingHeight, 0.001f)
            assertEquals(kind.name, m.num("pillow_path", "corner"), kind.corner, 0.001f)
            assertEquals(kind.name, m.num("pillow_path", "bulge_x"), kind.bulgeX, 0.001f)
            assertEquals(kind.name, m.num("pillow_path", "bulge_y"), kind.bulgeY, 0.001f)
        }
    }

    @Test
    fun theSpecsSizesHold() {
        assertEquals(686f to 416f, TubeKind.Guide.outerWidth to TubeKind.Guide.outerHeight)
        assertEquals(798f to 528f, TubeKind.Guide.imageWidth to TubeKind.Guide.imageHeight)
        assertEquals(1760f to 910f, TubeKind.Slate.outerWidth to TubeKind.Slate.outerHeight)
        assertEquals(1960f to 1110f, TubeKind.Slate.imageWidth to TubeKind.Slate.imageHeight)
    }

    @Test
    fun everyFrameImageIsLosslessWebpAtItsManifestSize() {
        val names = listOf("", "_bezel", "_glass")
        for (kind in TubeKind.entries) {
            for (tone in listOf("night", "day")) {
                for (layer in names) {
                    val file = File(res, "drawable-xhdpi/tube_${kind.name.lowercase()}_$tone$layer.webp")
                    assertTrue("${file.name} is missing", file.isFile)
                    val (w, h) = losslessWebpSize(file)
                    assertEquals(file.name, kind.imageWidth.toInt(), w)
                    assertEquals(file.name, kind.imageHeight.toInt(), h)
                }
            }
        }
    }

    @Test
    fun theFramesShipAtXhdpiOnly() {
        val elsewhere =
            res
                .listFiles()
                .orEmpty()
                .filter { it.isDirectory && it.name.startsWith("drawable") && it.name != "drawable-xhdpi" }
                .flatMap { dir -> dir.listFiles().orEmpty().filter { it.name.startsWith("tube_") } }
        // A 2x slate bitmap would decode to about 35 MB.
        assertEquals("a tube frame outside drawable-xhdpi", emptyList<File>(), elsewhere)
    }

    /** The size in a RIFF/WEBP file's VP8L chunk (lossless only; a lossy VP8 or VP8X chunk fails the test). */
    private fun losslessWebpSize(file: File): Pair<Int, Int> {
        val b = file.readBytes()
        assertEquals("RIFF", String(b, 0, 4, Charsets.US_ASCII))
        assertEquals("WEBP", String(b, 8, 4, Charsets.US_ASCII))
        assertEquals("${file.name} is not lossless (VP8L)", "VP8L", String(b, 12, 4, Charsets.US_ASCII))
        assertEquals(0x2f, b[20].toInt() and 0xff)
        val bits =
            (b[21].toInt() and 0xff) or ((b[22].toInt() and 0xff) shl 8) or
                ((b[23].toInt() and 0xff) shl 16) or ((b[24].toInt() and 0xff) shl 24)
        return ((bits and 0x3fff) + 1) to (((bits shr 14) and 0x3fff) + 1)
    }
}
