// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby.contract

import okhttp3.Request
import org.junit.jupiter.api.Test
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.DeviceCapabilities
import tv.stationbreak.core.model.ItemKind
import tv.stationbreak.core.model.PlaybackRequest
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration

/** Playback info and the header-only stream read for a movie and an episode, on the contract suite's rules. */
class EmbyContractPlaybackTest : EmbyContractBase() {
    @Test
    fun aMovieAndAnEpisodeGivePlaybackInfoAndTheHeaderAloneReadsTheirStream() =
        withSession { server, session ->
            val libraries = (call { server.libraries(session) } as ServerResult.Success).value
            val items =
                libraries.flatMap { library ->
                    (call { server.libraryItems(session, library, 0, PAGE, null) } as? ServerResult.Success)
                        ?.value
                        ?.items
                        .orEmpty()
                }
            val kinds = listOf(ItemKind.Movie, ItemKind.Episode)
            val playable = kinds.mapNotNull { kind -> items.firstOrNull { it.kind == kind } }
            assertEquals(kinds, playable.map { it.kind }, "the demo has a movie and an episode")
            val request = PlaybackRequest(CAPABILITIES, Duration.ZERO, null, null, forceTranscode = false)
            val media = server.mediaCallFactory { session }
            playable.forEach { item ->
                val info =
                    (call { server.playbackInfo(session, item.id, request) } as? ServerResult.Success)?.value
                        ?: error("step 'playbackInfo ${item.kind}'")
                val playSession = info.playSessionId ?: error("step 'playSessionId ${item.kind}'")
                assertTrue(info.sources.isNotEmpty(), "sources")
                val source = info.sources.first()
                val master = info.streams.hls(source, null, null, CAPABILITIES, forceTranscode = false)
                media.newCall(Request.Builder().url(master).build()).execute().use {
                    assertEquals(HTTP_OK, it.code, "step 'master playlist ${item.kind}'")
                    assertTrue(it.body.string().startsWith("#EXTM3U"), "a playlist")
                }
                assertIs<ServerResult.Success<Unit>>(
                    call { server.stopEncoding(session, playSession) },
                    "step 'stopEncoding'",
                )
            }
        }

    private companion object {
        const val PAGE = 25
        const val HTTP_OK = 200
        const val STEREO = 2
        val CAPABILITIES = DeviceCapabilities(setOf("mp4"), emptyList(), setOf("aac"), emptySet(), STEREO)
    }
}
