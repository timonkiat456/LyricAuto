# LyricsAuto

An Android Auto media-category app that shows synced lyrics for whatever track
is currently playing (Spotify, YouTube Music, etc.), rendered through the
Car App Library's `ListTemplate` — text-only, no video, fully within Android
Auto's driving-safety template rules.

## How it works

1. `MediaListenerService` (a `NotificationListenerService`) watches the
   system's active `MediaSession` for track metadata + playback position.
2. `LyricsRepository` fetches synced lyrics (LRC format) from
   [LRCLIB](https://lrclib.net) — free, no API key required — and parses the
   `[mm:ss.xx]` timestamps.
3. `LyricsScreen` (a Car App Library `Screen`) polls playback position every
   500ms, works out the current line, and re-renders a short `ListTemplate`
   window of surrounding lines with the active one marked.

## Build

Requires Android Studio (Koala+) or JDK 17 with the Android SDK on your
`PATH`/`ANDROID_HOME`.

```bash
# From the project root:
./gradlew assembleDebug
```

Output APK: `app/build/outputs/apk/debug/app-debug.apk`

If you don't have the Gradle wrapper jar (it wasn't included here to keep
the project lightweight), open the project in Android Studio once first —
it will generate `gradle/wrapper/gradle-wrapper.jar` automatically, or run:

```bash
gradle wrapper --gradle-version 8.7
```

## Install & run

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Or just hit Run in Android Studio with your phone connected via USB
debugging.

## First-time setup on the phone

1. Open the app once — tap **"Open Notification Access Settings"** and
   enable access for LyricsAuto. This is a manual, Android-enforced step for
   any app that reads media session metadata; it can't be auto-granted.
2. Enable **Developer Mode** in Android Auto: Phone Settings → Apps →
   Android Auto → About → tap the version number ~10 times.
3. In Android Auto's developer settings, enable **"Unknown sources"** only
   if you want to test unpublished/sideloaded apps in general — this app
   itself doesn't need that flag once it's a properly signed debug/release
   build recognized by the Media category, but some Auto versions still gate
   locally-built apps behind it during development.
4. Connect to Android Auto (USB or wireless) and start playback in Spotify /
   YouTube Music / etc. — LyricsAuto should appear in the app launcher grid
   next to your other media apps.

## Notes / next steps

- Swap `LRCLIB` for `Musixmatch` if you want broader lyric coverage — you'll
  need a partner API key and to adjust licensing/attribution accordingly.
- The 500ms poll in `LyricsScreen` is simple but works fine for this scale;
  for lower overhead you could instead schedule re-renders only at each
  upcoming line's timestamp via `Handler.postDelayed`.
- `HostValidator.ALLOW_ALL_HOSTS_VALIDATOR` is fine for development builds
  but should be replaced with an explicit allowlist before any wider
  distribution.
