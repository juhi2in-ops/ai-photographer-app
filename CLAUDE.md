# CLAUDE.md

Real Photo Studio: Android app for guided, verified-real profile photos (Indian matrimony first).
Product: `docs/PRD.md`. Phases and acceptance criteria: `docs/ROADMAP.md`. Repos to learn from: `docs/RESOURCES.md`.

## Layout
- `app/`: Android app (Kotlin, Jetpack Compose, CameraX). Package `app.realphotostudio`.
- `core-logic/`: pure Kotlin, **no Android imports**. Scene presets, exposure tuning, device tiers, and later pose matching and stacking maths. Included build; the app depends on `app.realphotostudio:core-logic`.
- `gradle/libs.versions.toml`: every dependency version. Add new libraries here, not inline.

## Commands
- Core logic tests (runs anywhere, no Android SDK): `./gradlew -p core-logic test`
- Debug APK: `./gradlew :app:assembleDebug`
- App unit tests: `./gradlew :app:testDebugUnitTest`
CI (`.github/workflows/ci.yml`) runs all three on every push.

## Rules
- Work one roadmap phase at a time; a task is done when its acceptance criteria pass on a real phone.
- Put any logic that can be tested without a phone in `core-logic`, with unit tests.
- Decide features from **device capabilities** (`CameraCapabilities`, `DeviceTier`), never from Android version numbers.
- Raw Camera2 only for manual controls, behind our own camera interface, in as few files as possible.
- Real-time work stays on the phone. Never put API keys in the app: cloud calls go through Firebase Cloud Functions.
- Personal photos never leave the phone except for opt-in copy-this-photo.
- **Licenses:** Apache-2.0 and MIT code may be used or copied with attribution. GPL code (PhotonCamera, Fossify Camera, Open Camera) is reading only: never copy from it.
- Every user-facing string goes in `res/values/strings.xml` **and** `res/values-hi/strings.xml`.
- Never commit `google-services.json`, keystores or `local.properties`.
- Commit after every working step, with a clear message.
