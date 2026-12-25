# FAQ

**Do I need a media server?**
Yes. The app plays your own media from your own Jellyfin (12.0 or later), Emby (4.8 or later) or Plex server. It has no content of its own. See
[Set up your server](server-setup.md).

**Does it need the internet?**
To watch, it only needs to reach your server. A Plex server also needs plex.tv to sign in: see [Privacy](privacy.md). A server on your home network is enough. The Amazon version also contacts Amazon's store for the optional Pro purchase.

**Can I pause, or catch the start of a show I tuned in to late?**
Yes. Tuning in joins whatever is on, part-way through, but you can pause, go back as far as the start of the show
that's on, and skip ahead again up to where the channel is now. While you are watching, with no banner, info panel or
guide up, Left steps back and Right steps ahead. The channel's schedule keeps running while you're paused. A paused place is
kept for 60 minutes after the screen stops; after that, the channel picks up live.

**Why isn't a channel in the guide today?**
A channel with nothing to air today is not in today's guide, and comes back when it has something. **Channels** shows why a
channel isn't on, for example that nothing in your libraries fits it.

**The guide is empty, or says "Getting the listings…". What is it doing?**
While the first library sync runs, an empty guide says **Getting the listings…**. When that sync finishes, or rebuilt
days land, the guide reloads by itself.

**I changed my library. When do the channels change?**
The app reads the libraries again by itself. To read them now, choose **Settings → Update library** in the guide. Some
lineup changes start with the next day's schedule at 6 AM standard time (7 AM on the clock during daylight saving
time).

