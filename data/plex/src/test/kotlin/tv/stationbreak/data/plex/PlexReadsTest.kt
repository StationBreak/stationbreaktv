// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.plex

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import okio.Buffer
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.QuickConnectState
import tv.stationbreak.core.domain.ResolvedServer
import tv.stationbreak.core.domain.ServerResult
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.DeviceCapabilities
import tv.stationbreak.core.model.ItemLogo
import tv.stationbreak.core.model.Library
import tv.stationbreak.core.model.LibraryKind
import tv.stationbreak.core.model.MediaSourceId
import tv.stationbreak.core.model.PlaySessionId
import tv.stationbreak.core.model.PlaybackReport
import tv.stationbreak.core.model.PlaybackRequest
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.ServerVersion
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.UserId
import tv.stationbreak.data.net.AdapterLog
import tv.stationbreak.data.net.AddressProbe
import tv.stationbreak.data.net.NumericIds
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val SECTIONS =
    """{"MediaContainer":{"size":2,"Directory":[
        {"key":"1","type":"movie","title":"Movies"},{"key":"2","type":"show","title":"Shows"}]}}"""

// A section's `all` listing with nothing in it but its total, which is all these routing tests need.
private const val EMPTY_LIST = """{"MediaContainer":{"size":0,"totalSize":0,"Metadata":[]}}"""

private typealias Discover = suspend (AccessToken) -> ServerResult<List<PlexChosenServer>>

/** The port's library reads as `PlexMediaServer` serves them: through the call layer, to the session's server only. */
class PlexReadsTest {
    private val plexTv = FakePlexTv { json("{}") }
    private val server: FakePlexTv = FakePlexTv { sectionsOrEmptyList() }
    private val machine = ServerId("machine-1")
    private val serverRaw = fake("server")
    private val freshRaw = fake("fresh")
    private val userRaw = fake("user")
    private val secrets = MemorySecrets()
    private var chosen: List<PlexChosenServer> = emptyList()

    private val tokens = PlexUserTokens(secrets)
    private val discover: Discover = { ServerResult.Success(chosen) }
    private val log = AdapterLog.NONE
    private var probed = 0
    private val probe =
        AddressProbe { address ->
            probed++
            ServerResult.Success(ResolvedServer(address, info(machine, ServerKind.Plex)))
        }
    private val fast = PlexPinLimits(20.milliseconds, 5.seconds)
    private val signIn = PlexSignIn(PlexTvClient(plexTv.transport()), fast, log, tokens, discover)
    private val asked = mutableListOf<ServerAddress>()
    private val calls =
        PlexAuthorizedCall(
            { address ->
                asked += address
                if (address == server.address) server.transport() else plexTv.transport()
            },
            probe,
            log,
            PlexServerRefresher(tokens, discover),
        )
    private val plex = PlexMediaServer(signIn, calls)

    private val ownKey = PlexUserTokens.keyFor(machine, UserId("plex-account"))

    private fun refused() = server.log.last().headers["X-Plex-Token"] == serverRaw

    // Plex's one /library/sections answer, and an empty section listing for everything below it.
    private fun sectionsOrEmptyList(): MockResponse =
        json(
            if (server.log
                    .last()
                    .url.encodedPath == "/library/sections"
            ) {
                SECTIONS
            } else {
                EMPTY_LIST
            },
        )

    @AfterTest
    fun close() {
        plexTv.close()
        server.close()
    }

    private fun info(
        id: ServerId,
        kind: ServerKind,
    ) = ServerInfo("Home", id, ServerVersion(1, 41, 3), kind)

    private fun session(
        token: String = serverRaw,
        kind: ServerKind = ServerKind.Plex,
    ) = Session(UserId("plex-account"), AccessToken(token), info(machine, kind), server.address, null, false)

    private val movies = Library(NumericIds.fromWire("1"), "Movies", LibraryKind.Movies)

