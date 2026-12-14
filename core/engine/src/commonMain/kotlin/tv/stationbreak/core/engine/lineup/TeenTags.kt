// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.engine.lineup

/**
 * The teen tags: TMDb keywords that Jellyfin's TMDb plugin stores as Tags and that name a teen audience (#1438,
 * #1440). Every entry is folded (ASCII lower case, as every tag match of the curation folds: `foldNameAscii`) and
 * matched exactly against a folded tag, never as a prefix. They are teen evidence for the catch-all channels and the
 * evidence catch-up, and are to be used by the Homeroom recipe (#1438). No studio or network is teen evidence. Frozen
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
