// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ReleaseVersionTest {
    @Test
    fun `packs the version and a stage into the versionCode`() {
        assertEquals(100_000_099, ReleaseVersion.parse("1.0.0").code)
        assertEquals(100_200_399, ReleaseVersion.parse("1.2.3").code)
        assertEquals(900_099, ReleaseVersion.parse("0.9.0").code)
        assertEquals(100_000_031, ReleaseVersion.parse("1.0.0-beta.1").code)
        assertEquals(900_031, ReleaseVersion.parse("0.9.0-beta.1").code)
        assertEquals(900_062, ReleaseVersion.parse("0.9.0-rc.2").code)
        assertEquals(900_003, ReleaseVersion.parse("0.9.0-alpha.3").code)
    }

    @Test
    fun `the name is the version as given`() {
        listOf("0.9.0-alpha.1", "0.9.0-beta.1", "0.9.0", "1.0.0-rc.2", "1.0.0", "12.999.999-rc.29").forEach { raw ->
            assertEquals(raw, ReleaseVersion.parse(raw).name)
        }
    }

    @Test
    fun `a pre-release sorts below its final and every later final`() {
        val codes =
            listOf(
                "0.0.1",
                "0.9.0-alpha.0",
                "0.9.0-alpha.29",
                "0.9.0-beta.0",
                "0.9.0-beta.29",
                "0.9.0-rc.0",
                "0.9.0-rc.29",
                "0.9.0",
                "0.999.999",
                "1.0.0-beta.1",
                "1.0.0-beta.2",
                "1.0.0-rc.1",
                "1.0.0",
                "1.0.1-beta.1",
                "1.0.1",
                "1.0.100",
                "1.1.0-rc.1",
                "2.0.0",
            ).map { ReleaseVersion.parse(it).code }
        assertEquals(codes.sorted().distinct(), codes)
    }

    @Test
    fun `rejects what the tag check rejects`() {
        listOf(
            "",
            "1",
            "1.2",
            "1.2.3.4",
            "01.2.3",
            "1.02.3",
            "1.2.03",
            "1.1000.0",
            "1.0.1000",
            "v1.2.3",
            "1.0.0-",
            "1.0.0-rc",
            "1.0.0-rc1",
            "1.0.0-rc.",
            "1.0.0-rc.01",
            "1.0.0-rc.30",
            "1.0.0-beta.30",
            "1.0.0-dev.1",
            "1.0.0-rc.1.2",
            "1.0.0-rc.1+build5",
            "1.0.0-nightly.5",
            "1.0.0-alpha.30",
            "1.2.3+1",
            " 1.2.3",
            "1.2.3\n",
            "-1.0.0",
            "1.-2.3",
            "1.2.x",
        ).forEach { raw -> assertFailsWith<IllegalArgumentException>("'$raw'") { ReleaseVersion.parse(raw) } }
    }

    @Test
    fun `rejects a versionCode above Android's limit`() {
        assertEquals(2_099_999_999, ReleaseVersion.parse("20.999.999").code)
        assertFailsWith<IllegalArgumentException> { ReleaseVersion.parse("21.0.0") }
        assertFailsWith<IllegalArgumentException> { ReleaseVersion.parse("99999999999999999999.0.0") }
        assertFailsWith<IllegalArgumentException> { ReleaseVersion.parse("10000000000000.0.0") }
    }

    @Test
    fun `a dev build names the next patch, the run and the commit`() {
        val dev = ReleaseVersion.snapshot("v1.0.0", 42, "abc1234")
        assertEquals("1.0.1-dev+abc1234", dev.name)
        assertEquals(42, dev.code)
        assertEquals("0.0.1-dev+abc1234", ReleaseVersion.snapshot(null, 7, "abc1234").name)
        assertEquals("0.0.1-dev+abc1234", ReleaseVersion.snapshot("", 7, "abc1234").name)
    }

    @Test
    fun `a dev build's code stays below its base release and so below every later one`() {
        val base = ReleaseVersion.parse("1.0.0").code
        assertEquals(base - 1, ReleaseVersion.snapshot("v1.0.0", base - 1, "abc1234").code)
        assertFailsWith<IllegalArgumentException> { ReleaseVersion.snapshot("v1.0.0", base, "abc1234") }
        assertFailsWith<IllegalArgumentException> { ReleaseVersion.snapshot("v1.0.0", 0, "abc1234") }
        assert(base < ReleaseVersion.parse("1.0.1-alpha.0").code)
    }

    @Test
    fun `a dev build with no commit is named without one`() {
        assertEquals("1.0.1-dev", ReleaseVersion.snapshot("v1.0.0", 7, "").name)
        assertEquals("0.0.1-dev", ReleaseVersion.snapshot(null, 7, "").name)
    }

    @Test
    fun `a dev build refuses a pre-release base, a bad sha and a base with no next patch`() {
        assertFailsWith<IllegalArgumentException> { ReleaseVersion.snapshot("v1.0.0-rc.1", 5, "abc1234") }
        assertFailsWith<IllegalArgumentException> { ReleaseVersion.snapshot("v1.0.999", 5, "abc1234") }
        assertFailsWith<IllegalArgumentException> { ReleaseVersion.snapshot("v1.0.0", 5, "not-a-sha") }
    }

    @Test
    fun `a tagged release is unchanged`() {
        assertEquals(ReleaseVersion("1.0.0", 100_000_099), ReleaseVersion.parse("1.0.0"))
    }
}
