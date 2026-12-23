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
    private var preference = VersionPreference.PreferHighest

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
    fun theDefaultIsPreferHighestSoTodaysBehaviourStands() =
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
            assertEquals("1080", idWith(VersionPreference.PreferHighest, sd, hd))
            assertEquals("1080", idWith(VersionPreference.PreferHighest, hd, sd))
        }

    @Test
    fun preferLowestPicksTheSmallestOfSeveralDirectPlayVersionsWhateverTheOrder() =
        runTest {
            assertEquals("720", idWith(VersionPreference.PreferLowest, hd, sd))
            assertEquals("720", idWith(VersionPreference.PreferLowest, sd, hd))
        }

    @Test
    fun with720And1080And4kBothPreferencesAreHonouredOnADeviceThatDecodesThemAll() =
        runTest {
            caps = insigniaLike(videoCodecs = listOf(PlaybackTestData.h264, PlaybackTestData.hevc))
            assertEquals("4k", idWith(VersionPreference.PreferHighest, hd, uhd, sd))
            assertEquals("720", idWith(VersionPreference.PreferLowest, hd, uhd, sd))
        }

    @Test
    fun aVersionTheDecoderCannotHoldIsNeverChosenByEitherPreference() =
        runTest {
            // A 4K H.264 file is past the 1080p limit of this device's H.264 decoder.
            val tooBig = version("4k264", width = 3840, height = 2160)
            assertEquals("1080", idWith(VersionPreference.PreferHighest, tooBig, hd))
            assertEquals("1080", idWith(VersionPreference.PreferLowest, tooBig, hd))
        }

    @Test
    fun preferLowestDoesNotForceAVersionThatDoesNotDirectPlay() =
        runTest {
            // The 720 copy has audio this device cannot decode, so it is not a direct-play version.
            val undecodable = withAudio(sd, Codecs.DTS)
            assertEquals("1080", idWith(VersionPreference.PreferLowest, undecodable, hd))
            val notDirect = version("720", directPlay = false, width = 1280, height = 720)
            assertEquals("1080", idWith(VersionPreference.PreferLowest, notDirect, hd))
            assertEquals(Route.DIRECT_PLAY, chosen().route)
        }

    @Test
    fun withNoDirectPlayVersionEitherPreferenceKeepsJellyfinsOrder() =
        runTest {
            val a = version("a", directPlay = false)
            val b = version("b", directPlay = false, width = 1280, height = 720)
            assertEquals("a", idWith(VersionPreference.PreferLowest, a, b))
            assertEquals("a", idWith(VersionPreference.PreferHighest, a, b))
        }

    @Test
    fun aTieGoesToTheFirstInJellyfinsOrderForBoth() =
        runTest {
            val first = version("first")
            val second = version("second")
            assertEquals("first", idWith(VersionPreference.PreferLowest, first, second))
            assertEquals("first", idWith(VersionPreference.PreferHighest, first, second))
        }

    @Test
    fun aVersionWithNoKnownSizeIsNotTheLowestForPreferLowest() =
        runTest {
            val unknown = version("unknown", width = null, height = null)
            val halfKnown = version("half", width = 1280, height = null)
            assertEquals("1080", idWith(VersionPreference.PreferLowest, unknown, hd))
            assertEquals("1080", idWith(VersionPreference.PreferLowest, halfKnown, hd))
            assertEquals("1080", idWith(VersionPreference.PreferHighest, unknown, hd))
        }

    @Test
    fun whenNoSizeIsKnownEitherPreferenceTakesTheFirst() =
        runTest {
            val one = version("one", width = null, height = null)
            val two = version("two", width = null, height = null)
            assertEquals("one", idWith(VersionPreference.PreferLowest, one, two))
            assertEquals("one", idWith(VersionPreference.PreferHighest, one, two))
        }

    @Test
    fun aSingleVersionIsChosenWhateverThePreference() =
        runTest {
            assertEquals("1080", idWith(VersionPreference.PreferLowest, hd))
            assertEquals("1080", idWith(VersionPreference.PreferHighest, hd))
        }

    @Test
    fun aVersionTheViewerNamedBeatsThePreference() =
        runTest {
            preference = VersionPreference.PreferLowest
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
            preference = VersionPreference.PreferHighest
            assertEquals("1080", chosen().media.id.value)
            preference = VersionPreference.PreferLowest
            assertEquals("720", chosen().media.id.value)
            preference = VersionPreference.PreferHighest
            assertEquals("1080", chosen().media.id.value)
        }

    @Test
    fun theChosenVersionIsTheOneInTheUrlAndEveryVersionStaysListed() =
        runTest {
            preference = VersionPreference.PreferLowest
            answer(hd, sd)
            val played = chosen()
            assertEquals("https://media.example.com/original/720", played.source.url)
            assertEquals(listOf("1080", "720"), played.sources.map { it.id.value })
        }
}
