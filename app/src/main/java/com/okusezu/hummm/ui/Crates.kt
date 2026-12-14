package com.okusezu.hummm.ui

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import kotlinx.coroutines.delay
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.border
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.okusezu.hummm.data.Crate
import com.okusezu.hummm.data.Crates
import com.okusezu.hummm.data.Item
import kotlinx.coroutines.launch

/** "Album • Radiohead • 1997" → "Radiohead": the shelf subtitles carry the kind and year too. */
private fun byline(item: Item): String =
    item.subtitle.split(" • ").filterNot { it in setOf("Album", "Single", "EP", "Playlist") || it.matches(Regex("\\d{4}")) }
        .joinToString(" • ")

@Composable
private fun Cover(url: String, modifier: Modifier) {
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant)) {
        if (url.isNotEmpty()) AsyncImage(
            model = url, contentDescription = null, contentScale = ContentScale.Crop,
            filterQuality = FilterQuality.High, modifier = Modifier.fillMaxSize(),
        )
    }
}

/**
 * A stack of records: the front cover large, up to two peeking out above it.
 * Drag the front one up for the next record, down for the previous; tap opens it.
 */
@Composable
fun RecordStack(
    records: List<Item>,
    index: Int,
    onIndex: (Int) -> Unit,
    onOpen: (Item) -> Unit,
    showHint: Boolean,
    modifier: Modifier = Modifier,
) {
    if (records.isEmpty()) {
        Box(modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
            Text("nothing in this crate", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    val i = index.coerceIn(records.indices)
    val scope = rememberCoroutineScope()
    val drag = remember(records, i) { Animatable(0f) }
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        // The records behind step up and to the right, so a corner of each next sleeve shows.
        val stepOff = 28.dp
        // Up to 70% of the width, but never taller than the space left once the captions and
        // hint below are counted (they grow with the phone's font size), so nothing gets squeezed.
        val captions = 40.dp + 64.dp * LocalDensity.current.fontScale
        val coverW = if (constraints.hasBoundedHeight) minOf(maxWidth * 0.7f, maxHeight - stepOff * 2 - 8.dp - captions).coerceAtLeast(96.dp)
            else maxWidth * 0.7f
        val density = LocalDensity.current
        val coverPx = with(density) { coverW.toPx() }
        val flingPx = with(density) { 1200.dp.toPx() }
        val edge = MaterialTheme.colorScheme.outline
        // Until the first flip, the front record bobs up a few times to show it moves.
        if (showHint && records.size > 1) LaunchedEffect(i) {
            repeat(3) {
                delay(1200)
                drag.animateTo(-coverPx * 0.08f, tween(220))
                drag.animateTo(0f, spring())
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.padding(top = 8.dp).size(coverW + stepOff * 2)) {
                for (d in minOf(2, records.size - 1) downTo 1) {
                    Cover(
                        records[(i + d) % records.size].thumbnail,
                        Modifier.offset(x = stepOff * d, y = stepOff * (2 - d)).size(coverW)
                            .border(1.dp, edge).alpha(if (d == 1) 0.75f else 0.5f),
                    )
                }
                val front = Modifier.offset(y = stepOff * 2).size(coverW).testTag("front-record")
                    .graphicsLayer { translationY = drag.value }
                    .let { m ->
                        if (records.size <= 1) m else m.pointerInput(records, i) {
                            val tracker = VelocityTracker()
                            fun settle() {
                                val v = tracker.calculateVelocity().y
                                tracker.resetTracking()
                                val dir = when {
                                    drag.value < -coverPx * 0.25f || v < -flingPx -> +1 // up = next
                                    drag.value > coverPx * 0.25f || v > flingPx -> -1
                                    else -> 0
                                }
                                scope.launch {
                                    if (dir == 0) drag.animateTo(0f, spring())
                                    else {
                                        drag.animateTo(-dir * coverPx * 1.2f, tween(160))
                                        onIndex(Crates.step(i, records.size, dir))
                                        drag.snapTo(0f)
                                    }
                                }
                            }
                            detectVerticalDragGestures(
                                onDragEnd = { settle() },
                                onDragCancel = { scope.launch { drag.animateTo(0f, spring()) } },
                            ) { change, dy ->
                                change.consume()
                                tracker.addPosition(change.uptimeMillis, change.position)
                                scope.launch { drag.snapTo(drag.value + dy) }
                            }
                        }
                    }
                    .clickable { onOpen(records[i]) }
                Cover(records[i].thumbnail, front.border(1.dp, edge))
            }
            Spacer(Modifier.height(16.dp))
            Text(
                records[i].title, style = MaterialTheme.typography.bodyMedium, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 24.dp),
            )
            // The position is its own Text so a long byline's ellipsis never swallows it.
            Row(Modifier.padding(horizontal = 24.dp)) {
                val dim = MaterialTheme.colorScheme.onSurfaceVariant
                val by = byline(records[i])
                if (by.isNotEmpty()) Text(
                    "$by ·", style = MaterialTheme.typography.bodySmall, color = dim, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                )
                Text("${i + 1}/${records.size}", style = MaterialTheme.typography.bodySmall, color = dim, maxLines = 1, modifier = Modifier.padding(start = 6.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "↑↓ flip records   ←→ next crate", style = MaterialTheme.typography.labelLarge,
                color = if (showHint) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Home: the record-shop crate browser. Swipe sideways between crates; tabs pick the aisle. */
@Composable
fun CrateScreen(vm: AppViewModel, padding: PaddingValues) {
    val hintSeen by vm.settings.swipeHintSeen.collectAsState()
    LaunchedEffect(vm.aisle, vm.crates[vm.aisle] == null) { vm.loadAisle(vm.aisle) }
    Column(Modifier.fillMaxSize().padding(padding)) {
        HummmTopBar(vm) {
            IconButton(onClick = { vm.push(Route.Settings) }) { Icon(Icons.Default.Settings, "Settings") }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp).height(56.dp)
                .border(2.dp, MaterialTheme.colorScheme.primary)
                .clickable { vm.openSearch() }.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Text(
                "search songs, albums, artists", style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        // The crates take whatever height is left, so the aisle buttons below never get squeezed.
        Box(Modifier.weight(1f).fillMaxWidth()) {
        LoadView(vm.crates[vm.aisle], onRetry = { vm.loadAisle(vm.aisle, force = true) }, onSignIn = { vm.push(Route.Login) }) { crates ->
            if (crates.isEmpty()) Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                Text(
                    if (vm.aisle == Aisle.MINE) "play something and your crates fill up" else "nothing here yet",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else key(vm.aisle) {
                val pager = rememberPagerState { crates.size }
                val scope = rememberCoroutineScope()
                HorizontalPager(pager, Modifier.fillMaxSize(), verticalAlignment = Alignment.Top) { p ->
                    CratePage(vm, crates[p], showHint = !hintSeen, page = p, count = crates.size) { dir ->
                        scope.launch { pager.animateScrollToPage(p + dir) }
                    }
                }
            }
        }
        }
        // The aisles as real buttons, centred under the records, so it's clear they can be tapped.
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            Aisle.entries.forEach { a -> AisleButton(a.short, selected = vm.aisle == a) { vm.aisle = a } }
            AisleButton("↻", selected = false, description = "Refresh crates") { vm.refreshCrates() }
        }
    }
}

@Composable
private fun AisleButton(label: String, selected: Boolean, description: String? = null, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Box(
        Modifier.border(1.dp, accent).background(if (selected) accent else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClickLabel = description, onClick = onClick)
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else accent,
        )
    }
}

@Composable
private fun CratePage(vm: AppViewModel, crate: Crate, showHint: Boolean, page: Int, count: Int, onMove: (Int) -> Unit) {
    var index by rememberSaveable(vm.aisle, crate.title) { mutableIntStateOf(0) }
    var records by remember(crate) { mutableStateOf<Load<List<Item>>>(if (crate.moodParams == null) Load.Ok(crate.records) else Load.Loading) }
    crate.moodParams?.let { params -> LaunchedEffect(crate) { records = vm.moodRecords(params) } }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        CrateHeader(crate.title, page, count, onMove)
        when (val r = records) {
            Load.Loading -> Text("loading…", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(48.dp))
            is Load.Err -> Text(r.message, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(48.dp))
            is Load.Ok -> RecordStack(
                r.value, index,
                onIndex = { index = it; if (showHint) vm.settings.setSwipeHintSeen(true) },
                onOpen = vm::open, showHint = showHint, modifier = Modifier.weight(1f),
            )
        }
    }
}

/** "‹  New releases  2/12  ›": which crate this is, with arrows that also step to the neighbours. */
@Composable
fun CrateHeader(title: String, page: Int, count: Int, onMove: (Int) -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    @Composable
    fun Arrow(glyph: String, show: Boolean, dir: Int) = Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
        if (show) Text(
            glyph, style = MaterialTheme.typography.headlineMedium, color = accent,
            modifier = Modifier.clickable { onMove(dir) }.padding(horizontal = 12.dp),
        )
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Arrow("‹", page > 0, -1)
        Text(
            title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accent,
            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
        )
        Arrow("›", page < count - 1, +1)
    }
}
