# Radi0Dud3 — Native Android

Kotlin/Jetpack Compose radio client. Fully **client-side**: Radio Record API, Radio Browser, local stream resolver, custom stations.

## Requirements

- JDK 17+
- Android SDK (API 35)
- `local.properties` with `sdk.dir=...` (not committed)

## Build & run

```bash
cd android-native
./gradlew assembleDebug      # APK: app/build/outputs/apk/debug/
./gradlew test                 # unit tests (core + app)
./gradlew installDebug         # device/emulator
./gradlew connectedDebugAndroidTest   # instrumented (needs device)
```

On Windows use `gradlew.bat`. Set `JAVA_HOME` if Gradle picks a broken JBR.

## Modules

| Module | Purpose |
|--------|---------|
| `:app` | Compose UI, Media3 `PlaybackService`, theme |
| `:core` | Models, HTTP, resolver, DataStore, repositories |

## Features

- Curated Radio Record stations + now-playing metadata (8s poll)
- Add station by URL or name (resolver + Radio Browser)
- Custom station persistence (`stations.json`); remove hides a catalog station or deletes a custom one
- Background playback (MediaSessionService)
- Three themes: New Retro, Norton Commander, Terminal
- Deep link scheme `radi0dud3://` (no URI handler yet)

## Release

Release builds use R8 minify + resource shrinking. Configure signing in `app/build.gradle.kts` before store upload.
