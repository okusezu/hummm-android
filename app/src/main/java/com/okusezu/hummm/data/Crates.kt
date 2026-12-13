package com.okusezu.hummm.data

import java.time.LocalDate

/** One stack of records on the home screen. A non-null [moodParams] means the records load when first shown. */
data class Crate(val title: String, val records: List<Item> = emptyList(), val moodParams: String? = null)

object Crates {
    /** (channelId, name) of the most played artists, most first; ties keep first-seen order. */
    fun topArtists(history: List<Track>, n: Int = 10): List<Pair<String, String>> =
        history.mapNotNull { t -> t.artistIds.firstOrNull()?.let { it to (t.artists.firstOrNull() ?: t.artist) } }
            .groupBy { it.first }
            .entries.sortedByDescending { it.value.size } // stable sort keeps first-seen order on ties
            .take(n).map { it.value.first() }

    /** A crate per feed shelf that is mostly [kind] items. */
    fun fromFeed(sections: List<Section>, kind: Item.Kind): List<Crate> = sections.mapNotNull { s ->
        val records = s.entries.filterIsInstance<Item>().filter { it.kind == kind }
        if (records.isNotEmpty() && records.size * 2 >= s.entries.size) Crate(s.title, records) else null
    }

    fun step(index: Int, size: Int, dir: Int): Int = if (size <= 1) index else (index + dir).mod(size)

    fun vibeSeed(date: LocalDate): String = Music.VIBE_KEYWORDS.keys.toList().let { it[date.dayOfYear % it.size] }

    fun albumsOf(tracks: List<Track>): List<Item> = tracks.filter { it.albumId.isNotBlank() }.distinctBy { it.albumId }
        .map { Item(Item.Kind.ALBUM, it.albumId, it.album, it.artist, it.thumbnail) }
}
