// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.playback

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import tv.stationbreak.core.domain.FakeMediaServer
import tv.stationbreak.core.domain.MediaServer
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.domain.tracks.TrackPreferences
import tv.stationbreak.core.model.DeviceCapabilities
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.core.model.MediaSource
import tv.stationbreak.core.model.MediaSourceId
import tv.stationbreak.core.model.PlaySessionId
import tv.stationbreak.core.model.PlaybackInfo
import tv.stationbreak.core.model.PlaybackRequest
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.playback.PlaybackTestData.audio
import tv.stationbreak.core.playback.PlaybackTestData.insigniaLike
import tv.stationbreak.core.playback.PlaybackTestData.source
import tv.stationbreak.core.playback.PlaybackTestData.video
import kotlin.time.Duration

/** A call that names a version is answered with that version alone (Jellyfin filters by MediaSourceId, #357). */
class PlaybackResolverVersionsTest {
    private val server = FakeMediaServer()
    private val item = ItemId("item1")
    private val caps: DeviceCapabilities = insigniaLike()

    /** Answers like Jellyfin's PlaybackInfo: only the requested version when the request names one, if [filters]. */
    private class VersionServer(
        private val fake: FakeMediaServer,
        private val filters: Boolean,
    ) : MediaServer by fake {
        override suspend fun playbackInfo(
            session: Session,
            item: ItemId,
            request: PlaybackRequest,
        ): ServerResult<PlaybackInfo> {
            val answer = fake.playbackInfo(session, item, request)
            val named = request.sourceId
            if (!filters || named == null || answer !is ServerResult.Success) return answer
            val info = answer.value
            return ServerResult.Success(
                PlaybackInfo(info.itemId, info.playSessionId, info.sources.filter { it.id == named }, info.streams),
            )
        }
    }

    private val spanish =
        source(streams = listOf(video(), audio(1), audio(2).copy(language = "spa")), defaultSubtitle = null)
    private val versionOne = spanish.copy(id = MediaSourceId("v1"))
    private val versionTwo = spanish.copy(id = MediaSourceId("v2"), name = "v2 fresh")
    private val versionThree = spanish.copy(id = MediaSourceId("v3"))

    private fun versions(filters: Boolean): PlaybackResolver {
        server.playbackInfoResult =
            ServerResult.Success(
                PlaybackInfo(item, PlaySessionId("ps1"), listOf(versionOne, versionTwo, versionThree), RecordingUrls()),
            )
        return PlaybackResolver(VersionServer(server, filters)) { caps }
    }

    private val overrideOnTwo = TrackChoice(MediaSourceId("v2"), TrackOverride(audioIndex = 2))

    private suspend fun PlaybackResolver.run(
        choice: TrackChoice?,
        preferences: TrackPreferences? = null,
        known: List<MediaSource> = emptyList(),
    ) = assertIs<ServerResult.Success<ResolvedPlayback>>(
        resolve(PlaybackTestData.session, item, Duration.ZERO, choice, false, preferences, known),
    ).value

    @Test
    fun anOverrideOnAFilteringServerKeepsEveryKnownVersionAndPlaysTheNamedOne() =
        runTest {
            val resolver = versions(filters = true)
            val first = resolver.run(choice = null)
            assertEquals(3, first.sources.size)
            val played = resolver.run(overrideOnTwo, known = first.sources)
            assertEquals(listOf("v1", "v2", "v3"), played.sources.map { it.id.value })
            assertEquals(MediaSourceId("v2"), played.media.id)
            assertEquals(2, played.chosenAudio?.index)
            assertEquals("v2 fresh", played.sources.single { it.id.value == "v2" }.name)
        }

    @Test
    fun theCarriedSecondCallOnAFilteringServerKeepsEveryVersionToo() =
        runTest {
            val resolver = versions(filters = true)
            val played = resolver.run(TrackChoice(MediaSourceId("v2")), TrackPreferences(audioLanguage = "es"))
            assertEquals(2, server.playbackInfoCalls.size)
            assertEquals(MediaSourceId("v2"), server.playbackInfoCalls[1].second.sourceId)
            assertEquals(listOf("v1", "v2", "v3"), played.sources.map { it.id.value })
            assertEquals(MediaSourceId("v2"), played.media.id)
            assertEquals(2, played.chosenAudio?.index)
        }

    @Test
    fun anOverrideWithNothingKnownTakesTheNarrowedAnswerAsItIs() =
        runTest {
            val played = versions(filters = true).run(overrideOnTwo)
            assertEquals(listOf("v2"), played.sources.map { it.id.value })
        }

    @Test
    fun anOverrideOnAServerThatDoesNotFilterKeepsTheFullAnswer() =
        runTest {
            val resolver = versions(filters = false)
            val played = resolver.run(overrideOnTwo, known = listOf(versionOne))
            assertEquals(listOf("v1", "v2", "v3"), played.sources.map { it.id.value })
            assertEquals(MediaSourceId("v2"), played.media.id)
        }

    @Test
    fun aFullAnswerShorterThanKnownReplacesIt() =
        runTest {
            val resolver = versions(filters = false)
            val gone = versionOne.copy(id = MediaSourceId("v0"))
            val played = resolver.run(overrideOnTwo, known = listOf(gone, versionOne, versionTwo, versionThree))
            assertEquals(listOf("v1", "v2", "v3"), played.sources.map { it.id.value })
        }

    @Test
    fun aNamedVersionTheAnswerLacksFallsBackEvenWhenKnownStillHasIt() =
        runTest {
            val resolver = versions(filters = false)
            server.playbackInfoResult =
                ServerResult.Success(
                    PlaybackInfo(item, PlaySessionId("ps1"), listOf(versionOne, versionThree), RecordingUrls()),
                )
            val played = resolver.run(overrideOnTwo, known = listOf(versionOne, versionTwo, versionThree))
            assertEquals(2, server.playbackInfoCalls.size)
            assertEquals(null, server.playbackInfoCalls[1].second.sourceId)
            assertEquals(listOf("v1", "v3"), played.sources.map { it.id.value })
        }
}