    @Test
    fun aPlexSessionReadsLibrariesFromItsServerWithTheServerTokenAndNeverFromPlexTv() =
        runBlocking {
            val libraries = (plex.libraries(session()) as ServerResult.Success).value

            assertEquals(listOf(movies.id, shows.id), libraries.map { it.id })
            assertEquals(
                "/library/sections",
                server.log
                    .single()
                    .url.encodedPath,
            )
            assertEquals(serverRaw, server.log.single().headers["X-Plex-Token"])
            assertEquals(listOf(server.address), asked)
            assertTrue(plexTv.log.isEmpty())
        }

    private val shows = Library(NumericIds.fromWire("2"), "Shows", LibraryKind.TvShows)

    // Every read of the port that the Plex adapter serves, as a call on a session.
    private val reads: List<suspend (Session) -> ServerResult<*>> =
        listOf(
            { plex.libraries(it) },
            { plex.existingLibraryIds(it, setOf(movies.id)) },
            { plex.items(it, movies, 0, 5) },
            { plex.libraryItems(it, movies, 0, 5, null) },
            { plex.libraryItemIds(it, movies, 0, 5) },
            { plex.librarySeries(it, shows, 0, 5, null) },
            { plex.librarySeriesIds(it, shows, 0, 5) },
            { plex.seriesById(it, NumericIds.fromWire("9")) },
            { plex.seasonIds(it, 0, 5) },
            { plex.collections(it, 0, 5, null) },
            { plex.collectionIds(it, 0, 5) },
            { plex.collectionMembers(it, NumericIds.fromWire("9"), 0, 5) },
        )

    @Test
    fun everyReadGoesToTheServerWithTheServerTokenAndToPlexTvNever() =
        runBlocking {
            val results = reads.map { it(session()) }

            assertTrue(results.all { it is ServerResult.Success }, "results: $results")
            val paths = server.log.map { it.url.encodedPath }
            assertEquals(
                listOf(
                    "/library/sections",
                    "/library/sections",
                    "/library/sections/1/all",
                    "/library/sections/1/all",
                    "/library/sections/1/all",
                    "/library/sections/2/all",
                    "/library/sections/2/all",
                    "/library/metadata/9",
                ),
                paths.take(8),
            )
            // seasonIds walks the show section for its seasons (type 3), after reading the sections.
            assertEquals("/library/sections", paths[8])
            val seasons = server.log.filter { it.url.queryParameter("type") == "3" }
            assertEquals(listOf("/library/sections/2/all"), seasons.map { it.url.encodedPath }.distinct())
            assertTrue(server.log.all { it.headers["X-Plex-Token"] == serverRaw })
            assertEquals(setOf(server.address), asked.toSet())
            assertTrue(plexTv.log.isEmpty())
        }

    @Test
    fun aSessionThatIsNotPlexGetsNoRequestAtAll() =
        runBlocking {
            val notPlex = session(kind = ServerKind.Jellyfin)
            for (read in reads) {
                assertEquals(ServerResult.Failure(MediaServerError.NotAMediaServer()), read(notPlex))
            }
            assertTrue(server.log.isEmpty() && plexTv.log.isEmpty() && asked.isEmpty())
        }

    private val playRequest =
        PlaybackRequest(
            DeviceCapabilities(setOf("mkv"), emptyList(), setOf("aac"), emptySet(), 2),
            0.seconds,
            audioIndex = null,
            subtitleIndex = null,
            forceTranscode = false,
        )

    @Test
    fun playbackCallsGoToThePlexServerWithItsTokenAndNothingIsSentForAnotherKind() =
        runBlocking {
            server.reply = { json("""{"MediaContainer":{"Metadata":[{"Media":[{"id":1,"Part":[{"id":2}]}]}]}}""") }
            val info = plex.playbackInfo(session(), NumericIds.fromWire("7"), playRequest) as ServerResult.Success
            val stopped = plex.stopEncoding(session(), checkNotNull(info.value.playSessionId))

            assertEquals(ServerResult.Success(Unit), stopped)
            assertEquals(
                listOf("/video/:/transcode/universal/decision", "/video/:/transcode/universal/stop"),
                server.log.map { it.url.encodedPath },
            )
            assertTrue(server.log.all { it.headers["X-Plex-Token"] == serverRaw })
            server.log.clear()

            val notPlex = session(kind = ServerKind.Jellyfin)
            val refused = ServerResult.Failure(MediaServerError.NotAMediaServer())
            assertEquals(refused, plex.playbackInfo(notPlex, NumericIds.fromWire("7"), playRequest))
            assertEquals(refused, plex.stopEncoding(notPlex, PlaySessionId("p1")))
            assertTrue(server.log.isEmpty() && plexTv.log.isEmpty())
        }

