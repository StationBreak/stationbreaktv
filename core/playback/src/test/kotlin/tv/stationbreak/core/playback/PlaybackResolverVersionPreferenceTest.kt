// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.playback

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import tv.stationbreak.core.domain.FakeMediaServer
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.Codecs
import tv.stationbreak.core.model.DeviceCapabilities
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.MediaSource
import tv.stationbreak.core.model.MediaSourceId
import tv.stationbreak.core.model.PlaySessionId
import tv.stationbreak.core.model.PlaybackInfo
import tv.stationbreak.core.model.StreamKind
import tv.stationbreak.core.playback.PlaybackTestData.audio
import tv.stationbreak.core.playback.PlaybackTestData.insigniaLike
import tv.stationbreak.core.playback.PlaybackTestData.source
import tv.stationbreak.core.playback.PlaybackTestData.video
import kotlin.time.Duration

/** The viewer's default for an item with several versions (issue #578), which ranks only what the device can play. */
class PlaybackResolverVersionPreferenceTest {
    private val server = FakeMediaServer()
    private val item = ItemId("item1")
    private var caps: DeviceCapabilities = insigniaLike()
    private var preference = VersionPreference()

    private val fastest = VersionPreference()
    private val highest = VersionPreference(VersionMode.HIGHEST)
    private val lowest = VersionPreference(VersionMode.LOWEST)

    // The resolver as the app builds it: the preference is a supplier, read at each resolve.
    private val resolver = PlaybackResolver(server, versionPreference = { preference }) { caps }

    private fun answer(vararg media: MediaSource) {
        server.playbackInfoResult =
            ServerResult.Success(PlaybackInfo(item, PlaySessionId("ps1"), media.toList(), RecordingUrls()))
    }

    private suspend fun chosen(): ResolvedPlayback {
        val result = resolver.resolve(PlaybackTestData.session, item, Duration.ZERO, null)
        return assertIs<ServerResult.Success<ResolvedPlayback>>(result).value
    }

    private suspend fun idWith(
        preferred: VersionPreference,
        vararg media: MediaSource,
    ): String {
        preference = preferred
        answer(*media)
        return chosen().media.id.value
    }

    private fun version(
        id: String,
        directPlay: Boolean = true,
        width: Int? = 1920,
        height: Int? = 1080,
        codec: String = Codecs.H264,
    ) = source(
        directPlay = directPlay,
        streams = listOf(video(codec = codec).copy(width = width, height = height), audio()),
    ).copy(id = MediaSourceId(id))

    private fun withAudio(
        media: MediaSource,
        codec: String,
    ) = media.copy(streams = media.streams.map { if (it.kind == StreamKind.AUDIO) it.copy(codec = codec) else it })

    private val sd = version("720", width = 1280, height = 720)
    private val hd = version("1080")
    private val uhd = version("4k", width = 3840, height = 2160, codec = Codecs.HEVC)

    @Test
    fun theDefaultIsFastestWithNoCap() =
        runTest {
            answer(sd, hd)
            val result = PlaybackResolver(server) { caps }.resolve(PlaybackTestData.session, item, Duration.ZERO, null)
            assertEquals(
                "1080",
                assertIs<ServerResult.Success<ResolvedPlayback>>(result)
                    .value.media.id.value,
            )
        }

    @Test
    fun preferHighestPicksTheBiggestOfSeveralDirectPlayVersions() =
        runTest {
            assertEquals("1080", idWith(fastest, sd, hd))
            assertEquals("1080", idWith(fastest, hd, sd))
        }

    @Test
    fun preferLowestPicksTheSmallestOfSeveralDirectPlayVersionsWhateverTheOrder() =
        runTest {
            assertEquals("720", idWith(lowest, hd, sd))
            assertEquals("720", idWith(lowest, sd, hd))
        }

    @Test
    fun with720And1080And4kBothPreferencesAreHonouredOnADeviceThatDecodesThemAll() =
        runTest {
            caps = insigniaLike(videoCodecs = listOf(PlaybackTestData.h264, PlaybackTestData.hevc))
            assertEquals("4k", idWith(fastest, hd, uhd, sd))
            assertEquals("720", idWith(lowest, hd, uhd, sd))
        }

