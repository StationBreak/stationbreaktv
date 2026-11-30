// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine

/**
 * The Kotlin copy of `docs/rules-format/vectors/kid-hold-15.json` (#1143), so the commonTest check
 * (`KidHold15VectorTest`) can run on linuxX64Test, which cannot read files. `KidHold15VectorInSyncTest`
 * (jvmTest) fails if it differs from the published file, and also runs the published file itself.
 */
internal object KidHold15VectorFile {
    val json: String =
        """
{
  "description": "Explicit labels after a country name and a space, after a prefix outside the country list, and with a trailing parenthesis (kid-hold-15 / grown-up-hold-15, #1143; docs/adr/0028-rating-tiers.md, addendum 2026-11-30): a delta on kid-hold-14.json, which a kid-hold-15 port must still pass, and on every earlier file as kid-hold-14.json says. Written by hand from the ADR text, not computed with an independent reference. Only the Explicit check widens, so a level (the ratingMap rows) is unchanged and nothing that was Explicit stops being so. (1) An adult-only label of kid-hold-8.json's Explicit list (R18, R18+, R-18, X18+, NC-17, X, and the like) is Explicit after any prefix and one separator (hyphen, colon, slash or space): Japan R18+, USA:NC-17, England:R18, England R18, a board this client does not know (Cinema Board:R-18), and a prefix of any characters (Hong-Kong R18, Japón R18+, USA (MPAA):NC-17). (2) After a country the map reads by name or two-letter code, a space is also read as the hyphen (a two-letter code counts), so the table's level-7 labels are Explicit: Singapore R21, Australia R. (3) A trailing parenthesis is dropped first: R18 (sex), Japan R18+ (sex). (4) SUPERSEDED row of kid-hold-8.json: explicitRating GBR-R18 is Explicit (was not): a prefix outside the country list. (5) Controls stay as they were: a label that is not adult-only (Japan PG12, Australia PG, USA:PG-13, England:15, R (violence)) is not Explicit.",
  "explicitRating": [
    {"rating": "Japan R18+", "explicit": true},
    {"rating": "japan r18+", "explicit": true},
    {"rating": "JAPAN  R18+", "explicit": true},
    {"rating": "Japan R 18+", "explicit": true},
    {"rating": "Japan:R18+", "explicit": true},
    {"rating": "USA:NC-17", "explicit": true},
    {"rating": "usa:nc-17", "explicit": true},
    {"rating": "USA NC-17", "explicit": true},
    {"rating": "USA/NC-17", "explicit": true},
    {"rating": "England:R18", "explicit": true},
    {"rating": "England R18", "explicit": true},
    {"rating": "England - R18", "explicit": true},
    {"rating": "Cinema Board:R-18", "explicit": true},
    {"rating": "Hong-Kong R18", "explicit": true},
    {"rating": "Japón R18+", "explicit": true},
    {"rating": "USA (MPAA):NC-17", "explicit": true},
    {"rating": "Cinema Board X18+", "explicit": true},
    {"rating": "R18 (sex)", "explicit": true},
    {"rating": "R18+ (SEX)", "explicit": true},
    {"rating": "R 18 (sex)", "explicit": true},
    {"rating": "NC-17 (sexual content)", "explicit": true},
    {"rating": "Japan R18+ (sex)", "explicit": true},
    {"rating": "USA:NC-17 (sex)", "explicit": true},
    {"rating": "Singapore R21", "explicit": true},
    {"rating": "Singapore R21 (sex)", "explicit": true},
    {"rating": "Australia R", "explicit": true},
    {"rating": "Australia R (sex)", "explicit": true},
    {"rating": "GBR-R18", "explicit": true},
    {"rating": "Japan PG12", "explicit": false},
    {"rating": "Australia PG", "explicit": false},
    {"rating": "USA:PG-13", "explicit": false},
    {"rating": "England:15", "explicit": false},
    {"rating": "England 15", "explicit": false},
    {"rating": "R (violence)", "explicit": false},
    {"rating": "PG (sex)", "explicit": false},
    {"rating": "TV-MA (sex)", "explicit": false},
    {"rating": "Japan R15+", "explicit": false},
    {"rating": "Singapore M18", "explicit": false},
    {"rating": "USA PG-13", "explicit": false}
  ],
  "tier": [
    {"name": "Japan R18+ movie is explicit", "shape": "movie", "rating": "Japan R18+", "tier": "explicit"},
    {"name": "USA:NC-17 movie is explicit", "shape": "movie", "rating": "USA:NC-17", "tier": "explicit"},
    {"name": "England:R18 movie is explicit", "shape": "movie", "rating": "England:R18", "tier": "explicit"},
    {"name": "R18 (sex) movie is explicit", "shape": "movie", "rating": "R18 (sex)", "tier": "explicit"},
    {"name": "Japan PG12 movie is adult, not explicit", "shape": "movie", "rating": "Japan PG12", "tier": "adult"}
  ]
}
        """.trimIndent()
}
