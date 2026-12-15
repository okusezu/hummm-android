# hummm for Android ♪

A YouTube Music player built like a record shop. Inspired by flicking through crates in a record
store: instead of an endless feed, the home screen is a stack of records you thumb through,
crate by crate, until something catches your eye. Tap a record to pull it out and play it.

The Android sibling of [hummm](https://github.com/okusezu/hummm), the vibe-driven terminal player.
Kotlin, Jetpack Compose, Media3.

<p>
  <img src="docs/screenshots/01_home.png" width="200" alt="Home: a crate of records">
  <img src="docs/screenshots/01b_todays_vibe.png" width="200" alt="Today's vibe crate">
  <img src="docs/screenshots/03_album.png" width="200" alt="Album page">
  <img src="docs/screenshots/05b_now_playing_art.png" width="200" alt="Now playing">
</p>
<p>
  <img src="docs/screenshots/06_queue.png" width="200" alt="Queue">
  <img src="docs/screenshots/07_lyrics.png" width="200" alt="Synced lyrics">
  <img src="docs/screenshots/08_vibe.png" width="200" alt="Vibe: describe a mood">
  <img src="docs/screenshots/02_search.png" width="200" alt="Search">
</p>
<p>
  <img src="docs/screenshots/07b_visualiser_1_cava.png" width="200" alt="Visualiser: cava">
  <img src="docs/screenshots/07b_visualiser_5_circle.png" width="200" alt="Visualiser: circle">
  <img src="docs/screenshots/07b_visualiser_7_fire.png" width="200" alt="Visualiser: fire">
</p>

## Digging through the crates

- **Three aisles**: **mine** (crates from the artists you play most), **recommendations**
  (YouTube Music's picks and mood shelves) and **vibe** (playlists plus a hummm vibe crate)
- **Swipe** sideways to the next crate, flip up and down through the records in it, tap one
  to open it
- **Fresh crates every time** you open the app: new order, records reshuffled, different
  artists and vibes. The refresh button at the top right deals a new set any time

## Everything else

- **Search** songs, albums, artists and playlists
- **Vibe**: describe a mood ("late night drive") and get a queue
- **Discovery**: same artist / similar artists / same genre / exploring / pure discovery,
  plus auto-discover when the queue runs dry (keeps working with the app closed)
- **Now playing**: a live visualiser with seven swipeable styles, cover art, queue and
  **synced lyrics** tabs; **radio** from any song, **equalizer**, shuffle and repeat
- Queue editor: reorder, remove, clear, save as a playlist
- **Chromecast and Sonos**: move the queue to a speaker on the same Wi-Fi; the volume keys
  follow it
- **"Play X on hummm"** from Gemini / Google Assistant
- Background playback with notification, lock-screen and Bluetooth controls
- **Updates itself**: hummm checks GitHub for a newer release and installs it in the app
- Guest mode works signed out; signing in (Library → Sign in) adds your library, likes and
  playlists, and your own "mine" crates

Streams are resolved with [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor);
the catalogue comes from YouTube Music's own web API, as in ytmusicapi.

## Install

Download the APK from the [latest release](https://github.com/okusezu/hummm-android/releases/latest)
and open it on your phone (allow "install unknown apps" for your browser or file manager), or with
USB debugging on:

```sh
adb install -r hummm-*.apk
```

After that, hummm offers new versions itself.

## Build

GitHub Actions builds and tests every push (`.github/workflows/build.yml`); the APK is the
`hummm-apk` artifact of the run. It is signed when the release key is in the repo secrets
`KEYSTORE_B64` (the keystore, base64), `STORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`.
Keep that key: updates must be signed with the same one. Put `[screenshots]` in a commit message
to also render the screenshot tour against live YouTube Music.

Locally, with JDK 17 and the Android SDK:

```sh
./gradlew assembleRelease          # signed if keystore.properties exists
./gradlew testDebugUnitTest        # parser tests against saved responses
./gradlew testDebugUnitTest -Plive # + live API, stream and screenshot tests (app/build/screenshots)
```
