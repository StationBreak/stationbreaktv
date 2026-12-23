// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.app.chip

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tv.stationbreak.core.domain.lineup.NumberBand
import tv.stationbreak.core.domain.lineup.OverrideResult
import tv.stationbreak.core.domain.lineup.chip.TitleChip
import tv.stationbreak.core.model.CanonicalId
import tv.stationbreak.core.ui.chip.ChipBand
import tv.stationbreak.core.ui.chip.ChipDo
import tv.stationbreak.core.ui.chip.ChipMark
import tv.stationbreak.core.ui.chip.ChipMenu
import tv.stationbreak.core.ui.chip.ChipOffer
import tv.stationbreak.core.ui.chip.ChipReply
import tv.stationbreak.core.ui.chip.ChipRow
import tv.stationbreak.core.ui.chip.ChipScope
import tv.stationbreak.core.ui.chip.ChipState
import tv.stationbreak.core.ui.chip.ChipSubject
import tv.stationbreak.core.ui.chip.LineupChangesPort
import tv.stationbreak.core.ui.chip.TitleChipPort
import tv.stationbreak.core.domain.lineup.chip.ChipAction as DomainAction
import tv.stationbreak.core.domain.lineup.chip.ChipAnswer as DomainAnswer
import tv.stationbreak.core.domain.lineup.chip.ChipMark as DomainMark
import tv.stationbreak.core.domain.lineup.chip.ChipMenu as DomainMenu
import tv.stationbreak.core.domain.lineup.chip.ChipOffer as DomainOffer
import tv.stationbreak.core.domain.lineup.chip.ChipScope as DomainScope
import tv.stationbreak.core.domain.lineup.chip.ChipSubject as DomainSubject

/**
 * [TitleChip] as the screens see it ([TitleChipPort]). core:ui may not know the domain, so its chip types mirror the
 * domain's by name and this is the one place that maps them; a test walks every entry of each enum so a name that
 * drifts fails there. An ID the screen gives that is not a canonical ID is refused, never guessed at.
 */
internal class TitleChipAdapter(
    private val chip: TitleChip,
    override val changes: LineupChangesPort,
) : TitleChipPort {
    override suspend fun offer(subject: ChipSubject): ChipOffer? {
        val asked = domain(subject) ?: return null
        return chip.offer(asked)?.let(::screen)
    }

    override suspend fun apply(
        subject: ChipSubject,
        scope: ChipScope,
        action: ChipDo,
        pin: String?,
    ): ChipReply {
        val asked = domain(subject) ?: return ChipReply.Refused
        return screen(chip.apply(asked, DomainScope.valueOf(scope.name), domain(action), pin))
    }

    override val marks: Flow<Map<String, ChipMark>> =
        chip.marks().map { marks -> marks.entries.associate { (id, mark) -> id.value to screen(mark) } }
}

internal fun domain(subject: ChipSubject): DomainSubject? {
    val id = CanonicalId.parseOrNull(subject.itemId)
    val series = subject.seriesId?.let { CanonicalId.parseOrNull(it) }
    // A series ID that is no canonical ID is not dropped: the change would then be made on the wrong thing.
    val seriesBad = subject.seriesId != null && series == null
    if (id == null || seriesBad) return null
    return DomainSubject(id, series, subject.rating, subject.genres, subject.factsKnown, subject.seriesRating)
}

internal fun domain(action: ChipDo): DomainAction =
    when (action) {
        ChipDo.Hide -> DomainAction.Hide
        ChipDo.Unhide -> DomainAction.Unhide
        ChipDo.Restore -> DomainAction.Restore
        ChipDo.MarkExplicit -> DomainAction.MarkExplicit
        is ChipDo.MoveTo -> DomainAction.MoveTo(NumberBand.valueOf(action.band.name))
    }

internal fun screen(answer: DomainAnswer): ChipReply =
    when (answer) {
        is DomainAnswer.Done -> {
            when (answer.result) {
                OverrideResult.Saved -> ChipReply.Saved
                OverrideResult.Refused -> ChipReply.Refused
                OverrideResult.Unavailable -> ChipReply.Unavailable
            }
        }

        DomainAnswer.NeedsPin -> {
            ChipReply.NeedsPin
        }

        is DomainAnswer.Wrong -> {
            ChipReply.Wrong(answer.triesLeft)
        }

        is DomainAnswer.LockedOut -> {
            ChipReply.LockedOut(answer.remainingMillis)
        }

        DomainAnswer.ProRequired -> {
            ChipReply.ProRequired
        }

        DomainAnswer.Unavailable -> {
            ChipReply.Unavailable
        }
    }

internal fun screen(offer: DomainOffer): ChipOffer =
    ChipOffer(
        offer.scopes.map { ChipScope.valueOf(it.name) },
        offer.menus.entries.associate { (scope, menu) -> ChipScope.valueOf(scope.name) to screen(menu) },
        ChipScope.valueOf(offer.start.name),
    )

private fun screen(menu: DomainMenu): ChipMenu =
    ChipMenu(
        ChipState.valueOf(menu.state.name),
        menu.placedOn?.let { ChipBand.valueOf(it.name) },
        menu.rows.map { ChipRow.valueOf(it.name) },
        menu.bands.map { ChipBand.valueOf(it.name) },
    )

internal fun screen(mark: DomainMark): ChipMark =
    ChipMark(ChipState.valueOf(mark.state.name), mark.placedOn?.let { ChipBand.valueOf(it.name) })
