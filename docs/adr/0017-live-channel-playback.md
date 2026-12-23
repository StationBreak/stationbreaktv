# ADR-0017: Live channel playback

- **Status:** Accepted
- **Date:** 2026-10-23
- **Decided by:** the owner (Phil, 2026-10-23) for how a dead item, a stand-in and the drift behave and for how the screen looks; technical calls under the owner's standing instruction for the rest (marked in the text)
- **Revisit:** if a later spec lets a viewer call up the banner (F2.2), which needs a new `LiveCommand`; if stand-ins ever need to agree across TVs whose libraries differ; if the shared channel manager in #354 is built
- **Informs:** spec 14 (offset playback, F1.3), ADR-0016 (the player's lifecycle seam), `docs/rules-format.md` (the stand-in note under the pool's cut-off rules), BACKLOG S1.3.1 to S1.3.3, ASSUMPTIONS Q-SCH-3

## Context

Spec 12 built the lineup, spec 13 built and proved the player, and ADR-0016's 2026-10-23 update gave a screen a way to
pre-resolve the next item and to learn when a play ends. Spec 14 joins them: once setup is finished the app opens on a
channel and plays what the schedule says is on, at the position it would be at if the channel had been running all
along, then carries on into the next block. The scheduler plans from the runtimes in the library's metadata and never
reads playback, so the real length of a file can differ from its block, and a file can fail altogether. This ADR records
what the screen does then, and the few structural choices that go with it.

## Decision

1. **The schedule wins (Q-SCH-3).** A show that ends before its block ends is followed by the StationBreak ident card
   (the test card with an "Up next" banner) until the block ends. A show that runs past its block is cut at the block
   boundary. The next block starts on the clock, whatever the file did. The one deliberate exception is the drift after
   a dead item (2).
