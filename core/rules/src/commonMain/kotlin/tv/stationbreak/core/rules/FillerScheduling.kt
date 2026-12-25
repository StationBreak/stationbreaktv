// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
package tv.stationbreak.core.rules

/**
 * Format version 8, filler between programs (docs/adr/0037-filler-between-programs.md). A file that says 8 may use a
 * filler mode other than `none`, and a reader of 8 schedules it. A reader of 7 or below does not, so it treats the file
 * as unsupported ("update required" by the app's wording). A file below 8 with such a mode is still read and kept, but
 * not scheduled.
 *
 * Version 8 keeps everything version 7 does. It adds no field; it only lets `filler.source` be left out: the
 * channel's own station-ID bumper then fills what the mode asks for. `ChannelRules.requiredVersion` never reports 8,
 * `ChannelRules.writeVersion` writes 8 for any filler mode other than `none` in new rules and in a file that
 * already says 8. A file that says 1 to 7 keeps its version, so its filler stays unscheduled.
 */
object FillerScheduling {
    /** The first format version that schedules filler. */
    const val FORMAT_VERSION: Int = RulesVocabulary.VERSION_8
}
