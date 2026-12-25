// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.buildlogic

/**
 * A release's version (ADR-0011): `MAJOR.MINOR.PATCH` with MINOR and PATCH 0 to 999 and no leading zeros, optionally
 * followed by `-alpha.N`, `-beta.N` or `-rc.N` (N 0 to 29). MAJOR may be 0, so a beta can come before 1.0.0. The release
 * workflow's tag check (`.github/workflows/release.yml`) uses the same pattern, and so does `scripts/release-notes.sh`
 * for the tag it is given: change all three together.
 *
 * [code] is the Android versionCode, `((MAJOR * 1000 + MINOR) * 1000 + PATCH) * 100 + stage`. The stage is 99 for a final
 * version, `alpha.N` is N, `beta.N` is 30 + N and `rc.N` is 60 + N, so a pre-release always sorts
 * below its final release and above every earlier version: `0.9.0-beta.1` < `0.9.0` < `1.0.0-beta.1` < `1.0.0`. The
 * workflow's code check (`expected_code`) computes the same number: change both together.
 */
data class ReleaseVersion(
    val name: String,
    val code: Int,
) {
    companion object {
        private val PATTERN =
            Regex("""(0|[1-9][0-9]*)\.(0|[1-9][0-9]{0,2})\.(0|[1-9][0-9]{0,2})(?:-(alpha|beta|rc)\.(0|[1-9]|[12][0-9]))?""")

        private const val FINAL_STAGE = 99
        private const val BETA_STAGE = 30
        private const val RC_STAGE = 60

        /** Android's versionCode limit. */
        private const val MAX_CODE = 2_100_000_000L

        /** The largest MAJOR that can fit [MAX_CODE]: 21.0.0 already gives 2,100,000,099. */
        private const val MAX_MAJOR = 20L

        fun parse(raw: String): ReleaseVersion {
            val match =
                requireNotNull(PATTERN.matchEntire(raw)) {
                    "RELEASE_VERSION must be MAJOR.MINOR.PATCH with MINOR and PATCH 0 to 999, optionally followed by " +
                        "-alpha.N, -beta.N or -rc.N (N 0 to 29), not '$raw'"
                }
            val (major, minor, patch, label, number) = match.destructured
            val stage =
                when (label) {
                    "alpha" -> number.toInt()
                    "beta" -> BETA_STAGE + number.toInt()
                    "rc" -> RC_STAGE + number.toInt()
                    else -> FINAL_STAGE
                }
            // A MAJOR above 20 is over the limit; refuse it before multiplying, so a huge one cannot wrap a Long.
            require((major.toLongOrNull() ?: Long.MAX_VALUE) <= MAX_MAJOR) {
                "RELEASE_VERSION '$raw' gives a versionCode above Android's limit of $MAX_CODE"
            }
            val core = major.toLong() * 1_000_000 + minor.toLong() * 1_000 + patch.toLong()
            val code = core * 100 + stage
            require(code <= MAX_CODE) { "RELEASE_VERSION '$raw' gives a versionCode above Android's limit of $MAX_CODE" }
            return ReleaseVersion(raw, code.toInt())
        }

        /**
         * A main CI build's version (#1323): `NEXT.PATCH-dev+SHA`, where the base is the latest final release tag
         * (`v1.0.0` gives `1.0.1-dev+abc1234`) and without one `0.0.1`. The name carries the commit and no counter, so one commit reads the same everywhere (#1455). The code is the run number, as debug and
         * benchmark APKs already use (#146). It must stay below the base release's code: nothing fits between that and
         * the next patch's lowest code (1.0.1-alpha.0), so a dev build never collides with or beats a real release.
         * A local build that sets only CI_VERSION_CODE has no commit ([sha] blank) and is named without `+SHA` (#1335).
         */
        fun snapshot(
            baseTag: String?,
            run: Int,
            sha: String,
        ): ReleaseVersion {
            require(sha.isEmpty() || sha.matches(Regex("[0-9a-f]{7,40}"))) { "CI_SHORT_SHA must be 7 to 40 hex digits, not '$sha'" }
            val base = baseTag?.takeIf { it.isNotBlank() }?.let { parse(it.removePrefix("v")) }
            require(base == null || !base.name.contains('-')) { "CI_BASE_TAG must be a final release, not '$baseTag'" }
            val limit = base?.code ?: MAX_CODE.toInt()
            require(run in 1 until limit) { "CI_VERSION_CODE must be a whole number from 1 to ${limit - 1}, not '$run'" }
            val next =
                base?.name?.split('.')?.let { (major, minor, patch) ->
                    require(patch.toInt() < 999) { "'$baseTag' has no next patch version" }
                    "$major.$minor.${patch.toInt() + 1}"
                } ?: "0.0.1"
            return ReleaseVersion(if (sha.isEmpty()) "$next-dev" else "$next-dev+$sha", run)
        }
    }
}
