# Google Play listing (draft, closed beta)

Status: **Draft for the owner (#1457).** Nothing here has been entered in Play Console or uploaded. This is the closed
beta for Android TV and Google TV with Pro hidden; Pro through Play Billing is [#1458](https://github.com/StationBreak/stationbreaktv/issues/1458).
The account type is the open decision in [#122](https://github.com/StationBreak/stationbreaktv/issues/122). The umbrella is [#34](https://github.com/StationBreak/stationbreaktv/issues/34).
It follows the shape of [the Amazon listing](amazon-appstore-listing.md); the copy there applies once "Fire TV" becomes "Android TV".
Answers marked **Owner** are recommendations only.

## Store listing

| Field | Draft | Notes |
| --- | --- | --- |
| App name | StationBreak | The app's label (`app_name`). **Owner** if it should differ ([#118](https://github.com/StationBreak/stationbreaktv/issues/118)) |
| Short description (80 characters) | `Your Jellyfin, Emby or Plex library as live TV channels, with a program guide.` | 78 characters |
| Full description (4,000 characters) | The Amazon long description, with "A Fire TV device running Fire OS 6 or later" replaced by "An Android TV or Google TV device (Android 7.1 or later)". It must mention "Android TV" | Plain text. Mentions no Pro and no price |
| App icon | 512×512 PNG: `store/icon-512.png` | |
| Feature graphic | 1024×500 PNG, no transparency | Not made yet |
| TV banner | 1280×720 PNG | `store/fire-tv-icon-1280x720.png` is the same size |
| TV screenshots | 1920×1080, at least one (Play wants 4 or more for featuring) | `docs/store/screenshots/*.png` |
| Privacy policy URL | `https://stationbreak.tv/privacy/` | As the Amazon doc records |
| Support contact | support@stationbreak.tv | As the Amazon doc records |

**Question for the owner:** does the beta listing say anything about Pro? The build hides it everywhere, so the draft says nothing.

## Policy and compliance

| Form | Draft |
| --- | --- |
| Data safety | Same answers as the Amazon "User data privacy" section: the app sends nothing to the developer, except diagnostics when the viewer opts in and a crash endpoint is set. Data goes to the viewer's own server by their own action, and, for a viewer who signs in with Plex, a sign-in request goes to Plex's service (plex.tv). Encrypted in transit; the viewer can delete it by clearing the app's data. **Owner** to confirm |
| Content rating | Same answers as the Amazon questionnaire (no content of its own, no ads, no purchases in the beta) |
| Target audience | 13 and older recommended, **Owner**. Kids' channels (Tots) are a filter on the viewer's own library, not content for children, so avoid the Families program unless the owner chooses it |
| Ads | None |
| App access | Instructions for reviewers use the public demo server. **Never commit its address or sign-in**: type them into the App access form (placeholders as in the Amazon "Testing instructions") |
| App category | Video Players & Editors, **Owner** |

## Android TV setup in Play Console

1. Setup, Advanced settings, Form factors: opt in to **Android TV**. This triggers the TV quality review.
2. Limit distribution to TV in the console as well. The play build's manifest requires `android.software.leanback` (`required="true"`, `app/src/play/AndroidManifest.xml`; touchscreen stays optional, and amazon and github keep leanback optional), which keeps phones and tablets off the device list. Still remove the phone and tablet form factors ([`docs/BACKLOG.md`](../BACKLOG.md), F4.3).
3. Turn on Play App Signing.
4. Create a closed-testing track, add testers, upload the bundle.

## Building the bundle

```bash
RELEASE_VERSION=1.2.3-beta.1 ./gradlew :app:bundlePlayRelease
```

The output is `app/build/outputs/bundle/playRelease/app-play-release.aab`, **unsigned**. Signing stays outside Gradle
([ADR-0011](../adr/0011-debug-build-signing.md)): a release step signs it with the Play **upload key** using `jarsigner`, and Play App Signing holds the app signing key.

- **Upload key:** whether it is the existing release key or a new one is the owner's call. The build does not depend on it.
- **Version code:** the same scheme as the other builds (`ReleaseVersion`). Play rejects a versionCode it has seen, so each upload needs a new one.
- **Checks that run with the bundle:** `verifyPlayReleaseBundle` runs after `:app:bundlePlayRelease` (CI wiring of the bundle build is a follow-up PR) and fails the build if the play release's minSdk is not 25, its targetSdk is below 34 (Play requires 34 or higher for new Android TV apps), the bundle has no base manifest, a 32-bit native library lacks its 64-bit twin, or a library is not 16 KB page-size aligned (AndroidX's graphics-path and datastore libraries are in the bundle today, in all four ABIs and 16 KB aligned). The merged manifest test (`BackupRulesTest`) checks the TV entries and each flavor's leanback `required` value and that no Appstore entries are present.
- **What the beta is:** `PRO_UNLOCKED` is false, the store is never available and the offer is `ProOffer.Store`, so there is no Pro row, note or purchase screen. No Play Billing or Play Services dependency exists yet.

## Before uploading

- The owner opens the Play developer account and decides the account type ([#122](https://github.com/StationBreak/stationbreaktv/issues/122)). A personal account made after 2023-11-13 needs a closed test with at least 12 testers for 14 days before production access.
- A device check on a Google TV or Android TV device: welcome screen, connect to a Jellyfin server (and the Plex sign-in screen), D-pad only through every screen, no Pro row in Settings.
