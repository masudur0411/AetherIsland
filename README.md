<p align="center">
  <img src="assets/app-icon.jpg" width="120" height="120" alt="Aether Island Logo" />
</p>

<h1 align="center">Aether Island</h1>

<p align="center">
  <strong>A Dynamic Island for Android — notifications, music, calls and more, in a floating island around your camera cutout.</strong>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Version-1.2.2-blue?style=for-the-badge" alt="Version 1.2.2" />
  <img src="https://img.shields.io/badge/Platform-Android%208.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/License-GPL--3.0-3b82f6?style=for-the-badge&logo=gnu&logoColor=white" alt="GPL-3.0" />
  <img src="https://img.shields.io/badge/Package-com.aetherisland.app-lightgrey?style=for-the-badge" alt="Package com.aetherisland.app" />
</p>

<p align="center">
  <a href="https://github.com/masudur0411/AetherIsland/releases">Releases</a> &bull;
  <a href="#features">Features</a> &bull;
  <a href="#install">Install</a> &bull;
  <a href="#permissions">Permissions</a> &bull;
  <a href="#privacy">Privacy</a> &bull;
  <a href="#build-from-source">Build</a> &bull;
  <a href="#credits--license">Credits</a>
</p>

---

## Features

### ⭐ Karaoke lyrics, word by word

The headline feature. When a song plays, the island can fetch **synced lyrics and highlight them word by word** as the track plays, with auto-scroll. Tap the lyrics to open a full **focus view**. Lyrics are tried in this order:

1. **BiniLyrics** — word-by-word timings
2. **BetterLyrics** — word-by-word timings
3. **KuGou** — line-synced lyrics
4. **LRCLIB** — line-synced lyrics

For Hindi tracks, a synced **Devanagari** version is preferred when one is available.

- **Lyrics share card** — turn the current lyric moment into a styled 1080×1350 image and share it from the lyrics view
- **Offline lyrics cache** — lyrics once fetched are kept on the device, so the same song shows its lyrics again without a network connection

### Notifications in the island

