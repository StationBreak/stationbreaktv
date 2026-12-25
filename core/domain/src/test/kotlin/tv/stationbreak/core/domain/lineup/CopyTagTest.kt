// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.domain.lineup

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class CopyTagTest {
    @Test
    fun eachShapeHasItsFileNamePart() {
        assertEquals("v3", CopyTag.version(3).value)
        assertEquals("v3-to5", CopyTag.upgrade(3, 5).value)
        assertEquals("v8-rules7", CopyTag.rules7(8).value)
        assertEquals("repairs-unreadable", CopyTag.UNREADABLE.value)
        assertEquals("v3-to5", CopyTag.upgrade(3, 5).toString())
    }

    @Test
    fun parseReturnsTheSameTagForEveryShape() {
        val tags = listOf(CopyTag.version(1), CopyTag.upgrade(4, 9), CopyTag.rules7(12), CopyTag.UNREADABLE)
        for (tag in tags) assertEquals(tag, CopyTag.parse(tag.value), tag.value)
        assertEquals("v8-rules6", CopyTag.parse("v8-rules6")?.value)
    }

    @Test
    fun parseRefusesWhatIsNotOneOfTheShapes() {
        val bad =
            listOf(
                "",
                "../v1",
                "v1/../v2",
                "a/v1",
                "v1.bak",
                "v1\n",
                " v1",
                "anything-else",
                "bad",
                "v",
                "v3-to",
                "v-to5",
                "v3-5",
                "v3-to5x",
                "to5",
                "v3-to5-to6",
                "v3-TO5",
                "v3-rules5",
                "V3",
                "v3-rules6x",
                "repairs-unreadable.",
                "v\u0663",
                "v\u0661\u0662",
                "v3-to\uFF15",
                "v3 ",
                "v3\u0000",
            )
        for (name in bad) assertNull(CopyTag.parse(name), name)
    }

    @Test
    fun aNegativeVersionHasNoTag() {
        assertFailsWith<IllegalArgumentException> { CopyTag.version(-1) }
        assertFailsWith<IllegalArgumentException> { CopyTag.upgrade(1, -2) }
        assertFailsWith<IllegalArgumentException> { CopyTag.rules7(-3) }
    }
}
