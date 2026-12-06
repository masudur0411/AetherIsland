# Contributing to Aether Island

Thanks for helping make Aether Island better. Issues and pull requests are welcome.

This project is public, so please keep issues, pull requests, screenshots and logs
free of private notification content, secrets, keystores, tokens and local machine
paths.

## Ways to contribute

- Report bugs with clear reproduction steps (device model, Android version, what you expected, what happened)
- Suggest focused feature ideas
- Improve Compose UI, animations, accessibility or Android compatibility
- Add tests and documentation
- Translate the app or polish existing strings (see `app/src/main/res/values-*/`)

## Development setup

Requirements:

- **JDK 17**
- **Android Studio** with Android SDK 36 (or a standalone SDK)
- An Android 8.0+ device or emulator for on-device testing

Build a debug APK:

```bash
./gradlew assembleDebug
```

## Tests

The unit-test suite lives in `app/src/test`. Run it before sending a pull request:

```bash
./gradlew testDebugUnitTest
```

**Known state (December 2026): 1,755 of 1,757 tests pass.** Two failures are
pre-existing and known — please don't "fix" them as a drive-by in an unrelated PR;
they are tracked separately:

- `SystemEventReceiverTest` — the power-connected ("plugged in") card expectation
- `AppNotificationFilterTest` — the sensitive-settings app eligibility expectation

If your change adds behaviour, add or update tests for it where the existing suite
has a pattern to follow.

## Code style

- Match the existing code: Kotlin + Jetpack Compose, the package layout and naming
  already in the tree
- Keep changes focused — one feature or fix per pull request where possible
- New user-facing features should come with a settings switch, following the
  existing DataStore-backed settings pattern, and should be off by default when
  they need a sensitive permission

## Signing

The release signing key is **not** in this repository and is never shared.
Contributors build debug builds; official release builds are signed by the
maintainer. A debug build will not install as an update over a release build —
uninstall first (this clears app data) if you switch between them.

## License

Aether Island is GPL-3.0 (based on Smart Island by Animesh Gupta, also GPL-3.0 —
see [NOTICE.md](NOTICE.md)). By contributing, you agree that your contributions
are licensed under GPL-3.0 as well.
