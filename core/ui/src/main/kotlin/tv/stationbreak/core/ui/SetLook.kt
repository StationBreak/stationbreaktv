// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.ui

/**
 * The colours of "The set" ([SetColors]) laid into [GuideColors]' roles, so code written against the role names (the
 * guide, and the live chrome over video) paints from the set while it moves over. [legacy] supplies the roles the set
 * has no counterpart for. Goes when those screens read [SetColors] directly.
 */
fun setLook(
    set: SetColors,
    legacy: GuideColors,
): GuideColors =
    GuideColors(
        page = set.chassis,
        pageGradientStart = set.chassis,
        card = set.panel,
        textPrimary = set.textPrimary,
        textSecondary = set.textSecondary,
        textSupporting = set.textSecondary,
        programmeText = set.textPrimary,
        // The NOW flag; focus is [SetColors.focusAmber] and never an accent.
        accent = set.coralPilot,
        focusFill = set.focusFill,
        focusText = set.textPrimary,
        focusTextSecondary = set.textSecondary,
        nowLine = set.coralPilot,
        nowRailAlpha = legacy.nowRailAlpha,
        progressFill = set.jadeProgress,
        progressTrack = set.seam,
        line = set.seam,
        keyCapStroke = set.seam,
        sectionFlag = set.textSecondary,
        markTint = legacy.markTint,
        band = legacy.band,
        sheet = legacy.sheet,
    )