    @Test
    fun aVersionTheDecoderCannotHoldIsNeverChosenByEitherPreference() =
        runTest {
            // A 4K H.264 file is past the 1080p limit of this device's H.264 decoder.
            val tooBig = version("4k264", width = 3840, height = 2160)
            assertEquals("1080", idWith(fastest, tooBig, hd))
            assertEquals("1080", idWith(lowest, tooBig, hd))
        }

    @Test
    fun preferLowestDoesNotForceAVersionThatDoesNotDirectPlay() =
        runTest {
            // The 720 copy has audio this device cannot decode, so it is not a direct-play version.
            val undecodable = withAudio(sd, Codecs.DTS)
            assertEquals("1080", idWith(lowest, undecodable, hd))
            val notDirect = version("720", directPlay = false, width = 1280, height = 720)
            assertEquals("1080", idWith(lowest, notDirect, hd))
            assertEquals(Route.DIRECT_PLAY, chosen().route)
        }

    @Test
    fun withNoDirectPlayVersionFastestTakesTheBiggestAndLowestTheSmallest() =
        runTest {
            val a = version("a", directPlay = false)
            val b = version("b", directPlay = false, width = 1280, height = 720)
            assertEquals("b", idWith(lowest, a, b))
            assertEquals("a", idWith(fastest, b, a))
        }

    @Test
    fun aTieGoesToTheFirstInJellyfinsOrderForBoth() =
        runTest {
            val first = version("first")
            val second = version("second")
            assertEquals("first", idWith(lowest, first, second))
            assertEquals("first", idWith(fastest, first, second))
        }

    @Test
    fun aVersionWithNoKnownSizeIsNotTheLowestForLowest() =
        runTest {
            val unknown = version("unknown", width = null, height = null)
            val halfKnown = version("half", width = 1280, height = null)
            assertEquals("1080", idWith(lowest, unknown, hd))
            assertEquals("1080", idWith(lowest, halfKnown, hd))
            assertEquals("1080", idWith(fastest, unknown, hd))
        }

    @Test
    fun whenNoSizeIsKnownEitherPreferenceTakesTheFirst() =
        runTest {
            val one = version("one", width = null, height = null)
            val two = version("two", width = null, height = null)
            assertEquals("one", idWith(lowest, one, two))
            assertEquals("one", idWith(fastest, one, two))
        }

    @Test
    fun aSingleVersionIsChosenWhateverThePreference() =
        runTest {
            assertEquals("1080", idWith(lowest, hd))
            assertEquals("1080", idWith(fastest, hd))
        }

    @Test
    fun aVersionTheViewerNamedBeatsThePreference() =
        runTest {
            preference = lowest
            answer(sd, hd)
            val named = TrackChoice(MediaSourceId("1080"))
            val result = resolver.resolve(PlaybackTestData.session, item, Duration.ZERO, named)
            assertEquals(
                "1080",
                assertIs<ServerResult.Success<ResolvedPlayback>>(result)
                    .value.media.id.value,
            )
        }

    @Test
    fun aChangeInSettingsAppliesToTheNextResolveWithoutANewResolver() =
        runTest {
            answer(sd, hd)
            preference = fastest
            assertEquals("1080", chosen().media.id.value)
            preference = lowest
            assertEquals("720", chosen().media.id.value)
            preference = fastest
            assertEquals("1080", chosen().media.id.value)
        }

    @Test
    fun theChosenVersionIsTheOneInTheUrlAndEveryVersionStaysListed() =
        runTest {
            preference = lowest
            answer(hd, sd)
            val played = chosen()
            assertEquals("https://media.example.com/original/720", played.source.url)
            assertEquals(listOf("1080", "720"), played.sources.map { it.id.value })
        }

    private fun needsTranscode(
        id: String,
        width: Int,
        height: Int,
        canTranscode: Boolean = true,
    ) = withAudio(version(id, directPlay = false, width = width, height = height), Codecs.DTS)
        .copy(supportsDirectStream = false, supportsTranscoding = canTranscode)

    @Test
    fun highestTakesABiggerPictureThatMustBeTranscodedAndFastestDoesNot() =
        runTest {
            val big = needsTranscode("big", 1920, 1080)
            assertEquals("720", idWith(fastest, big, sd))
            assertEquals("big", idWith(highest, sd, big))
            assertEquals(Route.TRANSCODE, chosen().route)
        }

