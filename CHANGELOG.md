# Changelog

All notable changes to **Aether Island** are documented in this file.
The format is inspired by Keep a Changelog. This project is licensed under GPL-3.0.

> Aether Island began as a rebrand of Smart Island by Animesh Gupta (GPL-3.0) — see
> [NOTICE.md](NOTICE.md). The upstream project's own changelog (up to Smart Island
> 7.6.0, October 2026) is preserved in the project's history.

## [1.2.2] - 2026-12-06

- **Charging wattage on the compact island card too** — while charging, the collapsed island now shows the live wattage next to the percentage (for example "81% 18.4W"), not only in the expanded view
- **Lyrics tap opens the lyrics card** — tapping the lyrics on the music card now opens the lyrics card; tapping the music still opens the app

## [1.2.1] - 2026-12-06

- **Demo tab covers the Aether features** — the Demo tab now has "Aether v1.1" and "Aether v1.2" sample cards: the equalizer + spinning-art music card, an ongoing call with timer and speakerphone, the timer card, the screenshot card, charging with wattage and time-to-full, a pinned progress card, the quick access row, the Aurora / Sunset / Ocean theme previews, the Pulse / Wave / Bolt charging animations, the album-art edge music card, the karaoke lyrics card and the music + timer fixed-slots pair. Theme and charging-style samples apply their look while they show; clearing the sample brings your own look back

## [1.2.0] - 2026-12-06

- **Island themes + accent colour** — six ready-made looks (Classic, Midnight, Aurora, Sunset, Ocean, Rose) and a colour for the island's edge
- **Position presets** — Default, Compact and Wide, plus three slots that save your current position
- **Charging animation styles** — Classic, Pulse, Wave and Bolt on the charging bar
- **Lyrics share card** — "Share card" in the lyrics view makes a picture of the current lines and opens the share sheet
- **Offline lyrics** — lyrics that loaded once are saved on the phone and show again without internet
- **Album art edge** — the island's edge takes the colour of the cover while music plays
- **Time windows per app** — an app's notifications show in the island only between the times you set
- **Per-app island style** — each app can have its own edge colour
- **Fixed dual-island slots** — music and timer keep their own place; calls and navigation still come first
- Backup now also saves the Aether v1.1 switches and all of the above

## [1.1.6] - 2026-12-06

- **GitHub links fixed** — every GitHub link inside the app (welcome popup, About, Support, Contribute) now opens the Aether Island repository instead of the developer profile; the Developer Contact button still opens the profile, as intended

## [1.1.5] - 2026-12-04

- **Honest privacy policy** — PRIVACY.md rewritten for Aether Island: it now states plainly that the app uses the internet for update checks, and that notification history is an opt-in, on-device feature
- **Real backup protection** — Android backup and device-transfer rules are now wired up and exclude the notification-history database and the debug log, so they never leave your phone through backup
- Repository tree cleaned up (build-tooling leftovers removed) ahead of the public source release

## [1.1.4] - 2026-12-03

- **Notification sound fix** — "Mirror Only (hide from system shade)" now defaults to **off**; with it on, the app was cancelling notifications as they arrived, which silenced their sound
- **Inline reply removed** — the island's own reply box is gone; replying now happens through each app's own reply action, which is the reliable path
- **Next button always shown** — the music card now always shows Next; when a player doesn't offer a skip action, a system media key is used as fallback

## [1.1.2] - 2026-12-03

- **Reply fixed again, properly** — replies from the island deliver reliably again on WhatsApp and Telegram
- **WhatsApp call fixes** — tapping speaker no longer jumps into the WhatsApp app, and ending a call from the island works as expected
- **About screen** — header now reads "Build by Masud", and both credits (the Smart Island base and the inline-reply code) moved into their own **Credits** section

## [1.1.0] - 2026-12-03

- **Ten features in one release**, each with its own switch in a new "Aether Island v1.1" settings section:
  - Dual island split — a second companion pill next to the main island
  - Charging wattage and time-to-full on the charging card
  - Screenshot card with Share / Edit / Delete (opt-in)
  - Quick access row — Torch, Screenshot, Do Not Disturb
  - Speakerphone toggle on call cards
  - Equalizer animation in the expanded music card
  - Master switches for invisible idle, gesture actions, next alarm and per-app island control

## [1.0.2] - 2026-12-03

- **Inline reply rebuilt** using Expressive Cutout's actual reply code (GPL-3.0, credited in About and NOTICE.md), with the previous version's notification-matching fallback kept as a safety net
- Telegram replies now work even though Telegram hides its reply action from the standard notification actions

## [1.0.1] - 2026-12-03

- **WhatsApp reply fix** — replies from the island no longer silently fail on grouped notifications; the reply finds the right conversation (and refuses rather than risk landing in the wrong chat)
- **Telegram reply fix** — the reply chip now appears on Telegram cards and sending no longer opens the Telegram app

## [1.0.0] - 2026-12-03

- **First public release as Aether Island** — new name, logo and package (`com.aetherisland.app`), based on Smart Island (GPL-3.0) with the karaoke-lyrics feature set
- **Proper release build** — debugging off, code shrinking on, signed with the project's own key so all future updates install over each other
- Welcome popup and About screen point to the Aether Family Telegram channel and the developer's GitHub; an in-app update checker watches GitHub Releases