- Notification cards for messaging and other apps, with the app icon, message text and the notification's own action chips (for example WhatsApp's or Telegram's own reply/read/mute actions)
- Cards expand from the compact pill; grouped notifications are collected into one card
- **Per-app island control** — choose which apps may appear on the island (with a master switch)
- **Per-app time windows** — an app can be limited to showing on the island only inside the hours you set
- **Notification history (opt-in, off by default)** — if you switch it on, notifications are kept in a local on-device database with a **72-hour default retention** that you can change or clear at any time. See [Privacy](#privacy)

### Music

- Music card with album art that **slowly rotates while a track is playing**, a **wavy seek bar**, and transport controls
- **Previous / Play-Pause / Next are always shown** in the expanded card. Next uses the player session's skip action when the app offers one, and falls back to a system media key when it doesn't
- A small **equalizer animation** in the expanded music card (a state-driven visual indicator, not a live audio visualiser — can be switched off)
- **Album-art edge colour** — the island's edge glow can take its colour from the current track's artwork (per-app edge colours can override it)

### Calls

- Call cards for regular calls **and WhatsApp / Telegram VoIP calls**, with a live **call timer**
- **Speaker toggle** on the call card that routes audio through the phone's own call-audio routing and shows the real route state
- Answer / end-call actions from the island

### Two islands at once

- **Dual island split** — a second, smaller companion pill can sit alongside the main island so two live items (for example a call and music) don't have to fight for one spot
- **Fixed slots** — music and timer can hold their slots together instead of replacing each other (a call or navigation card always takes over)

### Live activities and system events

- **Timers and stopwatches** from clock apps, with live countdowns
- **Navigation** — next turn, distance and ETA while you navigate
- **Downloads and uploads** with live progress and transfer speed
- **Charging** — with **live wattage and estimated time-to-full**, shown on the compact pill as well as the expanded card, plus a choice of charging animation styles (**Pulse, Wave, Bolt**)
- Battery, Wi-Fi, VPN, Bluetooth, USB, headphones, hotspot, flashlight and recording events
- **Next alarm** indicator (opt-in)

### Screenshots and quick actions

- **Screenshot card (opt-in, off by default)** — after you take a screenshot, a card appears with **Share / Edit / Delete** actions (delete asks Android's system confirmation on Android 11+)
- **Quick access row** under expanded cards: **Torch**, **Screenshot**, **Do Not Disturb**

### Privacy dots (opt-in, off by default)

- Optional camera / microphone indicator dots (green for camera, orange for microphone) shown when an app uses them. Camera detection uses Android's camera callback; microphone detection is best-effort and can vary by device

### Make it yours

- **Themes and accent colours** — six island themes (Classic, Midnight, Aurora, Sunset, Ocean, Rose) with a choice of accent colours
- Island **size and position sliders**, one-tap position presets, separate portrait/landscape behaviour, lock-screen presets
- **Gesture actions** — assign actions to gestures on the island
- **Invisible idle** (opt-in) — the island can hide completely while nothing is happening
- Idle widgets (clock, weather from Open-Meteo, next alarm, net speed and more) when nothing else is showing
- Every feature above has its own switch in Settings — Aether additions live in the "Aether Island v1.1" and "Aether Island v1.2" settings sections

### Demo samples

- A built-in **Demo tab** posts sample cards to the island so you can try every feature instantly — Power, Connectivity and Activities samples, plus dedicated **Aether v1.1** and **Aether v1.2** sets covering themes, charging animations, the lyrics card, fixed slots and more. Clearing the samples restores your own look

### Updates

- An **in-app update checker** looks at this repository's GitHub Releases and tells you when a newer version is available

---

## How it works

Aether Island listens to the system — notifications, media sessions, calls and system events — decides what deserves the island, and renders it as a floating pill that expands into a card. Settings switches gate every step.

![Architecture — the app's components and how they connect](assets/architecture.png)

*The components and how they connect. Editable sources live in [docs/diagrams](docs/diagrams).*

![Flow — how a notification becomes an island](assets/flow.png)

*How a single notification travels: captured by the listener, checked against the per-app filter and the shade (Mirror Only) setting, then shown as a pill — with music taking the lyrics path and calls taking the call-card path.*

---

## Screenshots

> 📸 **Coming soon** — screenshots will be added here. The shots planned:

| Shot | What it shows |
| --- | --- |
| Home island (collapsed) | The island pill sitting at the camera cutout on the home screen |
| Music + lyrics | The expanded music card with album art and word-by-word lyrics |
| Lyrics focus view | The full-screen lyrics view opened by tapping the lyrics |
| Call card | An ongoing call with timer and speaker toggle |
| Settings | The main settings screen with the feature switches |

---

## Install

1. Download the latest APK from [**GitHub Releases**](https://github.com/masudur0411/AetherIsland/releases).
2. Open the APK and allow **installing from your browser/files app** if Android asks.
3. Open Aether Island and grant the two permissions it needs to work:
   - **Notification access** — so it can show your notifications in the island
   - **Display over other apps** — so it can draw the island
4. Optional features (screenshot card, privacy dots, weather location, etc.) ask for their own permissions only when you switch them on.

The in-app updater checks the same Releases page, so updates are announced inside the app.

---

## Permissions

Aether Island declares the permissions below. The core island needs only notification access and overlay; everything else belongs to an optional feature and is used only when you enable it. This table mirrors [PRIVACY.md](PRIVACY.md).

| Permission | Why | Needed? |
| --- | --- | --- |
| Notification access (`BIND_NOTIFICATION_LISTENER_SERVICE`) | Read notifications so they can appear in the island | **Core** |
| Display over other apps (`SYSTEM_ALERT_WINDOW`) | Draw the island over other apps | **Core** |
| Foreground service (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`) | Keep the island running | **Core** |
| Internet (`INTERNET`) | Update checks against GitHub Releases; optional online features (lyrics lookup, weather) | Core for updates; online features can be switched off |
| Network / Wi-Fi state (`ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`) | Network and Wi-Fi event cards, net-speed widget | Optional features |
| Images (`READ_MEDIA_IMAGES`, `READ_EXTERNAL_STORAGE`) | Find your latest screenshot for the screenshot card | **Opt-in** (screenshot card) |
| Audio settings (`MODIFY_AUDIO_SETTINGS`) | Switch call audio between earpiece and speaker from the call card | Call feature |
| Bluetooth (`BLUETOOTH`, `BLUETOOTH_CONNECT`) | Bluetooth event cards and call-audio routing | Optional features |
| Location (`ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION`) | Location-based weather and widgets | Optional features |
| Calendar (`READ_CALENDAR`) | Show your next calendar event on the date widget | Optional feature |
| Usage access (`PACKAGE_USAGE_STATS`) | App-usage based utilities that need it | Optional feature, granted by you in system settings |
| DND policy access (`ACCESS_NOTIFICATION_POLICY`) | The quick-access Do Not Disturb action | Optional feature |
| Write system settings (`WRITE_SETTINGS`) | Utilities that change a system setting on your behalf | Optional feature, granted by you in system settings |
| Ignore battery optimisations (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`) | Keep the island alive on aggressive battery managers, if you choose to allow it | Optional |
| Sensitive notifications (`RECEIVE_SENSITIVE_NOTIFICATIONS`) | Show notification content the system marks sensitive, on devices that support it | Optional |
| Vibrate (`VIBRATE`) | Haptic feedback on island interactions | Core |
| Boot completed (`RECEIVE_BOOT_COMPLETED`) | Restart the island after a reboot | Core |
| Kill background processes (`KILL_BACKGROUND_PROCESSES`) | Used by an in-app utility action | Optional feature |
| Accessibility binding (`BIND_ACCESSIBILITY_SERVICE`) | Declared for an optional accessibility-based helper; only active if you enable that service in Android's accessibility settings | **Opt-in** |
| Interact across users (`INTERACT_ACROSS_USERS_FULL`) | Declared in the manifest for multi-user/profile handling on supported devices | System-level; not user-facing |

You can review and revoke every permission in Android settings at any time.

---

## Privacy

Aether Island has **no accounts, no ads, no analytics and no telemetry**. Notifications are processed on your device; the optional notification history is stored only in a local on-device database (72-hour default retention) and is excluded from Android backup and device transfer. The only network requests are update checks against GitHub and the optional online features you enable (lyrics, weather). Full details: **[PRIVACY.md](PRIVACY.md)**.

---

## Build from source

Requirements: **Android Studio** (or a standalone Android SDK, platform 36) and **JDK 17**.

```bash
git clone https://github.com/masudur0411/AetherIsland.git
cd AetherIsland
./gradlew assembleDebug
```

The debug APK lands in `app/build/outputs/apk/debug/`.

> **Signing note:** the release signing key is **not** in this repository. Builds you make from this source are debug/unsigned unless you supply your own keystore — they will not install as an update over the official release builds, and vice versa. Official builds are published on the [Releases](https://github.com/masudur0411/AetherIsland/releases) page.

---

## Credits & License

Aether Island is licensed under the **GNU General Public License v3.0** — see [LICENSE](LICENSE).

- **Based on [Smart Island](https://github.com/agupta07505/SmartIsland) by Animesh Gupta** (GPL-3.0). The original island engine, cards and settings come from that project; the GPL attribution also lives in the app's About screen.
- **Karaoke lyrics, the Aether Island feature set, rebrand and releases by Masud.**
- Feature ideas (no code taken) and font attributions are listed in [NOTICE.md](NOTICE.md).

Community:

- 📣 Telegram channel — [**Aether Family**](https://t.me/aether_family) (all of Masud's apps: releases, updates, fixes)
- 💻 GitHub — [github.com/masudur0411](https://github.com/masudur0411)