    @Test
    fun highestPrefersDirectPlayAmongEqualPictures() =
        runTest {
            assertEquals("1080", idWith(highest, needsTranscode("t", 1920, 1080), hd))
        }

    @Test
    fun highestLeavesOutATranscodeTheServerCannotMake() =
        runTest {
            assertEquals("720", idWith(highest, needsTranscode("big", 1920, 1080, canTranscode = false), sd))
        }

    @Test
    fun whenEveryVersionTranscodesEachModeRanksBySize() =
        runTest {
            val small = needsTranscode("small", 1280, 720)
            val big = needsTranscode("big", 1920, 1080)
            assertEquals("big", idWith(fastest, small, big))
            assertEquals("big", idWith(highest, small, big))
            assertEquals("small", idWith(lowest, big, small))
        }

    @Test
    fun aCapDropsBiggerVersionsInEveryMode() =
        runTest {
            val cap = ResolutionCap.UP_TO_720P
            assertEquals("720", idWith(fastest.copy(cap = cap), hd, sd))
            assertEquals("720", idWith(highest.copy(cap = cap), hd, sd))
            assertEquals("720", idWith(lowest.copy(cap = cap), hd, sd))
        }

    @Test
    fun aCapStandsEvenWhenOnlyTheBiggerVersionDirectPlays() =
        runTest {
            val capped = fastest.copy(cap = ResolutionCap.UP_TO_720P)
            assertEquals("t", idWith(capped, hd, needsTranscode("t", 1280, 720)))
        }

    @Test
    fun withEveryVersionOverTheCapTheSmallestPlays() =
        runTest {
            val uhd = version("4k", width = 3840, height = 2160, codec = Codecs.HEVC)
            val capped = highest.copy(cap = ResolutionCap.UP_TO_720P)
            assertEquals("1080", idWith(capped, uhd, hd))
        }

    @Test
    fun aVersionOfUnknownSizeIsNotOverTheCap() =
        runTest {
            val unknown = version("unknown", width = null, height = null)
            assertEquals("unknown", idWith(fastest.copy(cap = ResolutionCap.UP_TO_720P), hd, unknown))
        }

    @Test
    fun aDirectPlayVersionThatDoesNotFitStillBeatsATranscodeForFastestAndLowest() =
        runTest {
            val tooBig = version("4k264", width = 3840, height = 2160)
            val small = needsTranscode("small", 1280, 720)
            assertEquals("4k264", idWith(fastest, small, tooBig))
            assertEquals("4k264", idWith(lowest, small, tooBig))
        }

    @Test
    fun highestAlsoTakesAnUnfittingDirectPlayVersionOverATranscodeThatDoesNotFit() =
        runTest {
            val direct = version("direct", width = 3840, height = 2160)
            val converted = needsTranscode("converted", 4096, 2160)
            assertEquals("direct", idWith(highest, converted, direct))
        }

    @Test
    fun theCapsIncludeTheirOwnSizeAndExcludeOneStepMore() =
        runTest {
            val hevc = Codecs.HEVC
            caps = insigniaLike(videoCodecs = listOf(PlaybackTestData.h264, PlaybackTestData.hevc))

            suspend fun underCap(
                cap: ResolutionCap,
                width: Int,
                height: Int,
            ): String {
                val smaller = version("smaller", width = 640, height = 360)
                val big = version("big", width = width, height = height, codec = hevc)
                return idWith(fastest.copy(cap = cap), smaller, big)
            }
            assertEquals("big", underCap(ResolutionCap.UP_TO_1080P, 1920, 1080))
            assertEquals("big", underCap(ResolutionCap.UP_TO_1080P, 2048, 1088))
            assertEquals("smaller", underCap(ResolutionCap.UP_TO_1080P, 2049, 1080))
            assertEquals("smaller", underCap(ResolutionCap.UP_TO_1080P, 1920, 1089))
            assertEquals("big", underCap(ResolutionCap.UP_TO_720P, 1280, 720))
            assertEquals("smaller", underCap(ResolutionCap.UP_TO_720P, 1281, 720))
            assertEquals("smaller", underCap(ResolutionCap.UP_TO_720P, 1280, 721))
        }
}
