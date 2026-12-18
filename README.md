# Real Photo Studio

An AI-directed photoshoot on your phone that produces genuine, verified-real profile photos,
starting with Indian matrimony profiles. Android first.

- What and why: [docs/PRD.md](docs/PRD.md)
- Build plan with acceptance criteria: [docs/ROADMAP.md](docs/ROADMAP.md)
- Repositories and sources for each phase: [docs/RESOURCES.md](docs/RESOURCES.md)
- Working rules for Claude Code: [CLAUDE.md](CLAUDE.md)

## Getting started (Windows)

1. Install [Android Studio](https://developer.android.com/studio) and [Git](https://git-scm.com/download/win).
2. Clone this repo and open the folder in Android Studio. Let Gradle sync finish. If it offers to update the Android Gradle Plugin or libraries, accept.
3. On your phone, turn on Developer options and USB debugging, plug it in, and press **Run**.
4. You should see the live camera and a line saying whether your phone gets full manual control or guided mode.

Unit tests for the camera logic: `gradlew.bat -p core-logic test`
