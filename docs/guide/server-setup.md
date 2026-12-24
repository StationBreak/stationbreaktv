# Set up your server

## Server version

The app needs Jellyfin **12.0 or later** or Emby **4.8 or later**. An older server is refused with a message naming
the version it needs. Jellyfin 10.x is not supported. Plex is supported too, and signs in differently (see below).

The server must have finished its first-time setup (the setup wizard in the server's web page).

## Connect

A fresh install opens on a welcome screen. Choose **Get started**. On the next screen, type the server's address in **Server address**, then choose **Test**. The app does not search
your network for servers. Any of these forms work:

- a name and port: `jellyfin.local:8096`
- an IP address and port: `192.168.1.20:8096`
- a full address with a path: `https://media.example.com/jellyfin`

With no `http://` or `https://`, the app tries https first and then http. When a connection would not be encrypted,
it may ask you first: see [Certificates and http](certificates.md). Testing the address sends no password.

## Sign in

On Jellyfin and Emby, sign in with your server username and password. A Jellyfin server also offers **Quick Connect** (approve the code
from another signed-in Jellyfin app or the web page). Quick Connect has to be turned on in the server's settings; when
it isn't, the app says so and you use the password instead. Emby has no Quick Connect.

### Plex

Plex signs in with a code, not a password. On the Connect screen choose **Sign in with Plex**. The TV shows a short code:
on a phone or computer, go to [plex.tv/link](https://plex.tv/link), sign in to Plex if asked, and enter it. The code runs
out after a few minutes; press OK for a new one. If your Plex account reaches more than one server, the TV asks which one
to use; otherwise it goes on by itself. If you type a Plex server's address on the Connect screen and choose **Test**, the
app recognises it and points you to **Sign in with Plex**. Signing in this way means the TV talks to Plex's service as well as
your server: see [Privacy](privacy.md).

Only a Plex server's movie and TV show libraries are used; other kinds (music, photos) are skipped. Signing out removes the sign-in from this TV, but
the app can't tell Plex, so the TV stays in your Plex account's list of devices until you remove it there. The Family Mode PIN
can't be reset from the TV on Plex (see [If you forget the PIN](mature-content.md#if-you-forget-the-pin)).

Any account works, admin or not. The account must be allowed to play media: if the server refuses, ask whoever runs
it to check that this account and this TV are allowed. The TV keeps only the sign-in token the server issues, stored
encrypted, never the password. On Jellyfin and Emby you can revoke that token from the server's dashboard, under its
devices list. On Plex, remove this TV from your Plex account's list of devices at plex.tv.

## Choose libraries

Pick which of the server's libraries feed the channels. Change the choice later from the guide: **Settings →
Libraries**. **Settings → Update library** reads the libraries again straight away.

Channels are built from the metadata your server keeps for every title: genres, ratings, studios, tags and the like. The
better your library's metadata, the better the channels. Library names and folder layout don't matter. If you made
collections on your server, the built-in channels can use them: turn on **Use my collections** in **Channels**.

**Anime and age ratings.** Kids channels (numbers 34 to 66), **Little Spirits** (family anime, including Studio Ghibli) among them, only
air titles that carry an age rating, and a title with no rating counts as adult. The AniList and AniDB plugins don't
write an age rating to Jellyfin, so a library whose anime comes only from them leaves Little Spirits empty. Add a
metadata source that does write one, TMDb or TVDb, to the library's metadata downloaders, then refresh the metadata.
Titles that get a rating such as G, PG or TV-PG then fill the channel.

## Playback and transcoding

The app plays files directly when the TV can decode them. When it can't, it asks your server to transcode, so leave
transcoding allowed for the account if some of your files use formats an older Fire TV can't play. That applies to
Jellyfin, Emby and Plex.

On Jellyfin, if dialogue is too quiet on a stereo TV, whoever runs the server can try Jellyfin's **Stereo downmix
algorithm** and **Audio boost when downmixing**, in the Jellyfin dashboard under **Dashboard → Playback → Transcoding**.
See [Jellyfin's downmix page](https://jellyfin.org/docs/general/post-install/transcoding/downmix/). These settings only
change audio the server itself downmixes to stereo, such as a surround track it converts to two channels. They do not
change audio that is played directly or decoded on the TV. For the app's own levelling, see
[Volume levelling](volume-levelling.md).
