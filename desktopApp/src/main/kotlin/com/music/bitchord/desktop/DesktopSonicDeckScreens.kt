package com.music.bitchord.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.music.bitchord.data.model.BrowseItem
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.durationMillis
import com.music.bitchord.playback.EqualizerPreset
import com.music.bitchord.ui.icons.BitChordIcons
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// Screen 1: Library & Player (Cover Flow / Album Grid + Sortable Track Table)
// ---------------------------------------------------------------------------

internal enum class SonicLibraryView { COVER_FLOW, ALBUM_GRID }
internal enum class SonicTrackSortColumn { INDEX, TITLE, ARTIST, ALBUM, TIME }

internal fun sortSonicTracks(
    songs: List<Song>,
    column: SonicTrackSortColumn,
    ascending: Boolean,
): List<Song> {
    if (column == SonicTrackSortColumn.INDEX) {
        return if (ascending) songs else songs.reversed()
    }
    val comparator = when (column) {
        SonicTrackSortColumn.TITLE -> compareBy<Song> { it.title.lowercase() }
        SonicTrackSortColumn.ARTIST -> compareBy<Song> { it.artist.lowercase() }
        SonicTrackSortColumn.ALBUM -> compareBy<Song> { (it.albumName ?: "").lowercase() }
        SonicTrackSortColumn.TIME -> compareBy<Song> { it.durationMillis() }
        SonicTrackSortColumn.INDEX -> compareBy<Song> { 0 }
    }
    return if (ascending) songs.sortedWith(comparator) else songs.sortedWith(comparator.reversed())
}

