package com.okusezu.hummm.ui

import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.okusezu.hummm.data.Entry
import com.okusezu.hummm.data.Item
import com.okusezu.hummm.data.Section
import com.okusezu.hummm.data.Track

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HummmTopBar(vm: AppViewModel, title: String? = null, actions: @Composable () -> Unit = {}) {
    Column {
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    WaveLogo(live = vm.isPlaying, width = 48.dp, height = 20.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(title ?: "hummm", fontWeight = FontWeight.Bold)
                }
            },
            actions = { actions() },
        )
        HorizontalDivider()
        MainTabs(vm)
    }
}

/**
 * home · vibe · library as folder tabs: a rule runs along the bottom, the open
 * tab is outlined in the accent and breaks through it into the page, the rest sit behind.
 */
@Composable
fun MainTabs(vm: AppViewModel) {
    val accent = MaterialTheme.colorScheme.primary
    val rule = MaterialTheme.colorScheme.outline
    val page = MaterialTheme.colorScheme.background
    Row(
        Modifier.fillMaxWidth().padding(top = 10.dp)
            .drawBehind { drawLine(accent, Offset(0f, size.height - 1.dp.toPx()), Offset(size.width, size.height - 1.dp.toPx()), 2.dp.toPx()) }
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // No search tab: home's search box opens search, so home stays the open tab while searching.
        listOf(Tab.HOME to "home", Tab.VIBE to "vibe", Tab.LIBRARY to "library").forEach { (tab, label) ->
            val on = vm.stack.isEmpty() && (vm.tab == tab || (tab == Tab.HOME && vm.tab == Tab.SEARCH))
            Box(
                Modifier.weight(1f)
                    // The open tab stands taller and covers the rule beneath it.
                    .padding(top = if (on) 0.dp else 4.dp, bottom = if (on) 0.dp else 2.dp) // the rest stop on the rule
                    .background(if (on) page else MaterialTheme.colorScheme.surfaceVariant)
                    .drawBehind {
                        val w = 1.dp.toPx(); val c = if (on) accent else rule
                        drawLine(c, Offset(w / 2, size.height), Offset(w / 2, w / 2), w)
                        drawLine(c, Offset(0f, w / 2), Offset(size.width, w / 2), w)
                        drawLine(c, Offset(size.width - w / 2, w / 2), Offset(size.width - w / 2, size.height), w)
                    }
                    .clickable { vm.selectTab(tab) }
                    .padding(vertical = if (on) 12.dp else 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label, maxLines = 1, style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (on) FontWeight.Bold else null,
                    color = if (on) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    Spacer(Modifier.height(10.dp))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackTopBar(vm: AppViewModel, title: String, onBack: () -> Unit, actions: @Composable () -> Unit = {}) {
    Column {
        TopAppBar(
            title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            actions = { actions() },
        )
        HorizontalDivider()
        MainTabs(vm)
    }
}

/** A titled shelf: songs as a list when it's a song section, otherwise cards. */
@Composable
fun Shelf(vm: AppViewModel, section: Section, asList: Boolean = false) {
    var menuFor by remember { mutableStateOf<Track?>(null) }
    val tracks = section.entries.filterIsInstance<Track>()
    SectionHeader(section.title)
    if (asList) {
        Column {
            section.entries.forEach { e -> EntryRow(vm, e, tracks) }
        }
    } else {
        LazyRow(contentPadding = PaddingValues(horizontal = 10.dp)) {
            items(section.entries) { e ->
                when (e) {
                    is Track -> Card(e.title, e.artist, e.thumbnail,
                        onClick = { vm.playList(tracks, tracks.indexOf(e)) }, onLongClick = { menuFor = e })
                    is Item -> Card(e.title, e.subtitle, e.thumbnail, onClick = { vm.open(e) })
                }
            }
        }
    }
    menuFor?.let { TrackMenu(vm, listOf(it), it.title) { menuFor = null } }
}

@Composable
fun EntryRow(vm: AppViewModel, e: Entry, siblings: List<Track>) {
    when (e) {
        is Track -> TrackRow(vm, e, onClick = { vm.playList(siblings, siblings.indexOf(e).coerceAtLeast(0)) })
        is Item -> ItemRow(e) { vm.open(e) }
    }
}

@Composable
fun SearchScreen(vm: AppViewModel, padding: PaddingValues) {
    val focus = remember { FocusRequester() }
    val fm = LocalFocusManager.current
    Column(Modifier.fillMaxSize()) {
        HummmTopBar(vm, "Search")
        OutlinedTextField(
            value = vm.query,
            onValueChange = { vm.query = it },
            modifier = Modifier.fillMaxWidth().padding(16.dp).focusRequester(focus),
            placeholder = { Text("Songs, albums, artists, playlists") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = { if (vm.query.isNotEmpty()) IconButton(onClick = { vm.query = "" }) { Icon(Icons.Default.Clear, "Clear") } },
            singleLine = true,
            shape = RectangleShape,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { vm.search(); fm.clearFocus() }),
        )
        LaunchedEffect(Unit) {
            if (vm.results == null || vm.focusSearch) focus.requestFocus()
            vm.focusSearch = false
        }
        LoadView(vm.results, onRetry = { vm.search() }) { sections ->
            if (sections.isEmpty()) Text("No results", Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyColumn(contentPadding = padding) {
                for (s in sections) {
                    item(key = "h" + s.title) { SectionHeader(s.title) }
                    val tracks = s.entries.filterIsInstance<Track>()
                    items(s.entries, key = { s.title + (if (it is Track) it.videoId else (it as Item).id) }) { EntryRow(vm, it, tracks) }
                }
            }
        }
    }
}

/** Album, playlist or artist page. */
@Composable
fun DetailScreen(vm: AppViewModel, item: Item, padding: PaddingValues) {
    var tracks by remember(item.id) { mutableStateOf<Load<List<Track>>>(Load.Loading) }
    var sections by remember(item.id) { mutableStateOf<List<Section>>(emptyList()) }
    var menu by remember { mutableStateOf(false) }
    var attempt by remember { mutableStateOf(0) }
    LaunchedEffect(item.id, attempt) {
        tracks = vm.cached("tracks:${item.id}") { vm.music.itemTracks(item) }
        if (item.kind == Item.Kind.ARTIST) {
            (vm.cached("artist:${item.id}") { vm.music.artistSections(item.id) } as? Load.Ok)?.let { r ->
                // Songs are listed above; show albums, singles, related artists etc. as shelves.
                sections = r.value.filter { s -> s.entries.any { it is Item } }
            }
        }
    }
    Column(Modifier.fillMaxSize()) {
        BackTopBar(vm, "", // the title sits under the artwork instead
            onBack = { vm.back() }) {
            val list = (tracks as? Load.Ok)?.value
            if (!list.isNullOrEmpty()) IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "More") }
        }
        LoadView(tracks, onRetry = { vm.invalidate("tracks:${item.id}"); tracks = Load.Loading; attempt++ }) { list ->
            LazyColumn(contentPadding = padding) {
                item {
                    val thumb = item.thumbnail.ifEmpty { list.firstOrNull()?.thumbnail.orEmpty() }
                    // Records get the sleeve edge to edge; artists keep the small portrait.
                    if (item.kind != Item.Kind.ARTIST) AsyncImage(
                        model = thumb, contentDescription = null, contentScale = ContentScale.Crop, filterQuality = FilterQuality.High,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f).background(MaterialTheme.colorScheme.surfaceVariant),
                    )
                    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        if (item.kind == Item.Kind.ARTIST) Artwork(thumb, 200.dp, icon = item.kind.icon)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "♪ " + item.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center,
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                        val sub = item.subtitle.ifEmpty { item.kind.label }
                        Text("$sub • ${list.size} songs", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(shape = RectangleShape, onClick = { vm.playList(list) }, enabled = list.isNotEmpty()) {
                                Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text("Play")
                            }
                            FilledTonalButton(shape = RectangleShape, onClick = { vm.playShuffled(list) }, enabled = list.isNotEmpty()) {
                                Icon(Icons.Default.Shuffle, null); Spacer(Modifier.width(6.dp)); Text("Shuffle")
                            }
                            FilledTonalButton(shape = RectangleShape, onClick = { vm.enqueue(list) }, enabled = list.isNotEmpty()) {
                                Icon(Icons.AutoMirrored.Filled.QueueMusic, "Queue all")
                            }
                        }
                    }
                }
                if (item.kind == Item.Kind.ARTIST && list.isNotEmpty()) item { SectionHeader("Songs") }
                itemsIndexed(list, key = { i, t -> "$i/${t.videoId}" }) { i, t ->
                    TrackRow(
                        vm, t, onClick = { vm.playList(list, i) },
                        showArt = item.kind != Item.Kind.ALBUM,
                        leading = if (item.kind == Item.Kind.ALBUM) {
                            { Box(Modifier.width(28.dp), contentAlignment = Alignment.Center) { Text("${i + 1}", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
                        } else null,
                    )
                }
                items(sections, key = { "s" + it.title }) { Shelf(vm, it) }
                item { Spacer(Modifier.height(16.dp)) }
            }
            if (menu) TrackMenu(vm, list, item.title) { menu = false }
        }
    }
}
