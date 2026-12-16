// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.onboarding.server

import org.junit.Assert.assertEquals
import org.junit.Test
import tv.stationbreak.core.domain.MediaServerError
import tv.stationbreak.core.model.ServerKind
import tv.stationbreak.core.model.ServerVersion
import tv.stationbreak.feature.onboarding.R
import tv.stationbreak.feature.onboarding.ServerProduct
import tv.stationbreak.feature.onboarding.signin.SignInCopy
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

/** Every error's message and details line, formatted with the arguments the screens pass, leaves no `%` behind. */
class ErrorCopyFormatTest {
    private val templates: Map<String, String> =
        DocumentBuilderFactory
            .newInstance()
            .newDocumentBuilder()
            .parse(File("src/main/res/values/strings.xml"))
            .getElementsByTagName("string")
            .let { nodes -> (0 until nodes.length).map { nodes.item(it) } }
            .associate { it.attributes.getNamedItem("name").nodeValue to it.textContent }

    private val names: Map<Int, String> = R.string::class.java.fields.associate { it.getInt(null) to it.name }

    private fun template(id: Int) = templates.getValue(names.getValue(id))

    @Suppress("SpreadOperator") // String.format takes its arguments as a vararg.
    @Test
    fun everyMessageAndDetailsLineIsFullyFormattedForBothProducts() {
        val unformatted = mutableListOf<String>()
        for (kind in listOf(ServerKind.Jellyfin, ServerKind.Emby)) {
            val product = templates.getValue(names.getValue(ServerProduct.nameRes(kind)))
            for ((type, copy) in ErrorCopyTable.entries) {
                val messageArgs = ErrorCopyTable.messageFormatArgs(errorOf(type), product).toTypedArray()
                val message = String.format(Locale.ROOT, template(copy.message), *messageArgs)
                val details = template(copy.details)
                if ('%' in message || '%' in details) unformatted += "${type.simpleName}: $message | $details"
            }
        }
        assertEquals(emptyList<String>(), unformatted)
    }

    // The approved wording (#1351), word for word: the same neutral words for both products where they name none.
    @Suppress("SpreadOperator")
    @Test
    fun theApprovedWordsForBothProducts() {
        fun say(
            kind: ServerKind,
            error: MediaServerError,
        ): Pair<String, String> {
            val product = templates.getValue(names.getValue(ServerProduct.nameRes(kind)))
            val copy = ErrorCopyTable.copyFor(error)
            val message = ErrorCopyTable.messageFormatArgs(error, product).toTypedArray()
            return String.format(Locale.ROOT, template(copy.message), *message) to template(copy.details)
        }
        val notOne = MediaServerError.NotAMediaServer()
        // Phil's words: neutral, naming neither product, and the same for both servers.
        val neutral =
            "Nothing at that address looks like a supported media server. Check the address and the port." to
                "Server Not Found"
        assertEquals(neutral, say(ServerKind.Emby, notOne))
        assertEquals(neutral, say(ServerKind.Jellyfin, notOne))
        assertEquals("Unable to Authenticate", say(ServerKind.Emby, MediaServerError.HttpUnauthorized()).second)
        assertEquals(
            "This Emby server is version 4.7.14. StationBreak needs 4.8 or newer, so the server needs updating.",
            say(ServerKind.Emby, MediaServerError.UnsupportedVersion(ServerVersion(4, 7, 14), 4, 8)).first,
        )
        assertEquals(
            "This Jellyfin server is version 11.0.0. StationBreak needs 12.0 or newer, so the server needs updating.",
            say(ServerKind.Jellyfin, MediaServerError.UnsupportedVersion(ServerVersion(11, 0, 0), 12)).first,
        )
        assertEquals(
            "This Emby server hasn’t finished its first-time setup. Finish setup in a web browser, then try again.",
            say(ServerKind.Emby, MediaServerError.ServerNotSetUp()).first,
        )
    }

    /**
     * `FieldError`, the server address field, and sign-in's username field, Quick Connect disabled notice and session
     * ended notice show `stringResource(copy.message)` with no arguments (#853). A placeholder in one of these copies
     * would reach the screen as a literal `%1$s`: route that site through `messageText` before adding one.
     */
    @Test
    fun copiesShownWithoutArgumentsHaveNoPlaceholder() {
        val shownWithoutArguments =
            mapOf(
                "blankAddress" to ErrorCopyTable.blankAddress,
                "blankUsername" to SignInCopy.blankUsername,
                "InvalidAddress" to ErrorCopyTable.copyFor(MediaServerError.InvalidAddress()),
                "QuickConnectDisabled" to ErrorCopyTable.copyFor(MediaServerError.QuickConnectDisabled()),
                // The only errors launch routing hands sign-in as SessionEnded (SessionRepository's fatal ones).
                "SessionExpired" to ErrorCopyTable.copyFor(MediaServerError.SessionExpired()),
                "ServerMismatch" to ErrorCopyTable.copyFor(MediaServerError.ServerMismatch()),
            )
        val withPlaceholder =
            shownWithoutArguments.filterValues { '%' in template(it.message) }.map { (name, copy) ->
                "$name: ${template(copy.message)}"
            }
        assertEquals(emptyList<String>(), withPlaceholder)
    }

    private fun errorOf(type: Class<*>): MediaServerError =
        if (type == MediaServerError.UnsupportedVersion::class.java) {
            MediaServerError.UnsupportedVersion(ServerVersion(10, 11, 8), 12)
        } else {
            type.getDeclaredConstructor().newInstance() as MediaServerError
        }
}
