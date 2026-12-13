# hummm high fidelity — Record Crates Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the shelf-based Home tab with a record-shop crate browser (stacks of covers, swipe up/down to flip, left/right to change crate, tap to open), plus a full-width cover on the album page; ship as v0.5.0 "hummm high fidelity".

**Architecture:** Pure crate-building logic in `data/Crates.kt` (unit-tested), network fetches added to `Music`, crate state per section ("aisle") in `AppViewModel`, and one new UI file `ui/Crates.kt` with `CrateScreen` (aisle tabs + `HorizontalPager`) and `RecordStack` (custom stacked covers with a vertical drag).

**Tech Stack:** Kotlin, Jetpack Compose (foundation `HorizontalPager`, `detectVerticalDragGestures`, `Animatable`), Coil `AsyncImage`, existing InnerTube client, JUnit + Robolectric.

**Spec:** `docs/superpowers/specs/2026-12-13-record-crates-design.md`

## Global Constraints

- Branch `high-fidelity`; release `versionName = "0.5.0"`, `versionCode = 14`.
- Section labels exactly: `mine`, `recommendations`, `today's vibe` (lowercase, rendered with `TermTab`).
- Hint text exactly `↕ swipe`; caption under stack `<title>` then `<artist> · <n>/<total>`.
- No new dependencies. Terminal theme unchanged (flat black, monospace, zero radius).
- Search, vibe, library tabs, player and visualisers are untouched.
- Verify with `./gradlew testDebugUnitTest -Plive` (JDK at `~/Android/jdk`); no emulator.

## Review Focus

1. A crate with 0 records (artist with no albums, empty mood category) — eager crates with 0 records are dropped; a lazy mood crate shows `loading…` then `nothing in this crate` if it comes back empty (never a blank stack or a crash). Test: `CratesTest.fromFeedDropsEmpty`, `RecordStackTest.emptyCrateShowsNothingToFlip`.
2. A crate with exactly 1 record — vertical swipe is a no-op, no crash, no "behind" covers; 2 records shows one behind. Test: `CratesTest.stepWrapsAndSingleIsNoOp`.
3. Signed in but empty/short history (new account, < 10 artists) — fewer crates, and an empty history shows `play something and your crates fill up` instead of an empty pager. Test: `CratesTest.topArtistsShortAndEmpty`.
4. Signing in or out while on Home — `mine` reloads (keyed on `vm.account`). Default aisle is `mine` when signed in, `recommendations` when signed out. Test: screenshot tour runs signed out and asserts `recommendations` is selected.
5. Diagonal swipe — only one axis may act. Pager owns horizontal, `RecordStack` uses `detectVerticalDragGestures` only, so Compose's touch slop locks the axis. No Robolectric test can prove feel; listed for the user's on-device check.

---

### Task 1: Crate model and pure logic

**Files:**
- Create: `app/src/main/java/com/okusezu/hummm/data/Crates.kt`
- Test: `app/src/test/java/com/okusezu/hummm/data/CratesTest.kt`

**Interfaces:**
- Produces:
  - `data class Crate(val title: String, val records: List<Item> = emptyList(), val moodParams: String? = null)` — `moodParams != null` means records load lazily.
  - `object Crates`
    - `fun topArtists(history: List<Track>, n: Int = 10): List<Pair<String, String>>` — (channelId, name) by first `artistIds`/`artists` entry, ranked by play count desc, ties by first appearance; tracks without an artist id skipped.
    - `fun fromFeed(sections: List<Section>, kind: Item.Kind): List<Crate>` — one crate per section whose `Item` entries of `kind` are ≥ half its entries; records = those items; crates with 0 records dropped.
    - `fun step(index: Int, size: Int, dir: Int): Int` — `(index + dir).mod(size)`; returns `index` when `size <= 1`.
    - `fun vibeSeed(date: java.time.LocalDate): String` — `Music.VIBE_KEYWORDS.keys.toList()[date.dayOfYear % keys.size]`.
    - `fun albumsOf(tracks: List<Track>): List<Item>` — distinct by `albumId`, skipping blank ids → `Item(ALBUM, albumId, album, artist, thumbnail)`.

