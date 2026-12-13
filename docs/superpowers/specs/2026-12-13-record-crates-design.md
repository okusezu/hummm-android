# hummm high fidelity — record crates home screen (v0.5.0)

2026-12-13 · status: approved 2026-12-13, branch high-fidelity

## Intent

Make hummm feel like flicking through a record shop. The home screen becomes
a browser of stacks of album covers ("crates"): flip through records in a
crate, swipe between crates, tap a record to open it. The album art is the
star; everything around it keeps hummm's terminal look.

## Goals

- Home tab = crate browser with three sections, chosen by text tabs across the
  top: `mine · recommendations · today's vibe` (existing `TermTab` style).
- Each crate is one stack of covers, front cover large, the records behind
  peeking out above it. No drawn crate/box: covers only.
- Gestures on the stack:
  - swipe **up** → next record, swipe **down** → previous (wraps around);
  - swipe **left / right** → next / previous crate in the section;
  - **tap** the front record → opens it.
- Small `↕ swipe` hint under the stack, shown until the user's first vertical
  swipe, then never again (saved in `Settings`).
- Under the stack: record title, then `artist · n/total`; crate name above.
- Tapping opens the existing `DetailScreen`, changed so the artwork is
  full-width at the top (currently a 200dp square), tracklist below.

## Sections and where their crates come from

| Section | Crates | Source |
|---|---|---|
| mine | one per most-listened artist (top ~10), holding that artist's albums | YouTube Music history (`FEmusic_history`), tracks grouped by first artist id and ranked by count; albums from `artistSections` (Item.Kind.ALBUM entries) |
| recommendations | one per home-feed shelf of albums ("albums for you", "similar to …"), then one per mood/genre (Chill, Jazz, …) holding that category's playlists | `Music.feed()` sections whose entries are ALBUM items; `FEmusic_moods_and_genres` + `_category` (already used by `moodPool`) |
| today's vibe | one per home-feed shelf of mix playlists (Supermix, daily-discover style mixes), plus one "hummm vibe" crate | `Music.feed()` sections whose entries are PLAYLIST items; the hummm crate = distinct albums of a daily `Music.vibe()` run (seed text derived from the date / time of day) |

A record is an existing `Item` (album or playlist), so `vm.open(item)` and
`DetailScreen` work unchanged apart from the bigger cover.

Signed out: `mine` shows a one-line "sign in to see your crates" with a link to
Settings; the other two sections work as guest.

## Approaches considered

1. **Custom stack + `HorizontalPager` (picked).** Pager for crates (left/right);
   one small composable draws up to 3 covers with offsets and handles a
   vertical drag that either sends the front cover to the back or springs back.
   Axes are owned by different components, so gestures don't fight. Looks like a stack.
2. Nested `VerticalPager` inside `HorizontalPager`. Least code, but records slide
   off like pages (no stack feel) and nested pagers steal diagonal swipes. Rejected.

User picked 1.

## Constraints

- Kotlin/Compose/Media3 project; reuse `TermTab`, `Artwork`/Coil cover loading,
  `vm.cached`, `LoadView`, `Settings`. No new dependencies.
- Crates load lazily (a section's list on first view; a mood crate's contents
  when it's first swiped to) — the moods endpoint has ~30 categories.
- No emulator here: verified with `./gradlew testDebugUnitTest -Plive` and the
  Robolectric screenshot tour; real-device feel is checked by the user.

## Non-goals

- No change to search, vibe, library tabs, the player, or the visualisers.
- No local play counting; no crate artwork/illustration.
- No playing straight from the stack (tap opens the record; play from there).

## Anti-goals

- Small covers / grids — the cover must dominate the screen.
- Gestures that misfire (a diagonal swipe flipping a record *and* changing crate).
- A hint that stays forever.

## Left to the builder

- Exact stack offsets, swipe threshold/fling velocity and animation spring.
- Number of top artists and how much history to read.
- How the daily hummm vibe seed is picked (must be stable for a given day).
- Remove the old shelf-based `HomeScreen` once the crate screen replaces it.
- Tests: a unit test for history → top-artist ranking and for feed-section →
  crate splitting; screenshot tour updated with each section and an opened record.
