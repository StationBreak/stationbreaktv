// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.emby

import kotlinx.coroutines.runBlocking
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.domain.errorOrNull
import tv.stationbreak.core.domain.getOrNull
import tv.stationbreak.core.model.CollectionMemberKind
import tv.stationbreak.core.model.ItemId
import tv.stationbreak.data.net.AdapterLog
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * Box sets, their members and the season ids, over `GET /emby/Users/{id}/Items`. embydemo (Emby 4.11) accepts the
 * `BoxSet` type and holds none, so the answers here are invented in the documented shape; it does honour
 * `MinDateLastSaved` as a filter, but how a box set's own date bumps is not proven (the adapter passes `changedSince`
 * as Jellyfin's does and the caller reconciles by [collectionIds]).
 */
class EmbyCollectionsTest {
    private val emby = FakeEmby()
    private val token = fake("token")
    private val session by lazy { testSession(emby.address, token = token) }
    private val logged = CopyOnWriteArrayList<String>()
    private val adapter = testAdapter(log = AdapterLog { logged += it })
    private val path = "/emby/Users/user1/Items"

    @AfterTest
    fun tearDown() = emby.close()

    private fun page(
        items: String,
        total: Int? = 2,
    ): String {
        val count = total?.let { ",\"TotalRecordCount\":$it" }.orEmpty()
        return "{\"Items\":[$items],\"StartIndex\":0$count}"
    }

    @Test
    fun collectionsPageBoxSetsFromAnyPlaceAndMapIdAndName() {
        val sets = "{\"Id\":\"b1\",\"Name\":\"Bond\",\"Type\":\"BoxSet\"},{\"Id\":\"b2\",\"Name\":\"Rocky\"}"
        emby.on("GET", path) { emby.json(page(sets)) }
        val result = runBlocking { adapter.collections(session, 0, 50, null) }.getOrNull()!!
        assertEquals(2, result.totalCount)
        assertEquals(listOf("b1" to "Bond", "b2" to "Rocky"), result.collections.map { it.id.value to it.name })
        val sent = emby.requests(path).single()
        assertEquals("BoxSet", sent.url.queryParameter("IncludeItemTypes"))
        assertEquals("true", sent.url.queryParameter("Recursive"))
        assertNull(sent.url.queryParameter("ParentId"))
        assertEquals("true", sent.url.queryParameter("EnableTotalRecordCount"))
        assertNull(sent.url.queryParameter("MinDateLastSaved"))
        assertEquals(token, sent.headers["X-Emby-Token"])
        assertTrue(token !in sent.url.toString())
    }

    @Test
    fun changedSinceBecomesMinDateLastSavedAndLaterPagesAskForNoTotal() {
        emby.on("GET", path) { emby.json(page("", total = null)) }
        val since = Instant.parse("2026-12-01T10:00:00.123456Z")
        val result = runBlocking { adapter.collections(session, 50, 50, since) }.getOrNull()!!
        assertNull(result.totalCount)
        val sent = emby.requests(path).single()
        assertEquals("2026-12-01T10:00:00.123Z", sent.url.queryParameter("MinDateLastSaved"))
        assertEquals("false", sent.url.queryParameter("EnableTotalRecordCount"))
        assertEquals("50", sent.url.queryParameter("StartIndex"))
    }

    @Test
    fun aFirstPageWithoutATotalIsAServerError() {
        emby.on("GET", path) { emby.json(page("", total = null)) }
        assertIs<MediaServerError.ServerError>(runBlocking { adapter.collections(session, 0, 50, null) }.errorOrNull())
    }

    @Test
    fun collectionIdsAndSeasonIdsAskForTheirTypeAndNoExtras() {
        emby.on("GET", path) { emby.json(page("{\"Id\":\"x1\"},{\"Id\":\"x2\"}")) }
        assertEquals(2, runBlocking { adapter.collectionIds(session, 0, 50) }.getOrNull()!!.ids.size)
        val ids = runBlocking { adapter.seasonIds(session, 0, 50) }.getOrNull()!!.ids
        assertEquals(listOf(ItemId("x1"), ItemId("x2")), ids)
        val (boxSets, seasons) = emby.requests(path)
        assertEquals("BoxSet", boxSets.url.queryParameter("IncludeItemTypes"))
        assertEquals("Season", seasons.url.queryParameter("IncludeItemTypes"))
        assertEquals("false", seasons.url.queryParameter("EnableImages"))
        assertEquals("false", seasons.url.queryParameter("EnableUserData"))
    }

    @Test
    fun membersAreTheDirectChildrenWithTheirKindsMapped() {
        emby.on("GET", path) {
            emby.json(
                page(
                    listOf("Movie", "Episode", "Series", "Season", "BoxSet", "Photo")
                        .withIndex()
                        .joinToString(",") { (i, t) -> "{\"Id\":\"m$i\",\"Type\":\"$t\",\"Name\":\"ignored\"}" },
                    total = 6,
                ),
            )
        }
        val result = runBlocking { adapter.collectionMembers(session, ItemId("b1"), 0, 50) }.getOrNull()!!
        assertEquals(
            listOf(
                CollectionMemberKind.Movie,
                CollectionMemberKind.Episode,
                CollectionMemberKind.Series,
                CollectionMemberKind.Season,
                CollectionMemberKind.Collection,
                CollectionMemberKind.Other,
            ),
            result.members.map { it.kind },
        )
        val sent = emby.requests(path).single()
        assertEquals("b1", sent.url.queryParameter("ParentId"))
        assertNull(sent.url.queryParameter("Recursive"))
    }

    @Test
    fun aBadPageIsRefusedBeforeAnyRequest() {
        assertFailsWith<IllegalArgumentException> { runBlocking { adapter.collections(session, -1, 50, null) } }
        assertFailsWith<IllegalArgumentException> { runBlocking { adapter.collectionIds(session, 0, 0) } }
        assertTrue(emby.requests(path).isEmpty())
    }

    @Test
    fun noUrlTokenOrNameReachesTheLog() {
        emby.on("GET", path) { emby.json(page("{\"Id\":\"b1\",\"Name\":\"Secret Name\"}", total = 1)) }
        runBlocking {
            adapter.collections(session, 0, 50, null)
            adapter.collectionIds(session, 0, 50)
            adapter.collectionMembers(session, ItemId("b1"), 0, 50)
        }
        emby.on("GET", path) { emby.status(401) }
        runBlocking { adapter.collections(session, 0, 50, null) }
        val text = logged.joinToString("\n")
        assertTrue(token !in text && "Secret Name" !in text && "127.0.0.1" !in text && "/emby" !in text)
    }
}