- [ ] **Step 1: Write the failing tests** in `CratesTest`:
  - `topArtistsRanksByCount`: history A,B,A,C,A,B (ids a/b/c) → `[a, b, c]` ids; `n = 2` → `[a, b]`.
  - `topArtistsShortAndEmpty`: empty list → empty; a track with empty `artistIds` is ignored.
  - `fromFeedDropsEmpty`: sections [albums×3, songs×4 (Tracks), playlists×2, empty] with `kind = ALBUM` → one crate, 3 records, title preserved; with `PLAYLIST` → one crate of 2.
  - `stepWrapsAndSingleIsNoOp`: `step(2, 3, +1) == 0`, `step(0, 3, -1) == 2`, `step(0, 1, +1) == 0`, `step(0, 0, -1) == 0`.
  - `vibeSeedStablePerDay`: same date twice → equal; result ∈ `VIBE_KEYWORDS.keys`.
  - `albumsOfDistinct`: tracks with albumIds (`alb1`, `alb1`, ``) → exactly `[Item(ALBUM, "alb1", <album>, <artist>, <thumbnail>)]`.
- [ ] **Step 2:** Run `./gradlew testDebugUnitTest --tests '*CratesTest'` → FAIL (unresolved `Crates`).
- [ ] **Step 3:** Implement `Crates.kt` with the signatures above.
- [ ] **Step 4:** Rerun → PASS.
- [ ] **Step 5:** Commit `feat: crate model and grouping logic`.

### Task 2: Crate data sources in `Music`

**Files:**
- Modify: `app/src/main/java/com/okusezu/hummm/data/Music.kt` (library section ~line 103; moods ~line 235)
- Test: `app/src/test/java/com/okusezu/hummm/data/LiveTest.kt`

**Interfaces:**
- Consumes: `Crate`, `Crates` (Task 1).
- Produces (all blocking, called on IO):
  - `fun history(): List<Track>` — `requireAuth()`; `Parse.tracks(api.browse("FEmusic_history"))`.
  - `fun artistAlbums(channelId: String): List<Item>` — ALBUM items from `artistSections(channelId)`.
  - `fun mineCrates(): List<Crate>` — `Crates.topArtists(history())` → `Crate(name, artistAlbums(id))`, empties dropped.
  - `fun moodCrates(): List<Crate>` — `moods()` → `Crate(name, moodParams = params)` (no fetch of contents).
  - `fun moodRecords(params: String): List<Item>` — PLAYLIST items of `FEmusic_moods_and_genres_category` (same call `moodPool` makes; extract and reuse it there).
  - `fun vibeCrate(date: LocalDate): Crate` — `Crate("hummm vibe · ${seed}", Crates.albumsOf(vibe(seed).second))`.

