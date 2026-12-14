// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine

/**
 * The Kotlin copy of `docs/rules-format/vectors/kid-hold-16.json` (#1391), so the commonTest check
 * (`KidHold16VectorTest`) can run on linuxX64Test, which cannot read files. `KidHold16VectorInSyncTest`
 * (jvmTest) fails if it differs from the published file, and also runs the published file itself.
 */
internal object KidHold16VectorFile {
    val json: String =
        """
{
  "description": "Bare adult-only names are level 7, and an adult-only label is Explicit after a country code or local name, in a list on a comma or semicolon, and with a descriptor (kid-hold-16 / grown-up-hold-17, #1391; docs/adr/0028-rating-tiers.md, addendum 2026-12-12): a delta on kid-hold-15.json, which a kid-hold-16 port must still pass except the superseded rows named below, and on every earlier file as kid-hold-15.json says. Written by hand from the ADR text, not computed with an independent reference. Stricter only: nothing that was Explicit stops being so, and every level that moves goes from unknown to 7. (1) A bare adult-only name of the boards' tables reads level 7, as its spaced spelling (R 18+) and X18 already did: R18, R18+, X18+, and JP R-18 and R18 (new JP spellings, as JP R-15 and R15). SUPERSEDED ratingMap rows of earlier files: R18, R18+ and X18+ are level 7 (were unknown). (2) A label of level 7 on its own (R21, X18, R 18+, or any of (1)) is Explicit after any prefix and one separator, as kid-hold-15.json's adult-only labels are: SGP R21, Singapur R21. (3) After a country's ISO three-letter code or a local name, a label of that country's table at level 7 is Explicit; the countries with such a label that is not level 7 on its own are AU (R) and TH (19): AUS R, Australien R, THA 19, Thailande 19. (4) A list split on a comma or semicolon is Explicit when any part is, as a list on a slash is: USA:NC-17, UK:R18. (5) A descriptor is dropped first: any trailing group in round or square brackets, nested ones whole (an unbalanced one from its last opening bracket, as kid-hold-15 read it), a group wrapping the whole rating, a trailing dot, and the text after a colon: (R18), R18 (sex (strong)), R18 [sex], R18., NC-17: sexual content, R18+, sex. (6) Controls stay as they were: a label that is not adult-only is not Explicit with any of these (PG-13, R; USA R; AUS M; THA 18; R: violence; R [sex]), and a level of any rating with a prefix the map does not read stays unknown (SGP R21, AUS R).",
  "ratingMap": [
    {"rating": "R18", "level": 7},
    {"rating": "R18+", "level": 7},
    {"rating": "r18+", "level": 7},
    {"rating": "X18+", "level": 7},
    {"rating": "R-18", "level": 7},
    {"rating": "R 18+", "level": 7},
    {"rating": "X18", "level": 7},
    {"rating": "JP-R18", "level": 7},
    {"rating": "JP-R-18", "level": 7},
    {"rating": "JP:R18", "level": 7},
    {"rating": "R21", "level": 7},
    {"rating": "NC-17", "level": 6},
    {"rating": "NC17", "level": null},
    {"rating": "R", "level": 5},
    {"rating": "SGP R21", "level": null},
    {"rating": "AUS R", "level": null},
    {"rating": "R18 (sex)", "level": null},
    {"rating": "MA15+", "level": 5}
  ],
  "explicitRating": [
    {"rating": "R18", "explicit": true},
    {"rating": "R18+", "explicit": true},
    {"rating": "R-18", "explicit": true},
    {"rating": "SGP R21", "explicit": true},
    {"rating": "SGP-R21", "explicit": true},
    {"rating": "Singapur R21", "explicit": true},
    {"rating": "Cinema Board:X18", "explicit": true},
    {"rating": "AUS R", "explicit": true},
    {"rating": "aus r", "explicit": true},
    {"rating": "AUS-R", "explicit": true},
    {"rating": "AUS:R", "explicit": true},
    {"rating": "Australien R", "explicit": true},
    {"rating": "Australie R", "explicit": true},
    {"rating": "THA 19", "explicit": true},
    {"rating": "THA-19", "explicit": true},
    {"rating": "Thailande 19", "explicit": true},
    {"rating": "Thaïlande 19", "explicit": true},
    {"rating": "Tailandia 19", "explicit": true},
    {"rating": "USA:NC-17, UK:R18", "explicit": true},
    {"rating": "PG-13, R18", "explicit": true},
    {"rating": "R18+, sex", "explicit": true},
    {"rating": "TV-MA; NC-17", "explicit": true},
    {"rating": "R18 (sex (strong))", "explicit": true},
    {"rating": "R18 [sex]", "explicit": true},
    {"rating": "R18 [sex] (a).", "explicit": true},
    {"rating": "R18.", "explicit": true},
    {"rating": "NC-17: sexual content", "explicit": true},
    {"rating": "NC-17:sex", "explicit": true},
    {"rating": "GB-R18: sex", "explicit": true},
    {"rating": "Japan R18+ [sex]", "explicit": true},
    {"rating": "(Japan) R18+", "explicit": true},
    {"rating": "(R18)", "explicit": true},
    {"rating": "R18 (sex))", "explicit": true},
    {"rating": "R18 (sex [x)", "explicit": true},
    {"rating": "R18 (sex, strong)", "explicit": true},
    {"rating": "NC-17 (strong sex; nudity)", "explicit": true},
    {"rating": "GB-12A / AU-M / DE-FSK 12 / NL-16 / FR-12 / SE-15 / DK-15 / R18 (sex)", "explicit": true},
    {"rating": "PG-13, R", "explicit": false},
    {"rating": "TV-MA, sex", "explicit": false},
    {"rating": "USA R", "explicit": false},
    {"rating": "USA:R", "explicit": false},
    {"rating": "AUS M", "explicit": false},
    {"rating": "AUS MA15+", "explicit": false},
    {"rating": "THA 18", "explicit": false},
    {"rating": "Thailande 15", "explicit": false},
    {"rating": "R: violence", "explicit": false},
    {"rating": "R [sex]", "explicit": false},
    {"rating": "TV-MA.", "explicit": false},
    {"rating": "PG-13 (strong (sex))", "explicit": false},
    {"rating": "Singapur M18", "explicit": false}
  ],
  "tier": [
    {"name": "R18 movie is explicit", "shape": "movie", "rating": "R18", "tier": "explicit"},
    {"name": "AUS R movie is explicit", "shape": "movie", "rating": "AUS R", "tier": "explicit"},
    {"name": "THA 19 movie is explicit", "shape": "movie", "rating": "THA 19", "tier": "explicit"},
    {"name": "NC-17: sexual content movie is explicit", "shape": "movie", "rating": "NC-17: sexual content", "tier": "explicit"},
    {"name": "USA:NC-17, UK:R18 movie is explicit", "shape": "movie", "rating": "USA:NC-17, UK:R18", "tier": "explicit"},
    {"name": "PG-13, R movie is adult, not explicit", "shape": "movie", "rating": "PG-13, R", "tier": "adult"}
  ]
}
        """.trimIndent()
}