**How do I turn Family Mode on, or off?**
In the guide, open the menu and choose **Settings → Family Mode**. The first time it asks you to choose a 4-digit PIN;
after that it turns on at once, and turning it off needs the PIN. While it is on, Channels, Libraries, Update library and
Sign out stay shut until you turn it off. See [Mature content and Family Mode](mature-content.md#turning-it-on-and-off).

**How do I get rid of the PIN, or turn Family Mode off completely?**
In **Settings**, choose **Remove PIN** to forget the PIN, or **Turn off Family Mode** to leave it off for good (the
**Family Mode** row set to Off is only a temporary unlock, and Family Mode comes back after 2 hours without a key press).
Both ask for the PIN. **Turn off Family Mode** can also clear your hours and PIN. Lineup corrections are separate and stay
in effect. See [Mature content and Family Mode](mature-content.md#turning-it-on-and-off).

**I forgot my Family Mode PIN.**
With a Jellyfin server, choose **Forgot PIN?** on the PIN pad. The TV shows a code: a server administrator approves it with Quick Connect in
Jellyfin, and the PIN is cleared and Family Mode turned off. See
[If you forget the PIN](mature-content.md#if-you-forget-the-pin).

Quick Connect is Jellyfin's, so an Emby or Plex server can't reset the PIN. Clearing the app's data on the TV removes it, and
also signs you out and removes your channels.

**Can I set hours for when the TV is limited to Tots, Kids or Teens, or off the air?**
That is hours of operation. The **Hours of operation** row in Settings appears with StationBreak Pro. It needs a PIN first, and the PIN always
overrides the hours. The TV follows the schedule, and the PIN always gets you past it. See
[Hours of operation](mature-content.md#hours-of-operation-pro).

**Can Family Mode show more than the Tots channels?**
Yes. On the **Channels up to** row in Settings, right under **Family Mode**, press Left or Right to choose how far it reaches:
Tots (channels 1 to 33), Kids (1 to 66) or Teens (1 to 99). While Family Mode is on, changing it asks for the PIN. See
[Choosing how far it reaches](mature-content.md#choosing-how-far-it-reaches).

**A title is on the wrong channel, or I don't want it on my channels. What can I do?**
Hide it, or with Pro move it to the band it belongs on, or mark it explicit so it goes to After Hours. This is your
household's own list: it changes nothing on your server. See [Hiding and moving titles](mature-content.md#hiding-and-moving-titles).

**Where do I see, or undo, what I've hidden or moved?**
In the guide, open the menu, choose **Settings** and then **Lineup changes**. Each row has an **Undo**. The list is the same with or
without Pro. If your Pro has lapsed, you still see, and can undo, the moves and marks you made earlier. Someone who never
had Pro only has hides. Hiding, moving or marking a title takes it out of the rest of today's guide on the channels that
may no longer carry it. Undo puts it back from the next day's schedule at 6 AM standard time (7 AM on the clock during
daylight saving time). Each row also says where the title is now, for example **On 220 Golden Age Matinee**, with its
next airing, or **Off the air** for a hidden title, **No channel carries it**, or **Not on the schedule yet**.
**Rebuild rest of today**, above the list, applies your changes to the rest of today's guide now: hidden and moved
titles drop from the rest of today, and a moved title can land on its new channel today.

**How long do my channel changes take?**
In the guide, open the menu, choose **Settings** and then **Channel change times** (the last row). It lists your recent channel
changes, the newest first, with how each one ended, how long the picture took and how it came, under one line with the
typical and the slowest time. It is the same with or without Pro, and Family Mode does not shut it. It starts empty each
time live TV starts, shows only numbers (no titles, channel names or server address), and nothing leaves the TV.

**Does hiding a title ask for my PIN?**
Only if you've set a Family Mode PIN. A right PIN then covers further changes and undos for 5 minutes, and each one starts
the 5 minutes over. The window ends if the app goes to the background or the screen turns off. See
[The PIN and the 5-minute grace window](mature-content.md#the-pin-and-the-5-minute-grace-window).

**Why can't I move a title to Kids or Teens?**
A title rated R, NC-17 or TV-MA, or marked explicit, can't be moved into Tots, Kids or Teens. See
[The limit](mature-content.md#the-limit).

**I hid a title, but it's still on. Why?**
Hiding takes it out of the rest of today's guide. What is on now stays on until it ends.

**How do I sign out, or change server?**
In the guide, open the menu and choose **Settings → Sign out**. The app asks first, with **Stay signed in** highlighted, so
pressing OK by accident keeps you signed in. Choose **Sign out** to sign out of this TV. You'll need to sign in again on
this TV, and you can pick another server then. On Plex the TV then says the server couldn't be told: remove this TV in
your Plex account's list of devices if you want its access ended there.

**What does "When changing channel" do?**
It chooses what shows for the moment a channel takes to tune in: the station's **Stand-by card** (the default) or
**Static**, like an old TV. It's in **Settings** in the guide.

**Can I watch in a 4:3 window, or with the look of an old tube TV?**
Yes, with StationBreak Pro. **Settings → 4:3 picture frame** frames every channel in a 4:3 window, and **Show in 4:3** on a
channel in **Channels** does it for that channel only. **Settings → CRT look** adds faint scanlines and darker corners.
Both are off until you turn them on. Family Mode does not lock them. See [Free and Pro](free-and-pro.md).

**Some titles have more than one version. Which one plays?**
**Settings → Playback → Default version** chooses: **Best** (the default) plays the biggest picture this TV can play, and
**Lowest** plays the smallest, to save data.

**My server uses a self-signed certificate. Can I still use https?**
Yes. The app shows the certificate's fingerprint and asks whether to trust it. See
[Certificates and http](certificates.md).

**The app says the certificate isn't trusted, and offers nothing else.**
The certificate is probably from a private certificate authority, which the app doesn't use. See
[What doesn't work](certificates.md#what-doesnt-work).

**Does the app collect data about me?**
No. It talks to your media server. If you sign in with Plex, it also talks to plex.tv. The Amazon version talks to
Amazon's store for the optional Pro purchase. Crash reports are a separate, optional exception: they are off until
you turn them on, and only then can the app send a crash report to the developer. See [Privacy](privacy.md).

**Is StationBreak free? What does Pro add?**
The app is free, with the channels it builds for you and up to 5 of your own. Pro is an optional one-time purchase in
the Amazon Appstore version. It adds changing the lineup (switching built-in channels on or off, hiding, renumbering,
reset) and more than 5 channels of your own. It also adds the **4:3 picture frame**, showing one channel or every
channel in a 4:3 window, and the **CRT look**. See [Free and Pro](free-and-pro.md).

**Where can I buy Pro? What if I get a refund?**
Paid Pro is sold on Amazon, for Fire TV only. The GitHub download has Pro unlocked. After a refund your built-in
channels return to the lineup StationBreak builds, and channels of your own beyond five (the five with the lowest IDs keep working) are locked, not
deleted. See [If a purchase is refunded](free-and-pro.md#if-a-purchase-is-refunded).
