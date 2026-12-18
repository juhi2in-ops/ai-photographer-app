# Resources: repositories and sources for each part of the build

Checked on 18 December 2026 with GitHub search (stars, last push and license are from then).
Every repo below is active (pushed in late 2026) unless marked otherwise.

**License rule.** Real Photo Studio is a closed-source paid app. We may **use** Apache-2.0 and MIT
code as libraries or copy from it with attribution. GPL-3.0 projects are **reading only**: learn the
technique, never copy code. Claude Code must follow this (see `CLAUDE.md`).

## Big finding: Captured Real is mostly solved

The PRD planned to wrap the Rust `c2pa-rs` SDK ourselves. The Content Authenticity Initiative
already ships an **official Android library** with Kotlin APIs and hardware-backed signing
(Android Keystore and StrongBox). That turns week 11 from "build a JNI bridge" into "call a library".

| Repo | ★ | License | What we take |
|---|---|---|---|
| [contentauth/c2pa-android](https://github.com/contentauth/c2pa-android) | 15 | Apache-2.0 | The library. `Builder`, `Reader`, `KeyStoreSigner`, `StrongBoxSigner`. Via JitPack: `com.github.contentauth:c2pa-android`. Needs API 28+. Includes a Ktor `signing-server` for development |
| [contentauth/c2pa-android-example](https://github.com/contentauth/c2pa-android-example) | 2 | MIT | Small app that adds Content Credentials to camera photos: the pattern to copy |
| [contentauth/c2pa-rs](https://github.com/contentauth/c2pa-rs) | 468 | Apache-2.0 | The core under c2pa-android; read its docs for manifest JSON and assertions |
| [contentauth/c2pa-js](https://github.com/contentauth/c2pa-js) | 48 | MIT/Apache | Reads and verifies manifests in a browser: the base for our verification-link page |
| [contentauth/c2patool](https://github.com/contentauth/c2patool) | 185 | Apache-2.0 | Command-line tool to inspect our signed JPEGs during testing |

**Trust caveat (new risk).** A photo signed with our own self-made key will verify as *unknown
signer*, not *trusted*, in public C2PA validators. For a recognised badge, the signing certificate
must come from a CA on the C2PA trust list. Plan: in v1, show the badge on **our own verify page**,
which trusts our certificate (the PRD already says "own verification page first"); get a
trust-listed certificate before approaching matrimony platforms. Signing keys stay in
StrongBox/Keystore on the phone, and a Cloud Function issues each device a certificate.

## Camera core (weeks 2–4)

| Repo | ★ | License | What we take |
|---|---|---|---|
| [android/camera-samples](https://github.com/android/camera-samples) | 5.5k | Apache-2.0 | **Main reference.** One Compose-first catalog app with the samples we need: *Manual Controls* (ISO, shutter, focus distance in Camera2), *RAW / DNG*, *Zoom & Torch*, *Exposure*, *Luminosity* (brightness from the Y plane), *Image Labeling*, *Low-Light Boost*, *Extensions* |
| [android/snippets](https://github.com/android/snippets) | 1.2k | Apache-2.0 | The code shown on developer.android.com, kept up to date |
| [GrapheneOS/Camera](https://github.com/GrapheneOS/Camera) | 1.5k | MIT | A complete production CameraX app (privacy-focused). Good model for app structure, permissions, and saving to MediaStore |
| [eszdman/PhotonCamera](https://github.com/eszdman/PhotonCamera) | 1.2k | **GPL-3.0, read only** | Camera2 manual control and burst-merge pipeline on many real phones, Xiaomi and Samsung quirks included |
| [FossifyOrg/Camera](https://github.com/FossifyOrg/Camera) | 510 | **GPL-3.0, read only** | Simple camera; useful for device-specific workarounds |

Docs: [CameraX release notes](https://developer.android.com/jetpack/androidx/releases/camerax) (1.6 moved CameraX onto CameraPipe, the stack behind the Pixel camera; 1.7 alpha adds a Compose viewfinder).

## Scene engine and moon mode (weeks 5–7)

| Repo | ★ | License | What we take |
|---|---|---|---|
| [googlesamples/mlkit](https://github.com/googlesamples/mlkit) | 4.3k | Apache-2.0 | Image labeling, face detection and pose detection on CameraX frames (`android/vision-quickstart`) |
| [opencv/opencv](https://github.com/opencv/opencv) | 92k | Apache-2.0 | `HoughCircles` for finding the moon disc, `findTransformECC` to align burst frames, Laplacian variance to keep the sharpest frames. Android build: `org.opencv:opencv` on Maven Central (5.1.0 at time of writing) |
| [timothybrooks/hdr-plus](https://github.com/timothybrooks/hdr-plus) | 673 | MIT | Open implementation of Google's HDR+ burst align-and-merge: the method for moon and low-light stacking |

The moon flow in the PRD maps to OpenCV like this: detect (`HoughCircles` on a downscaled preview) →
exposure (our `ExposureTuner`, already written and tested) → burst → align (`findTransformECC`, or
phase correlation for speed) → keep the sharpest 30–50% (Laplacian variance) → average → unsharp mask.

## Guided profile shoot (weeks 8–10)

| Repo | ★ | License | What we take |
|---|---|---|---|
| [google-ai-edge/mediapipe-samples](https://github.com/google-ai-edge/mediapipe-samples) | 2.9k | Apache-2.0 | `examples/pose_landmarker/android`: 33 body landmarks in `LIVE_STREAM` mode on CameraX frames. Also face landmarker (chin, gaze, smile) and image segmenter (background check for the location finder) |
| [google-ai-edge/mediapipe](https://github.com/google-ai-edge/mediapipe) | 38k | Apache-2.0 | The framework itself; the model cards say what each model can and cannot do |

Docs: [Pose Landmarker for Android](https://ai.google.dev/edge/mediapipe/solutions/vision/pose_landmarker/android) (lite/full/heavy models; use lite for live preview).
Pose matching is ours to write: normalise landmarks by shoulder width, compare joint angles to a
target pose, and speak the biggest difference ("chin a little down"). Unit-test it in `core-logic`.
Voice: Android `TextToSpeech` with `Locale("hi", "IN")`; check the Hindi voice is installed at first run.

## Copy this photo and billing (weeks 12–13)

| Repo | ★ | License | What we take |
|---|---|---|---|
| [firebase/quickstart-android](https://github.com/firebase/quickstart-android) | 9.4k | Apache-2.0 | Auth, Analytics, Crashlytics and calling Cloud Functions from Kotlin |
| [firebase/functions-samples](https://github.com/firebase/functions-samples) | 12k | Apache-2.0 | Callable functions, App Check, rate limiting: the server side that keeps the vision API key off the phone |
| [googlesamples/play-billing-samples](https://github.com/googlesamples/play-billing-samples) | 36 | Apache-2.0 | Google Play Billing samples (one-time products and subscriptions) |

Docs: [Play Billing Library integration](https://developer.android.com/google/play/billing/integrate). Verify purchases on the server (a Cloud Function) before unlocking a pack.

## App structure and code quality

| Repo | ★ | License | What we take |
|---|---|---|---|
| [android/nowinandroid](https://github.com/android/nowinandroid) | 22k | Apache-2.0 | Google's reference Kotlin + Compose app: modules, version catalog, testing, CI. Copy its patterns as the app grows; it is far bigger than we need today |
| [android/architecture-samples](https://github.com/android/architecture-samples) | 46k | Apache-2.0 | Smaller ViewModel + repository + tests example |
| [android/compose-samples](https://github.com/android/compose-samples) | 24k | Apache-2.0 | Compose UI patterns (paywall, onboarding, lists) |
| [android/platform-samples](https://github.com/android/platform-samples) | 1.8k | Apache-2.0 | Permissions, photo picker, sensors (gyro for "phone is still") |

## Maintenance

- **Dependabot** (`.github/dependabot.yml`, already set up) opens monthly update PRs for Gradle libraries and GitHub Actions. [Renovate](https://github.com/renovatebot/renovate) is an alternative if we need finer control.
- **Firebase Test Lab** and **Crashlytics**, as in the PRD.

## How to use this with Claude Code

When starting a phase, give Claude Code the phase from `docs/ROADMAP.md` and the rows above for it,
for example: *"Phase 2, task 1. Read the Manual Controls sample in android/camera-samples and build
the same controls behind our `CameraController` interface."* Pointing it at one known-good sample is
faster and more reliable than asking it to invent camera code.

## Not used, and why

- `google/cameraview`: archived since 2020.
- Small 2026 astro and pro-camera repos found in search (0–2 stars): unproven; HDR+ and OpenCV cover the same ground.
- No skill-finder skill was available in this workspace; this list was put together with GitHub search and web search instead.