    @Test
    fun aRefusedServerTokenIsRefreshedThroughTheUserTokenAndTheReadRetried() =
        runBlocking {
            secrets.values[ownKey] = userRaw
            chosen =
                listOf(PlexChosenServer(info(machine, ServerKind.Plex), server.address, AccessToken(freshRaw), false))
            server.reply = { if (refused()) status(401) else sectionsOrEmptyList() }

            val result = plex.libraries(session())

            assertTrue(result is ServerResult.Success)
            assertEquals(listOf(serverRaw, freshRaw), server.log.map { it.headers["X-Plex-Token"] })
            assertTrue(plexTv.log.isEmpty())
        }

    @Test
    fun aSecondRefreshStillFindsTheUserTokenAndRevokeClearsTheOneRecordAfterRefreshes() =
        runBlocking {
            val secondRaw = fake("second")
            secrets.values[ownKey] = userRaw
            chosen =
                listOf(PlexChosenServer(info(machine, ServerKind.Plex), server.address, AccessToken(freshRaw), false))
            var accepted = freshRaw
            server.reply = {
                if (server.log.last().headers["X-Plex-Token"] == accepted) sectionsOrEmptyList() else status(401)
            }
            assertTrue(plex.libraries(session()) is ServerResult.Success)

            // The server rotates its token again: the refresh reads the record by the session the caller holds.
            accepted = secondRaw
            chosen =
                listOf(PlexChosenServer(info(machine, ServerKind.Plex), server.address, AccessToken(secondRaw), false))
            assertTrue(plex.libraries(session()) is ServerResult.Success)

            plex.revoke(session())
            assertTrue(secrets.values.isEmpty())
        }

    @Test
    fun withNoUserTokenOnRecordARefusedTokenIsSessionExpired() =
        runBlocking {
            server.reply = { status(401) }

            val result = plex.libraries(session())

            assertTrue((result as ServerResult.Failure).error is MediaServerError.SessionExpired)
            assertEquals(1, server.log.size)
        }

    @Test
    fun revokeMakesTheSessionsTokenUnclearedAgain() =
        runBlocking {
            plex.libraries(session())
            plex.revoke(session())
            plex.libraries(session())

            // The first call probed and bound the token; after revoke the next one probes again before sending.
            assertEquals(2, probed)
        }

    private fun refresher() = PlexServerRefresher(tokens, discover)

    private fun listed(
        id: ServerId = machine,
        at: ServerAddress = server.address,
    ) = listOf(PlexChosenServer(info(id, ServerKind.Plex), at, AccessToken(freshRaw), false))

    @Test
    fun theRefresherGivesTheSameServerAtTheSameAddressItsNewToken() =
        runBlocking {
            secrets.values[ownKey] = userRaw
            chosen = listed()

            assertEquals(AccessToken(freshRaw), refresher().refresh(session())?.token)
        }

    @Test
    fun theRefresherGivesNothingWithoutAUserTokenOrForAnotherServerOrAddress() =
        runBlocking {
            chosen = listed()
            assertEquals(null, refresher().refresh(session()))

            secrets.values[ownKey] = userRaw
            chosen = listed(id = ServerId("other"))
            assertEquals(null, refresher().refresh(session()))

            chosen =
                listed(
                    at =
                        tv.stationbreak.core.model
                            .ServerAddress(Scheme.Https, "elsewhere.example.net", 443),
                )
            assertEquals(null, refresher().refresh(session()))
        }

