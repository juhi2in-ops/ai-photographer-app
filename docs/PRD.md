# PRD summary

The full product document lives in Claude Docs: **AI Photographer App — Product Document**
(https://claude.ai/artifact/2vJChdZhVGeuBYukVqu4sd). That document is the source of truth; this is a
summary for working in the code.

- **Product:** Real Photo Studio. An AI-directed photoshoot on your phone that produces genuine, verified-real profile photos, starting with Indian matrimony profiles.
- **Unique:** "Captured Real" verification. Photos signed at capture with C2PA; only honest edits keep the badge.
- **Platform:** Android first (Kotlin, Jetpack Compose, CameraX + Camera2), iPhone around month 6.
- **On-device:** ML Kit, MediaPipe Pose, OpenCV, Android TextToSpeech (Hindi + English). Only copy-this-photo and billing use the network (Firebase Cloud Functions, Play Billing).
- **v1 proves:** people will pay ₹399 for a guided, verified-real matrimony photo pack.
- **Pricing:** free camera tools; profile pack ₹399–₹499; Pro ₹999/year.
- **Biggest risk:** people won't pay for photos, so validate with 10 people before building.
