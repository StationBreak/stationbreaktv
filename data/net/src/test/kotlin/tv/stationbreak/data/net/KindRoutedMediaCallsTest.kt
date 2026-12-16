// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.data.net

import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import tv.stationbreak.core.model.AccessToken
import tv.stationbreak.core.model.Scheme
import tv.stationbreak.core.model.ServerAddress
import tv.stationbreak.core.model.ServerId
import tv.stationbreak.core.model.ServerInfo
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.ServerVersion
import tv.stationbreak.core.model.Session
import tv.stationbreak.core.model.UserId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class KindRoutedMediaCallsTest {
    /** Records, per request, the token of the session its adapter was shown (null for none). */
    private class Recording(
        val seenTokens: MutableList<AccessToken?> = mutableListOf(),
    ) : MediaClientSource {
        override fun mediaCallFactory(currentSession: () -> Session?) =
            Call.Factory { request ->
                seenTokens += currentSession()?.token
                OkHttpClient().newCall(request)
            }
    }

    private val jellyfin = Recording()
    private val emby = Recording()
    private var current: Session? = null
    private val request = Request.Builder().url("http://media.invalid/v/master.m3u8").build()

    private fun sessionOf(
        kind: ServerKind,
        token: String,
    ) = Session(
        UserId("u1"),
        AccessToken(token),
        ServerInfo("Home", ServerId("abc"), ServerVersion(12, 2, 0), kind),
        ServerAddress(Scheme.Http, "media.invalid", 80, ""),
        null,
        false,
    )

    private fun routed(vararg registered: Pair<ServerKind, MediaClientSource>) =
        KindRoutedMediaCalls(registered.toMap(), ServerKind.Jellyfin) { current }

    @Test
    fun aSessionGoesToTheFactoryOfItsOwnKindOnly() {
        val calls = routed(ServerKind.Jellyfin to jellyfin, ServerKind.Emby to emby)

        current = sessionOf(ServerKind.Emby, "emby-token")
        calls.newCall(request)
        current = sessionOf(ServerKind.Jellyfin, "jf-token")
        calls.newCall(request)

        assertEquals(listOf<AccessToken?>(AccessToken("jf-token")), jellyfin.seenTokens)
        assertEquals(listOf<AccessToken?>(AccessToken("emby-token")), emby.seenTokens)
    }

    @Test
    fun theSessionIsReadAgainForEveryRequest() {
        val calls = routed(ServerKind.Jellyfin to jellyfin, ServerKind.Emby to emby)

        current = sessionOf(ServerKind.Jellyfin, "one")
        calls.newCall(request)
        current = sessionOf(ServerKind.Jellyfin, "two")
        calls.newCall(request)
        current = null
        calls.newCall(request)

        assertEquals(listOf<AccessToken?>(AccessToken("one"), AccessToken("two"), null), jellyfin.seenTokens)
    }

    @Test
    fun aSessionOfAnUnregisteredKindNeverShowsItsTokenToAnyAdapter() {
        val calls = routed(ServerKind.Jellyfin to jellyfin)

        current = sessionOf(ServerKind.Emby, "emby-token")
        calls.newCall(request)

        assertEquals(listOf<AccessToken?>(null), jellyfin.seenTokens)
    }

    @Test
    fun noSessionMeansTheAdapterIsShownNoSessionEither() {
        val calls = routed(ServerKind.Jellyfin to jellyfin, ServerKind.Emby to emby)

        current = null
        calls.newCall(request)

        assertEquals(listOf<AccessToken?>(null), jellyfin.seenTokens)
        assertEquals(emptyList<AccessToken?>(), emby.seenTokens)
        assertNull(current)
    }

    @Test
    fun theSessionlessKindMustBeRegistered() {
        assertFailsWith<IllegalArgumentException> { routed(ServerKind.Emby to emby) }
    }
}
