# Contributing to StationBreak

Thanks for helping. This page covers how to open a pull request, what you agree to when you contribute, and the
checks CI runs on every pull request.

> **Outside contributions aren't being accepted yet.** The app-store additional permission that every contribution is
> licensed under is still a draft, waiting for its final text and a review by a qualified party
> ([#745](https://github.com/StationBreak/stationbreaktv/issues/745), [ADR-0003](docs/adr/0003-licensing-and-contributions.md)).
> Until it is final, pull requests from outside the project will not be merged. Issues, bug reports and ideas are welcome.

## Opening a pull request

1. Fork the repository and create a branch from `main`.
2. Make your change. Keep each pull request to one change, so it's easy to review.
3. Sign off every commit (see [Sign off your commits](#sign-off-your-commits-dco)).
4. Run `./gradlew spotlessApply` to fix formatting and license headers before you push.
5. Open a pull request against `main` and fill in the template: what changed, and the proof that it works. Keep it short.

Every check in [CI checks](#ci-checks) must pass before a pull request can merge. Pull requests are squash-merged,
so the pull request's title and description become the commit message on `main` and the changelog entry. Write them
for someone reading the history, not for the reviewer.

Write `Closes #N` only when the pull request finishes the whole issue, because GitHub closes the whole issue on merge.
For partial work write `Addresses #N (item X)` and tick the item in the issue.

## Tunables

A tunable is a safe default in configuration, not a hard-coded value. A tunable that changes the schedule is an
optional field in the [channel rules format](docs/rules-format.md), so every TV computes the same schedule.

## Before you push

CI is metered, so iterate locally and let CI run once.

- Run `scripts/preflight.sh` before pushing. It runs CI's checks on your machine: the script tests, `actionlint`,
  `zizmor`, `gitleaks`, the sign-off check and the Gradle build. It needs JDK 21, the Android SDK, docker and `uv`;
  a missing tool fails its step with an install hint. Add `--emulator` to also run the instrumented tests on a local
  API 25 emulator (it tells you the `sdkmanager` command if the SDK lacks one), and `--contract` to also run the
  [container contract tests](#container-contract-tests) against each Jellyfin version in the matrix.
- To scan for secrets and check the changed modules on each push, switch on the pre-push hook once per clone:
  `git config core.hooksPath .githooks`. Without it only CI scans.
- Open the pull request as a draft. CI doesn't run on drafts.
- When preflight passes, mark the pull request ready for review. That runs CI once.
- Batch review fixes into one push. Every push to a ready pull request runs CI again.
- CI on the final head must be green before merge.
- To bring a branch up to date, rebase it locally and push with `--force-with-lease`. Don't use GitHub's "Update
  branch" button or `gh pr update-branch`: the merge commit has no `Signed-off-by` line and fails the required
  [DCO check](#sign-off-your-commits-dco).
- To see what a branch changes, diff with three dots: `git diff origin/main...HEAD`. Two dots also show the changes
  `main` has gained since you branched, reversed.
- `osv-scanner` runs on a pull request only when it changes `gradle/`, a `*.gradle.kts` file, `gradle.properties` or
  `build-logic/`. It also runs weekly on `main`. The check a ruleset can require is `osv-scanner-result`: the
  reusable workflow reports a different name when it skips than when it runs ([ADR-0012](docs/adr/0012-ci-gates-advisory-until-flip.md)).
- `scorecard.yml` runs the OpenSSF Scorecard weekly and on pushes to `main`, and posts its results to code scanning. It never blocks anything. `ossf/scorecard-action@*` is on the repository's allowed-actions list.

## Commit messages

Use [Conventional Commits](https://www.conventionalcommits.org/): a type, an optional scope, and a short summary.
For example:

```text
ci: cache the Gradle wrapper
docs: fix a broken link in the README
```

Common types are `feat`, `fix`, `docs`, `test`, `build`, `ci` and `chore`. The pull request title must follow it too: CI checks it (`.github/workflows/pr-title.yml`), because the squash-merge commit takes the title and semantic-release reads its type on main (`feat` raises MINOR, a `!` raises MAJOR, anything else PATCH).

## Sign off your commits (DCO)

StationBreak uses the [Developer Certificate of Origin](https://developercertificate.org/) (DCO) instead of a
contributor license agreement. By signing off a commit, you certify that you wrote it or otherwise have the right
to submit it under the project's license.

Sign off with `git commit -s`. Git adds a trailer with the name and email from your Git config:

```text
docs: fix a broken link in the README

Signed-off-by: Your Name <you@example.com>
```

To sign off commits you've already made on your branch, run `git fetch origin` and `git rebase --signoff origin/main`, then `git push --force-with-lease`.

The `checks` job fails a pull request (at its "Check sign-offs" step) if any of its commits has no `Signed-off-by:` trailer
in its last paragraph whose email is the commit author's email (case aside). `git commit -s` does that when your
Git config's email is the one you commit with. The only exception is a
commit from the Renovate dependency bot, on a pull request Renovate opened, that GitHub itself created and signed
for the `renovate[bot]` account (a bot can't certify the DCO). Don't click "Update branch" on a Renovate pull
request: the merge commit it makes has no sign-off, so the sign-off check fails. Ask Renovate to rebase instead.

## License and the app-store permission

StationBreak is licensed under the GNU General Public License, version 3 or later, with an additional permission
for app stores ([LICENSE](LICENSE), [ADR-0003](docs/adr/0003-licensing-and-contributions.md)). Its SPDX
identifier is:

```text
GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
```

Some app stores (Apple's, for example) have terms that conflict with the GPL. The additional permission, under
section 7 of the GPL, lets anyone distribute StationBreak through such a store, as long as they also make the
source available outside the store under the same license, and add no restrictions of their own beyond what the
store requires. The full text is at the end of [LICENSE](LICENSE).

**When you contribute, you agree that your contribution is licensed under these same terms, including the
app-store permission.** You keep your copyright. Because the permission is part of the license from the start,
the project never needs to ask contributors for it later.

Every Kotlin source file and Gradle build script starts with this header, which `./gradlew spotlessApply` adds
for you:

```kotlin
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-StationBreak-AppStore
```

## CI checks

All checks run in GitHub Actions on every pull request that is ready for review (not on drafts). Here's what each one does and how to fix a failure.

A repository ruleset on `main` is what stops the merge. The job ids it requires, and the ones an admin still has to add (`sign-debug`, `osv-scanner-result` and the `review-verdict` status), are in [ADR-0012](docs/adr/0012-ci-gates-advisory-until-flip.md) (amended 2026-12-22). A job that this workflow skips reports its id, and the ruleset treats that skip as a success. A workflow that never starts leaves the check pending and blocks the merge, which is why the Jellyfin contract workflow is not one of those ids.

| Check | What it checks | How to fix a failure |
| --- | --- | --- |
| `verify` | Skipped when the PR changes only `docs/`, `LICENSE` or `*.md` files. Module dependency rules, the KMP tests with no Android SDK and `./gradlew check` (the rows below). On a PR that doesn't need the release build (see `assemble`), `check` leaves out the release-variant `detekt` and `licensee` tasks, which would compile every Android module's release variant again; debug lint and unit tests, and every other task, still run. It runs in parallel with `assemble`; the old single `build` check was split into the two so a cold build cache fits each one's timeout | See the rows below for the task that failed |
| `assemble` | Skipped as `verify` is. `assembleGithubDebug` always, for the device tests. `assembleAmazonRelease` and `assembleGithubRelease` only on pushes to main and on a PR that touches what a release build depends on: a `build.gradle.kts`, `settings.gradle.kts` or `gradle.properties` file, `build-logic/`, `gradle/`, a `.pro` file or `proguard*`/`consumer-rules*` file, any `AndroidManifest.xml`, a `release` source set, `res/xml/`, `app/trust-anchors/`, a key store, `config/lint/`, `config/detekt/`, `ci.yml`, or a diff that adds or removes `@Serializable`, `@SerialName`, `@Keep` or `kotlinx.serialization` (`.github/scripts/release-scope.sh`). Then the APK inspection (signature, manifest, release APKs not debuggable, [ADR-0011](docs/adr/0011-debug-build-signing.md); every APK carries every channel mark in `core/ui/channelmarks.sha256`, byte for byte, #748) and the APK upload | The Gradle step names the failing task; for an APK inspection failure, the error names the APK (and, for channel marks, each missing, changed or unlisted file) |
| ↳ `spotlessCheck` | Kotlin style (ktlint) and the SPDX header on every `.kt` and `.gradle.kts` file | Run `./gradlew spotlessApply` and commit the result. ktlint can't fix some rules automatically (wildcard imports, for example); fix those by hand |
| ↳ `detekt` | Static analysis of Kotlin code | Fix the reported issue. The report names the rule and the line |
| ↳ `lint` | Android Lint. Issues in the Security category are errors | Fix the reported issue |
| ↳ `test` | JVM unit tests | Fix the code or the test |
| ↳ `allTests` | Each Kotlin Multiplatform module's `commonTest`, on the JVM and on Linux (`linuxX64`), whose compiler rejects `java.*` in `commonMain` | Fix the code or the test. For an unresolved `java.*` reference in `commonMain`, use a Kotlin common API instead |
| ↳ lineup gate | The household-view lineup gate (#1035): the real planner on the frozen fixtures, as `jvmAuditTest` in `:core:engine`. `check` runs it; `allTests` and `:core:engine:allTests` do not, so a green `allTests` says nothing about it. A catalog bump (or any recipe or planner change) moves its pinned reports | Run `./gradlew :core:engine:lineupGate` to see the failures and warnings. If the change is meant, write the pinned fixtures and reports again with `./gradlew :core:engine:lineupGateGoldens` (`core/engine/src/audit/gate/golden`) and commit them with the change. Run both before a catalog bump goes up for review |
| ↳ KMP tests with no Android SDK | `:core:model:jvmTest` and `:core:scheduler:jvmTest` with no Android SDK in the environment ([ADR-0004](docs/adr/0004-kmp-shared-core.md)) | Keep Android dependencies out of the `[KMP]` modules ([MODULES.md](docs/MODULES.md)) |
| ↳ `checkArchitecture` | Each module's declared dependencies follow the allowed edges in [MODULES.md](docs/MODULES.md#dependency-graph-allowed-edges), and the Jellyfin SDK stays inside `data:jellyfin`, and OkHttp stays out of the other `[KMP]` and `[JVM]` modules. The error names the module, the dependency, the configuration and the rule broken. It also runs on its own, first, in the "Module dependency rules" step, because a broken rule can make the full build fail earlier with a less helpful Gradle error | Remove the dependency, or depend on what MODULES.md allows instead (for example a `core:domain` port rather than a `data:*` module). Changing the rules means changing MODULES.md and `ArchitectureRules.kt` in `build-logic` together, in a pull request that says why |
| ↳ logging guard | No module declares OkHttp's `logging-interceptor` (`checkArchitecture`, in any configuration), and no source imports `okhttp3.logging.HttpLoggingInterceptor` (`detekt`), because it would print URLs, headers and tokens ([MODULES.md](docs/MODULES.md)) | Remove the dependency or the import. Log through the adapter's `AdapterLog` seam instead |
| ↳ `checkTrustSurface` | The trust API (`X509TrustManager`, `TrustManager`, `TrustManagerFactory`, `HostnameVerifier`, `SSLContext`, `SSLCertificateSocketFactory`, and `.hostnameVerifier(` / `.sslSocketFactory(` calls) is named only in the `trust` package of `data:net`, matched by its full path, plus a few app files exempt by exact path in `TrustSurfaceRules`. Trust-all patterns, process-wide verifier or socket-factory setters and `CertificatePinner` are named nowhere. A tripwire over the source text with comments removed. It runs as part of `check` in every module | Keep trust decisions in `data:net`'s `trust` package. Never add a trust-all verifier or manager; to widen what is trusted, pin the certificate (spec 05) |
| ↳ `checkOverrideLibrary` | No `AndroidManifest.xml` uses `tools:overrideLibrary`, so a library that needs a newer Android version than API 25 can't slip in | Use a version of the library that supports API 25 (minSdk 25 or lower), or a different library |
| ↳ `checkLintSecurity` | Every issue in Lint's own Security category is `severity="fatal"` in `config/lint/lint.xml` (the Lint DSL cannot raise a whole category). Reads the issue IDs from the `lint-checks` that matches the AGP version. IDs in the file that are not Security issues are ignored; an ID listed twice is fatal only if every entry is. Runs in `:app`'s `check` | Add each ID the message names to `config/lint/lint.xml` as `<issue id="…" severity="fatal" />`. If `lint-checks` did not resolve after an AGP bump, fix the offset in `LintSecurityRules.lintChecksVersion` |
| ↳ `licensee` | Every dependency of `app`, `data:jellyfin` and `data:net` has a license on the allowlist of GPL-compatible licenses, and can be identified (the allowlist is `LicenseePlugin` in `build-logic`) | Use a dependency with a compatible license, or raise it in the pull request so it can be discussed |
| ↳ trust-anchor tests | The bundled Let's Encrypt roots match their pinned SHA-256, are self-signed CAs and are valid for another year; the network security config trusts only the system store plus those roots, permits cleartext in exactly one place and has no debug overrides | See [Bundled Let's Encrypt roots](#bundled-lets-encrypt-roots). Never add a user-CA source or a second cleartext permission to make a test pass |
| `emulator` | Skipped unless the PR changes `app/`, `core/`, `data/`, `feature/`, `build-logic/`, `gradle/`, a `*.gradle.kts` file, `gradle.properties` or `ci.yml`. Instrumented tests on an Android 7.1 (API 25) Android TV emulator, the oldest Android version StationBreak supports (`minSdk` in `gradle/libs.versions.toml`; the decision is [Q-DEV-1](docs/ASSUMPTIONS.md) and the [SPEC](docs/SPEC.md) platform table). The tests run in two shards on two emulators, `emulator (main)` and `emulator (guide)` (`:feature:guide` alone); `emulator` itself is the required check and passes only when both did. A failure caused by the emulator or runner (an empty `<failure>`, an instrumentation run that crashed: `testRunFailed`, "Test failed with status -1", "System has crashed", "Process crashed", a surfaceflinger or system_server crash, a dead emulator, no results, a step timeout) is retried once; a failed assertion never is (`.github/scripts/instrumented-infra.sh`). Each shard's logcat and results are in its `instrumented-test-reports-<shard>` artifact | Don't call APIs newer than API 25 without a version check |
| ↳ dependency verification | Every file Gradle downloads matches its SHA-256 in `gradle/verification-metadata.xml` ([ADR-0013](docs/adr/0013-dependency-verification.md)). It runs inside `verify`, `assemble` and `emulator`. A failure names the artifact | New or updated dependency: rebuild the file ([Dependency verification](#dependency-verification)). A checksum that changed for a version you didn't touch is a real alarm: don't regenerate it, report it |
| `checks`: dependency verification guard | The verification file or its settings were loosened, or a file under `.github/` turns verification off or rewrites it | Run `bash .github/scripts/verification-guard.sh .` to see which rule. Remove the setting it names. Don't work around it |
| `checks`: device-proof guard | Any text file in the tree (workflow, script, Gradle or build-logic file, Taskfile) names the `serverAddress` argument of the on-device probe, which would hand CI the owner's server address | Run `bash .github/scripts/device-proof-guard.sh .` to see the file. Remove the argument: the owner supplies it by hand, never CI |
| `jellyfin-contract` (own workflow) | Runs only when a PR changes `data/jellyfin/`, `data/net/`, `core/domain/`, `core/model/`, `build-logic/`, `gradle/libs.versions.toml`, `gradle/verification-metadata.xml`, `settings.gradle.kts` or its own file, and not on drafts. The adapter against real Jellyfin servers in Docker (`:data:jellyfin:contractTest`), once per version in its matrix, directly and behind a subpath proxy. A weekly run (and a manual one) tests the floating `latest` tag too. Not a required check ([ADR-0012](docs/adr/0012-ci-gates-advisory-until-flip.md)) | See [Container contract tests](#container-contract-tests). Failures are in the job log, which carries only test output |
| `checks`: sign-offs (DCO) | Every commit is signed off | See [Sign off your commits](#sign-off-your-commits-dco) |
| `sign-debug` | Re-signs the debug APK with the CI debug key. Skipped for a docs-only pull request, a fork, and Renovate, and when `assemble` did not succeed | The log names the signing step that failed. Forks and Renovate never receive the key ([ADR-0011](docs/adr/0011-debug-build-signing.md)) |
| `publish` | Uploads the signed debug APK (and on `main` the benchmark APK and its R8 mapping) as the run's device-facing artifacts, only when `checks`, `verify`, `assemble`, `sign-debug` and `emulator` passed (`emulator` may be skipped), so an APK on a run is from a fully green run (#249). Same skips as `sign-debug`. CI debug and benchmark APKs carry the run number as `versionCode` (#146) | Nothing to fix in this job: look at the failing job it needs. The `internal-*` artifacts are hand-offs between jobs, kept a day: never install them |
| `review-verdict` | A commit status. A workflow reviews a pull request into `main` once CI passes, and the project's review App sets the status: pending until the head has a review, failed on a blocking finding ([ADR-0012](docs/adr/0012-ci-gates-advisory-until-flip.md)) | A contributor does nothing. A first-time contributor's pull request waits for the owner's `ok-to-review` label. A maintainer handles a blocking finding |
| `osv-scanner-result` | On a pull request that changes dependency files or build logic, passes only when the OSV scan succeeded. The scan job itself is `osv-scanner` / `osv-scan`. Every other pull request skips `osv-scanner-result` | The scan log names the new vulnerability. Fix it, or record an ignore in `gradle/osv-scanner.toml` with a reason and an `ignoreUntil` date |

Device-facing APKs are uploaded by `publish`, only after `verify` and the other jobs it waits for have passed, so a red run has none. Still install only from a run whose conclusion is success: a green attempt followed by a red re-run keeps the first attempt's APK. To download one and install it on a Fire TV, see [Install a CI build on a Fire TV](docs/testing/install-ci-apk.md).

To run the Gradle checks locally (with an Android SDK installed):

- The build needs JDK 21. Gradle doesn't download one for you, so with only another JDK installed the build fails
  with "Cannot find a Java installation on your machine matching this tasks requirements: {languageVersion=21 …}".
- The first build also downloads the Kotlin/Native toolchain (for the `linuxX64` target), so it takes longer.

```bash
./gradlew check
```

## Container contract tests

`data/jellyfin/src/contractTest` holds the adapter's contract suite. It starts a real Jellyfin server (and, for the
subpath cases, a Caddy proxy) with Testcontainers, completes the startup wizard through the API, makes movie, TV and
mixed libraries of synthetic media inside the container, and runs the same cases twice: directly, and behind the
proxy with Jellyfin's Base URL set to `/jf`. `check` compiles it so it can't rot, but never runs it: it needs Docker.
Without Docker the suite is skipped, not failed.

```bash
# Any image from the matrix in .github/workflows/jellyfin-contract.yml, by digest:
JELLYFIN_IMAGE=ghcr.io/jellyfin/jellyfin@sha256:<digest> ./gradlew :data:jellyfin:contractTest
scripts/preflight.sh --contract    # runs it once per matrix line
```

Testcontainers starts its own containers on random ports and removes them; it never touches other containers on
the machine. Its reaper image is pinned by digest in `src/contractTest/resources/testcontainers.properties`; CI turns
the reaper off, because the runner's VM is discarded.

To add or drop a Jellyfin version, change one line of the matrix in `.github/workflows/jellyfin-contract.yml`:
`{ tag: "12.2", digest: "sha256:..." }`. Get the digest with `docker buildx imagetools inspect ghcr.io/jellyfin/jellyfin:<tag>`
and use the index digest it prints. The matrix holds the two newest 12.x minors and never drops the one the owner's
server runs ([ADR-0006](docs/adr/0006-jellyfin-12-only.md) decision 4): when a new minor ships, add it and drop the oldest
in the same pull request. The Caddy image in
`ContractEnvironment.kt` is pinned the same way. The suite fails if the server needed anything but the modern
`Authorization: MediaBrowser ...` header, and its failures print the assertion and test output only: it never prints a
request body or reads a container log.

The `emby-contract` job in the same workflow runs `:data:emby:contractTest --tests '*EmbyContractTest'` (probe, sign-in,
library paging, the adapter log) against a throwaway Emby server it starts from `scripts/emby-contract-server.sh`
(#1355). Phil approved it on 10 Dec 2026, accepting the licence risk under these rules, which the job and script keep:
the official `emby/embyserver` image is pulled from Docker Hub at a pinned version and digest (the matrix holds the
current stable and beta lines; resolve a tag with `docker buildx imagetools inspect emby/embyserver:<tag>`); it is never
cached, mirrored or uploaded as an artifact; each run starts from a fresh config with one ffmpeg-generated clip and uses
no Emby Connect and no Premiere key; port 8096 is bound to loopback and the container is removed in a step that always
runs; Emby is named only as a compatibility reference. Emby's terms (16 Aug 2026) grant a personal, non-commercial,
non-transferable licence and forbid copying the software, and the 2016 download terms accept telemetry sent to Emby. The
other Emby contract classes (playback, collections, details) need the hosted demo server's episodes and collections and run
by hand with `EMBY_CONTRACT_URL`, `EMBY_CONTRACT_USER` and `EMBY_CONTRACT_PASSWORD`. The same ADR-0012 reason that keeps
the Jellyfin job off the required-check list applies to this one: a path filter makes the check absent on other pull
requests, and a digest in the check name goes stale on every pin bump.

## Bundled Let's Encrypt roots

Fire OS 6 (API 25) trusts ISRG Root X1 but not ISRG Root X2 or Root YE, so the app bundles those two as extra trust
anchors in `app/src/main/res/raw/`. The source, fingerprints and the reasons Root YR is left out are in
[app/trust-anchors/README.md](app/trust-anchors/README.md).

`TrustAnchorsTest` fails the build when a bundled root has less than a year of validity left. To refresh a root (or
add one):

1. Download it from <https://letsencrypt.org/certificates/> and compare it with the README's source and checks.
2. Put the PEM in `app/src/main/res/raw/` (lower-case name, underscores), and add its `<certificates src="@raw/...">`
   line to `app/src/main/res/xml/network_security_config.xml`.
3. Update the fingerprint constants in `TrustAnchorsTest` and the table in the README together, and have the owner
   compare the new fingerprints with an independent source in the pull request.

`NetworkSecurityConfigChainTest` exercises the X2 anchor with a frozen Let's Encrypt intermediate that Root X2 signed
(E8, valid until 2027-03-12); the cross-signed Root YE test says nothing about X2, because a certificate that shares
its subject and key with a bundled anchor is that anchor. The test fails from 30 days before that date (and after it),
so it cannot be forgotten: refresh the frozen chain from a certificate X2 still signs, or decide to drop the X2 anchor.
Without a chain test, only the fingerprint pin and the key and signature checks in `TrustAnchorsTest` remain.

A bundled root also comes out, not only gets refreshed, when it is distrusted: if a root program (Mozilla, Chrome,
Apple, Microsoft) or the CA announces a distrusted or compromised root, a mis-issuance involving it, or a key
compromise, remove its PEM, its config line and its pins in the same pull request, and say why in the description. An
anchor the platform would no longer trust must not stay trusted here just because it is bundled.

Don't add `src="user"` (a user-installed CA), a second `cleartextTrafficPermitted`, debug overrides outside a debug
source set, or a custom `TrustManager`: `NetworkSecurityConfigTest` and Lint's Security category reject them.

## Dependency verification

Gradle checks every file it downloads (dependencies, plugins and the `build-logic` build) against a SHA-256 in
`gradle/verification-metadata.xml`. After adding or updating a dependency or plugin, rebuild the file. Renovate's
PRs fail `verify` and `assemble` with a dependency verification error until the baseline is rebuilt. Push the rebuilt file as a
signed-off commit to the Renovate branch. Renovate then treats the branch as edited and stops rebasing it. The owner
asks an agent session on their development machine to do the rebuild.

Rebuild from a fresh Gradle user home, so nothing already cached is skipped, with a JDK 21 and the Android SDK. The
rebuild runs plugins and tools at versions that have no checksum yet, so run it with no credentials in the
environment (no cloud or registry tokens, no SSH agent):

```bash
GRADLE_USER_HOME="$(mktemp -d)" ./gradlew --write-verification-metadata sha256 --continue \
  help buildEnvironment check lint detekt \
  assembleAmazonDebug assembleAmazonRelease assembleGithubDebug assembleGithubRelease \
  assembleGithubDebugAndroidTest linuxX64Test :data:jellyfin:contractTest
```

`:data:jellyfin:contractTest` is in the list so that Gradle resolves the contract suite's runtime classpath (Testcontainers
and its dependencies), which `check` only compiles. Without `JELLYFIN_IMAGE` it fails in a second, having started no
container, and that failure is expected here (`--continue` lets the rest finish and the file still gets written); with
Docker absent it skips.

Keep the `<configuration>` block as it is. Then run `bash .github/scripts/verification-guard.sh .`, which must pass.

Reviewing the diff is the point: a checksum in the file is only as good as the one it was copied from. For each
added or changed entry, compare the `sha256` with the `.sha256` file next to the artifact in the repository that
published it. Google's repository lists one for every file
(`https://dl.google.com/dl/android/maven2/<group path>/<name>/<version>/<file>.sha256`); Maven Central lists
one for many, and for the rest only a `.sha1`, which can confirm a mismatch but is weak evidence of a match.
A new entry for a dependency nobody added, or any change to an unchanged version, is a reason to stop and ask.

## Debug signing key

CI signs debug builds with the **CI debug key**, which is kept in the repository's Actions secrets
(`DEBUG_KEYSTORE_B64`, `DEBUG_KEYSTORE_PASSWORD`), never in the repository
([ADR-0011](docs/adr/0011-debug-build-signing.md), amended 2026-10-18). Every CI debug APK has the same signature, so
each one installs over the previous one on a test device. The key never signs a release build.

A push to `main` also builds the github **benchmark** variant (release code, not debuggable, application ID
`tv.stationbreak.app.benchmark`) and signs it with the same key. It is uploaded as
`stationbreak-github-benchmark-main-<shortsha>.apk` (30 days), for device measurements, and is never published.

A debug build on your machine, or in CI for a pull request from a fork, is signed with Android's own per-machine debug
key instead. It works the same, but it can't install over a CI build: uninstall `tv.stationbreak.app.debug` first.

The CI debug certificate's SHA-256 fingerprint is:

```text
00:47:8A:2B:61:D1:ED:A5:77:93:77:13:57:0A:AB:17:9E:55:FD:C2:85:F8:4E:D2:28:3E:15:B7:E4:21:65:22
```

Until 2026-10-18 debug builds were signed with a public key committed as `debug.keystore` (fingerprint
`57:4B:E8:75:…:BA:80:B1`). It is retired: anyone can still sign with it, so never install an APK signed with it.

## Cutting a release

Owner only. Releases are built and signed by CI from a tag ([ADR-0011](docs/adr/0011-debug-build-signing.md)).

**Required before the first tag.** The release workflow runs from the tagged commit, so its own checks can't protect
it from a tag pushed by someone else. These repository settings are the real gate, above all the required reviewer:

- a tag ruleset for `v*` that only the owner can update or delete, and a second one that only the owner and the
  release App can create;
- a deployment policy on the environment `release` limited to tags `v*`, with the owner as required reviewer;
- the four secrets (`RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`,
  `RELEASE_KEY_PASSWORD`) as **environment** secrets of `release`, never repository secrets;
- the environment variable `RELEASE_CERT_SHA256` (a variable, not a secret) set to the release certificate's SHA-256:
  `keytool -list -v -keystore <keystore> -alias <alias> | sed -n 's/^[[:space:]]*SHA256: //p'` (the hex digest only; colons are
  allowed).

Every merge to `main` is a release: `.github/workflows/semantic-release.yml` runs semantic-release, which tags
`vMAJOR.MINOR.PATCH` and publishes a GitHub release with notes. From the Conventional Commits since the previous tag, a
breaking change (`!` or a `BREAKING CHANGE:` footer) bumps MAJOR, a `feat` bumps MINOR, anything else bumps PATCH
(`.github/release/release.config.cjs`). It needs a GitHub App that can create `v*` tags (variable `VERSION_BOT_APP_ID`, secret
`VERSION_BOT_PRIVATE_KEY` of the environment `semantic-release`, limited to `main`; no bypass on the `main` ruleset);
until then it does nothing. Such a release has no APKs.

To ship signed APKs:

1. Open Actions, Release, Run workflow, and pick the tag. To make a pre-release, first push a `vX.Y.Z-rc.N`,
   `-beta.N` or `-alpha.N` tag on a commit of `main` yourself.
2. CI builds both flavors unsigned with no secrets, then waits for your approval of the `release` environment. After
   you approve, a separate job (no checkout) signs and checks them against the pinned certificate, and a last job
   attests them and adds them to the tag's release, or creates a draft release for a tag that has none.
3. On a release that is already published, your approval in step 2 is the last check: the files are public as soon as
   they are added. A draft you check (APKs, `SHA256SUMS`, signing certificate fingerprint) and publish by hand.

A tag below the SemVer of the commits since the last final release fails before the build
(`scripts/release-version.sh`).

## Crash reports (a build setting)

Opt-in crash reports (#96, Q-PRIV-1 in [docs/ASSUMPTIONS.md](docs/ASSUMPTIONS.md)) go to the owner's own endpoint, which is
never in this repository. A build has them only when `CRASH_REPORT_URL` is set when it is built: an `https` URL with no
user name or password in it, from the environment variable or from a Gradle property (for example in
`~/.gradle/gradle.properties`, outside the repository). Empty, the default and what CI builds, means the build has no
crash reporting and the Settings sheet has no Send crash reports row. Do not commit the value, and do not put a secret in
it: the URL ends up in the APK, where anyone who unpacks it can read it, so the endpoint must accept writes from anyone,
give nothing back, and limit the rate and size of what it takes and treat it as untrusted. Even in a build that has
it, nothing is collected or sent until the viewer turns the row on. The release workflow passes it from the
`CRASH_REPORT_URL` Actions secret the owner sets (#1189), so a tagged build has crash reporting only while that secret is
set. The endpoint is a small AWS stack in `infra/crash-endpoint/`, deployed by the `Deploy crash endpoint` workflow; its
setup and how the owner reads reports are in [docs/beta/crash-endpoint-runbook.md](docs/beta/crash-endpoint-runbook.md). What a report holds, and how it is redacted, is
in `app/src/main/kotlin/tv/stationbreak/app/crash/` and on the [privacy page](https://stationbreak.tv/privacy/).

## Code of conduct and security

Everyone who takes part is expected to follow the [Code of Conduct](CODE_OF_CONDUCT.md). To report a security
vulnerability, follow [SECURITY.md](SECURITY.md). Please don't open a public issue for it.