@Composable
internal fun SonicDeckLibraryStage(
    songs: List<Song>,
    albums: List<BrowseItem>,
    selectedSong: Song?,
    onPlaySong: (Song, List<Song>) -> Unit,
    onOpenAlbum: (BrowseItem) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    var viewMode by remember { mutableStateOf(SonicLibraryView.COVER_FLOW) }
    var focusedAlbumIdx by remember(albums) { mutableStateOf((albums.size / 2).coerceIn(0, (albums.size - 1).coerceAtLeast(0))) }
    var sortColumn by remember { mutableStateOf(SonicTrackSortColumn.INDEX) }
    var sortAsc by remember { mutableStateOf(true) }

    val sortedSongs = remember(songs, sortColumn, sortAsc) {
        sortSonicTracks(songs, sortColumn, sortAsc)
    }
    val totalDurationMs = remember(songs) { songs.sumOf { it.durationMillis().coerceAtLeast(0L) } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SonicDeckColors.Surface)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        // Editorial Header & View Tabs
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "COLLECTION // 2026",
                    style = MaterialTheme.typography.labelSmall,
                    color = SonicDeckColors.Primary,
                )
                Text(
                    "Music Library",
                    style = MaterialTheme.typography.displayLarge,
                    color = SonicDeckColors.OnSurface,
                )
            }
            SonicSegmentedTabs(
                options = listOf(
                    SonicLibraryView.COVER_FLOW to "Cover Flow",
                    SonicLibraryView.ALBUM_GRID to "Album Grid",
                ),
                selected = viewMode,
                onSelect = { viewMode = it },
            )
        }

        // Cover Flow Showcase OR Album Grid
        if (viewMode == SonicLibraryView.COVER_FLOW) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SonicDeckShapes.Md)
                    .background(SonicDeckColors.SurfaceLow)
                    .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (albums.isEmpty()) {
                    Text(
                        "No albums in library yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SonicDeckColors.Outline,
                    )
                } else {
                    val centerIdx = focusedAlbumIdx.coerceIn(0, albums.lastIndex)
                    val visibleOffsets = listOf(-2, -1, 0, 1, 2)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        visibleOffsets.forEach { offset ->
                            val idx = centerIdx + offset
                            if (idx !in albums.indices) {
                                Spacer(Modifier.width(if (kotlin.math.abs(offset) == 2) 80.dp else 112.dp))
                            } else {
                                val album = albums[idx]
                                val isCenter = offset == 0
                                val size = when (kotlin.math.abs(offset)) {
                                    0 -> 144.dp
                                    1 -> 112.dp
                                    else -> 80.dp
                                }
                                val alpha = when (kotlin.math.abs(offset)) {
                                    0 -> 1f
                                    1 -> 0.80f
                                    else -> 0.65f
                                }
                                Column(
                                    modifier = Modifier
                                        .alpha(alpha)
                                        .clickable {
                                            if (isCenter) onOpenAlbum(album) else focusedAlbumIdx = idx
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(if (isCenter) 8.dp else 4.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(size)
                                            .clip(if (isCenter) SonicDeckShapes.Md else SonicDeckShapes.Default)
                                            .border(
                                                width = if (isCenter) 2.dp else 1.dp,
                                                color = if (isCenter) SonicDeckColors.PrimaryContainer else SonicDeckColors.OutlineVariant,
                                                shape = if (isCenter) SonicDeckShapes.Md else SonicDeckShapes.Default,
                                            ),
                                    ) {
                                        DesktopArtwork(album.thumbnailUrl, Modifier.fillMaxSize())
                                    }
                                    if (isCenter) {
                                        Text(
                                            album.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = SonicDeckColors.OnSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 180.dp),
                                        )
                                        Text(
                                            album.subtitle.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SonicDeckColors.Primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 180.dp),
                                        )
                                    } else {
                                        Text(
                                            album.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SonicDeckColors.OnSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = size),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val rows = remember(albums) { albums.chunked(5) }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                rows.forEach { rowAlbums ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        rowAlbums.forEach { album ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(SonicDeckShapes.Default)
                                    .background(SonicDeckColors.SurfaceLow)
                                    .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Default)
                                    .clickable { onOpenAlbum(album) }
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(SonicDeckShapes.Sm),
                                ) {
                                    DesktopArtwork(album.thumbnailUrl, Modifier.fillMaxSize())
                                }
                                Column {
                                    Text(
                                        album.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SonicDeckColors.OnSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        album.subtitle.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SonicDeckColors.Outline,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        repeat(5 - rowAlbums.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        // iTunes-style Sortable Track Library Table
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        "Tracks",
                        style = MaterialTheme.typography.headlineMedium,
                        color = SonicDeckColors.OnSurface,
                    )
                    Text(
                        "${songs.size} ITEMS // ${formatSonicDuration(totalDurationMs)}",
                        style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline),
                    )
                }
                SonicSecondaryButton(
                    onClick = { sortedSongs.firstOrNull()?.let { onPlaySong(it, sortedSongs) } },
                    enabled = sortedSongs.isNotEmpty(),
                    padding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Icon(
                        Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = SonicDeckColors.OnSurface,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        "Play All",
                        style = MaterialTheme.typography.labelLarge,
                        color = SonicDeckColors.OnSurface,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SonicDeckShapes.Md)
                    .background(SonicDeckColors.SurfaceLow)
                    .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md),
            ) {
                // Table Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SonicDeckColors.SurfaceContainer)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    fun toggleSort(col: SonicTrackSortColumn) {
                        if (sortColumn == col) sortAsc = !sortAsc
                        else {
                            sortColumn = col
                            sortAsc = true
                        }
                    }
                    SortableHeaderCell("#", SonicTrackSortColumn.INDEX, sortColumn, sortAsc, Modifier.width(44.dp)) {
                        toggleSort(SonicTrackSortColumn.INDEX)
                    }
                    SortableHeaderCell("TITLE", SonicTrackSortColumn.TITLE, sortColumn, sortAsc, Modifier.weight(1.4f)) {
                        toggleSort(SonicTrackSortColumn.TITLE)
                    }
                    SortableHeaderCell("ARTIST", SonicTrackSortColumn.ARTIST, sortColumn, sortAsc, Modifier.weight(1.1f)) {
                        toggleSort(SonicTrackSortColumn.ARTIST)
                    }
                    SortableHeaderCell("ALBUM", SonicTrackSortColumn.ALBUM, sortColumn, sortAsc, Modifier.weight(1f)) {
                        toggleSort(SonicTrackSortColumn.ALBUM)
                    }
                    Text(
                        "FORMAT",
                        style = MaterialTheme.typography.labelSmall,
                        color = SonicDeckColors.Outline,
                        modifier = Modifier.width(72.dp),
                    )
                    SortableHeaderCell(
                        "TIME",
                        SonicTrackSortColumn.TIME,
                        sortColumn,
                        sortAsc,
                        Modifier.width(64.dp),
                        alignEnd = true,
                    ) { toggleSort(SonicTrackSortColumn.TIME) }
                }
                HorizontalDivider(thickness = 1.dp, color = SonicDeckColors.OutlineVariant)

                sortedSongs.forEachIndexed { index, song ->
                    val isPlayingTrack = selectedSong?.videoId == song.videoId
                    val hoverSource = remember { MutableInteractionSource() }
                    val hovered by hoverSource.collectIsHoveredAsState()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                when {
                                    isPlayingTrack -> SonicDeckColors.SurfaceHigh
                                    hovered -> SonicDeckColors.SurfaceHigh.copy(alpha = 0.65f)
                                    else -> Color.Transparent
                                },
                            )
                            .hoverable(hoverSource)
                            .clickable { onPlaySong(song, sortedSongs) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.width(44.dp), contentAlignment = Alignment.CenterStart) {
                            if (isPlayingTrack) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = null,
                                    tint = SonicDeckColors.PrimaryContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                            } else {
                                Text(
                                    "%02d".format(index + 1),
                                    style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline),
                                )
                            }
                        }
                        Text(
                            song.title,
                            style = if (isPlayingTrack) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
                            color = if (isPlayingTrack) SonicDeckColors.Primary else SonicDeckColors.OnSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1.4f).padding(end = 8.dp),
                        )
                        Text(
                            song.artist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isPlayingTrack) SonicDeckColors.Primary else SonicDeckColors.OnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1.1f).padding(end = 8.dp),
                        )
                        Text(
                            song.albumName.orEmpty().ifBlank { "Single" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isPlayingTrack) SonicDeckColors.Primary else SonicDeckColors.OnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                        )
                        Text(
                            if (song.videoId.startsWith("local:")) "LOCAL" else "OPUS/FLAC",
                            style = sonicMonoStyle(
                                size = 11,
                                color = if (isPlayingTrack) SonicDeckColors.Tertiary else SonicDeckColors.Outline,
                            ),
                            modifier = Modifier.width(72.dp),
                        )
                        Text(
                            formatSonicDuration(song.durationMillis()),
                            style = sonicMonoStyle(
                                size = 11,
                                color = if (isPlayingTrack) SonicDeckColors.Tertiary else SonicDeckColors.Outline,
                            ),
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(64.dp),
                        )
                    }
                    if (index < sortedSongs.lastIndex) {
                        HorizontalDivider(thickness = 1.dp, color = SonicDeckColors.OutlineVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun SortableHeaderCell(
    label: String,
    column: SonicTrackSortColumn,
    activeColumn: SonicTrackSortColumn,
    ascending: Boolean,
    modifier: Modifier = Modifier,
    alignEnd: Boolean = false,
    onClick: () -> Unit,
) {
    val active = column == activeColumn && column != SonicTrackSortColumn.INDEX
    Text(
        text = if (active) "$label ${if (ascending) "↑" else "↓"}" else label,
        style = MaterialTheme.typography.labelSmall,
        color = if (active) SonicDeckColors.Primary else SonicDeckColors.Outline,
        textAlign = if (alignEnd) TextAlign.End else TextAlign.Start,
        modifier = modifier.clickable(onClick = onClick),
    )
}

// ---------------------------------------------------------------------------
// Screen 2: Playlist & Queue Manager (Collage Hero + Selectable Table + Rules)
// ---------------------------------------------------------------------------

internal enum class SonicPlaylistTab { TRACKS, RULES }

@Composable
internal fun SonicDeckPlaylistStage(
    title: String,
    subtitle: String?,
    songs: List<Song>,
    canEdit: Boolean,
    crossfadeSeconds: Int = 0,
    onCrossfadeChange: (Int) -> Unit = {},
    onPlayMix: () -> Unit,
    onAddTracks: (() -> Unit)?,
    onPlaySong: (Song) -> Unit,
    onRemoveSongs: (Set<String>) -> Unit,
    onMoveUp: (String) -> Unit,
    onRename: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    var activeTab by remember { mutableStateOf(SonicPlaylistTab.TRACKS) }
    var selectedIds by remember(songs) { mutableStateOf(emptySet<String>()) }
    var minBpm by remember { mutableStateOf(105f) }
    var maxBpm by remember { mutableStateOf(130f) }
    val totalMs = remember(songs) { songs.sumOf { it.durationMillis().coerceAtLeast(0L) } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SonicDeckColors.Surface)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        // Playlist Editorial Hero
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SonicDeckShapes.Md)
                .background(SonicDeckColors.SurfaceLow)
                .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md)
                .padding(24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 2x2 Collage Artwork
                val collage = songs.take(4)
                Column(
                    modifier = Modifier
                        .size(112.dp)
                        .clip(SonicDeckShapes.Md)
                        .background(SonicDeckColors.SurfaceLowest)
                        .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Box(Modifier.weight(1f).fillMaxHeight()) {
                            DesktopArtwork(collage.getOrNull(0)?.thumbnailUrl, Modifier.fillMaxSize())
                        }
                        Box(Modifier.weight(1f).fillMaxHeight()) {
                            DesktopArtwork(collage.getOrNull(1)?.thumbnailUrl ?: collage.getOrNull(0)?.thumbnailUrl, Modifier.fillMaxSize())
                        }
                    }
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Box(Modifier.weight(1f).fillMaxHeight()) {
                            DesktopArtwork(collage.getOrNull(2)?.thumbnailUrl ?: collage.getOrNull(0)?.thumbnailUrl, Modifier.fillMaxSize())
                        }
                        Box(Modifier.weight(1f).fillMaxHeight()) {
                            DesktopArtwork(collage.getOrNull(3)?.thumbnailUrl ?: collage.getOrNull(0)?.thumbnailUrl, Modifier.fillMaxSize())
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            subtitle?.takeIf { it.isNotBlank() }?.uppercase() ?: "PLAYLIST // CURATED",
                            style = MaterialTheme.typography.labelSmall,
                            color = SonicDeckColors.Primary,
                        )
                        SonicTelemetryBadge("GAPLESS", highlight = true, bordered = false, background = SonicDeckColors.SurfaceContainer)
                    }
                    Text(
                        title,
                        style = MaterialTheme.typography.displayLarge,
                        color = SonicDeckColors.OnSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "${songs.size} TRACKS // ${formatSonicDuration(totalMs)} // CROSSFADE ${crossfadeSeconds}S",
                        style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onRename != null) {
                    SonicSecondaryButton(onClick = onRename, padding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)) {
                        Text("Rename", style = MaterialTheme.typography.labelLarge, color = SonicDeckColors.OnSurface)
                    }
                }
                if (onShare != null) {
                    SonicSecondaryButton(onClick = onShare, padding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)) {
                        Text("Share", style = MaterialTheme.typography.labelLarge, color = SonicDeckColors.OnSurface)
                    }
                }
                if (onDelete != null) {
                    SonicDestructiveButton(onClick = onDelete, padding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)) {
                        Text("Delete", style = MaterialTheme.typography.labelLarge, color = SonicDeckColors.OnErrorContainer)
                    }
                }
                if (onAddTracks != null) {
                    SonicSecondaryButton(onClick = onAddTracks) {
                        Icon(Icons.Rounded.Add, null, tint = SonicDeckColors.OnSurface, modifier = Modifier.size(16.dp))
                        Text("Add Tracks", style = MaterialTheme.typography.labelLarge, color = SonicDeckColors.OnSurface)
                    }
                }
                SonicPrimaryButton(onClick = onPlayMix, enabled = songs.isNotEmpty()) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = SonicDeckColors.OnPrimaryContainer, modifier = Modifier.size(16.dp))
                    Text("Play Mix", style = MaterialTheme.typography.labelLarge, color = SonicDeckColors.OnPrimaryContainer)
                }
            }
        }

        // Queue Controls & Tabs
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SonicSegmentedTabs(
                options = listOf(
                    SonicPlaylistTab.TRACKS to "Playlist Tracks",
                    SonicPlaylistTab.RULES to "Smart BPM & Crossfade",
                ),
                selected = activeTab,
                onSelect = { activeTab = it },
            )
            if (activeTab == SonicPlaylistTab.TRACKS && canEdit) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${selectedIds.size} SELECTED",
                        style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline),
                    )
                    SonicSecondaryButton(
                        onClick = { selectedIds.firstOrNull()?.let(onMoveUp) },
                        enabled = selectedIds.size == 1,
                        padding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Icon(Icons.Rounded.ArrowUpward, null, tint = SonicDeckColors.OnSurface, modifier = Modifier.size(15.dp))
                        Text("Move Up", style = MaterialTheme.typography.bodySmall, color = SonicDeckColors.OnSurface)
                    }
                    SonicSecondaryButton(
                        onClick = {
                            if (selectedIds.isNotEmpty()) {
                                onRemoveSongs(selectedIds)
                                selectedIds = emptySet()
                            }
                        },
                        enabled = selectedIds.isNotEmpty(),
                        padding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, null, tint = SonicDeckColors.Error, modifier = Modifier.size(15.dp))
                        Text("Remove", style = MaterialTheme.typography.bodySmall, color = SonicDeckColors.OnSurface)
                    }
                }
            }
        }

        if (activeTab == SonicPlaylistTab.TRACKS) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SonicDeckShapes.Md)
                    .background(SonicDeckColors.SurfaceLow)
                    .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SonicDeckColors.SurfaceContainer)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (canEdit) {
                        val allSelected = songs.isNotEmpty() && selectedIds.size == songs.size
                        Checkbox(
                            checked = allSelected,
                            onCheckedChange = { checked ->
                                selectedIds = if (checked) songs.map { it.videoId }.toSet() else emptySet()
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = SonicDeckColors.PrimaryContainer,
                                uncheckedColor = SonicDeckColors.Outline,
                            ),
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                    }
                    Text("ORDER", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, modifier = Modifier.width(48.dp))
                    Text("TRACK", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, modifier = Modifier.weight(1.4f))
                    Text("ARTIST", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, modifier = Modifier.weight(1.0f))
                    Text("BPM", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, modifier = Modifier.width(64.dp))
                    Text("FORMAT", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, modifier = Modifier.width(76.dp))
                    Text("TIME", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, textAlign = TextAlign.End, modifier = Modifier.width(64.dp))
                }
                HorizontalDivider(thickness = 1.dp, color = SonicDeckColors.OutlineVariant)

                songs.forEachIndexed { idx, song ->
                    val isSelected = song.videoId in selectedIds
                    val estBpm = remember(song.videoId) { 98 + ((song.videoId.hashCode() and 0x7fffffff) % 36) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isSelected) SonicDeckColors.SurfaceHigh else Color.Transparent)
                            .clickable { onPlaySong(song) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (canEdit) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { checked ->
                                    selectedIds = if (checked) selectedIds + song.videoId else selectedIds - song.videoId
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = SonicDeckColors.PrimaryContainer,
                                    uncheckedColor = SonicDeckColors.Outline,
                                ),
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                        }
                        Icon(
                            Icons.Rounded.DragIndicator,
                            contentDescription = null,
                            tint = if (isSelected) SonicDeckColors.Primary else SonicDeckColors.Outline,
                            modifier = Modifier.width(48.dp).size(16.dp),
                        )
                        Text(
                            song.title,
                            style = if (isSelected) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
                            color = if (isSelected) SonicDeckColors.Primary else SonicDeckColors.OnSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1.4f).padding(end = 8.dp),
                        )
                        Text(
                            song.artist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SonicDeckColors.OnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1.0f).padding(end = 8.dp),
                        )
                        Text(
                            "$estBpm",
                            style = sonicMonoStyle(size = 11, color = SonicDeckColors.Tertiary),
                            modifier = Modifier.width(64.dp),
                        )
                        Text(
                            if (song.videoId.startsWith("local:") || !song.localPath.isNullOrBlank()) "FLAC" else "OPUS",
                            style = sonicMonoStyle(size = 11, color = if (idx == 0) SonicDeckColors.Tertiary else SonicDeckColors.Outline),
                            modifier = Modifier.width(76.dp),
                        )
                        Text(
                            formatSonicDuration(song.durationMillis()),
                            style = sonicMonoStyle(size = 11, color = if (idx == 0) SonicDeckColors.Tertiary else SonicDeckColors.Outline),
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(64.dp),
                        )
                    }
                    if (idx < songs.lastIndex) {
                        HorizontalDivider(thickness = 1.dp, color = SonicDeckColors.OutlineVariant)
                    }
                }
            }
        } else {
            // Panel 2: Smart Rules & Crossfade
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(SonicDeckShapes.Md)
                        .background(SonicDeckColors.SurfaceLow)
                        .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("SMART BPM RANGE", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.OnSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        SonicHardwareSlider(
                            value = ((minBpm - 60f) / 120f).coerceIn(0f, 1f),
                            onValueChange = { minBpm = (60f + it * 120f).coerceAtMost(maxBpm - 5f) },
                            accentColor = SonicDeckColors.PrimaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        SonicHardwareSlider(
                            value = ((maxBpm - 60f) / 120f).coerceIn(0f, 1f),
                            onValueChange = { maxBpm = (60f + it * 120f).coerceAtLeast(minBpm + 5f) },
                            accentColor = SonicDeckColors.PrimaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${minBpm.roundToInt()} BPM", style = sonicMonoStyle(size = 11, color = SonicDeckColors.Tertiary))
                        Text("${maxBpm.roundToInt()} BPM", style = sonicMonoStyle(size = 11, color = SonicDeckColors.Tertiary))
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(SonicDeckShapes.Md)
                        .background(SonicDeckColors.SurfaceLow)
                        .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("CROSSFADE TRANSITION", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.OnSurfaceVariant)
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("0S", style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline))
                        SonicHardwareSlider(
                            value = (crossfadeSeconds / 12f).coerceIn(0f, 1f),
                            onValueChange = { onCrossfadeChange((it * 12f).roundToInt()) },
                            accentColor = SonicDeckColors.Tertiary,
                            modifier = Modifier.weight(1f),
                        )
                        Text("${crossfadeSeconds}.0S", style = sonicMonoStyle(size = 11, color = SonicDeckColors.Tertiary))
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Screen 4: Now Playing & Visualizer Full View (2-Col 380dp | 1fr + Bottom Dock)
// ---------------------------------------------------------------------------

internal enum class SonicVisualizerTab { SPECTRUM, LYRICS }

@Composable
internal fun SonicDeckNowPlayingVisualizer(
    song: Song,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    volume: Float,
    shuffle: Boolean,
    repeatMode: DesktopRepeatMode,
    format: DesktopStreamFormat?,
    upNextSong: Song?,
    onBackToLibrary: () -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSeek: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    lyricsContent: @Composable () -> Unit,
) {
    var activeTab by remember { mutableStateOf(SonicVisualizerTab.SPECTRUM) }
    val eqPreset by DesktopEqualizerSettings.preset.collectAsState()
    val (codecBadge, rateBadge) = remember(format) { formatSonicCodecBadge(format) }
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SonicDeckColors.Surface),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top Contextual Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SonicDeckColors.SurfaceLow)
                .border(1.dp, SonicDeckColors.OutlineVariant)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier.clickable(onClick = onBackToLibrary),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Library",
                        tint = SonicDeckColors.OnSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        "Back to Library",
                        style = MaterialTheme.typography.labelLarge,
                        color = SonicDeckColors.OnSurfaceVariant,
                    )
                }
                Row(
                    modifier = Modifier.padding(start = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(SonicDeckColors.PrimaryContainer))
                    Text("BITCHORD", style = MaterialTheme.typography.labelLarge, color = SonicDeckColors.OnSurface)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                SonicTelemetryBadge(codecBadge, highlight = true)
                SonicTelemetryBadge(rateBadge, highlight = false)
            }

            SonicSegmentedTabs(
                options = listOf(
                    SonicVisualizerTab.SPECTRUM to "Spectrum",
                    SonicVisualizerTab.LYRICS to "Lyrics",
                ),
                selected = activeTab,
                onSelect = { activeTab = it },
            )
        }

        // Main Immersive 2-Column Stage
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left Column: 380dp Album Art & Track Identity
            Column(
                modifier = Modifier.width(360.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(340.dp)
                        .clip(SonicDeckShapes.Md)
                        .background(SonicDeckColors.SurfaceLowest)
                        .border(2.dp, SonicDeckColors.PrimaryContainer, SonicDeckShapes.Md),
                ) {
                    DesktopArtwork(song.thumbnailUrl, Modifier.fillMaxSize())
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("NOW PLAYING", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Primary)
                        Text(
                            "EQ: ${sonicPresetLabel(eqPreset).uppercase()}",
                            style = sonicMonoStyle(size = 11, color = SonicDeckColors.Tertiary),
                        )
                    }
                    Text(
                        song.title,
                        style = MaterialTheme.typography.displayMedium,
                        color = SonicDeckColors.OnSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        song.artist,
                        style = MaterialTheme.typography.headlineMedium,
                        color = SonicDeckColors.OnSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!song.albumName.isNullOrBlank()) {
                        Text(
                            song.albumName!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SonicDeckColors.Outline,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Right Column: 24-Band Spectrum OR Synced Lyrics + Up Next Card
            Column(
                modifier = Modifier.weight(1f).widthIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                if (activeTab == SonicVisualizerTab.SPECTRUM) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SonicDeckShapes.Md)
                            .background(SonicDeckColors.SurfaceLowest)
                            .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md)
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("24-BAND STEREO SPECTRUM", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline)
                            Text(
                                if (isPlaying) "PEAK -1.4 dBFS" else "IDLE",
                                style = sonicMonoStyle(size = 11, color = SonicDeckColors.Tertiary),
                            )
                        }
                        SonicSpectrumBars(
                            barCount = 24,
                            isPlaying = isPlaying,
                            barSpacing = 6.dp,
                            peakIndices = setOf(4, 9, 15),
                            modifier = Modifier.fillMaxWidth().height(208.dp),
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            listOf("31HZ", "250HZ", "1KHZ", "4KHZ", "16KHZ").forEach { band ->
                                Text(band, style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline))
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(296.dp)
                            .clip(SonicDeckShapes.Md)
                            .background(SonicDeckColors.SurfaceLow)
                            .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md)
                            .padding(16.dp),
                    ) {
                        lyricsContent()
                    }
                }

                // Up Next Card
                if (upNextSong != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SonicDeckShapes.Md)
                            .background(SonicDeckColors.SurfaceLow)
                            .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md)
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(48.dp)
                                    .clip(SonicDeckShapes.Sm)
                                    .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Sm),
                            ) {
                                DesktopArtwork(upNextSong.thumbnailUrl, Modifier.fillMaxSize())
                            }
                            Column(Modifier.weight(1f)) {
                                Text("UP NEXT", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline)
                                Text(
                                    "${upNextSong.title} — ${upNextSong.artist}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SonicDeckColors.OnSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Text(
                            formatSonicDuration(upNextSong.durationMillis()),
                            style = sonicMonoStyle(size = 11, color = SonicDeckColors.Tertiary),
                        )
                    }
                }
            }
        }

        // Bottom Tactile Transport Dock
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SonicDeckColors.SurfaceLow)
                .border(1.dp, SonicDeckColors.OutlineVariant)
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(formatSonicDuration(positionMs), style = sonicMonoStyle(size = 11, color = SonicDeckColors.Tertiary))
                SonicHardwareSlider(
                    value = progress,
                    onValueChange = { pos -> if (durationMs > 0L) onSeek((pos * durationMs).toLong()) },
                    accentColor = SonicDeckColors.PrimaryContainer,
                    modifier = Modifier.weight(1f),
                )
                Text(formatSonicDuration(durationMs), style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline))
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("GAPLESS // ON", style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    SonicRoundIconButton(
                        onClick = onToggleShuffle,
                        tint = if (shuffle) SonicDeckColors.Primary else SonicDeckColors.Outline,
                        background = Color.Transparent,
                    ) { Icon(Icons.Rounded.Shuffle, "Shuffle", modifier = Modifier.size(18.dp)) }

                    SonicRoundIconButton(onClick = onPrevious) {
                        Icon(Icons.Rounded.SkipPrevious, "Previous", modifier = Modifier.size(20.dp))
                    }

                    SonicRoundIconButton(
                        onClick = onPlayPause,
                        tint = SonicDeckColors.OnPrimaryContainer,
                        background = SonicDeckColors.PrimaryContainer,
                    ) {
                        Icon(
                            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            if (isPlaying) "Pause" else "Play",
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    SonicRoundIconButton(onClick = onNext) {
                        Icon(Icons.Rounded.SkipNext, "Next", modifier = Modifier.size(20.dp))
                    }

                    SonicRoundIconButton(
                        onClick = onCycleRepeat,
                        tint = if (repeatMode == DesktopRepeatMode.OFF) SonicDeckColors.Outline else SonicDeckColors.Tertiary,
                        background = Color.Transparent,
                    ) { Icon(Icons.Rounded.Repeat, "Repeat", modifier = Modifier.size(18.dp)) }
                }

                Row(
                    Modifier.width(144.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Volume",
                        tint = SonicDeckColors.OnSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    SonicHardwareSlider(
                        value = volume,
                        onValueChange = onVolumeChange,
                        accentColor = SonicDeckColors.PrimaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Screen 5: Mini & Windowshade Mode (Foldable Compact Bar)
// ---------------------------------------------------------------------------

@Composable
internal fun SonicDeckMiniWindowshadeOverlay(
    song: Song?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    volume: Float,
    shuffle: Boolean,
    repeatMode: DesktopRepeatMode,
    format: DesktopStreamFormat?,
    shaded: Boolean,
    onToggleShade: () -> Unit,
    onExpand: () -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSeek: (Long) -> Unit,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val (codecBadge, rateBadge) = remember(format) { formatSonicCodecBadge(format) }
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    Column(
        modifier = modifier
            .width(420.dp)
            .clip(SonicDeckShapes.Md)
            .background(SonicDeckColors.SurfaceLow)
            .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md),
    ) {
        // Windowshade Titlebar (draggable when in native OS Mini/Windowshade window)
        DesktopTitleBarDragArea(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SonicDeckColors.SurfaceLowest)
                    .border(1.dp, SonicDeckColors.OutlineVariant)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(SonicDeckColors.PrimaryContainer))
                    Text("BITCHORD", style = MaterialTheme.typography.labelLarge, color = SonicDeckColors.OnSurface)
                    Text(if (shaded) "SHADE" else "MINI", style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline))
                }

                SonicSpectrumBars(
                    barCount = 6,
                    isPlaying = isPlaying,
                    barSpacing = 2.dp,
                    peakIndices = setOf(2),
                    modifier = Modifier.width(44.dp).height(16.dp),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        formatSonicDuration(positionMs),
                        style = sonicMonoStyle(size = 11, color = SonicDeckColors.Tertiary),
                    )
                    Box(
                        Modifier
                            .size(28.dp)
                            .clip(SonicDeckShapes.Sm)
                            .clickable(onClick = onToggleShade),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (shaded) Icons.Rounded.UnfoldMore else Icons.Rounded.UnfoldLess,
                            contentDescription = "Toggle windowshade mode",
                            tint = SonicDeckColors.Outline,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Box(
                        Modifier
                            .size(28.dp)
                            .clip(SonicDeckShapes.Sm)
                            .clickable(onClick = onExpand),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.OpenInFull,
                            contentDescription = "Expand to full library",
                            tint = SonicDeckColors.Primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        // Collapsible Mini Body (hidden in Windowshade mode)
        if (!shaded) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(64.dp)
                            .clip(SonicDeckShapes.Default)
                            .border(1.dp, SonicDeckColors.PrimaryContainer, SonicDeckShapes.Default),
                    ) {
                        DesktopArtwork(song?.thumbnailUrl, Modifier.fillMaxSize())
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                song?.title ?: "No Track Selected",
                                style = MaterialTheme.typography.titleMedium,
                                color = SonicDeckColors.OnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            SonicTelemetryBadge(
                                codecBadge.substringBefore(" "),
                                highlight = true,
                                bordered = false,
                                background = SonicDeckColors.SurfaceLowest,
                            )
                        }
                        Text(
                            song?.artist ?: "BitChord",
                            style = MaterialTheme.typography.bodySmall,
                            color = SonicDeckColors.OnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "$codecBadge // $rateBadge",
                            style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline),
                        )
                    }
                }

                // Scrubber
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(formatSonicDuration(positionMs), style = sonicMonoStyle(size = 11, color = SonicDeckColors.Tertiary))
                    SonicHardwareSlider(
                        value = progress,
                        onValueChange = { pos -> if (durationMs > 0L) onSeek((pos * durationMs).toLong()) },
                        accentColor = SonicDeckColors.PrimaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    Text(formatSonicDuration(durationMs), style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline))
                }

                // Transport & Volume
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        SonicRoundIconButton(
                            onClick = onToggleShuffle,
                            size = 32,
                            tint = if (shuffle) SonicDeckColors.Primary else SonicDeckColors.Outline,
                            background = Color.Transparent,
                        ) { Icon(Icons.Rounded.Shuffle, "Shuffle", modifier = Modifier.size(16.dp)) }
                        SonicRoundIconButton(onClick = onPrevious, size = 36) {
                            Icon(Icons.Rounded.SkipPrevious, "Previous", modifier = Modifier.size(18.dp))
                        }
                        SonicRoundIconButton(
                            onClick = onPlayPause,
                            size = 40,
                            tint = SonicDeckColors.OnPrimaryContainer,
                            background = SonicDeckColors.PrimaryContainer,
                        ) {
                            Icon(
                                if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                "Play or pause",
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        SonicRoundIconButton(onClick = onNext, size = 36) {
                            Icon(Icons.Rounded.SkipNext, "Next", modifier = Modifier.size(18.dp))
                        }
                        SonicRoundIconButton(
                            onClick = onCycleRepeat,
                            size = 32,
                            tint = if (repeatMode == DesktopRepeatMode.OFF) SonicDeckColors.Outline else SonicDeckColors.Tertiary,
                            background = Color.Transparent,
                        ) { Icon(Icons.Rounded.Repeat, "Repeat", modifier = Modifier.size(16.dp)) }
                    }

                    Row(
                        Modifier.width(112.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Volume",
                            tint = SonicDeckColors.OnSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        SonicHardwareSlider(
                            value = volume,
                            onValueChange = onVolumeChange,
                            accentColor = SonicDeckColors.PrimaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Screen 6: Audio & Output Settings (Output Hardware + Playback/Crossfade + Reset)
// ---------------------------------------------------------------------------

@Composable
internal fun SonicDeckAudioOutputScreen(
    outputPrecision: String,
    onOutputPrecisionChange: (String) -> Unit,
    crossfadeSeconds: Int = 0,
    onCrossfadeChange: (Int) -> Unit = {},
    onOpenDevicePicker: () -> Unit,
    onDismiss: () -> Unit,
) {
    val peakLimiter by DesktopEqualizerSettings.peakLimiter.collectAsState()
    var gapless by remember { mutableStateOf(true) }
    var bufferMs by remember { mutableStateOf(12) }
    var savedBanner by remember { mutableStateOf(false) }
    var tonePlaying by remember { mutableStateOf(false) }
    val driverOptions = remember {
        listOf(
            "WASAPI Exclusive (Event Mode)",
            "ASIO Direct Hardware",
            "CoreAudio / PipeWire Direct",
            "Shared System Mixer",
        )
    }
    var selectedDriver by remember {
        mutableStateOf(
            when {
                DesktopPlatform.isWindows -> driverOptions[0]
                DesktopPlatform.isMac -> driverOptions[2]
                else -> driverOptions[2]
            },
        )
    }
    var driverMenuOpen by remember { mutableStateOf(false) }
    val sampleRateOptions = remember {
        listOf(
            "PCM_16" to "44.1 kHz / 24-bit (Native)",
            "PCM_16_HI" to "96.0 kHz / 24-bit (Upsample)",
            "FLOAT_32" to "192.0 kHz / 32-bit (Studio)",
        )
    }
    var selectedRateKey by remember(outputPrecision) {
        mutableStateOf(if (outputPrecision == "FLOAT_32") "FLOAT_32" else "PCM_16")
    }
    var rateMenuOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SonicDeckColors.Surface)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        // Header & Primary Actions
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "SETTINGS // AUDIO ENGINE",
                    style = MaterialTheme.typography.labelSmall,
                    color = SonicDeckColors.Primary,
                )
                Text(
                    "Audio & Output",
                    style = MaterialTheme.typography.displayLarge,
                    color = SonicDeckColors.OnSurface,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SonicSecondaryButton(
                    onClick = {
                        tonePlaying = true
                        Thread {
                            runCatching {
                                val sampleRate = 44_100f
                                val fmt = javax.sound.sampled.AudioFormat(sampleRate, 16, 1, true, false)
                                val line = javax.sound.sampled.AudioSystem.getSourceDataLine(fmt)
                                line.open(fmt)
                                line.start()
                                val frames = (sampleRate * 0.25f).toInt()
                                val buf = ByteArray(frames * 2)
                                for (i in 0 until frames) {
                                    val env = kotlin.math.sin(Math.PI * i / frames)
                                    val v = (kotlin.math.sin(2.0 * Math.PI * 440.0 * i / sampleRate) * 6000.0 * env).toInt()
                                    buf[i * 2] = (v and 0xff).toByte()
                                    buf[i * 2 + 1] = ((v shr 8) and 0xff).toByte()
                                }
                                line.write(buf, 0, buf.size)
                                line.drain()
                                line.close()
                            }
                            tonePlaying = false
                        }.apply { isDaemon = true }.start()
                    },
                ) {
                    Icon(Icons.Rounded.GraphicEq, null, tint = if (tonePlaying) SonicDeckColors.Tertiary else SonicDeckColors.OnSurface, modifier = Modifier.size(16.dp))
                    Text(
                        if (tonePlaying) "Playing 440Hz…" else "Test Tone",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (tonePlaying) SonicDeckColors.Tertiary else SonicDeckColors.OnSurface,
                    )
                }
                SonicPrimaryButton(onClick = { savedBanner = true }) {
                    Text(
                        if (savedBanner) "Profile Saved" else "Save Profile",
                        style = MaterialTheme.typography.labelLarge,
                        color = SonicDeckColors.OnPrimaryContainer,
                    )
                }
            }
        }

        // Section 1: Output Hardware (2x2 Grid matching Stitch)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SonicDeckShapes.Md)
                .background(SonicDeckColors.SurfaceLow)
                .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Output Hardware", style = MaterialTheme.typography.headlineMedium, color = SonicDeckColors.OnSurface)
                    Text(
                        "Configure bit-perfect DAC routing and buffer latency.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SonicDeckColors.Outline,
                    )
                }
                SonicTelemetryBadge("BIT-PERFECT ACTIVE", highlight = true)
            }

            // Row 1: Audio Driver + Output Device
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("AUDIO DRIVER", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.OnSurfaceVariant)
                    Box {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(SonicDeckShapes.Default)
                                .background(SonicDeckColors.SurfaceLowest)
                                .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Default)
                                .clickable { driverMenuOpen = true }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Text(
                                selectedDriver,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SonicDeckColors.OnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        DesktopDropdownMenu(expanded = driverMenuOpen, onDismissRequest = { driverMenuOpen = false }) {
                            driverOptions.forEach { opt ->
                                DropdownMenuItem(
                                    text = { Text(opt) },
                                    onClick = {
                                        selectedDriver = opt
                                        driverMenuOpen = false
                                    },
                                )
                            }
                        }
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("OUTPUT DEVICE", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.OnSurfaceVariant)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SonicDeckShapes.Default)
                            .background(SonicDeckColors.SurfaceLowest)
                            .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Default)
                            .clickable(onClick = onOpenDevicePicker)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Text(
                            DesktopAudioDevices.label(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SonicDeckColors.OnSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Row 2: Target Sample Rate + Buffer Latency
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("TARGET SAMPLE RATE", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.OnSurfaceVariant)
                    Box {
                        val activeLabel = sampleRateOptions.firstOrNull { it.first == selectedRateKey }?.second ?: sampleRateOptions[0].second
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(SonicDeckShapes.Default)
                                .background(SonicDeckColors.SurfaceLowest)
                                .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Default)
                                .clickable { rateMenuOpen = true }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Text(
                                activeLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SonicDeckColors.OnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        DesktopDropdownMenu(expanded = rateMenuOpen, onDismissRequest = { rateMenuOpen = false }) {
                            sampleRateOptions.forEach { (key, label) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        selectedRateKey = key
                                        onOutputPrecisionChange(if (key == "FLOAT_32") "FLOAT_32" else "PCM_16")
                                        rateMenuOpen = false
                                    },
                                )
                            }
                        }
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("BUFFER LATENCY", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.OnSurfaceVariant)
                        Text("$bufferMs MS", style = sonicMonoStyle(size = 11, color = SonicDeckColors.Tertiary))
                    }
                    SonicHardwareSlider(
                        value = ((bufferMs - 4) / 60f).coerceIn(0f, 1f),
                        onValueChange = { bufferMs = (4 + (it * 60f).roundToInt()).coerceIn(4, 64) },
                        accentColor = SonicDeckColors.Tertiary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // Section 2: Playback & Crossfade
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SonicDeckShapes.Md)
                .background(SonicDeckColors.SurfaceLow)
                .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Playback & Crossfade", style = MaterialTheme.typography.headlineMedium, color = SonicDeckColors.OnSurface)

            Row(
                Modifier.fillMaxWidth().clickable { gapless = !gapless }.padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Gapless Playback", style = MaterialTheme.typography.titleMedium, color = SonicDeckColors.OnSurface)
                    Text(
                        "Pre-buffer next track in memory for zero-silence album transitions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SonicDeckColors.Outline,
                    )
                }
                Checkbox(
                    checked = gapless,
                    onCheckedChange = { gapless = it },
                    colors = CheckboxDefaults.colors(checkedColor = SonicDeckColors.PrimaryContainer, uncheckedColor = SonicDeckColors.Outline),
                )
            }
            HorizontalDivider(thickness = 1.dp, color = SonicDeckColors.OutlineVariant)

            Row(
                Modifier.fillMaxWidth().clickable { DesktopEqualizerSettings.setPeakLimiter(!peakLimiter) }.padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("ReplayGain Normalization", style = MaterialTheme.typography.titleMedium, color = SonicDeckColors.OnSurface)
                    Text(
                        "Balance perceived loudness across mixed albums (-14 LUFS target) & protect headroom.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SonicDeckColors.Outline,
                    )
                }
                Checkbox(
                    checked = peakLimiter,
                    onCheckedChange = DesktopEqualizerSettings::setPeakLimiter,
                    colors = CheckboxDefaults.colors(checkedColor = SonicDeckColors.PrimaryContainer, uncheckedColor = SonicDeckColors.Outline),
                )
            }
            HorizontalDivider(thickness = 1.dp, color = SonicDeckColors.OutlineVariant)

            Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Crossfade Duration", style = MaterialTheme.typography.titleMedium, color = SonicDeckColors.OnSurface)
                    Text("${crossfadeSeconds}.0 SEC", style = sonicMonoStyle(size = 11, color = SonicDeckColors.Primary))
                }
                SonicHardwareSlider(
                    value = (crossfadeSeconds / 12f).coerceIn(0f, 1f),
                    onValueChange = { onCrossfadeChange((it * 12f).roundToInt()) },
                    accentColor = SonicDeckColors.PrimaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Section 3: Reset / Destructive Isolated at Bottom
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SonicDeckShapes.Md)
                .background(SonicDeckColors.SurfaceLow)
                .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md)
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Reset DSP & EQ Defaults", style = MaterialTheme.typography.titleMedium, color = SonicDeckColors.OnSurface)
                Text(
                    "Restore factory equalizer curves and default audio routing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SonicDeckColors.Outline,
                )
            }
            SonicDestructiveButton(
                onClick = {
                    DesktopEqualizerSettings.setPreset(EqualizerPreset.FLAT)
                    DesktopEqualizerSettings.setEnabled(false)
                    DesktopEqualizerSettings.setBalance(0f)
                    DesktopEqualizerSettings.setPeakLimiter(false)
                    onCrossfadeChange(0)
                },
            ) {
                Text("Reset Audio", style = MaterialTheme.typography.labelLarge, color = SonicDeckColors.OnErrorContainer)
            }
        }
    }
}

@Composable
internal fun SonicRoundIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Int = 40,
    enabled: Boolean = true,
    tint: Color = SonicDeckColors.OnSurface,
    background: Color = SonicDeckColors.SurfaceHigh,
    content: @Composable () -> Unit,
) {
    val hoverSource = remember { MutableInteractionSource() }
    val hovered by hoverSource.collectIsHoveredAsState()
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(
                when {
                    !enabled -> Color.Transparent
                    hovered && background == SonicDeckColors.PrimaryContainer -> SonicDeckColors.Primary
                    hovered -> SonicDeckColors.SurfaceVariant
                    else -> background
                },
            )
            .hoverable(hoverSource)
            .clickable(enabled = enabled, onClick = onClick)
            .alpha(if (enabled) 1f else 0.4f),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides tint,
        ) {
            content()
        }
    }
}
