# Privacy Policy — Aether Island

Last updated: December 4, 2026

Aether Island runs on your Android device. It has **no user accounts, no ads, no analytics or telemetry SDKs, and it never sells or shares your data.** This document explains honestly what the app can access, what (very little) ever leaves your device, and the controls you have.

## What the app processes on your device

When you grant notification access, Aether Island processes notifications from your other apps so it can show them in the island. This may include:

- App name and package name
- Notification title and text
- Notification icons or large images
- Notification action labels
- Call and media notification details, including media artwork, playback state, duration and position

The app also stores its own settings (island size, position, enabled features, per-app choices) on your device using AndroidX DataStore, until you clear app data or uninstall.

## Notification history (opt-in, off by default)

The app offers an **optional** notification history feature. It is **off by default**. Only if you switch it on does the app keep a copy of notification details (app name, title, text) in a **local database on your device**. Nothing from this database is transmitted anywhere. By default, entries are deleted after **72 hours**; in the app you can change the retention period or clear the history at any time. The history database is also **excluded from Android cloud backup and device-to-device transfer** by the app's backup rules.

## Network use

Aether Island **does request the Android `INTERNET` permission**, and uses it only for the following:

- **Update checks:** the app queries the GitHub API for the public `masudur0411/AetherIsland` repository (release and repository information) so it can tell you when a new version exists. These are read-only (GET) requests. **No user data, device identifiers, or notification content is sent** — the request asks GitHub for public repository data, nothing more.
- **Optional online features:** some optional features (for example weather information, song-lyrics lookup, and network-status checks) make read-only requests to public services. These are covered by the in-app **network checks** setting; turn it off and the app makes no such lookups.

No other network transmission takes place. There is no server operated by the developer that receives your data.

## Permissions

Depending on the features you enable, the app declares and may ask for:

- **Notification access** (system-granted) — to show your notifications in the island
- **Display over other apps** — to draw the island
- **Internet and network/Wi-Fi state** — for the update checks and optional online features above
- **Images/media access** — only if you enable the screenshot card, to show your latest screenshot with Share / Edit / Delete actions
- **Audio settings** — so the call card can switch between earpiece and speaker during calls
- **Bluetooth** — to show Bluetooth connection state and route call audio
- **Location (coarse/fine)** — only for features that show location-based information, such as weather
- **Calendar** — only for features that show upcoming calendar events in the island
- **Usage access, Do Not Disturb policy access, write system settings, ignore battery optimisations** — only for the specific utilities and widgets that need them; each is granted by you in system settings
- **Vibration, boot completed, foreground service** — to tap feedback, restart after reboot, and keep the island running

You can review and revoke every one of these in Android settings at any time.

## Data sharing

Aether Island does not share your data with anyone. It contains no advertising, no analytics, and no crash-reporting service. External links inside the app (GitHub, Telegram) open in your browser or the relevant app; those services have their own privacy policies.

## Your controls

You can:

- Turn the island or individual features off in the app's settings
- Turn off notification history, change its retention, or clear it
- Turn off network checks to stop optional online lookups
- Revoke notification access, overlay, or any runtime permission in Android settings
- Clear app storage or uninstall the app to remove all locally stored data

## Changes

If a future version adds accounts, cloud sync, analytics, crash reporting, or any new data-sharing behaviour, this policy will be updated **before** that version is released.

## Contact

For privacy questions, open an issue in this repository — please do not include private notification content in a public issue.
