# Notes for Claude

- **One branch: `master`.** Commit and push there. (`high-fidelity`, the record-crate redesign,
  was merged into master and deleted on 2026-12-15.)
- **Every release bumps `versionCode` and `versionName`** in `app/build.gradle.kts` and gets a
  GitHub release named `vX.Y.Z` with the APK attached. The app's update bar finds new versions
  through those releases.
- **GitHub Actions builds every push** (`.github/workflows/build.yml`): the APK is the `hummm-apk`
  artifact (`gh run download <id> -n hummm-apk`). Put `[screenshots]` in a commit message to render
  the screenshot tour against live YouTube Music (artifact `screenshots`). README screenshots live
  in `docs/screenshots`, resized to 540px wide.
- **Signing:** an update installs only if it's signed with the same key as the installed app. The
  key isn't in git. CI signs only when the repo secrets `KEYSTORE_B64`, `STORE_PASSWORD`,
  `KEY_ALIAS` and `KEY_PASSWORD` are set; until then its APK is unsigned and must not be released.
  As of 2026-12-15 the secrets aren't set: release from the x86 desktop, which has the key in
  `keystore.properties` and the SDK/JDK in `~/Android` (`JAVA_HOME=~/Android/jdk`).
- **CastPickerTest's IP dialog step is flaky locally too** (passes some runs, not others, back to
  v0.6.6). Run `CI=true ./gradlew testDebugUnitTest` to skip it as CI does.
- **Some machines can't build locally** (no Android SDK, e.g. the user's ARM64 Linux box): use CI there.
- **CastPickerTest's IP dialog** never idles on GitHub runners, so that part is skipped when `CI=true`.
- The home screen is a record shop: crates of records in three aisles (mine / recommendations /
  vibe), reshuffled on every load and whenever the app comes back to the foreground. The refresh
  button sits top right.
