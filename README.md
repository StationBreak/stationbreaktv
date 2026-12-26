# StationBreak

![StationBreak: Stan, a smiling TV with rabbit ears, waving beside the words "StationBreak, put your feet up"](art/brand/repo-banner.png)

Turn your Jellyfin, Emby or Plex library into always-on, flip-through broadcast channels on Fire TV.

> **Status:** the Phase 0 (Foundations) gate passed on 2026-10-18. Phase 1 (live channels) is built: the scheduler,
> the starter lineup, the player, offset playback, channel flipping and playback reporting. Its gate is still open on
> the Firestick flip speed ([#392](https://github.com/StationBreak/stationbreaktv/issues/392)). Phase 2 work is under
> way: the guide and banner, kid channels, pause and seek, channel management and the channel builder are built.
> Device checks for some of these are still pending.

## Docs

| Doc | What's in it |
| --- | --- |
| [User guide](https://stationbreak.tv/guide/) | For viewers: install, server setup, certificates, channels, FAQ, privacy. Published at stationbreak.tv |
| [Spec](docs/SPEC.md) | Vision, goals, architecture, MVP scope (source of truth) |
| [Epics](docs/EPICS.md) | One epic per roadmap phase, with its gate as acceptance criteria |
| [Backlog](docs/BACKLOG.md) | Features and user stories with testable acceptance criteria |
| [Roadmap](docs/ROADMAP.md) | Phase sequencing, dependencies, spikes, risks |
| [Modules](docs/MODULES.md) | Gradle module layout |
| [Rules format](docs/rules-format.md) | The channel rules file: schema, examples and the exact ordering algorithms, for other clients |
| [Assumptions & questions](docs/ASSUMPTIONS.md) | What's been assumed, decided, and still open |
| [ADRs](docs/adr/) | Architecture decision records |
| [Install a CI build](docs/testing/install-ci-apk.md) | For testers: download a CI APK and install it on a Fire TV over ADB |
| [Playback matrix](docs/compatibility/playback-matrix.md) | What the player did with a spread of files on real Fire TV devices, measured on device |
| [Remote keys](docs/remote-keys/README.md) | What Back and Select do on each screen, with a phone-sized chart per area |

The playback matrix is produced by the tooling in `scripts/playback-matrix/`.

## Assets

The launcher icon, the TV banner and the banner at the top of this README are the brand art: Stan, a console TV with
rabbit ears, and the Ranchers wordmark (see [DESIGN.md](DESIGN.md)). The SVG sources are in `art/brand/` (its README says
what each file is and how it is licensed), and `scripts/render-brand-art.sh <font-dir>` renders every PNG at its exact
size. The text is set in Ranchers and Space Mono Bold (both SIL OFL 1.1, from `github.com/google/fonts`). The fonts bundled in the app, with their licences and provenance, are listed in `core/ui/FONTS.md`.

## Third-party software

The player and its captions use [AndroidX Media3](https://github.com/androidx/media) (ExoPlayer, the HLS module, the
OkHttp data source and the UI module's `SubtitleView`), which is licensed under the Apache License 2.0 (the text is at
<https://www.apache.org/licenses/LICENSE-2.0>). Every other library the app ships is checked by Licensee against the
allowlist in `build-logic` ([ADR-0003](docs/adr/0003-licensing-and-contributions.md)).

The non-US rating table of the kid and grown-up holds is derived from the rating systems of the
[Android Open Source Project's TV app](https://android.googlesource.com/platform/packages/apps/TV/+/4e256ebdeb1333af4f2b9832d61078965e4a672f/ratings/),
licensed under the Apache License 2.0; see [NOTICE](NOTICE).

## Contributing

Outside pull requests are not being accepted yet, until the app-store permission is final ([#745](https://github.com/StationBreak/stationbreaktv/issues/745)); issues and ideas are welcome.

See [CONTRIBUTING.md](CONTRIBUTING.md). Contributions require a DCO sign-off (`git commit -s`). Everyone taking
part follows the [Code of Conduct](CODE_OF_CONDUCT.md). Report security vulnerabilities privately as described in
[SECURITY.md](SECURITY.md).

## License

GPL-3.0-or-later with an app-store additional permission: see [LICENSE](LICENSE) and
[ADR-0003](docs/adr/0003-licensing-and-contributions.md).
