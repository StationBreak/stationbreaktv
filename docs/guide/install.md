# Install

## What you need

- A Fire TV device running Fire OS 6 or later (Android 7.1 or later). The app is built for a TV remote: everything
  works with the D-pad, Select, Back and Menu buttons.
- A [Jellyfin](https://jellyfin.org) server (12.0 or later), an [Emby](https://emby.media) server (4.8 or later) or a
  [Plex](https://www.plex.tv) server that the TV can reach. See [Set up your server](server-setup.md).

## Getting the app

Install StationBreak on Fire TV from the [Amazon Appstore listing](https://www.amazon.com/dp/B0HSKSTF84). That is the
usual way.

If you prefer to install by hand, StationBreak is also on the
[GitHub releases page](https://github.com/StationBreak/stationbreaktv/releases). Current releases there are notes only.
A release that includes APK files lists the SHA-256 of each APK and the fingerprint of the certificate it is signed
with. Check both before installing an APK by hand.

A copy from an app store and a copy installed by hand can be signed with different keys. Then Android won't install one
over the other, so to switch you uninstall first, which removes the sign-in and the settings on that TV.

## Testers

Testers install builds made by CI. The steps are in
[Install a CI build on a Fire TV](https://github.com/StationBreak/stationbreaktv/blob/main/docs/testing/install-ci-apk.md).
