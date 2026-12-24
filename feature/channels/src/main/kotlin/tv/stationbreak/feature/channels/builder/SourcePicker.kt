// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.feature.channels.builder

import tv.stationbreak.core.domain.TitleHit
import tv.stationbreak.core.domain.TitleKind
import tv.stationbreak.core.domain.lineup.builder.CatalogPicker
import tv.stationbreak.core.domain.lineup.builder.DraftSource
import tv.stationbreak.core.domain.lineup.builder.Listed
import tv.stationbreak.core.domain.lineup.builder.PickerEntry
import tv.stationbreak.core.model.foldNameAscii

/** What the source of [tab] is: the draft's kind of source, for a [key] and [label] the picker lists. */
internal fun sourceOf(
    tab: SourceKindTab,
    key: String,
    label: String,
    kind: TitleKind? = null,
): DraftSource =
    when (tab) {
        SourceKindTab.Libraries -> DraftSource.Library(key, label)
        SourceKindTab.Collections -> DraftSource.Collection(key, label)
        SourceKindTab.Tags -> DraftSource.Tag(key, label)
        SourceKindTab.Genres -> DraftSource.Genre(key, label)
        SourceKindTab.Pick -> if (kind == TitleKind.Show) DraftSource.Show(key, label) else DraftSource.Pick(key, label)
    }

/**
 * Whether [this] and [other] are the same choice: the same kind of source and key (a label may differ). The key of a
 * tag or a genre is a name the rules match folded (`foldNameAscii`), so those compare folded: a source stored as
 * `action` is the listed `Action`.
 */
internal fun DraftSource.sameAs(other: DraftSource): Boolean =
    this::class == other::class &&
        when (this) {
            is DraftSource.Tag, is DraftSource.Genre -> sameName(key, other.key)
            else -> key == other.key
        }

/** Whether [a] and [b] are the same name to the rules: equal once folded by `foldNameAscii`. */
internal fun sameName(
    a: String,
    b: String,
): Boolean = foldNameAscii(a) == foldNameAscii(b)

/** Ticks [source] if the list lacks it, else removes it. */
internal fun List<DraftSource>.toggled(source: DraftSource): List<DraftSource> =
    if (any { it.sameAs(source) }) filterNot { it.sameAs(source) } else this + source

/** The picker over one tab's read: [read] is null while it runs. */
internal fun pickerViewOf(
    read: Listed<List<PickerEntry>>?,
    ticked: (PickerEntry) -> Boolean,
): PickerView =
    when (read) {
        null -> {
            PickerView.Loading
        }

        Listed.Unavailable -> {
            PickerView.Unavailable
        }

        is Listed.Ok -> {
            if (read.value.isEmpty()) {
                PickerView.Empty
            } else {
                PickerView.Entries(read.value.map { PickerRow(it.key, it.label, ticked = ticked(it)) })
            }
        }
    }

/** The shows and films already picked, as ticked rows: what the Pick tab lists before a search (#560). */
internal fun pickedRows(sources: List<DraftSource>): List<PickerRow> =
    sources.mapNotNull { source ->
        val kind =
            when (source) {
                is DraftSource.Show -> TitleKind.Show
                is DraftSource.Pick -> TitleKind.Film
                else -> null
            }
        kind?.let { PickerRow(source.key, source.label, ticked = true, title = FoundTitle(it, year = null)) }
    }

/** The title search's picker: what is [picked] until there is enough text, then what the search found. */
internal fun searchViewOf(
    text: String,
    searching: Boolean,
    hits: Listed<List<TitleHit>>?,
    picked: List<PickerRow>,
    ticked: (TitleHit) -> Boolean,
): PickerView {
    val trimmed = text.trim()
    return when {
        trimmed.codePointCount(0, trimmed.length) !in CatalogPicker.SEARCH_LENGTH -> {
            PickerView.Entries(picked)
        }

        searching -> {
            PickerView.Loading
        }

        hits == null -> {
            PickerView.Entries(picked)
        }

        hits == Listed.Unavailable -> {
            PickerView.Unavailable
        }

        (hits as Listed.Ok).value.isEmpty() -> {
            PickerView.NoMatches
        }

        else -> {
            PickerView.Entries(
                hits.value.map {
                    PickerRow(it.id.value, it.name, ticked = ticked(it), title = FoundTitle(it.kind, it.year))
                },
            )
        }
    }
}
