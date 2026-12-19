<img src="fastlane/metadata/android/en-US/images/icon.png" width="96" alt="Banyan icon">

# Banyan

An offline-first, privacy-first Android app for mapping your family tree, friend groups and contacts as a pannable graph, with birthdays, reminders and "last contacted" tracking.

> **Status:** early development. Nothing is usable yet.

## Principles

- **Private by default.** Every integration (contacts, call log, SMS, calendar, notifications) is opt-in, and each permission is requested only when you turn on the feature that needs it.
- **Offline.** All data stays on your device in an encrypted database, unless you turn on backup to your own Google Drive. No analytics, no telemetry.
- **Open source.** MIT.

## Building

Requirements: JDK 21 and the Android SDK (compileSdk 37.2).

```sh
./gradlew assembleFossDebug     # debug APK
./gradlew testFossDebugUnitTest # unit + Robolectric tests
./gradlew ktlintFormat          # fix formatting
```

### Flavors

| Flavor | Distribution | Notes |
|---|---|---|
| `foss` | GitHub | Optional call-log and SMS reading |
| `play` | Google Play | Call-log and SMS permissions removed, as Play policy requires |

## Branches

- `dev`: default branch; all pull requests target it.
- `release`: released code. Tagging `vX.Y.Z` on `release` publishes a signed APK to GitHub Releases.

## License

[MIT](LICENSE)
