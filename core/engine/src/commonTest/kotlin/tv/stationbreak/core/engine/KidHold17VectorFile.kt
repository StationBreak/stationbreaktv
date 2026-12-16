// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine

/**
 * The Kotlin copy of `docs/rules-format/vectors/kid-hold-17.json` (#1440), so the commonTest check
 * (`KidHold17VectorTest`) can run on linuxX64Test, which cannot read files. `KidHold17VectorInSyncTest`
 * (jvmTest) fails if it differs from the published file, and also runs the published file itself.
 */
internal object KidHold17VectorFile {
    val json: String =
        """
{
  "description": "A children's rating is made-for-kids evidence on its own (kid-hold-17 / grown-up-hold-18, #1440; docs/adr/0028-rating-tiers.md, addendum 2026-12-13): a delta on kid-hold-16.json, which a kid-hold-17 port must still pass except the superseded rows named below, and on every earlier file as kid-hold-16.json says. Written by hand from the ADR text, not computed with an independent reference. This deliberately reverses the 'TV-Y alone' rule of kid-hold-6 (ADR-0028 first version, #576, closed). (1) A decisive rating of TV-Y, TV-Y7 or TV-Y7-FV, after the rating tidy of kid-hold-9 and the ladder normalise (case, spaces and a dash variant do not matter), is made-for-kids evidence with no other: the title is Kids tier when it passes the rest of the kids tier. G, TV-G, Approved, PG and every other rating are not evidence. The decisive rating is the series rating when a known series has one, so an episode inherits it; a known series with no rating leaves the episode's own to decide; an episode whose series the snapshot lacks has none. (2) A tag adult animation on the item or its series (folded, as tags are) cancels this rating evidence: conflicting metadata fails toward adult. It cancels no other evidence. (3) The family veto of kid-hold-7 on the item or its series, the Horror genre or a violence-heavy tag (mass murder, decapitation, child-death and the rest of that list), cancels this rating evidence too (the Horror cap): a title whose only kid evidence is its rating is not Kids, and takes the path it had, the family veto, so it is Teen. Other evidence (a kids genre, a kid studio, the animated-family signal) is not touched by the cap. A grown-up pool drops every Kids title, so it now drops a title with only a children's rating. SUPERSEDED tier rows of earlier files: 'TV-Y alone is not kid evidence' (kid-hold-6.json) and 'TV-Y7 film from TV Tokyo alone' (kid-hold-7.json) are kids (were family).",
  "tier": [
    {"name": "TV-Y film alone", "shape": "movie", "rating": "TV-Y", "tier": "kids"},
    {"name": "TV-Y7 film alone", "shape": "movie", "rating": "TV-Y7", "tier": "kids"},
    {"name": "TV-Y7-FV film alone", "shape": "movie", "rating": "TV-Y7-FV", "tier": "kids"},
    {"name": "lower case, padded TV-Y7", "shape": "movie", "rating": "  tv-y7 ", "tier": "kids"},
    {"name": "TV-Y with an en dash", "shape": "movie", "rating": "TV\u2013Y", "tier": "kids"},
    {"name": "TV-Y film with a theme genre", "shape": "movie", "rating": "TV-Y", "genres": ["Adventure"], "tier": "kids"},
    {"name": "TV-Y7 film from TV Tokyo alone", "shape": "movie", "rating": "TV-Y7", "studios": ["TV Tokyo"], "tier": "kids"},
    {"name": "TV-G film alone is not evidence", "shape": "movie", "rating": "TV-G", "tier": "family"},
    {"name": "G film alone is not evidence", "shape": "movie", "rating": "G", "tier": "family"},
    {"name": "PG film alone is not evidence", "shape": "movie", "rating": "PG", "tier": "family"},
    {"name": "TV-PG film alone is not evidence", "shape": "movie", "rating": "TV-PG", "tier": "family"},
    {"name": "TV-Y7 film with a nudity tag is adult", "shape": "movie", "rating": "TV-Y7", "tags": ["nudity"], "tier": "adult"},
    {"name": "TV-Y7 film with a violence-heavy tag, only the rating", "shape": "movie", "rating": "TV-Y7", "tags": ["mass murder"], "tier": "teen"},
    {"name": "TV-Y7 film with a gore tag", "shape": "movie", "rating": "TV-Y7", "tags": ["gore"], "tier": "teen"},
    {"name": "TV-PG episode of a TV-Y7 series inherits it", "shape": "episode", "rating": "TV-PG", "series": {"rating": "TV-Y7"}, "tier": "kids"},
    {"name": "TV-Y episode of a series with no rating decides on its own", "shape": "episode", "rating": "TV-Y", "series": {"rating": null}, "tier": "kids"},
    {"name": "TV-Y episode of a TV-PG series is family", "shape": "episode", "rating": "TV-Y", "series": {"rating": "TV-PG"}, "tier": "family"},
    {"name": "TV-Y episode of a TV-14 series stays teen", "shape": "episode", "rating": "TV-Y", "series": {"rating": "TV-14"}, "tier": "teen"},
    {"name": "TV-Y7 film tagged adult animation", "shape": "movie", "rating": "TV-Y7", "tags": ["adult animation"], "tier": "family"},
    {"name": "TV-Y film tagged Adult Animation", "shape": "movie", "rating": "TV-Y", "tags": ["Adult Animation"], "tier": "family"},
    {"name": "TV-Y7 episode of a series tagged adult animation", "shape": "episode", "rating": "TV-Y7", "series": {"rating": "TV-Y7", "tags": ["adult animation"]}, "tier": "family"},
    {"name": "TV-Y7 film with a kids genre tagged adult animation: other evidence stays", "shape": "movie", "rating": "TV-Y7", "genres": ["Kids"], "tags": ["adult animation"], "tier": "kids"},
    {"name": "TV-Y7 film, Horror, only the rating", "shape": "movie", "rating": "TV-Y7", "genres": ["Horror"], "tier": "teen"},
    {"name": "TV-Y film, Horror, only the rating", "shape": "movie", "rating": "TV-Y", "genres": ["Horror"], "tier": "teen"},
    {"name": "TV-Y7 episode of a Horror series, only the rating", "shape": "episode", "rating": "TV-Y7", "series": {"rating": "TV-Y7", "genres": ["Horror"]}, "tier": "teen"},
    {"name": "TV-Y7 film, Kids and Horror: other evidence stays kids", "shape": "movie", "rating": "TV-Y7", "genres": ["Kids", "Horror"], "tier": "kids"},
    {"name": "TV-Y7 film, Kids genre and a violence-heavy tag: other evidence stays kids", "shape": "movie", "rating": "TV-Y7", "genres": ["Kids"], "tags": ["mass murder"], "tier": "kids"},
    {"name": "TV-Y7 film from a kid studio and Horror: other evidence stays kids", "shape": "movie", "rating": "TV-Y7", "genres": ["Horror"], "studios": ["Nickelodeon"], "tier": "kids"}
  ]
}
        """.trimIndent()
}