    @Test
    fun aClientHandedAnotherTokenGetsNoRequestAtAll() =
        runBlocking {
            val sender = PlexSessionSender(calls, session())

            val result = sender.send(PlexEndpoint.sections(), AccessToken(userRaw))

            assertEquals(ServerResult.Failure(MediaServerError.Unknown()), result)
            assertTrue(server.log.isEmpty() && plexTv.log.isEmpty() && probed == 0)
        }

    @Test
    fun aSessionFromTheLinkIsBoundSoItsFirstReadNeedsNoProbe() =
        runBlocking {
            chosen = listed()
            plexTv.reply = { json("""{"id":7,"code":"ab12","authToken":"$userRaw","clientIdentifier":"x"}""") }

            val states = plex.quickConnect(plexTv.address, null).toList()
            val session = (states.last() as QuickConnectState.SignedIn).session
            plex.libraries(session)

            assertEquals(0, probed)
            assertEquals(freshRaw, server.log.single().headers["X-Plex-Token"])
        }

    @Test
    fun detailsAndLogoGoToTheSessionsServerOnlyAndAreRefusedForAnotherKind() =
        runBlocking {
            val logo = ItemLogo(NumericIds.fromWire("7"), "1")
            server.reply = { json("""{"MediaContainer":{"Metadata":[{"ratingKey":"7"}]}}""") }
            assertTrue(plex.itemDetails(session(), NumericIds.fromWire("7")) is ServerResult.Success)
            server.reply = { imageOf(byteArrayOf(1)) }
            assertTrue(plex.logo(session(), logo, 100) is ServerResult.Success)

            val paths = server.log.map { it.url.encodedPath }
            assertEquals(listOf("/library/metadata/7", "/library/metadata/7/clearLogo/1"), paths)
            assertTrue(server.log.all { it.headers["X-Plex-Token"] == serverRaw })
            assertEquals(setOf(server.address), asked.toSet())
            assertTrue(plexTv.log.isEmpty())

            val notPlex = session(kind = ServerKind.Jellyfin)
            val refusal = ServerResult.Failure(MediaServerError.NotAMediaServer())
            assertEquals(refusal, plex.itemDetails(notPlex, NumericIds.fromWire("7")))
            assertEquals(refusal, plex.logo(notPlex, logo, 100))
            assertEquals(2, server.log.size)
        }

    private fun imageOf(bytes: ByteArray) =
        MockResponse
            .Builder()
            .code(200)
            .addHeader("Content-Type", "image/png")
            .body(Buffer().write(bytes))
            .build()

    @Test
    fun reportsAndWatchedStateGoToTheSessionsServerOnlyAndAreRefusedForAnotherKind() =
        runBlocking {
            val report = PlaybackReport(NumericIds.fromWire("7"), MediaSourceId("11"), null, 5.seconds)
            server.reply = { json("""{"MediaContainer":{"Metadata":[{"ratingKey":"7","duration":1000}]}}""") }
            assertTrue(plex.reportStart(session(), report) is ServerResult.Success)
            assertTrue(plex.reportProgress(session(), report) is ServerResult.Success)
            assertTrue(plex.reportStopped(session(), report, false) is ServerResult.Success)
            assertTrue(plex.userData(session(), NumericIds.fromWire("7")) is ServerResult.Success)
            assertTrue(plex.markPlayed(session(), NumericIds.fromWire("7")) is ServerResult.Success)

            val sent = server.log.size
            assertTrue(server.log.all { it.headers["X-Plex-Token"] == serverRaw })
            assertEquals(setOf(server.address), asked.toSet())
            assertTrue(plexTv.log.isEmpty())

            val notPlex = session(kind = ServerKind.Jellyfin)
            val refusal = ServerResult.Failure(MediaServerError.NotAMediaServer())
            assertEquals(refusal, plex.reportStart(notPlex, report))
            assertEquals(refusal, plex.reportProgress(notPlex, report))
            assertEquals(refusal, plex.reportStopped(notPlex, report, false))
            assertEquals(refusal, plex.userData(notPlex, NumericIds.fromWire("7")))
            assertEquals(refusal, plex.markPlayed(notPlex, NumericIds.fromWire("7")))
            assertEquals(sent, server.log.size)
        }
}
