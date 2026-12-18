# Roadmap: phases with acceptance criteria

From the PRD's build plan (about 15 weeks part-time). Give Claude Code **one phase at a time**.
A phase is done only when every box is ticked on a **real phone**. Commit after every working step.
Sources for each phase: `docs/RESOURCES.md`.

## Phase 0: Validate (week 0): no code
- [ ] Direct 10 people's matrimony photo shoots over a video call
- [ ] Ask each one: would you pay ₹399 for this?
- [ ] **Go only if 3 or more say yes.** Record results in `docs/validation.md`
- [ ] Draft the matrimony pack: shot list, outfit and pose guides

## Phase 1: Setup (week 1): **scaffold done in this repo**
- [x] Repo, `CLAUDE.md`, Kotlin + Jetpack Compose app, version catalog
- [x] `core-logic` module with scene presets, exposure tuner, device tier, and 11 unit tests
- [x] CI on GitHub Actions; Dependabot
- [ ] Install Android Studio on Windows, clone, open, sync, run on your phone
- [ ] Screen shows the live camera and "full manual control" or "guided mode"

## Phase 2: Camera core (weeks 2–4)
- [ ] `CameraController` interface; CameraX for preview, Camera2 interop only for manual controls (one file)
- [ ] Manual ISO, shutter, focus distance, white balance, zoom sliders (FULL_MANUAL phones only)
- [ ] JPEG capture saved to MediaStore; RAW/DNG on phones that report RAW
- [ ] Guided-mode phones show auto controls only and never crash
- [ ] Tested on at least 3 phones from different makers

## Phase 3: Scene engine + moon mode (weeks 5–7)
- [ ] Live luminance histogram from `ImageAnalysis` feeds `ExposureTuner` every few frames
- [ ] ML Kit labels pick a `Scene`; the matching preset is applied
- [ ] Moon: OpenCV disc detection, telephoto + zoom to about a third of the frame, exposure lock
- [ ] Gyro steadiness check with the "rest the phone on a surface" prompt
- [ ] Burst of 20–30, align, keep sharpest 30–50%, stack and sharpen (stacking maths unit-tested)

## Phase 4: Guided profile shoot (weeks 8–10)
- [ ] Location finder: light and background score per spot
- [ ] Outfit coach: plain vs. patterned check
- [ ] MediaPipe pose matching against the 4 target poses (matching maths unit-tested)
- [ ] Hindi + English voice direction
- [ ] Auto-capture when pose and light are right; best-shot pick
- [ ] Pack output: traditional, formal, casual, full-length

## Phase 5: Captured Real (week 11)
- [ ] c2pa-android signs every photo at capture with a Keystore/StrongBox key
- [ ] Honest edits (brightness, crop) keep the badge; heavy edits remove it
- [ ] Verification page (c2pa-js) shows the badge for a shared link
- [ ] Decide the certificate plan (see the trust caveat in RESOURCES.md)

## Phase 6: Copy this photo + billing (weeks 12–13)
- [ ] Cloud Function calls the vision model; API key never on the phone; per-user daily limit
- [ ] Play Billing: profile pack (one-time) and Pro yearly; server-side purchase check; paywall

## Phase 7: Beta and launch (week 14)
- [ ] 20+ testers on varied phones; Crashlytics on
- [ ] Hindi + English store listing with "matrimony photo", "biodata photo", "shaadi photo"
- [ ] Staged rollout: 10%, then everyone

**Launch goal:** 300 paid profile packs within 90 days.
