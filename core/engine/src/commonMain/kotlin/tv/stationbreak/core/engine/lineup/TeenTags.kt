// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.lineup

/**
 * The teen tags: TMDb keywords that Jellyfin's TMDb plugin stores as Tags and that name a teen audience (#1438,
 * #1440). Every entry is folded (ASCII lower case, as every tag match of the curation folds: `foldNameAscii`) and
 * matched exactly against a folded tag, never as a prefix. They are teen evidence for the catch-all channels and the
 * evidence catch-up (all 50). The Homeroom recipe reads only [HOMEROOM_TAGS], a subset that fits the starter rules
 * budget. No studio or network is teen evidence. Frozen
 * with the catalog that reads it: a change is a catalog bump.
 */
val TEEN_TAGS: List<String> =
    listOf(
        "teenager",
        "teenage girl",
        "teenage boy",
        "teenage love",
        "teenage romance",
        "teenage crush",
        "teenage life",
        "teenage rebellion",
        "teenage friendship",
        "teenage protagonist",
        "teenage hero",
        "teenage angst",
        "teenage gang",
        "teen",
        "teens",
        "teenage",
        "teen drama",
        "teen comedy",
        "teen movie",
        "teen romance",
        "teen angst",
        "teen superhero",
        "teen fantasy",
        "teen adventure",
        "teen spy",
        "teen witch",
        "teen rebel",
        "teen social issues",
        "high school",
        "high school student",
        "high school life",
        "high school romance",
        "high school friends",
        "high school sports",
        "high school graduation",
        "high school prom",
        "high school dance",
        "high school rivalry",
        "high school kids",
        "high school american football",
        "high school football",
        "high school athlete",
        "junior high school",
        "middle school",
        "school life",
        "primarily teen cast",
        "coming of age",
        "adolescence",
        "lgbt teen",
        "troubled teen",
    )

/**
 * The sources of Homeroom (70, #1438): 23 of the [TEEN_TAGS], in this order. All 50 do not fit the starter rules
 * budget (`RecipeResolver.withinBudget` keeps only the leading sources), so Phil chose these 23 (about 3,073 bytes).
 * Frozen with the catalog that reads it.
 */
val HOMEROOM_TAGS: List<String> =
    listOf(
        "teenager",
        "high school",
        "coming of age",
        "adolescence",
        "teen drama",
        "teenage girl",
        "teenage boy",
        "teenage crush",
        "teen comedy",
        "teenage romance",
        "high school student",
        "school life",
        "high school romance",
        "middle school",
        "lgbt teen",
        "teen superhero",
        "junior high school",
        "teenage love",
        "troubled teen",
        "high school friends",
        "teenage life",
        "teen spy",
        "high school sports",
    )
