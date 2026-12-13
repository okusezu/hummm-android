package com.okusezu.hummm.data

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CratesTest {
    private fun t(id: String, artistId: String, artist: String = artistId.uppercase(), albumId: String = "") =
        Track(id, "song $id", listOf(artist), if (artistId.isEmpty()) emptyList() else listOf(artistId), "album $albumId", albumId, thumbnail = "th$albumId")

    @Test fun topArtistsRanksByCount() {
        val h = listOf(t("1", "a"), t("2", "b"), t("3", "a"), t("4", "c"), t("5", "a"), t("6", "b"))
        assertEquals(listOf("a", "b", "c"), Crates.topArtists(h).map { it.first })
        assertEquals(listOf("a" to "A", "b" to "B"), Crates.topArtists(h, n = 2))
    }

    @Test fun topArtistsShortAndEmpty() {
        assertTrue(Crates.topArtists(emptyList()).isEmpty())
        assertEquals(listOf("b"), Crates.topArtists(listOf(t("1", ""), t("2", "b"))).map { it.first })
    }

    @Test fun fromFeedDropsEmpty() {
        val albums = Section("Albums for you", List(3) { Item(Item.Kind.ALBUM, "al$it", "Album $it") })
        val songs = Section("Quick picks", List(4) { t("$it", "a") })
        val mixes = Section("Mixed for you", List(2) { Item(Item.Kind.PLAYLIST, "pl$it", "Mix $it") })
        val feed = listOf(albums, songs, mixes, Section("Empty", emptyList()))
        val a = Crates.fromFeed(feed, Item.Kind.ALBUM)
        assertEquals(1, a.size)
        assertEquals("Albums for you", a[0].title)
        assertEquals(3, a[0].records.size)
        val p = Crates.fromFeed(feed, Item.Kind.PLAYLIST)
        assertEquals(listOf("Mixed for you"), p.map { it.title })
        assertEquals(2, p[0].records.size)
    }

    @Test fun stepWrapsAndSingleIsNoOp() {
        assertEquals(0, Crates.step(2, 3, +1))
        assertEquals(2, Crates.step(0, 3, -1))
        assertEquals(0, Crates.step(0, 1, +1))
        assertEquals(0, Crates.step(0, 0, -1))
    }

    @Test fun vibeSeedStablePerDay() {
        val d = LocalDate.of(2026, 12, 13)
        assertEquals(Crates.vibeSeed(d), Crates.vibeSeed(d))
        assertTrue(Crates.vibeSeed(d) in Music.VIBE_KEYWORDS.keys)
    }

    @Test fun albumsOfDistinct() {
        val tracks = listOf(t("1", "a", albumId = "alb1"), t("2", "a", albumId = "alb1"), t("3", "a"))
        assertEquals(listOf(Item(Item.Kind.ALBUM, "alb1", "album alb1", "A", "thalb1")), Crates.albumsOf(tracks))
    }
}