2. **After a dead item the channel drifts for this sitting only.** An item that cannot play is retried once under the
   snow, then the "Technical difficulties" slate shows for about 3 seconds. If the rest of its block is short (see 3),
   the channel moves straight on to the next show from its start, and from then on this channel runs ahead of the
   schedule on this TV: each show plays through in order and the banner says what is actually on. The schedule itself
   never moves. **Any retune** (a channel change, the app reopening, the TV waking from standby, the screen coming
   back from the background) works the position out from the clock again and lands back on the schedule. Nothing is
   paid back, and other TVs are never affected. A drifted sitting is limited to the schedule already built ahead
   (`ChannelOnAir.builtUntilMs`, the end of the next day by the channel's own epoch length); if the drift reaches it,
   the channel re-anchors to the clock.
3. **The 30-minute rule is applied per tune, by the time left at that moment.** If the time left in the dead block is
   at or under the threshold (default 30 minutes, a configurable default in `LiveTimings`), the channel moves on
   and drifts. If it is over, a
   stand-in fills the rest of the block and the channel is back on the schedule at the next block. Each TV decides for
   itself from the clock; TVs never talk to each other. So a long film that fails with 70 minutes left gets a stand-in on
   one TV, and a second TV that tunes the same channel with 30 minutes left, finds the same failure and simply moves
   on. A TV already playing a stand-in keeps it until the block ends; it does not decide again. The dead item stays in
   the schedule and is tried again when it next airs.
   The tunables of the live screen are all defaults in `LiveTimings`, in code and not user-configurable: banner linger
   4 seconds, minimum snow 0.5 seconds, slate hold 3 seconds, stand-in threshold 30 minutes, stand-in attempts 2, and
   pre-resolve lead 45 seconds.
4. **Stand-ins are deterministic and client-local.** A stand-in is an item from the same channel's pool, chosen from
   the channel's settings, the broadcast day, the dead block's start, the library's contents and the set of items
   already tried. It plays as if it had been scheduled in that block all along: it is joined at the clock position
   (now minus the block's start), not from its beginning, and it is cut at the block boundary. If it is shorter than the
   block, a second one is chained the same way. The banner shows it marked "Filling in". If a stand-in also fails one
   more is tried, then the ident card holds until the block ends. TVs with the same library and the same failures pick
   the same stand-in and show the same picture. TVs whose libraries or failures differ may differ for that block, and
   each shows what it can play. A stand-in is player behaviour, not part of the rules format or of the Day vectors; the
   rules document only notes it as non-normative.
5. **The banner shows wall-clock times in the device's local time zone, with daylight saving.** The schedule's own
   clock is a channel's fixed UTC offset (spec 07's broadcast day, Q-SCH-1), so a block's time slot is
   converted for display only: a viewer sees the times on their own clock, and "joining N min in" comes from the offset.
   The conversion never feeds back into the schedule. (Technical call.)
6. **The player belongs to a started period, not to the ViewModel.** The screen makes a player when it becomes STARTED
   and ends it when it stops, in this order: close the tuner (so any server encode ends), detach the player from the
   surface, release it (ADR-0016, 5). Backgrounding or standby therefore stops everything at once, and coming back
   starts a new player and a new sitting, anchored to the clock. An unexpected cancel while the sitting is running
   starts a fresh sitting rather than leaving a frozen screen; the machine stops only when the session has ended.
7. **The schedule source is main-safe.** `ScheduleSource` is read from the main thread by a screen, and building a day
   is real work (seconds on the slowest device), so the built-in source switches to an injected dispatcher
   (default `Dispatchers.Default`) for its work. Its timings are logged as numbers only (the day's index and the
   milliseconds), never an ID or a title.
8. **The last channel is saved on every tune** in a small file per account holding only the channel ID (S1.4.2). The
   first time (nothing saved, or the saved channel is not on the air), the first of these with something on now is used
   (#375): the lowest-numbered unhidden channel whose rating ceiling is the PG tier (`RatingLadder` rank of PG, so
   TV-PG counts too), else the lowest-numbered channel held to a ceiling below PG, else the lowest-numbered channel (so
   channels with a higher ceiling, or none, go in number order). The ceiling is the one the channel is scheduled
   under, so Kids-band and once-kid-safe channels with no lower ceiling count as PG tier through the kids' cap. Little
   kids' channels are not preferred on a first open; the rule does not promise a new owner never sees one first.
9. **The app opens on the live screen.** The setup-complete placeholder is gone. After setup, and on every launch with a
   finished setup, the launch router sends the app to the live screen with nothing beneath it, so Back leaves the app.
   A session that ends while watching goes back to the launch router, which decides where the viewer goes.
   `MainActivity` is `singleTask`, so a start while it is open (the launcher, `am start -n`) brings it forward rather
   than stacking a second copy beneath which Back would land on the launch router again (#529).
10. **The shared channel manager is a later idea.** Letting TVs agree on a stand-in or a drift would need a shared
    place to keep that state; a Jellyfin plugin acting as a channel manager is parked in
    [#354](https://github.com/StationBreak/stationbreaktv/issues/354). Spec 14 needs none of it, because every
    decision above comes from the clock and the library.

## Update 2026-10-24: look-ahead for flipping (spec 15)

- **Look-ahead.** Once a channel's picture plays, the run resolves what is on the channel one step above and one below
  (`Neighbours`; one `PlaybackInfo` call and the URL, which starts no encode on the server), so a flip to either skips
  the round trip.
- **Ownership.** The handles belong to the run, not to a sitting. A commit takes the target's handle (if it is still
  for the item on air) and discards the others; the run's end, when live TV stops, discards all.
- **Kept fresh.** They are made again at each picture of the current channel (so after a block change or a skipped
  look while the number was moving). A held handle is refreshed per block of the current channel; a stale handle is
  re-checked and never played (see #389 for the remaining gaps). Look-ahead never runs while the viewer is moving the
  number.
- **Revisit** if the contract case `aPlaybackInfoAloneStartsNoEncode` fails on a supported Jellyfin (ADR-0016): a held
  handle then holds an encode, so `Neighbours` must stop holding handles and resolve at commit instead.
- **Retargeted.** A handle waits, so it is played from the schedule's position at the commit, not the one it was
  resolved for (`TuneController.tune(prepared, override, start)`); a flip's tune is reported as kind `neighbour`.
  A flip still shows the snow, whatever route it takes. A behind play's catch-up (spec 20, ADR-0021 4) is played the
  same way, from the schedule's position at its tune, and is reported as kind `catchup`.

## Decision 2026-10-24: flipping channels (spec 15, F1.4)

Spec 14 left the input shape open; spec 15 builds it. F2.2 (Select for the banner) will add its own command.

- **Commands.** `LiveChannel.run(commands: Flow<LiveCommand>)` takes `LiveCommand.Flip(direction)` and
  `LiveCommand.Previous`. On the live screen (key down only, auto-repeat included): Up and Channel Up flip up, Down and
  Channel Down flip down, Menu goes to the previous channel. Back is unchanged: it leaves the app from live and is never
  the previous-channel key (Q-UX-2). The media next and previous keys are deliberately not mapped; they are reserved for
  pause and skip (#383). The keys land in PR #391 (https://github.com/StationBreak/stationbreaktv/pull/391).
- **Settle, then commit.** A press moves the number at once (`LiveState.Choosing`) while the old channel keeps playing.
  After `LiveTimings.flipSettle` (400 ms, a default like the others) with no further press, the commit stops the old
  play and tunes the target under the snow. Only the channel the viewer stops on is tuned; look-ahead (above) covers
  its neighbours.
- **Previous is immediate.** It commits at once with no settle and toggles between the last two channels. With nothing
  earlier, or an earlier channel that is no longer flippable, it does nothing.
- **Flip order.** The unhidden channels of a lineup snapshot, refreshed in the background so a press never waits on a
  read. A target with nothing on the air is stepped past in the same direction; a full wrap back to the playing channel
  tunes nothing.
- **A flip shows the snow, not the old picture.** These devices decode one video at a time, so the old picture cannot
  stay up while the new one loads. Owner decision, 2026-10-24. This replaces the earlier idea of keeping the player and
  picture up until the new one is ready.
- **Measurement.** Each committed flip writes exactly one line, except a commit whose lookup throws, which logs a
  failure line (#388). The line is `SBLIVE flip toFirstFrameMs toPlayingMs settleMs elapsedMs outcome from route
  fallback`, timed from the last press. The clock starts when the live channel processes the command, so a press queued
  behind an unwinding commit is timed slightly short. `from` is the route of the first attempt and `route` the one that
  finally played; they differ after a fallback. The gate counts the flips whose first attempt was direct (`from=direct`),
  whatever they fell back to. Outcomes: playing, slate, standin, failed, superseded,
  abandoned. A ring buffer keeps the newest `flipLogSize` (50). The Phase 1 gate reads these
  lines (S1.4.5).
  2026-12-23 (#553): the on-screen diagnostics view (S1.4.4) is built: Settings → Channel change times lists the ring buffer
  newest first (outcome, time to playing, time to first picture, route and any second try). It reads it through
  `RecentFlips`, which points at the running `LiveChannel`, so it is empty each time live TV starts; it shows numbers
  and these fixed names only, and nothing leaves the TV. Device check pending.
  2026-10-25 (#392): the flip line ends with `lookupMs` (the commit's schedule lookups) and `handoverMs` (commit sent to the
  new sitting's tune start, -1 with no tune), and the tune line ends with `loads`, `loadMs`, `maxLoadMs`, `loadKb` and
  `container` (the media loads before the tracks are known; numbers and the container type only). Look-ahead now also runs
  while a channel shows a slate or ident card, so a flip off a card is a neighbour tune.
  `handoverMs` is that of the committed item's own first tune, so on `outcome=standin` it never includes the slate's
  hold (-1 if the item never tuned). An HLS transcode reports the playlist's container (for example `x-mpegurl`) in `container=`.
  2026-10-27 (spec 17, PR C2): a channel picked in the guide (Select on a program on now) is tuned through the same
  commit, so it writes a flip line too, with `settleMs=0` like Menu; that line alone ends with `via=guide` after
  `handoverMs`, so a gate can count guide tunes apart. Flip and Menu lines are unchanged.
  2026-10-25 (#392, lead C): the tune line's load fields change meaning, replacing the first #392 meaning above (media load
  events, which read `loads=1-2 loadMs=0 loadKb=0` on direct play because a progressive file is one long load that
  Media3 reopens inside when the extractor seeks). They now count data source opens (HTTP requests) from the play call
  until the tracks are known, for the current play only (each source is tied to its media item's id, the play's
  generation): `loads` is the number of opens, `loadMs` the sum of their time, `maxLoadMs` the longest, `loadKb` the bytes
  read, `container` as before, and the new last field `opensKb` the start positions of the main media's opens in KB, in
  order, comma-separated, at most 8 with a trailing `+` when capped (an index read at the far end of the file shows as a
  large entry after the first). The play's own subtitle files are left out of every count, by the item's subtitle URIs,
  compared in memory and never kept or logged, so HLS segments (other URIs) still count. Numbers only. A fault in the
  counting leaves the play alone and logs -1. Limits: the time of an open is connect plus response headers, not the
  first body byte; failed and interrupted opens count; an open still in flight when the tracks are known is not
  counted; opens and reads that land just before the tracks event reaches the looper are counted.
  2026-10-25 (#392): a press no longer waits for a pending commit's schedule lookup to unwind (a day build can take
  seconds), so the number keeps moving; a commit cancelled by a newer press writes its line as `superseded` (`abandoned`
  if the run ended), and one that outlives its cancel cannot land. `BuiltInScheduleSource` is single-flight per key
  (lineup revision, libraries, cut-offs): concurrent misses share one build that runs in the source's own scope, so a
  cancelled caller leaves it running for the others, and a failed build is not kept. `ScheduleWarmer` builds today's
  days in the background on each lineup load or refresh, and the following day within an hour of a channel's day
  ending, with each channel's schedule layout, at the normal priority (a tune that meets a build joins it, so a lower
  priority would only slow that tune); the warmer's waits are capped at five minutes and the app coming to the
  foreground makes it look again, since a `delay` does not run in standby. Each build logs `DayBuild day ms snapshotsMs
  poolsMs channels` and each layout `DayLayout day ms` (numbers only). `NextDayBuild` now rarely appears, since the
  warmer builds ahead; a build that a tune does wait for still logs it. A commit that failed writes a `failed` line, and
  a `superseded` line is written when the older commit unwinds, so it can land after the newer flip's line.
  Presses made at a cold launch before any lineup is held are queued and applied when it arrives, not lost; the number
  does not move until then (to be revisited after the device run's DayBuild and DayLayout numbers).
- **AVI is not offered for direct play** (PR #386, ADR-0016's route choice). On both reference devices every AVI
  (MPEG-4 Part 2) direct-play attempt failed slowly and then played fine through the server, so the capability probe no
  longer offers it and those files go straight to direct stream or transcode. The tune line carries `from=`, `route=` and the
  load-failure name.

## Amendment 2026-11-08: a programme that left the library (spec 26, [ADR-0025](0025-repairing-today.md))

- **A gone item is gap-filled, not stood in for.** A block whose item has left the library (no current row) is filled
  when the schedule source names the block, by `GapFill.pick`: the longest item that still fits what is left of the
  block, ties by hash, never running past the block. It shows no slate and is not retried. The screen and the guide read
  the same answer. Decisions 2 and 3 are unchanged for an item that is still in the library and fails to play.
- **`StandIn.pick` stays for tune failures.** An item that exists and cannot play still gets the retry, the slate and the
  stand-in described above.
- **On a repaired day the pool is narrower.** When a day has a selection repair (ADR-0025), a stand-in and the naming
  fill read the day's **tail pool**, not the day pool. They are not recorded, and every lookup must give the same answer,
  so they can use only what the record holds, read by id. The pool is narrower there, and a programme can come round
  again sooner than on a day with no repair. A day with no repair keeps its built day pool.

## Consequences

- A viewer sees a channel that matches the guide, apart from a deliberate, bounded drift that any retune clears.
- Two TVs in one home can show a different stand-in only when their libraries or failures differ. That is accepted.
- The banner's times are for people; the schedule's are for the clock. The two are never mixed.
- The screen and the schedule source are read on the main thread safely, and leaving the screen never leaves an encode
  running on the server.