- [ ] **Step 1: Write the failing live test** `crateSources` (gated by `live()`): `moodCrates()` non-empty with non-null `moodParams`; `moodRecords(first.moodParams!!)` non-empty and all PLAYLIST; `artistAlbums(<Radiohead channel id from search>)` contains an item titled `OK Computer`; `vibeCrate(LocalDate.of(2026,12,13)).records` non-empty.
- [ ] **Step 2:** `./gradlew testDebugUnitTest -Plive --tests '*LiveTest.crateSources'` → FAIL (unresolved).
- [ ] **Step 3:** Implement the functions above; `moodPool` calls `moodRecords`.
- [ ] **Step 4:** Rerun → PASS. (`history()`/`mineCrates()` need sign-in: not live-tested; covered by Task 1's ranking test.)
- [ ] **Step 5:** Commit `feat: fetch crates from history, feed, moods and vibe`.

### Task 3: Aisle state in the view model + hint setting

**Files:**
- Modify: `app/src/main/java/com/okusezu/hummm/ui/AppViewModel.kt` (near `feed`, ~line 305)
- Modify: `app/src/main/java/com/okusezu/hummm/data/Settings.kt`

**Interfaces:**
- Consumes: Task 2 functions, existing `feed`, `load`, `cached`.
- Produces:
  - `enum class Aisle(val label: String) { MINE("mine"), RECOMMENDATIONS("recommendations"), TODAYS_VIBE("today's vibe") }` (in AppViewModel.kt beside `Tab`).
  - `var aisle: Aisle` — initial `MINE` if `account != null` else `RECOMMENDATIONS`.
  - `val crates: SnapshotStateMap<Aisle, Load<List<Crate>>>`; `fun loadAisle(a: Aisle, force: Boolean = false)` — no-op if already loaded unless `force`.
    - MINE → `music.mineCrates()`; signed out → `Load.Err("Sign in to see your crates", needsSignIn = true)`.
    - RECOMMENDATIONS → `Crates.fromFeed(feedSections, ALBUM) + music.moodCrates()`.
    - TODAYS_VIBE → `Crates.fromFeed(feedSections, PLAYLIST) + music.vibeCrate(LocalDate.now())` (vibe crate dropped if empty).
    - `feedSections` = the `feed` value if `Ok`, else `music.feed()` result.
  - `suspend fun moodRecords(params: String): Load<List<Item>>` — via `cached("mood:$params")`.
  - On sign-in/sign-out: `crates.remove(Aisle.MINE)` and reset `aisle` default.
  - `Settings.swipeHintSeen: StateFlow<Boolean>` / `setSwipeHintSeen(Boolean)`, prefs key `swipe_hint_seen`, same `pref(...)` pattern.
- [ ] **Step 1:** Implement; `./gradlew compileDebugKotlin` → BUILD SUCCESSFUL. (Behaviour is exercised by the Task 5 tour.)
- [ ] **Step 2:** Commit `feat: aisle state for the crate browser`.

### Task 4: `RecordStack` and `CrateScreen`

**Files:**
- Create: `app/src/main/java/com/okusezu/hummm/ui/Crates.kt`
- Modify: `app/src/main/java/com/okusezu/hummm/MainActivity.kt:42,131` (`Tab.HOME -> CrateScreen(vm, padding)`)
- Modify: `app/src/main/java/com/okusezu/hummm/ui/BrowseScreens.kt:124-146` (delete `HomeScreen`; keep `Shelf`, used by `DetailScreen`)
- Test: `app/src/test/java/com/okusezu/hummm/ui/RecordStackTest.kt` (Robolectric + compose rule, like `CastPickerTest`)

**Interfaces:**
- Consumes: Task 3 (`Aisle`, `crates`, `loadAisle`, `moodRecords`, `settings.swipeHintSeen`), `Crates.step`, `TermTab`, `LoadView`, `HummmTopBar`, `vm.open(item)`.
- Produces:
  - `@Composable fun RecordStack(records: List<Item>, index: Int, onIndex: (Int) -> Unit, onOpen: (Item) -> Unit, showHint: Boolean, modifier: Modifier = Modifier)`
  - `@Composable fun CrateScreen(vm: AppViewModel, padding: PaddingValues)`

Behaviour decided here:
- Stack: front cover width = screen width − 48dp, square; up to 2 covers behind, each offset −10dp up and inset 8dp per side, alpha 0.6 / 0.35. Covers via Coil `AsyncImage` (Crop, `FilterQuality.High`), surfaceVariant placeholder.
- Vertical drag moves the front cover (`Animatable` offsetY); release past 25% of cover height or |velocity| > 1200 dp/s → animate out, `onIndex(Crates.step(index, size, up ? +1 : -1))`, snap back to 0; else spring back. `size <= 1` → drag does nothing.
- Tap front cover → `onOpen(records[index])`. Caption: title (titleMedium, 1 line), `artist · n/total` (bodySmall, onSurfaceVariant), then `↕ swipe` if `showHint`; the first completed flip calls `vm.settings.setSwipeHintSeen(true)`.
- `CrateScreen`: `HummmTopBar` (keep refresh → `loadAisle(aisle, force = true)` + settings); row of `TermTab`s for `Aisle.entries`; `LoadView(crates[aisle])` → `HorizontalPager(crates.size)`; each page: crate title (labelLarge) above its `RecordStack`; per-crate `index` held in `rememberSaveable` keyed on aisle+crate title. Mood crate pages call `vm.moodRecords` in a `LaunchedEffect`, show `loading…` meanwhile, and `nothing in this crate` if it comes back empty. MINE `Ok(emptyList())` → `play something and your crates fill up`.

- [ ] **Step 1: Write failing tests** in `RecordStackTest`:
  - `tapOpensFrontRecord`: 3 items, index 1 → click on title text node of item 1 → `onOpen` got item 1.
  - `swipeUpAdvancesAndWraps`: index 2 of 3, `performTouchInput { swipeUp() }` → `onIndex(0)`.
  - `singleRecordSwipeIsNoOp`: 1 item, swipeUp → `onIndex` never called.
  - `hintShownOnlyWhenAsked`: `showHint=true` → `↕ swipe` exists; false → not.
  - `emptyCrateShowsNothingToFlip`: empty list → `nothing in this crate` exists.
- [ ] **Step 2:** `./gradlew testDebugUnitTest --tests '*RecordStackTest'` → FAIL.
- [ ] **Step 3:** Implement `Crates.kt` UI, wire `MainActivity`, delete `HomeScreen`.
- [ ] **Step 4:** Rerun → PASS.
- [ ] **Step 5:** Commit `feat: record crate home screen`.

### Task 5: Full-width cover on the album page, screenshot tour, v0.5.0

**Files:**
- Modify: `app/src/main/java/com/okusezu/hummm/ui/BrowseScreens.kt` (`DetailScreen` header, ~line 205: `Artwork(thumb, 200.dp, …)`)
- Modify: `app/src/test/java/com/okusezu/hummm/ui/ScreenshotTest.kt:88-100`
- Modify: `app/build.gradle.kts:24-25`

**Interfaces:**
- Consumes: everything above.

- [ ] **Step 1:** `DetailScreen` header: cover `fillMaxWidth().aspectRatio(1f)` edge to edge (no side padding) via `AsyncImage` like `TermPlayer.CoverArt` (artist pages keep the existing 200dp round-ish `Artwork` — only ALBUM/PLAYLIST go full width); title/subtitle/buttons stay below with 16dp padding.
- [ ] **Step 2:** Tour: replace `waitText("Quick picks")` with waiting for the `recommendations` tab plus any crate caption containing ` · 1/`; shots `01_home` (recommendations), `01b_todays_vibe` (tap `today's vibe`, wait for `hummm vibe`), `01c_mine_signed_out` (tap `mine`, wait `Sign in`), then return to `recommendations`. Existing `03_album` shot now shows the full-width cover.
- [ ] **Step 3:** `versionCode = 14`, `versionName = "0.5.0"`.
- [ ] **Step 4:** `./gradlew testDebugUnitTest -Plive` → all green; open `app/build/screenshots/01_home.png`, `01b_todays_vibe.png`, `03_album.png` and check: cover dominates, stack edges visible above, caption and `↕ swipe` legible. (Tour can flake when YouTube's feed changes; rerun once.)
- [ ] **Step 5:** Commit `feat: full-width album cover, v0.5.0 hummm high fidelity`; build signed APK `hummm-0.5.0.apk` for the user to sideload (release/tag only when the user asks).
