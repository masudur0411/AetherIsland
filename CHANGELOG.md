# Changelog

All notable changes to **Aether Island** are documented in this file.
The format is inspired by Keep a Changelog. This project is licensed under GPL-3.0.

> Aether Island began as a rebrand of Smart Island by Animesh Gupta (GPL-3.0) — see
> [NOTICE.md](NOTICE.md). The upstream project's own changelog (up to Smart Island
> 7.6.0, October 2026) is preserved in the project's history.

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
