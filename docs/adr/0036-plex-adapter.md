# ADR-0036: Plex adapter behind the `MediaServer` port

- **Status:** Accepted 2026-12-16
- **Date:** 2026-12-15
- **Decided by:** Phil Critchfield (accepted 2026-12-16; the calls marked "default" are reversible)
- **Issue:** [#44](https://github.com/StationBreak/stationbreaktv/issues/44) (F5.7)
- **Builds on:** [ADR-0005](0005-jellyfin-client.md) (the port, one pinned OkHttp client), [ADR-0028](0028-rating-tiers.md)
  (rating map and tiers), the Emby adapter (#43, `:data:emby`, `:data:net`)

## Context

`ServerKind` already has `Plex`. A Plex adapter is a third `MediaServer` implementation, `:data:plex`, registered by the
router unless its switch is turned off (it was default-off until #1704), the same rule as Emby. Plex differs from Jellyfin and Emby in four ways that
the port must absorb: sign-in goes through plex.tv, not the server; one account reaches many servers by several
addresses; the API is XML-first with JSON on request; and the user's token is not the server's token.

Plex's reference is [developer.plex.tv/pms](https://developer.plex.tv/pms/) (Plex Media Server API, with its
"Authenticating with Plex" and "Talking to PMS" sections) and the Plex staff post
[Authenticating with Plex](https://forums.plex.tv/t/authenticating-with-plex/609370). No call here comes from memory or
from a third-party library. Every endpoint below was read in those two pages on 2026-12-15, or is marked **to verify
on a real server** and is not built until it is. Two calls (stop transcode, unscrobble) are not in the pages and were observed
on a real server (#1505). The pages are documentation, not a record of a real server's answers.

## Decision

**1. Module.** `:data:plex` implements `MediaServer` and reuses `:data:net` (pinned client, scheme and probe helpers,
`KindRoutedMediaCalls`). No Plex SDK and no new HTTP stack (ADR-0005): none is used, and the endpoints are few. JSON only (`Accept: application/json`), through kotlinx.serialization. Every request carries the
documented client headers (`X-Plex-Client-Identifier`, `X-Plex-Product`, `X-Plex-Version`, `X-Plex-Platform`,
`X-Plex-Device`), and the token in `X-Plex-Token` as a header (never on a credential-free probe such as `GET /identity`, which goes to
candidate hosts before one is chosen), never in a URL we build (the port's R2 rule). The client
identifier (not a credential, but a stable id sent to every candidate host) is generated once per install, is global (plex.tv sign-in needs it before any server record), and is stored
with the app's settings.

**2. Sign-in: plex.tv PIN link.** There is no password sign-in and no Quick Connect; this maps to the port's
`quickConnect` flow (`CodeIssued`, `Waiting`, `SignedIn`, `Expired`, `Denied`). `signIn` with a password returns a typed
"not supported on Plex" error, and the Kids PIN recovery that needs a server password is off, as on Emby.
- Create a PIN: `POST https://plex.tv/api/v2/pins` with `X-Plex-Client-Identifier` and `X-Plex-Product`. The answer's
  `id` and `code` are kept. A TV has no browser, so the **4-character** PIN (the docs call it 4-digit; a real server's was letters; no `strong=true`) is shown on screen and the
  user enters it at `https://plex.tv/link/` on a phone (the docs give `https://plex.tv/link/?pin=<code>` for such PINs) (the docs: "For 4-digit pins, you need to use the link
  page"). The `strong=true` PIN is for apps that open `https://app.plex.tv/auth#?clientID=...&code=...`; we do not use it.
- Poll `GET https://plex.tv/api/v2/pins/<id>` about once a second (the docs' polling rate). A non-null `authToken` is
  the user token. The client-side limit is the port's 5 minutes; a PIN lives 900 seconds (`expiresIn`, seen on a real server, #1505), so the 5-minute limit fires first and `Expired` also
  covers a poll that says the PIN is gone (**to verify**).
- Check the stored **user** token with `GET https://plex.tv/api/v2/user`: 200 valid, 401 invalid, anything else (or no network)
  is not "invalid" and must not discard the token. This is `resume`. The same call, read once when the PIN is claimed, gives
  the account: its `id` is an integer (seen on a real server, read-only, #1505) and is the session's user id, so a restore
  and a re-link as the same account agree; a missing, non-integer or non-positive `id` fails the sign-in.
  Debug-only, behind the default-off switch: a session stored under the old placeholder id keeps working, but a re-link as
  the real id is a new account to the library cache (rows are keyed by user id), so it syncs again; no release build has one.
- Plex also documents JWT tokens (a signed device key exchanged for a token). Not used in v1: default is the plain user
  token, stored in the install's secret store (one user-token record per server and plex.tv account, so a re-link as the same account replaces it and a second account keeps its own, #1565; two sessions of the same account on one server share the record, so revoking one clears it for both, and a re-link replaces the old session anyway). Revisit if Plex retires long-lived tokens.
- `revoke` is best effort (the token is deleted from the device either way); the endpoint to sign a device out is **to
  verify**: developer.plex.tv/pms (read 2026-12-18) documents none on plex.tv. Its one sign-out call, `DELETE /myplex/account` on the
  *server*, unclaims the whole server from its plex.tv account and is never used for a TV's sign-out. Until the
  endpoint is verified (#1505), `revoke` sends nothing and reports `NotSupported`, so sign-out copy says the server
  could not be told and never claims a server-side revoke. The `StoredSession` and the token follow the existing
  secret store; nothing is logged.

**3. Server discovery.** After sign-in, `GET https://clients.plex.tv/api/v2/resources?includeHttps=1&includeRelay=1&includeIPv6=1`
(with `X-Plex-Token`) lists the account's servers: each with its own `accessToken` and a list of connections. The adapter
keeps only entries that are servers. A real server's answer (#1505) lists the server with `provides: server`, `owned`, its own
`accessToken`, and connections: one public https (port 443, neither local nor relay) and two local `*.plex.direct` https. `discover(input)` for Plex means "the account's servers" (no typed address in the
normal case); typing an address stays possible for a server reached directly, probed by `GET /identity`
(`machineIdentifier`, `version`, no auth). The server ID of `ServerInfo` is `machineIdentifier`.
- Connection choice follows the docs: prefer connections marked local, then remote, and `relay` only as a last resort
  (bandwidth is limited). Each candidate is probed with a credential-free `GET /identity` before it is stored, and the probe's `machineIdentifier`
  must equal the `resources` entry's, else the connection is rejected before any token is sent (a typed address is
  matched to a listed server by this same check only; `machineIdentifier` is public, so the check catches a misdirected
  address, not a host that copies the id: over https the certificate stops that, on an acknowledged `http` address nothing
  does; at most 12 connections are probed per discovery); the `*.plex.direct`
  hostnames are plain HTTPS and chain to a public CA, so the system trust store works and no pin is needed (**to verify
  on a real server**). A local `http://` connection is used only when the user acknowledges cleartext for that address (the user acknowledges cleartext for that exact address, the existing rule of ADR-0005 and the port; the answer is kept per address and
  asked again if the address changes); otherwise the
  HTTPS `*.plex.direct` form of it is used. A relay connection is flagged so the UI can say so (default: allowed, shown as "relayed").
- **Two tokens.** The user token goes to plex.tv only. The server's `accessToken` goes to that server only. A session
  holds the server token; the user token is the other record above, used only to re-read `resources`, and is what `resume` validates (a server token is never sent to plex.tv). `revoke` and sign-out
  delete both. The server token may go only to the host of the connection chosen for that server (a `*.plex.direct` address, a
  direct address, or Plex's relay host); the cross-origin credential stripper in `:data:net` drops it for any other host,
  and its allow-list for Plex is exactly that chosen connection's origin (for a relay, the one relay origin `resources`
  gave for that connection). The user token goes only to `plex.tv` and `clients.plex.tv`, and any redirect to another
  host drops it. If a server answers 401, the adapter re-reads `resources` with the user token for a fresh server token
  once, then fails as `SessionExpired`. A typed direct address has no server token from the PIN flow: it is accepted only
  when `resources` lists that server and supplies its token (default; an unlisted server is out of v1).
- If the account has several servers the user picks one (default: if exactly one is reachable, use it).

**4. Libraries.** `GET /library/sections` lists sections; `type` is `movie` or `show` (others are skipped: music,
photo, live TV). `GET /library/sections/{id}/all` pages with the documented `X-Plex-Container-Start` and
`X-Plex-Container-Size` headers (size 0 returns the total only). The response must be checked for being paginated at all,
as the docs say. Stable total order: sort by `titleSort` then `ratingKey` (**to verify** the exact `sort` argument).
`type=` filters pick movies (1) and episodes (4) for `libraryItems`, shows (2) for `librarySeries` (**to verify**
numeric type ids). `existingLibraryIds` lists sections and intersects. A `changedSince` pass uses `updatedAt` / `addedAt`
(**to verify** the filter, `updatedAt>=`).

**5. Metadata mapped to `MediaItem`.** `ratingKey` is `ItemId`; `title`, `duration` (ms), `year`,
`originallyAvailableAt`, `addedAt` (epoch seconds), `Genre[].tag`, `Label[].tag` (our tags), `Studio` (a string) and
`Guid[].id` (provider ids such as `tmdb://`, `imdb://`, `tvdb://`, cleaned by the existing provider-id rule). List answers (`/library/sections/{id}/all`) carry no `Guid` and no `Label`:
`Guid` appears only on `/library/metadata/{id}?includeGuids=1` (seen on a real server, #1505). An episode
carries `grandparentRatingKey` (series), `parentRatingKey` (season), `parentIndex` and `index`. Every field optional; a
missing one never fails a page. Text is untrusted and goes through the same cleaning as the other adapters.

**6. Ratings and the Family Mode bands.** Plex's `contentRating` is the string the rating map reads, so no new map is
written. The docs say a non-US rating is prefixed with a two-letter country code and a slash (`za/15`), and the existing
`RatingMap` already reads `CC/…` prefixes (ADR-0028 rule 6), so the adapter passes `contentRating` through unchanged as
`officialRating`; `PG`, `TV-14` and `gb/15` land in the same tiers as on Jellyfin and Emby. The docs show lowercase prefixes (`za/15`); `RatingMap` upper-cases before it
reads them, and #1497 pins lowercase vectors. Unrated, blank and unknown
stay adult (fail upward, rule 3). A series' rating is the series' own `contentRating`, read through `seriesById` or
the show listing (rule 4). Tags that drive the vetoes come from `Label`; genres from `Genre`. A Plex "content rating"
the user set per library or per user (Plex's own restrictions) is applied server side and only narrows what we can see:
we do not read it as a StationBreak band.

**7. Playback: direct play, direct stream, transcode.** Ask the server with
`GET /{transcodeType}/:/transcode/universal/decision` (`transcodeType` is `video`), passing the documented `path=/library/metadata/{ratingKey}`,
`mediaIndex`, `partIndex`, `protocol`, `directPlay`, `directStream`, `directStreamAudio`, `videoBitrate`,
`videoResolution`, `subtitles` and `transcodeSessionId`, plus the client headers. The call answers 400 without `X-Plex-Platform` (seen on a real server, #1505), so send it. The
answer carries `directPlayDecisionCode` / `generalDecisionCode` and text, and the `Metadata` with `Media` and `Part`
(the file path is dropped, R2). From it: direct play maps to `supportsDirectPlay`, the stored file at the part `key`
(`/library/parts/{id}/file.{ext}`); a transcode maps to the documented `…/transcode/universal/start.m3u8` (HLS) URL. `forceTranscode`
sets `directPlay=0&directStream=0`. Stream indexes map to Plex's stream ids, chosen with the documented
`PUT /library/parts/{partId}?audioStreamID=&subtitleStreamID=` (0 means no subtitles). The pick is stored on the user's account, not on the session; the owner accepted that (2026-12-19). It is sent only for a stream of the first source that is not already selected, and the decision is then asked again (same session id) so its `selected` flags show it; a refused pick keeps the server's tracks. Seen on a real server (#1505): the subtitle pick answers 200 with an empty body, moves `selected` and `subtitleStreamID=0` clears it; `audioStreamID` moves `selected` between two audio streams of a part, and one that is not in the part answers 400 with nothing changed. A dub file attached to a movie is a second `Media` with its own part, and only the first source is picked from; two dub tracks can share a language, so they are told apart by stream id. Sidecar text subtitles are fetched
from the stream `key` and burn-in uses the `subtitles` argument (**to verify** its values on a real server).
`stopEncoding` ends the transcode session with `GET /video/:/transcode/universal/stop?session=<transcodeSessionId>`: it works
on a real server (200, the session leaves `/transcode/sessions`, #1505) but is not in developer.plex.tv/pms, so it is an observed, undocumented call. URLs
never carry a credential: the token rides in the header of the shared call factory (`KindRoutedMediaCalls`), as with
Emby; the player's data source already uses that factory (ADR-0016), so no URL carries it. Only HTTPS or the user's explicitly acknowledged cleartext address is used.

**8. Progress and watched state.** `reportStart` / `reportProgress` / `reportStopped` all call `PUT|GET /:/timeline` with
`ratingKey`, `key`, `state` (`playing`, `paused`, `buffering`, `stopped`), `time` and `duration` in ms. The docs require a
call on every state change and otherwise at a regular interval (generally every 10 seconds on a LAN or WAN), so the
existing report cadence is kept at or under 10 s. The first call of a play session answers `playbackState: "ignore"` and stores nothing; later calls store `viewOffset`
(seen on a real server, #1505), so `reportStart` alone does not store a position. A stop sends `state=stopped` at the
final position, which stores the resume point and `lastViewedAt`. `markPlayed` is `PUT /:/scrobble` with `identifier=com.plexapp.plugins.library` and `key=<ratingKey>`
(the docs' own words: it sets the state only, with no view history). `PUT /:/unscrobble` (same query) clears it; it works on a real
server (#1505) but is not in the docs. `userData` reads `viewOffset`, `viewCount` and
`lastViewedAt` from the item. Plex marks an item watched itself near the end; we do not scrobble on top of it.

**9. On by default, in release builds (#1704).** `BuildConfig.PLEX_ENABLED` is on in the debug, benchmark and release builds
(amazon, github and play), as Emby's is since #1580; `-Pstationbreak.plex=false` is the off switch for a build that must go without it, and the
matrix and Baseline Profile build types keep it off (`PlexFlagPolicy`). `:data:plex` is a `releaseImplementation`, and `PlexReleaseGuardTest`
fails a release that has the flag off or no Plex factory. The dex and bundle scan this ADR first made (`PlexDexScan`, `VerifyNoPlexInDex`,
`VerifyNoPlexInBundle`, #1504, #1642) is retired: it kept an unfinished adapter out of a release, and Plex now ships. The go-ahead is on issue #1704 (Phil, 2026-12-24).

**10. Tests.** Fixtures are copied or derived from the documented samples and are labelled as doc-derived until a real
server's answers replace them. Real-server answers go on a record issue, as #1347 did for Emby. The owner's server was used once for the
record #1505; tests never use a real server or plex.tv account.

**11. IDs (#1602).** The lineup keeps only 32-hex IDs. Item, library, collection and account numbers go through
`NumericIds` (shared with Emby) and back to the number on each request. The server ID is a digest of `machineIdentifier`;
it is never sent to a server. A session stored with Plex's own IDs is a sign-in to redo.

## Consequences

- One more adapter, and a second sign-in shape, but the port, the router and the rules do not change.
- The two-token model and the relay case are new security surface: guardians review the sign-in and token items.
- Plex-specific limits (no password sign-in, no Quick Connect, Kids PIN recovery off) are shown in the UI copy, which the
  owner approves in the PR that adds it.
- Every "to verify" above becomes an acceptance criterion of the issue that needs it; an unverified call is not shipped.
