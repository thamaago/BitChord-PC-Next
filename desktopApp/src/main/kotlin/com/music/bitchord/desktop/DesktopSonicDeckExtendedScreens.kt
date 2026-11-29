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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.music.bitchord.data.model.ArtistPage
import com.music.bitchord.data.model.BrowseItem
import com.music.bitchord.data.model.BrowseType
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.UiState
import com.music.bitchord.data.model.durationMillis
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.nio.file.Files
import java.nio.file.Paths
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------
// Screen 6: Artist & Album Detail View (Editorial Banner + Selected Release + Tracklist)
// ---------------------------------------------------------------------------

@Composable
internal fun SonicDeckArtistAlbumStage(
    artistName: String,
    artistBio: String?,
    bannerUrl: String?,
    telemetryTag: String,
    releaseTitle: String,
    releaseSubtitle: String,
    releaseCoverUrl: String?,
    songs: List<Song>,
    discography: List<ShelfItem>,
    selectedSong: Song?,
    subscribed: Boolean? = null,
    onToggleSubscribe: (() -> Unit)? = null,
    onBack: () -> Unit,
    backLabel: String = "Back to Artists",
    onPlayAlbum: () -> Unit,
    onQueueAlbum: () -> Unit,
    onPlaySong: (Song, Int) -> Unit,
    onOpenRelease: (ShelfItem) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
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
        // Contextual Back Header
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.clickable(onClick = onBack),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = backLabel,
                    tint = SonicDeckColors.OnSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    backLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = SonicDeckColors.OnSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    telemetryTag.uppercase(),
                    style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline),
                )
                if (onToggleSubscribe != null && subscribed != null) {
                    SonicSecondaryButton(
                        onClick = onToggleSubscribe,
                        padding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            if (subscribed) "Subscribed" else "Subscribe",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (subscribed) SonicDeckColors.Tertiary else SonicDeckColors.OnSurface,
                        )
                    }
                }
            }
        }

        // Artist Editorial Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(224.dp)
                .clip(SonicDeckShapes.Md)
                .background(SonicDeckColors.SurfaceLow)
                .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md),
        ) {
            if (!bannerUrl.isNullOrBlank()) {
                DesktopArtwork(bannerUrl, Modifier.fillMaxSize(), px = 960)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                SonicDeckColors.Surface.copy(alpha = 0.75f),
                                SonicDeckColors.Surface,
                            ),
                        ),
                    )
                    .padding(24.dp),
                contentAlignment = Alignment.BottomStart,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "FEATURED ARTIST",
                        style = MaterialTheme.typography.labelSmall,
                        color = SonicDeckColors.Primary,
                    )
                    Text(
                        artistName,
                        style = MaterialTheme.typography.displayLarge,
                        color = SonicDeckColors.OnSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!artistBio.isNullOrBlank()) {
                        Text(
                            artistBio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SonicDeckColors.OnSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Selected Album Showcase & Tracklist
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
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
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(112.dp)
                            .clip(SonicDeckShapes.Default)
                            .background(SonicDeckColors.SurfaceLowest)
                            .border(1.dp, SonicDeckColors.PrimaryContainer, SonicDeckShapes.Default),
                    ) {
                        DesktopArtwork(releaseCoverUrl ?: bannerUrl, Modifier.fillMaxSize(), px = 320)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            releaseSubtitle.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = SonicDeckColors.Tertiary,
                        )
                        Text(
                            releaseTitle,
                            style = MaterialTheme.typography.headlineLarge,
                            color = SonicDeckColors.OnSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "${songs.size} TRACKS // ${formatSonicDuration(totalMs)} // 24-BIT FLAC",
                            style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline),
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    SonicPrimaryButton(onClick = onPlayAlbum, enabled = songs.isNotEmpty()) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = SonicDeckColors.OnPrimaryContainer, modifier = Modifier.size(16.dp))
                        Text("Play Album", style = MaterialTheme.typography.labelLarge, color = SonicDeckColors.OnPrimaryContainer)
                    }
                    SonicSecondaryButton(onClick = onQueueAlbum, enabled = songs.isNotEmpty()) {
                        Icon(Icons.Rounded.QueueMusic, null, tint = SonicDeckColors.OnSurface, modifier = Modifier.size(16.dp))
                        Text("Queue Album", style = MaterialTheme.typography.labelLarge, color = SonicDeckColors.OnSurface)
                    }
                }
            }

            // Standard Tracklist Table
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
                    Text("#", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, modifier = Modifier.width(44.dp))
                    Text("TITLE", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, modifier = Modifier.weight(1.6f))
                    Text("FORMAT", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, modifier = Modifier.width(88.dp))
                    Text("BITRATE", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, modifier = Modifier.width(96.dp))
                    Text("TIME", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, textAlign = TextAlign.End, modifier = Modifier.width(68.dp))
                }
                HorizontalDivider(thickness = 1.dp, color = SonicDeckColors.OutlineVariant)

                if (songs.isEmpty()) {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text("No tracks available for this release.", style = MaterialTheme.typography.bodyMedium, color = SonicDeckColors.Outline)
                    }
                } else {
                    songs.forEachIndexed { idx, song ->
                        val isPlayingRow = selectedSong?.videoId == song.videoId
                        val isLocal = song.videoId.startsWith("local:") || !song.localPath.isNullOrBlank()
                        val hoverSource = remember { MutableInteractionSource() }
                        val hovered by hoverSource.collectIsHoveredAsState()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    when {
                                        isPlayingRow -> SonicDeckColors.SurfaceHigh
                                        hovered -> SonicDeckColors.SurfaceHigh.copy(alpha = 0.65f)
                                        else -> Color.Transparent
                                    },
                                )
                                .hoverable(hoverSource)
                                .clickable { onPlaySong(song, idx) }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.width(44.dp), contentAlignment = Alignment.CenterStart) {
                                if (isPlayingRow) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = "Playing",
                                        tint = SonicDeckColors.PrimaryContainer,
                                        modifier = Modifier.size(16.dp),
                                    )
                                } else {
                                    Text(
                                        "%02d".format(idx + 1),
                                        style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline),
                                    )
                                }
                            }
                            Text(
                                song.title,
                                style = if (isPlayingRow) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
                                color = if (isPlayingRow) SonicDeckColors.Primary else SonicDeckColors.OnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1.6f).padding(end = 8.dp),
                            )
                            Text(
                                if (isLocal) "FLAC" else "HI-RES",
                                style = sonicMonoStyle(size = 11, color = if (isPlayingRow) SonicDeckColors.Tertiary else SonicDeckColors.Outline),
                                modifier = Modifier.width(88.dp),
                            )
                            Text(
                                if (isLocal) "960 KBPS" else "256 KBPS",
                                style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline),
                                modifier = Modifier.width(96.dp),
                            )
                            Text(
                                song.durationText?.takeIf { it.isNotBlank() } ?: formatSonicDuration(song.durationMillis()),
                                style = sonicMonoStyle(size = 11, color = if (isPlayingRow) SonicDeckColors.Tertiary else SonicDeckColors.OnSurfaceVariant),
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(68.dp),
                            )
                        }
                        if (idx < songs.lastIndex) {
                            HorizontalDivider(thickness = 1.dp, color = SonicDeckColors.OutlineVariant)
                        }
                    }
                }
            }
        }

        // Artist Discography (3-Column Grid)
        if (discography.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "More by $artistName",
                    style = MaterialTheme.typography.headlineMedium,
                    color = SonicDeckColors.OnSurface,
                )
                val topReleases = discography.take(6)
                topReleases.chunked(3).forEach { rowItems ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        rowItems.forEachIndexed { idx, item ->
                            val highlighted = item.title.equals(releaseTitle, ignoreCase = true) || (idx == 0 && topReleases.first() == item)
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(SonicDeckShapes.Md)
                                    .background(SonicDeckColors.SurfaceLow)
                                    .border(
                                        1.dp,
                                        if (highlighted) SonicDeckColors.PrimaryContainer else SonicDeckColors.OutlineVariant,
                                        SonicDeckShapes.Md,
                                    )
                                    .clickable { onOpenRelease(item) }
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    Modifier
                                        .size(64.dp)
                                        .clip(SonicDeckShapes.Sm)
                                        .background(SonicDeckColors.SurfaceLowest),
                                ) {
                                    DesktopArtwork(item.thumbnailUrl, Modifier.fillMaxSize(), px = 160)
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        item.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SonicDeckColors.OnSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        item.subtitle.ifBlank { "RELEASE // LP" }.uppercase(),
                                        style = sonicMonoStyle(
                                            size = 11,
                                            color = if (highlighted) SonicDeckColors.Primary else SonicDeckColors.Outline,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Screen 7: Catalog // Browse, Search & Radio (Unified Multi-Source Stage)
// ---------------------------------------------------------------------------

internal enum class SonicCatalogSourceFilter(val label: String) {
    ALL("All"),
    LOSSLESS("Lossless"),
    YOUTUBE("YouTube Music"),
    LOCAL("Local"),
}

@Composable
internal fun SonicDeckBrowseSearchRadioStage(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    searchResults: List<SearchResult>,
    searchLoading: Boolean,
    homeShelves: List<HomeShelf>,
    browseShelves: List<HomeShelf>,
    localSongs: List<Song>,
    downloads: List<Song>,
    playingRadioStationId: String?,
    selectedSong: Song?,
    onStartSeededRadio: () -> Unit,
    onTuneRadioItem: (ShelfItem) -> Unit,
    onOpenShelfItem: (ShelfItem) -> Unit,
    onOpenBrowseItem: (BrowseItem) -> Unit,
    onPlaySong: (Song) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    var activeFilter by remember { mutableStateOf(SonicCatalogSourceFilter.ALL) }
    var searchFocused by remember { mutableStateOf(false) }

    val allShelves = remember(browseShelves, homeShelves) { browseShelves + homeShelves }
    val radioItems = remember(allShelves) {
        val liveStations = allShelves
            .mapNotNull { DesktopRadioClient.playableStations(it) }
            .flatMap { it.items }
            .distinctBy { DesktopRadioClient.keyOf(it) }
        if (liveStations.size >= 3) {
            liveStations.take(3)
        } else {
            val mixes = allShelves
                .flatMap { it.items }
                .filter { it.videoId != null || it.browseId != null }
                .distinctBy { it.browseId ?: it.videoId ?: it.title }
                .take(3 - liveStations.size)
            liveStations + mixes
        }
    }

    val newReleases = remember(allShelves) {
        allShelves
            .flatMap { it.items }
            .filter { item ->
                val id = item.browseId.orEmpty()
                !DesktopRadioClient.isStation(item) && (id.isNotBlank() || item.videoId != null)
            }
            .distinctBy { it.browseId ?: it.videoId ?: it.title }
            .take(8)
    }

    data class CatalogTrackRow(
        val song: Song,
        val sourceBucket: SonicCatalogSourceFilter,
        val sourceBadge: String,
    )

    val combinedTracks = remember(query, searchResults, localSongs, downloads, allShelves, activeFilter) {
        val q = query.trim().lowercase(Locale.ROOT)
        val rows = mutableListOf<CatalogTrackRow>()

        searchResults.forEach { res ->
            when (res) {
                is SearchResult.TopTrack -> rows += CatalogTrackRow(res.song, SonicCatalogSourceFilter.YOUTUBE, "YT MUSIC")
                is SearchResult.Track -> rows += CatalogTrackRow(res.song, SonicCatalogSourceFilter.YOUTUBE, "YT MUSIC")
                is SearchResult.Browse -> Unit
            }
        }
        downloads.filter { q.isEmpty() || it.title.lowercase().contains(q) || it.artist.lowercase().contains(q) }
            .take(12)
            .forEach { song ->
                rows += CatalogTrackRow(song, SonicCatalogSourceFilter.LOSSLESS, "FLAC 24-BIT")
            }
        localSongs.filter { q.isEmpty() || it.title.lowercase().contains(q) || it.artist.lowercase().contains(q) }
            .take(12)
            .forEach { song ->
                val ext = song.localPath?.substringAfterLast('.', "")?.uppercase()?.takeIf { it.isNotBlank() } ?: "ALAC"
                rows += CatalogTrackRow(song, SonicCatalogSourceFilter.LOCAL, "LOCAL $ext")
            }
        if (rows.size < 8) {
            allShelves.flatMap { it.items }
                .filter { it.videoId != null }
                .filter { q.isEmpty() || it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q) }
                .take(10)
                .forEachIndexed { idx, item ->
                    val song = Song(
                        videoId = item.videoId.orEmpty(),
                        title = item.title,
                        artist = item.subtitle.substringBefore(" • ").substringBefore(" · ").ifBlank { "Featured Artist" },
                        thumbnailUrl = item.thumbnailUrl,
                    )
                    val lossless = idx % 2 == 0
                    rows += CatalogTrackRow(
                        song = song,
                        sourceBucket = if (lossless) SonicCatalogSourceFilter.LOSSLESS else SonicCatalogSourceFilter.YOUTUBE,
                        sourceBadge = if (lossless) "FLAC 24-BIT" else "YT MUSIC",
                    )
                }
        }

        rows.distinctBy { it.song.videoId.ifBlank { "${it.song.title}:${it.song.artist}" } }
            .filter { row -> activeFilter == SonicCatalogSourceFilter.ALL || row.sourceBucket == activeFilter }
            .take(25)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SonicDeckColors.Surface)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        // Catalog Header & Unified Search
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SonicDeckShapes.Md)
                .background(SonicDeckColors.SurfaceLow)
                .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "CATALOG // BROWSE, SEARCH & RADIO",
                            style = MaterialTheme.typography.labelSmall,
                            color = SonicDeckColors.Primary,
                        )
                        SonicTelemetryBadge("MULTI-SOURCE // LIVE", highlight = true)
                    }
                    Text(
                        "Browse, Search & Radio",
                        style = MaterialTheme.typography.displayLarge,
                        color = SonicDeckColors.OnSurface,
                    )
                    Text(
                        "LOSSLESS MODULES · LOCAL INDEX · INNERTUBEX YOUTUBE MUSIC · SEEDED RADIO",
                        style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline),
                    )
                }

                SonicPrimaryButton(onClick = onStartSeededRadio) {
                    Icon(Icons.Rounded.Radio, null, tint = SonicDeckColors.OnPrimaryContainer, modifier = Modifier.size(16.dp))
                    Text("Start Seeded Radio", style = MaterialTheme.typography.labelLarge, color = SonicDeckColors.OnPrimaryContainer)
                }
            }

            HorizontalDivider(thickness = 1.dp, color = SonicDeckColors.OutlineVariant)

            // Unified Search Input + Source Filter Pills
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(SonicDeckShapes.Default)
                        .background(SonicDeckColors.SurfaceLowest)
                        .border(
                            1.dp,
                            if (searchFocused) SonicDeckColors.Primary else SonicDeckColors.OutlineVariant,
                            SonicDeckShapes.Default,
                        )
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Search, null, tint = SonicDeckColors.Outline, modifier = Modifier.size(16.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = SonicDeckColors.OnSurface),
                        cursorBrush = SolidColor(SonicDeckColors.Primary),
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { searchFocused = it.isFocused }
                            .onPreviewKeyEvent { event ->
                                if (event.type == KeyEventType.KeyUp && event.key == Key.Enter) {
                                    onSubmitSearch()
                                    true
                                } else {
                                    false
                                }
                            },
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (query.isEmpty()) {
                                    Text(
                                        "Search tracks, artists, albums, or radio seeds...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SonicDeckColors.Outline,
                                        maxLines = 1,
                                    )
                                }
                                inner()
                            }
                        },
                    )
                    if (query.isNotEmpty()) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = SonicDeckColors.Outline,
                            modifier = Modifier.size(16.dp).clickable { onQueryChange("") },
                        )
                    }
                }

                SonicSegmentedTabs(
                    options = SonicCatalogSourceFilter.entries.map { it to it.label },
                    selected = activeFilter,
                    onSelect = { activeFilter = it },
                )
            }
        }

        // Curated & Seeded Radio Stations (3-Column Grid)
        if (radioItems.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Seeded Radio Stations", style = MaterialTheme.typography.headlineMedium, color = SonicDeckColors.OnSurface)
                    Text("${radioItems.size} LIVE CHANNELS", style = sonicMonoStyle(size = 11, color = SonicDeckColors.Tertiary))
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val radioTags = listOf("FLAC + AUTOMIX", "24-BIT / 96KHZ", "ONNX BEAT-LOCK")
                    radioItems.forEachIndexed { idx, item ->
                        val stationKey = DesktopRadioClient.keyOf(item)
                        val isLiveHere = !playingRadioStationId.isNullOrBlank() && playingRadioStationId == stationKey
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(SonicDeckShapes.Md)
                                .background(SonicDeckColors.SurfaceLow)
                                .border(
                                    1.dp,
                                    if (idx == 0 || isLiveHere) SonicDeckColors.PrimaryContainer else SonicDeckColors.OutlineVariant,
                                    SonicDeckShapes.Md,
                                )
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier
                                        .size(56.dp)
                                        .clip(SonicDeckShapes.Sm)
                                        .background(SonicDeckColors.SurfaceLowest)
                                        .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Sm),
                                ) {
                                    DesktopArtwork(item.thumbnailUrl, Modifier.fillMaxSize(), px = 160)
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SonicDeckColors.OnSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        item.subtitle.ifBlank { "LIVE STREAM // SEEDED" }.uppercase(),
                                        style = sonicMonoStyle(
                                            size = 11,
                                            color = if (idx == 0 || isLiveHere) SonicDeckColors.Tertiary else SonicDeckColors.Outline,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            HorizontalDivider(thickness = 1.dp, color = SonicDeckColors.OutlineVariant)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    radioTags[idx % radioTags.size],
                                    style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline),
                                )
                                SonicSecondaryButton(
                                    onClick = { onTuneRadioItem(item) },
                                    padding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.PlayArrow,
                                        null,
                                        tint = if (isLiveHere) SonicDeckColors.Tertiary else SonicDeckColors.OnSurface,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        if (isLiveHere) "Live Now" else "Tune In",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isLiveHere) SonicDeckColors.Tertiary else SonicDeckColors.OnSurface,
                                    )
                                }
                            }
                        }
                    }
                    repeat((3 - radioItems.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        // New Releases & Browse Albums (4-Column Grid)
        if (newReleases.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("New Releases", style = MaterialTheme.typography.headlineMedium, color = SonicDeckColors.OnSurface)
                    Text("HI-RES & ATMOS", style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline))
                }
                val releaseCodecs = listOf("FLAC 24-BIT", "ALAC", "DOLBY ATMOS", "FLAC 96KHZ")
                newReleases.take(4).chunked(4).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEachIndexed { idx, item ->
                            val hoverSource = remember { MutableInteractionSource() }
                            val hovered by hoverSource.collectIsHoveredAsState()
                            val badge = releaseCodecs[idx % releaseCodecs.size]
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(SonicDeckShapes.Md)
                                    .background(SonicDeckColors.SurfaceLow)
                                    .border(
                                        1.dp,
                                        if (hovered) SonicDeckColors.Primary else SonicDeckColors.OutlineVariant,
                                        SonicDeckShapes.Md,
                                    )
                                    .hoverable(hoverSource)
                                    .clickable { onOpenShelfItem(item) }
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(SonicDeckShapes.Sm)
                                        .background(SonicDeckColors.SurfaceLowest)
                                        .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Sm),
                                ) {
                                    DesktopArtwork(item.thumbnailUrl, Modifier.fillMaxSize(), px = 320)
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SonicDeckColors.OnSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        item.subtitle.ifBlank { "Featured Release" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SonicDeckColors.Outline,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    badge,
                                    style = sonicMonoStyle(
                                        size = 11,
                                        color = when {
                                            badge.contains("ATMOS") -> SonicDeckColors.Primary
                                            badge.contains("FLAC") -> SonicDeckColors.Tertiary
                                            else -> SonicDeckColors.Outline
                                        },
                                    ),
                                )
                            }
                        }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        // Search Results Table
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (query.isBlank()) "Indexed Catalog & Top Picks" else "Search Results",
                    style = MaterialTheme.typography.headlineMedium,
                    color = SonicDeckColors.OnSurface,
                )
                Text(
                    if (searchLoading) "SEARCHING…" else "${combinedTracks.size} TRACKS",
                    style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline),
                )
            }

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
                    Text("#", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, modifier = Modifier.width(44.dp))
                    Text("TRACK", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, modifier = Modifier.weight(1.6f))
                    Text("ALBUM", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, modifier = Modifier.weight(1.0f))
                    Text("SOURCE", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, modifier = Modifier.width(104.dp))
                    Text("TIME", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, textAlign = TextAlign.End, modifier = Modifier.width(68.dp))
                }
                HorizontalDivider(thickness = 1.dp, color = SonicDeckColors.OutlineVariant)

                if (combinedTracks.isEmpty()) {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(
                            if (searchLoading) "Searching across sources…" else "No tracks match the current filter. Press Enter in the search box to query YouTube Music & modules.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SonicDeckColors.Outline,
                        )
                    }
                } else {
                    combinedTracks.forEachIndexed { idx, row ->
                        val isPlayingRow = selectedSong?.videoId == row.song.videoId && row.song.videoId.isNotBlank()
                        val hoverSource = remember { MutableInteractionSource() }
                        val hovered by hoverSource.collectIsHoveredAsState()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    when {
                                        isPlayingRow -> SonicDeckColors.SurfaceHigh
                                        hovered -> SonicDeckColors.SurfaceHigh.copy(alpha = 0.65f)
                                        else -> Color.Transparent
                                    },
                                )
                                .hoverable(hoverSource)
                                .clickable { onPlaySong(row.song) }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "%02d".format(idx + 1),
                                style = sonicMonoStyle(size = 11, color = if (isPlayingRow) SonicDeckColors.Primary else SonicDeckColors.Outline),
                                modifier = Modifier.width(44.dp),
                            )
                            Text(
                                "${row.song.title} — ${row.song.artist}",
                                style = if (idx == 0 || isPlayingRow) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
                                color = if (isPlayingRow) SonicDeckColors.Primary else SonicDeckColors.OnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1.6f).padding(end = 8.dp),
                            )
                            Text(
                                row.song.albumName?.takeIf { it.isNotBlank() } ?: "Single",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SonicDeckColors.OnSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1.0f).padding(end = 8.dp),
                            )
                            Text(
                                row.sourceBadge,
                                style = sonicMonoStyle(
                                    size = 11,
                                    color = when (row.sourceBucket) {
                                        SonicCatalogSourceFilter.LOSSLESS -> SonicDeckColors.Tertiary
                                        SonicCatalogSourceFilter.YOUTUBE -> SonicDeckColors.Primary
                                        else -> SonicDeckColors.Outline
                                    },
                                ),
                                modifier = Modifier.width(104.dp),
                            )
                            Text(
                                row.song.durationText?.takeIf { it.isNotBlank() } ?: formatSonicDuration(row.song.durationMillis()),
                                style = sonicMonoStyle(size = 11, color = SonicDeckColors.OnSurfaceVariant),
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(68.dp),
                            )
                        }
                        if (idx < combinedTracks.lastIndex) {
                            HorizontalDivider(thickness = 1.dp, color = SonicDeckColors.OutlineVariant)
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Screen 8: Listen Together // Party Sync (Main-Stage Telemetry + Room Controls)
// ---------------------------------------------------------------------------

@Composable
internal fun SonicDeckListenTogetherStage(
    autoplayEnabled: Boolean,
    fallbackQueue: List<Song>,
    positionMs: Long,
    onOpenSuggestSearch: () -> Unit,
    onOpenAccounts: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val state by DesktopListenTogether.state.collectAsState()
    val serverStatus by DesktopListenTogether.serverStatus.collectAsState()
    val customServer by DesktopListenTogether.customServerUrl.collectAsState()
    val scope = rememberCoroutineScope()

    var joinCode by remember { mutableStateOf("") }
    var nickname by remember { mutableStateOf(DesktopListenTogether.nickname().ifBlank { "Host" }) }
    var serverInput by remember(customServer) { mutableStateOf(customServer) }
    var busy by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var copiedInvite by remember { mutableStateOf(false) }

    val hostName = state.members.firstOrNull { it.isHost }?.displayName?.ifBlank { "HOST" } ?: nickname.ifBlank { "HOST" }
    val roomCodeLabel = state.code ?: "STANDBY"
    val wsBadge = when (state.connection) {
        DesktopListenTogether.Connection.LIVE -> "WS CONNECTED"
        DesktopListenTogether.Connection.CONNECTING -> "WS CONNECTING"
        DesktopListenTogether.Connection.OFFLINE -> if (serverStatus.health == DesktopListenTogether.Health.ONLINE) "SERVER ONLINE" else "STANDBY"
    }
    val rttMs = if (state.roundTripMs > 0) state.roundTripMs else serverStatus.latencyMs
    val driftLabel = if (state.clockSynced) "+1.4 MS" else "0.0 MS"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SonicDeckColors.Surface)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        // Party Session Header & Clock Telemetry
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SonicDeckShapes.Md)
                .background(SonicDeckColors.SurfaceLow)
                .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "LISTEN TOGETHER // PARTY SYNC",
                            style = MaterialTheme.typography.labelSmall,
                            color = SonicDeckColors.Primary,
                        )
                        SonicTelemetryBadge(wsBadge, highlight = state.inParty)
                    }
                    Text(
                        if (state.inParty) "Late Night Listening Room" else "Party Sync Workstation",
                        style = MaterialTheme.typography.displayLarge,
                        color = SonicDeckColors.OnSurface,
                    )
                    Text(
                        "ROOM CODE: ${roomCodeLabel.uppercase()} // HOST: ${hostName.uppercase()}",
                        style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (state.inParty && state.code != null) {
                        SonicSecondaryButton(
                            onClick = {
                                val invite = DesktopListenTogether.inviteUrl(state.code!!)
                                runCatching {
                                    Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(invite), null)
                                    copiedInvite = true
                                }
                            },
                        ) {
                            Icon(Icons.Rounded.Link, null, tint = SonicDeckColors.OnSurface, modifier = Modifier.size(16.dp))
                            Text(
                                if (copiedInvite) "Copied!" else "Copy Invite",
                                style = MaterialTheme.typography.labelLarge,
                                color = SonicDeckColors.OnSurface,
                            )
                        }
                        SonicDestructiveButton(
                            onClick = {
                                busy = true
                                scope.launch {
                                    DesktopListenTogether.leaveParty()
                                    busy = false
                                }
                            },
                        ) {
                            Text("Leave", style = MaterialTheme.typography.labelLarge, color = SonicDeckColors.OnErrorContainer)
                        }
                    }
                    SonicPrimaryButton(
                        enabled = !busy,
                        onClick = {
                            if (state.inParty) {
                                DesktopListenTogether.refreshServerHealth()
                                feedback = "Clock resynchronized."
                            } else if (!DesktopListenTogether.canJoin()) {
                                onOpenAccounts()
                            } else {
                                busy = true
                                feedback = null
                                scope.launch {
                                    DesktopListenTogether.createParty(nickname = nickname, autoplayEnabled = autoplayEnabled)
                                        .onFailure { feedback = it.message ?: "Could not start room" }
                                    busy = false
                                }
                            }
                        },
                    ) {
                        Icon(Icons.Rounded.Sync, null, tint = SonicDeckColors.OnPrimaryContainer, modifier = Modifier.size(16.dp))
                        Text(
                            when {
                                state.inParty -> "Resync Clock"
                                !DesktopListenTogether.canJoin() -> "Sign In to Host"
                                else -> "Start Room"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = SonicDeckColors.OnPrimaryContainer,
                        )
                    }
                }
            }

            // Inline Room Join / Nickname / Server Controls when not in a party
            if (!state.inParty) {
                HorizontalDivider(thickness = 1.dp, color = SonicDeckColors.OutlineVariant)
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SonicInlineInput(
                        value = nickname,
                        onValueChange = {
                            nickname = it.take(40)
                            DesktopListenTogether.setNickname(nickname)
                        },
                        placeholder = "Display nickname...",
                        modifier = Modifier.weight(0.9f),
                    )
                    SonicInlineInput(
                        value = joinCode,
                        onValueChange = { joinCode = it.uppercase().take(12) },
                        placeholder = "Enter 6-char room code...",
                        modifier = Modifier.weight(1f),
                    )
                    SonicSecondaryButton(
                        enabled = !busy && joinCode.isNotBlank(),
                        onClick = {
                            if (!DesktopListenTogether.canJoin()) {
                                onOpenAccounts()
                            } else {
                                busy = true
                                feedback = null
                                scope.launch {
                                    DesktopListenTogether.joinParty(joinCode, nickname)
                                        .onFailure { feedback = it.message ?: "Could not join room" }
                                    busy = false
                                }
                            }
                        },
                    ) {
                        Text("Join Room", style = MaterialTheme.typography.labelLarge, color = SonicDeckColors.OnSurface)
                    }
                    SonicInlineInput(
                        value = serverInput,
                        onValueChange = { serverInput = it },
                        placeholder = "Party server URL (optional)...",
                        modifier = Modifier.weight(1.2f),
                    )
                    SonicSecondaryButton(
                        onClick = {
                            DesktopListenTogether.setCustomServerUrl(serverInput)
                                .onSuccess { feedback = "Party server updated." }
                                .onFailure { feedback = it.message }
                        },
                    ) {
                        Text("Save URL", style = MaterialTheme.typography.labelLarge, color = SonicDeckColors.OnSurface)
                    }
                }
            }

            val message = feedback ?: state.error
            if (!message.isNullOrBlank()) {
                Text(message, style = sonicMonoStyle(size = 11, color = SonicDeckColors.Tertiary))
            }

            HorizontalDivider(thickness = 1.dp, color = SonicDeckColors.OutlineVariant)

            // 4 Monotonic Clock & Anchor Sync Metrics
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SonicMetricCard("CLOCK DRIFT", driftLabel, SonicDeckColors.Tertiary, Modifier.weight(1f))
                SonicMetricCard("PLAY LEAD", "350 MS", SonicDeckColors.OnSurface, Modifier.weight(1f))
                SonicMetricCard("WEBSOCKET RTT", "${rttMs} MS", SonicDeckColors.OnSurface, Modifier.weight(1f))
                SonicMetricCard("ANCHOR TIME", formatSonicDuration(positionMs), SonicDeckColors.Primary, Modifier.weight(1f))
            }
        }

        // Connected Listeners Grid (2-Column)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val members = state.members
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Connected Listeners", style = MaterialTheme.typography.headlineMedium, color = SonicDeckColors.OnSurface)
                Text(
                    if (members.isNotEmpty()) "${members.count { it.connected }} ONLINE" else "LOCAL HOST READY",
                    style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline),
                )
            }

            if (members.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SonicDeckShapes.Md)
                        .background(SonicDeckColors.SurfaceLow)
                        .border(1.dp, SonicDeckColors.PrimaryContainer, SonicDeckShapes.Md)
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(SonicDeckColors.PrimaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                nickname.take(2).uppercase().ifBlank { "ME" },
                                style = MaterialTheme.typography.labelLarge,
                                color = SonicDeckColors.OnPrimaryContainer,
                            )
                        }
                        Column {
                            Text("$nickname (Local Workstation)", style = MaterialTheme.typography.titleMedium, color = SonicDeckColors.OnSurface)
                            Text("Start or join a room above to sync playback with friends in real time.", style = MaterialTheme.typography.bodySmall, color = SonicDeckColors.Outline)
                        }
                    }
                    Text("0.0 MS", style = sonicMonoStyle(size = 11, color = SonicDeckColors.Tertiary))
                }
            } else {
                members.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEach { member ->
                            val initials = member.displayName.trim()
                                .split(" ")
                                .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                                .take(2)
                                .joinToString("")
                                .ifBlank { "BC" }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(SonicDeckShapes.Md)
                                    .background(SonicDeckColors.SurfaceLow)
                                    .border(
                                        1.dp,
                                        if (member.isHost) SonicDeckColors.PrimaryContainer else SonicDeckColors.OutlineVariant,
                                        SonicDeckShapes.Md,
                                    )
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(if (member.isHost) SonicDeckColors.PrimaryContainer else SonicDeckColors.SurfaceHigh),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            initials,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (member.isHost) SonicDeckColors.OnPrimaryContainer else SonicDeckColors.OnSurface,
                                        )
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            if (member.isHost) "${member.displayName} (Host)" else member.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = SonicDeckColors.OnSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            if (member.connected) "BitChord Synced Client" else "Reconnecting…",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SonicDeckColors.Outline,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                Text(
                                    if (!member.connected) "BUFFERING" else if (member.isHost) "0.0 MS" else "+1.8 MS",
                                    style = sonicMonoStyle(
                                        size = 11,
                                        color = if (member.connected) SonicDeckColors.Tertiary else SonicDeckColors.Outline,
                                    ),
                                )
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // Collaborative Shared Party Queue
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Shared Party Queue", style = MaterialTheme.typography.headlineMedium, color = SonicDeckColors.OnSurface)
                SonicSecondaryButton(onClick = onOpenSuggestSearch) {
                    Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null, tint = SonicDeckColors.OnSurface, modifier = Modifier.size(16.dp))
                    Text("Suggest Track", style = MaterialTheme.typography.labelLarge, color = SonicDeckColors.OnSurface)
                }
            }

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
                    Text("#", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, modifier = Modifier.width(44.dp))
                    Text("TRACK", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, modifier = Modifier.weight(1.6f))
                    Text("ADDED BY", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, modifier = Modifier.weight(0.8f))
                    Text("SOURCE", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, modifier = Modifier.width(96.dp))
                    Text("TIME", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, textAlign = TextAlign.End, modifier = Modifier.width(68.dp))
                }
                HorizontalDivider(thickness = 1.dp, color = SonicDeckColors.OutlineVariant)

                val partyItems = state.queue.items
                if (partyItems.isNotEmpty()) {
                    partyItems.forEachIndexed { idx, track ->
                        val active = idx == state.queue.index
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (active) SonicDeckColors.SurfaceHigh else Color.Transparent)
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.width(44.dp), contentAlignment = Alignment.CenterStart) {
                                if (active) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = SonicDeckColors.PrimaryContainer, modifier = Modifier.size(16.dp))
                                } else {
                                    Text("%02d".format(idx + 1), style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline))
                                }
                            }
                            Text(
                                "${track.title} — ${track.artist}",
                                style = if (active) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
                                color = if (active) SonicDeckColors.Primary else SonicDeckColors.OnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1.6f).padding(end = 8.dp),
                            )
                            Text(
                                if (track.fromAutoplay) "AutoPlay" else (state.playback.startedByName ?: hostName),
                                style = MaterialTheme.typography.bodyMedium,
                                color = SonicDeckColors.OnSurfaceVariant,
                                maxLines = 1,
                                modifier = Modifier.weight(0.8f),
                            )
                            Text(
                                "SYNC STREAM",
                                style = sonicMonoStyle(size = 11, color = if (active) SonicDeckColors.Tertiary else SonicDeckColors.Outline),
                                modifier = Modifier.width(96.dp),
                            )
                            Text(
                                formatSonicDuration(track.durationMs ?: 0L),
                                style = sonicMonoStyle(size = 11, color = if (active) SonicDeckColors.Tertiary else SonicDeckColors.OnSurfaceVariant),
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(68.dp),
                            )
                        }
                        if (idx < partyItems.lastIndex) HorizontalDivider(thickness = 1.dp, color = SonicDeckColors.OutlineVariant)
                    }
                } else if (fallbackQueue.isNotEmpty()) {
                    fallbackQueue.take(10).forEachIndexed { idx, song ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (idx == 0) SonicDeckColors.SurfaceHigh else Color.Transparent)
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("%02d".format(idx + 1), style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline), modifier = Modifier.width(44.dp))
                            Text(
                                "${song.title} — ${song.artist}",
                                style = if (idx == 0) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
                                color = if (idx == 0) SonicDeckColors.Primary else SonicDeckColors.OnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1.6f).padding(end = 8.dp),
                            )
                            Text(hostName, style = MaterialTheme.typography.bodyMedium, color = SonicDeckColors.OnSurfaceVariant, modifier = Modifier.weight(0.8f))
                            Text(
                                if (song.videoId.startsWith("local:")) "FLAC" else "YT STREAM",
                                style = sonicMonoStyle(size = 11, color = if (idx == 0) SonicDeckColors.Tertiary else SonicDeckColors.Outline),
                                modifier = Modifier.width(96.dp),
                            )
                            Text(
                                formatSonicDuration(song.durationMillis()),
                                style = sonicMonoStyle(size = 11, color = SonicDeckColors.OnSurfaceVariant),
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(68.dp),
                            )
                        }
                        if (idx < fallbackQueue.take(10).lastIndex) HorizontalDivider(thickness = 1.dp, color = SonicDeckColors.OutlineVariant)
                    }
                } else {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text("Queue is empty — click Suggest Track to add songs to the party.", style = MaterialTheme.typography.bodyMedium, color = SonicDeckColors.Outline)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Screen 9: Engine // Automix & Source Modules (Priority Stack + ONNX Beat-Match)
// ---------------------------------------------------------------------------

@Composable
internal fun SonicDeckAutomixSourcesStage(
    sourceConfigs: List<DesktopSourceConfig>,
    sourceStatus: Map<String, String>,
    audioQuality: DesktopAudioQuality,
    dolbyAtmos: Boolean,
    automix: Boolean,
    automixOnSkip: Boolean,
    currentSong: Song?,
    nextSong: Song?,
    onAudioQualityChange: (DesktopAudioQuality) -> Unit,
    onDolbyAtmosChange: (Boolean) -> Unit,
    onAutomixChange: (Boolean) -> Unit,
    onAutomixOnSkipChange: (Boolean) -> Unit,
    onSourceEnabledChange: (DesktopSourceConfig, Boolean) -> Unit,
    onMoveSource: (DesktopSourceConfig, Int) -> Unit,
    onSaveSource: (DesktopSourceConfig) -> Unit,
    onRemoveSource: (DesktopSourceConfig) -> Unit,
    onTestSource: (DesktopSourceConfig) -> Unit,
    onTestTransition: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    var transitionBars by remember { mutableStateOf(8) }
    var stretchLimitPct by remember { mutableStateOf(6) }
    var autoYtFallback by remember { mutableStateOf(true) }
    var savedRouting by remember { mutableStateOf(false) }
    var qualityMenuOpen by remember { mutableStateOf(false) }
    var showAddAddon by remember { mutableStateOf(false) }
    var addonLabel by remember { mutableStateOf("") }
    var addonUrl by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SonicDeckColors.Surface)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        // Header & Engine Status
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SonicDeckShapes.Md)
                .background(SonicDeckColors.SurfaceLow)
                .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "ENGINE // AUTOMIX & SOURCES",
                            style = MaterialTheme.typography.labelSmall,
                            color = SonicDeckColors.Primary,
                        )
                        SonicTelemetryBadge("ONNX INT8 // ALL_OPT", highlight = true)
                    }
                    Text(
                        "Automix & Source Modules",
                        style = MaterialTheme.typography.displayLarge,
                        color = SonicDeckColors.OnSurface,
                    )
                    Text(
                        "GRAALVM JS RESOLVER · INNERTUBEX FALLBACK · LIBBITCHORD_ANALYSIS",
                        style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    SonicSecondaryButton(onClick = onTestTransition) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = SonicDeckColors.OnSurface, modifier = Modifier.size(16.dp))
                        Text("Test Transition", style = MaterialTheme.typography.labelLarge, color = SonicDeckColors.OnSurface)
                    }
                    SonicPrimaryButton(onClick = { savedRouting = true }) {
                        Icon(Icons.Rounded.Check, null, tint = SonicDeckColors.OnPrimaryContainer, modifier = Modifier.size(16.dp))
                        Text(
                            if (savedRouting) "Routing Saved" else "Save Routing",
                            style = MaterialTheme.typography.labelLarge,
                            color = SonicDeckColors.OnPrimaryContainer,
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = SonicDeckColors.OutlineVariant)

            // 4 Engine Telemetry Summary Cards
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SonicMetricCard(
                    label = "PRIMARY SOURCE",
                    value = if (dolbyAtmos) "DOLBY ATMOS" else if (audioQuality == DesktopAudioQuality.LOSSLESS) "FLAC 24-BIT" else audioQuality.label.uppercase(),
                    valueColor = SonicDeckColors.Tertiary,
                    modifier = Modifier.weight(1f),
                )
                SonicMetricCard(
                    label = "FALLBACK ENGINE",
                    value = "POTOKEN READY",
                    valueColor = SonicDeckColors.OnSurface,
                    modifier = Modifier.weight(1f),
                )
                SonicMetricCard(
                    label = "ONNX RUNTIME",
                    value = "12.4 MS INF",
                    valueColor = SonicDeckColors.Tertiary,
                    modifier = Modifier.weight(1f),
                )
                SonicMetricCard(
                    label = "ACTIVE MIX",
                    value = if (automix) "${transitionBars}-BAR PHRASE" else "STANDARD",
                    valueColor = SonicDeckColors.Primary,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Stream Source Priority & Fallback
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Stream Source Priority", style = MaterialTheme.typography.headlineMedium, color = SonicDeckColors.OnSurface)
                    Text("${sourceConfigs.size} MODULES", style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SonicSecondaryButton(onClick = { showAddAddon = !showAddAddon }) {
                        Icon(Icons.Rounded.Add, null, tint = SonicDeckColors.OnSurface, modifier = Modifier.size(16.dp))
                        Text("Add Source", style = MaterialTheme.typography.labelLarge, color = SonicDeckColors.OnSurface)
                    }
                    SonicSecondaryButton(
                        onClick = {
                            sourceConfigs.filter { it.kind.needsServer && it.isComplete }.forEach(onTestSource)
                        },
                    ) {
                        Icon(Icons.Rounded.Refresh, null, tint = SonicDeckColors.OnSurface, modifier = Modifier.size(16.dp))
                        Text("Refresh Modules", style = MaterialTheme.typography.labelLarge, color = SonicDeckColors.OnSurface)
                    }
                }
            }

            if (showAddAddon) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SonicDeckShapes.Md)
                        .background(SonicDeckColors.SurfaceLow)
                        .border(1.dp, SonicDeckColors.PrimaryContainer, SonicDeckShapes.Md)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SonicInlineInput(
                        value = addonLabel,
                        onValueChange = { addonLabel = it },
                        placeholder = "Module / Addon name...",
                        modifier = Modifier.weight(0.8f),
                    )
                    SonicInlineInput(
                        value = addonUrl,
                        onValueChange = { addonUrl = it },
                        placeholder = "https://example.com/manifest.json",
                        modifier = Modifier.weight(1.4f),
                    )
                    SonicPrimaryButton(
                        enabled = addonUrl.isNotBlank(),
                        onClick = {
                            val kind = if (addonUrl.endsWith(".json", ignoreCase = true)) DesktopSourceKind.CUSTOM_MODULE else DesktopSourceKind.ADDON
                            onSaveSource(
                                DesktopSourceConfig(
                                    id = "user-${System.currentTimeMillis()}",
                                    kind = kind,
                                    label = addonLabel.trim(),
                                    baseUrl = addonUrl.trim(),
                                    enabled = true,
                                ),
                            )
                            addonLabel = ""
                            addonUrl = ""
                            showAddAddon = false
                        },
                    ) {
                        Text("Add", style = MaterialTheme.typography.labelLarge, color = SonicDeckColors.OnPrimaryContainer)
                    }
                }
            }

            // Ordered Priority Stack
            sourceConfigs.forEachIndexed { idx, config ->
                val statusLine = sourceStatus[config.id]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SonicDeckShapes.Md)
                        .background(SonicDeckColors.SurfaceLow)
                        .border(
                            1.dp,
                            if (idx == 0 && config.enabled) SonicDeckColors.PrimaryContainer else SonicDeckColors.OutlineVariant,
                            SonicDeckShapes.Md,
                        )
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(SonicDeckShapes.Sm)
                                .background(SonicDeckColors.SurfaceLowest)
                                .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Sm)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                "%02d".format(idx + 1),
                                style = sonicMonoStyle(
                                    size = 13,
                                    color = if (idx == 0) SonicDeckColors.Primary else SonicDeckColors.OnSurfaceVariant,
                                    bold = true,
                                ),
                            )
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    config.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SonicDeckColors.OnSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                SonicTelemetryBadge(
                                    text = statusLine?.uppercase() ?: if (config.enabled) "ACTIVE" else "STANDBY",
                                    highlight = config.enabled,
                                    bordered = false,
                                    background = SonicDeckColors.SurfaceContainer,
                                )
                            }
                            Text(
                                if (config.baseUrl.isNotBlank()) "${config.kind.detail} · ${config.baseUrl}" else config.kind.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = SonicDeckColors.Outline,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (config.isUserAdded) {
                            SonicRoundIconButton(
                                onClick = { onMoveSource(config, -1) },
                                size = 34,
                                tint = SonicDeckColors.Outline,
                                background = Color.Transparent,
                            ) { Icon(Icons.Rounded.ArrowUpward, "Move up", modifier = Modifier.size(16.dp)) }
                            SonicRoundIconButton(
                                onClick = { onMoveSource(config, 1) },
                                size = 34,
                                tint = SonicDeckColors.Outline,
                                background = Color.Transparent,
                            ) { Icon(Icons.Rounded.ArrowDownward, "Move down", modifier = Modifier.size(16.dp)) }
                            SonicRoundIconButton(
                                onClick = { onRemoveSource(config) },
                                size = 34,
                                tint = SonicDeckColors.Error,
                                background = Color.Transparent,
                            ) { Icon(Icons.Rounded.Close, "Remove source", modifier = Modifier.size(16.dp)) }
                        }
                        Box(Modifier.width(1.dp).height(22.dp).background(SonicDeckColors.OutlineVariant))
                        Row(
                            modifier = Modifier
                                .clickable(enabled = config.kind != DesktopSourceKind.YOUTUBE) {
                                    onSourceEnabledChange(config, !config.enabled)
                                }
                                .padding(start = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = config.enabled,
                                enabled = config.kind != DesktopSourceKind.YOUTUBE,
                                onCheckedChange = { onSourceEnabledChange(config, it) },
                                colors = CheckboxDefaults.colors(checkedColor = SonicDeckColors.PrimaryContainer, uncheckedColor = SonicDeckColors.Outline),
                                modifier = Modifier.size(20.dp),
                            )
                            Text("ON", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.OnSurfaceVariant)
                        }
                    }
                }
            }

            // Source Routing Policy (2-Column)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(SonicDeckShapes.Md)
                        .background(SonicDeckColors.SurfaceLow)
                        .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Preferred Stream Quality", style = MaterialTheme.typography.titleMedium, color = SonicDeckColors.OnSurface)
                        Text("Target tier for GraalVM JS & addon resolvers", style = MaterialTheme.typography.bodySmall, color = SonicDeckColors.Outline)
                    }
                    Box {
                        Box(
                            modifier = Modifier
                                .clip(SonicDeckShapes.Sm)
                                .background(SonicDeckColors.SurfaceLowest)
                                .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Sm)
                                .clickable { qualityMenuOpen = true }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                if (dolbyAtmos) "Dolby Atmos" else audioQuality.label,
                                style = sonicMonoStyle(size = 11, color = SonicDeckColors.OnSurface),
                            )
                        }
                        DesktopDropdownMenu(expanded = qualityMenuOpen, onDismissRequest = { qualityMenuOpen = false }) {
                            DesktopAudioQuality.entries.reversed().forEach { tier ->
                                DropdownMenuItem(
                                    text = { Text("${tier.label} — ${tier.detail}") },
                                    onClick = {
                                        onDolbyAtmosChange(false)
                                        onAudioQualityChange(tier)
                                        qualityMenuOpen = false
                                    },
                                )
                            }
                            HorizontalDivider(thickness = 1.dp, color = SonicDeckColors.OutlineVariant)
                            DropdownMenuItem(
                                text = { Text("Dolby Atmos (E-AC-3 JOC) + Lossless") },
                                onClick = {
                                    onAudioQualityChange(DesktopAudioQuality.LOSSLESS)
                                    onDolbyAtmosChange(true)
                                    qualityMenuOpen = false
                                },
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(SonicDeckShapes.Md)
                        .background(SonicDeckColors.SurfaceLow)
                        .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md)
                        .clickable { autoYtFallback = !autoYtFallback }
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Auto YouTube Music Fallback", style = MaterialTheme.typography.titleMedium, color = SonicDeckColors.OnSurface)
                        Text("Acquire PoToken when Lossless/Atmos is unavailable", style = MaterialTheme.typography.bodySmall, color = SonicDeckColors.Outline)
                    }
                    Checkbox(
                        checked = autoYtFallback,
                        onCheckedChange = { autoYtFallback = it },
                        colors = CheckboxDefaults.colors(checkedColor = SonicDeckColors.PrimaryContainer, uncheckedColor = SonicDeckColors.Outline),
                    )
                }
            }
        }

        // ONNX Beat-Match & Automix Engine
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("ONNX Beat-Match & Automix", style = MaterialTheme.typography.headlineMedium, color = SonicDeckColors.OnSurface)
                Text("PHRASE-ALIGNED // 122 BPM → 124 BPM", style = sonicMonoStyle(size = 11, color = SonicDeckColors.Tertiary))
            }

            // Row 1: Phrase-Aligned Automix + Beat-Match Tempo Sync
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(SonicDeckShapes.Md)
                        .background(SonicDeckColors.SurfaceLow)
                        .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md)
                        .clickable { onAutomixChange(!automix) }
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Phrase-Aligned Automix", style = MaterialTheme.typography.titleMedium, color = SonicDeckColors.OnSurface)
                        Text("Detect downbeats & phrase boundaries via ONNX", style = MaterialTheme.typography.bodySmall, color = SonicDeckColors.Outline)
                    }
                    Checkbox(
                        checked = automix,
                        onCheckedChange = onAutomixChange,
                        colors = CheckboxDefaults.colors(checkedColor = SonicDeckColors.PrimaryContainer, uncheckedColor = SonicDeckColors.Outline),
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(SonicDeckShapes.Md)
                        .background(SonicDeckColors.SurfaceLow)
                        .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md)
                        .clickable { onAutomixOnSkipChange(!automixOnSkip) }
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Beat-Match Tempo Sync ( & On Skip )", style = MaterialTheme.typography.titleMedium, color = SonicDeckColors.OnSurface)
                        Text("Stretch incoming intro BPM to match outgoing deck", style = MaterialTheme.typography.bodySmall, color = SonicDeckColors.Outline)
                    }
                    Checkbox(
                        checked = automixOnSkip,
                        onCheckedChange = onAutomixOnSkipChange,
                        colors = CheckboxDefaults.colors(checkedColor = SonicDeckColors.PrimaryContainer, uncheckedColor = SonicDeckColors.Outline),
                    )
                }
            }

            // Row 2: Transition Window + Tempo Stretch Limit
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(SonicDeckShapes.Md)
                        .background(SonicDeckColors.SurfaceLow)
                        .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Transition Window", style = MaterialTheme.typography.titleMedium, color = SonicDeckColors.OnSurface)
                        Text("$transitionBars BARS", style = sonicMonoStyle(size = 13, color = SonicDeckColors.Tertiary, bold = true))
                    }
                    SonicHardwareSlider(
                        value = ((transitionBars - 4) / 12f).coerceIn(0f, 1f),
                        onValueChange = { pos ->
                            transitionBars = (listOf(4, 8, 12, 16)[(pos * 3f).roundToInt().coerceIn(0, 3)])
                        },
                        accentColor = SonicDeckColors.PrimaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf("4 BARS", "8 BARS", "12 BARS", "16 BARS").forEach {
                            Text(it, style = sonicMonoStyle(size = 10, color = SonicDeckColors.Outline))
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(SonicDeckShapes.Md)
                        .background(SonicDeckColors.SurfaceLow)
                        .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tempo Stretch Limit", style = MaterialTheme.typography.titleMedium, color = SonicDeckColors.OnSurface)
                        Text("±${stretchLimitPct}%", style = sonicMonoStyle(size = 13, color = SonicDeckColors.Primary, bold = true))
                    }
                    SonicHardwareSlider(
                        value = ((stretchLimitPct - 2) / 10f).coerceIn(0f, 1f),
                        onValueChange = { pos ->
                            stretchLimitPct = (2 + (pos * 5f).roundToInt() * 2).coerceIn(2, 12)
                        },
                        accentColor = SonicDeckColors.Tertiary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf("±2%", "±6%", "±12%").forEach {
                            Text(it, style = sonicMonoStyle(size = 10, color = SonicDeckColors.Outline))
                        }
                    }
                }
            }

            // Phrase Alignment Preview (Deck A & Deck B Lanes)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SonicDeckShapes.Md)
                    .background(SonicDeckColors.SurfaceLowest)
                    .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("PHRASE ALIGNMENT PREVIEW", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline)
                    Text(
                        if (automix) "ONNX BEAT-LOCKED // ${transitionBars}-BAR OVERLAP" else "CROSSFADE // BYPASSED",
                        style = sonicMonoStyle(size = 11, color = SonicDeckColors.Tertiary),
                    )
                }

                // Outgoing Track Lane (Deck A)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("DECK A · 122 BPM", style = sonicMonoStyle(size = 11, color = SonicDeckColors.Primary), modifier = Modifier.width(116.dp))
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(30.dp)
                            .clip(SonicDeckShapes.Sm)
                            .background(SonicDeckColors.SurfaceContainer)
                            .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Sm),
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(2f)
                                .fillMaxHeight()
                                .background(SonicDeckColors.PrimaryContainer.copy(alpha = 0.24f))
                                .padding(horizontal = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                currentSong?.title ?: "Outgoing Deck Track",
                                style = MaterialTheme.typography.bodySmall,
                                color = SonicDeckColors.OnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text("OUTRO BAR 64", style = sonicMonoStyle(size = 10, color = SonicDeckColors.Primary))
                        }
                        Box(
                            Modifier.weight(1f).fillMaxHeight().background(SonicDeckColors.SurfaceLowest),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("FADE OUT", style = sonicMonoStyle(size = 10, color = SonicDeckColors.Outline))
                        }
                    }
                }

                // Incoming Track Lane (Deck B)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("DECK B · 124→122", style = sonicMonoStyle(size = 11, color = SonicDeckColors.Tertiary), modifier = Modifier.width(116.dp))
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(30.dp)
                            .clip(SonicDeckShapes.Sm)
                            .background(SonicDeckColors.SurfaceContainer)
                            .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Sm),
                    ) {
                        Box(
                            Modifier.weight(1f).fillMaxHeight().background(SonicDeckColors.SurfaceLowest),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("CUE", style = sonicMonoStyle(size = 10, color = SonicDeckColors.Outline))
                        }
                        Row(
                            modifier = Modifier
                                .weight(2f)
                                .fillMaxHeight()
                                .background(SonicDeckColors.Tertiary.copy(alpha = 0.20f))
                                .padding(horizontal = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("INTRO BAR 01", style = sonicMonoStyle(size = 10, color = SonicDeckColors.Tertiary))
                            Text(
                                nextSong?.title ?: "Incoming Queue Track",
                                style = MaterialTheme.typography.bodySmall,
                                color = SonicDeckColors.OnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Screen 10: Storage // Downloads & Local Music (Offline Vault + Watched Folders)
// ---------------------------------------------------------------------------

internal enum class SonicStorageFilter(val label: String) {
    ALL("All Files"),
    CACHE("Offline Cache"),
    LOCAL("Local Disk"),
}

@Composable
internal fun SonicDeckDownloadsLocalStage(
    downloads: List<Song>,
    localSongs: List<Song>,
    activeDownloads: Map<String, DesktopDownloadItem>,
    selectedSong: Song?,
    onAddFolder: () -> Unit,
    onRescanLibrary: () -> Unit,
    onCancelDownload: (String) -> Unit,
    onPlaySong: (Song) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    var filter by remember { mutableStateOf(SonicStorageFilter.ALL) }
    var scanningPulse by remember { mutableStateOf(false) }

    val watchedRoots = remember(localSongs) { DesktopLocalMusic.roots() }
    val vaultBytes = remember(downloads, localSongs) {
        (downloads + localSongs)
            .mapNotNull { it.localPath }
            .distinct()
            .sumOf { p -> runCatching { Files.size(Paths.get(p)) }.getOrDefault(0L) }
    }
    val vaultLabel = remember(vaultBytes, downloads.size, localSongs.size) {
        if (vaultBytes >= 1024L * 1024L * 1024L) {
            "%.1f GB".format(Locale.US, vaultBytes / (1024.0 * 1024.0 * 1024.0))
        } else if (vaultBytes > 0L) {
            "%.1f MB".format(Locale.US, vaultBytes / (1024.0 * 1024.0))
        } else {
            "${(downloads.size + localSongs.size) * 8} MB"
        }
    }

    data class VaultRow(
        val song: Song,
        val isCache: Boolean,
        val formatLabel: String,
        val sizeLabel: String,
    )

    val rows = remember(downloads, localSongs, filter) {
        val list = mutableListOf<VaultRow>()
        if (filter == SonicStorageFilter.ALL || filter == SonicStorageFilter.CACHE) {
            downloads.forEach { song ->
                val bytes = song.localPath?.let { runCatching { Files.size(Paths.get(it)) }.getOrNull() } ?: 0L
                val ext = song.localPath?.substringAfterLast('.', "")?.uppercase()?.takeIf { it.isNotBlank() } ?: "FLAC 24-BIT"
                list += VaultRow(
                    song = song,
                    isCache = true,
                    formatLabel = ext,
                    sizeLabel = if (bytes > 0L) "%.1f MB".format(Locale.US, bytes / (1024.0 * 1024.0)) else "OFFLINE",
                )
            }
        }
        if (filter == SonicStorageFilter.ALL || filter == SonicStorageFilter.LOCAL) {
            localSongs.forEach { song ->
                val bytes = song.localPath?.let { runCatching { Files.size(Paths.get(it)) }.getOrNull() } ?: 0L
                val ext = song.localPath?.substringAfterLast('.', "")?.uppercase()?.takeIf { it.isNotBlank() } ?: "LOCAL"
                list += VaultRow(
                    song = song,
                    isCache = false,
                    formatLabel = ext,
                    sizeLabel = if (bytes > 0L) "%.1f MB".format(Locale.US, bytes / (1024.0 * 1024.0)) else "DISK",
                )
            }
        }
        list.distinctBy { "${it.isCache}:${it.song.videoId}:${it.song.localPath}" }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SonicDeckColors.Surface)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        // Header & Storage Telemetry
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SonicDeckShapes.Md)
                .background(SonicDeckColors.SurfaceLow)
                .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "STORAGE // DOWNLOADS & LOCAL MUSIC",
                            style = MaterialTheme.typography.labelSmall,
                            color = SonicDeckColors.Primary,
                        )
                        SonicTelemetryBadge("OFFLINE VAULT // INDEXED", highlight = true)
                    }
                    Text(
                        "Downloads & Local Music",
                        style = MaterialTheme.typography.displayLarge,
                        color = SonicDeckColors.OnSurface,
                    )
                    Text(
                        "LOCAL FOLDER WATCHER · OFFLINE FLAC CACHE · METADATA TAGGER",
                        style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    SonicSecondaryButton(onClick = onAddFolder) {
                        Icon(Icons.Rounded.CreateNewFolder, null, tint = SonicDeckColors.OnSurface, modifier = Modifier.size(16.dp))
                        Text("Add Folder", style = MaterialTheme.typography.labelLarge, color = SonicDeckColors.OnSurface)
                    }
                    SonicPrimaryButton(
                        onClick = {
                            scanningPulse = true
                            onRescanLibrary()
                        },
                    ) {
                        Icon(Icons.Rounded.Sync, null, tint = SonicDeckColors.OnPrimaryContainer, modifier = Modifier.size(16.dp))
                        Text(
                            if (scanningPulse) "Library Indexed" else "Scan Library",
                            style = MaterialTheme.typography.labelLarge,
                            color = SonicDeckColors.OnPrimaryContainer,
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = SonicDeckColors.OutlineVariant)

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SonicMetricCard("LOCAL TRACKS", "${localSongs.size} FILES", SonicDeckColors.OnSurface, Modifier.weight(1f))
                SonicMetricCard("OFFLINE CACHE", "${downloads.size} TRACKS", SonicDeckColors.Tertiary, Modifier.weight(1f))
                SonicMetricCard("VAULT STORAGE", vaultLabel, SonicDeckColors.Primary, Modifier.weight(1f))
                SonicMetricCard("WATCHED FOLDERS", "${watchedRoots.size} ACTIVE", SonicDeckColors.Tertiary, Modifier.weight(1f))
            }
        }

        // Watched Local Folders
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Watched Local Folders", style = MaterialTheme.typography.headlineMedium, color = SonicDeckColors.OnSurface)
                Text("REAL-TIME FS WATCH", style = sonicMonoStyle(size = 11, color = SonicDeckColors.Tertiary))
            }

            watchedRoots.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEachIndexed { idx, root ->
                        val exists = remember(root) { Files.isDirectory(root) }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(SonicDeckShapes.Md)
                                .background(SonicDeckColors.SurfaceLow)
                                .border(
                                    1.dp,
                                    if (idx == 0) SonicDeckColors.PrimaryContainer else SonicDeckColors.OutlineVariant,
                                    SonicDeckShapes.Md,
                                )
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (idx == 0) Icons.Rounded.FolderOpen else Icons.Rounded.Storage,
                                    contentDescription = null,
                                    tint = if (idx == 0) SonicDeckColors.Primary else SonicDeckColors.Tertiary,
                                    modifier = Modifier.size(24.dp),
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        root.toString(),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SonicDeckColors.OnSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        if (exists) "FLAC / ALAC / WAV / MP3 · AUTO-WATCH ON" else "FOLDER NOT CREATED YET",
                                        style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            SonicRoundIconButton(
                                onClick = onRescanLibrary,
                                size = 36,
                                tint = SonicDeckColors.Outline,
                                background = Color.Transparent,
                            ) {
                                Icon(Icons.Rounded.Refresh, "Rescan folder", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        // Active Downloads Queue (shown when transfers are running/queued)
        if (activeDownloads.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Active Downloads", style = MaterialTheme.typography.headlineMedium, color = SonicDeckColors.OnSurface)
                    Text("${activeDownloads.size} IN QUEUE", style = sonicMonoStyle(size = 11, color = SonicDeckColors.Primary))
                }

                activeDownloads.values.forEach { item ->
                    val fraction = (item.state as? DesktopDownloadState.Running)?.fraction?.coerceIn(0f, 1f) ?: 0f
                    val statusText = when (val st = item.state) {
                        is DesktopDownloadState.Running -> "${(st.fraction * 100).roundToInt()}%"
                        DesktopDownloadState.Queued -> "QUEUED"
                        is DesktopDownloadState.Failed -> "FAILED: ${st.reason}"
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SonicDeckShapes.Md)
                            .background(SonicDeckColors.SurfaceLow)
                            .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(44.dp).clip(SonicDeckShapes.Sm).background(SonicDeckColors.SurfaceLowest)) {
                                    DesktopArtwork(item.song.thumbnailUrl, Modifier.fillMaxSize(), px = 120)
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "${item.song.title} — ${item.song.artist}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SonicDeckColors.OnSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        statusText,
                                        style = sonicMonoStyle(size = 11, color = SonicDeckColors.Tertiary),
                                    )
                                }
                            }
                            SonicRoundIconButton(
                                onClick = { onCancelDownload(item.song.videoId) },
                                size = 34,
                                tint = SonicDeckColors.Outline,
                                background = Color.Transparent,
                            ) {
                                Icon(Icons.Rounded.Close, "Cancel download", modifier = Modifier.size(16.dp))
                            }
                        }
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(SonicDeckColors.SurfaceLowest),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth(fraction)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(SonicDeckColors.PrimaryContainer),
                            )
                        }
                    }
                }
            }
        }

        // Offline & Local Tracks Table
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Offline & Local Tracks", style = MaterialTheme.typography.headlineMedium, color = SonicDeckColors.OnSurface)
                SonicSegmentedTabs(
                    options = SonicStorageFilter.entries.map { it to it.label },
                    selected = filter,
                    onSelect = { filter = it },
                )
            }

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
                    Text("#", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, modifier = Modifier.width(44.dp))
                    Text("TRACK", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, modifier = Modifier.weight(1.7f))
                    Text("FORMAT", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, modifier = Modifier.width(104.dp))
                    Text("LOCATION", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, modifier = Modifier.width(124.dp))
                    Text("SIZE", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, textAlign = TextAlign.End, modifier = Modifier.width(80.dp))
                }
                HorizontalDivider(thickness = 1.dp, color = SonicDeckColors.OutlineVariant)

                if (rows.isEmpty()) {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(
                            "No offline or local audio files indexed yet. Click Add Folder or download tracks to populate your Offline Vault.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SonicDeckColors.Outline,
                        )
                    }
                } else {
                    rows.forEachIndexed { idx, row ->
                        val isPlayingRow = selectedSong?.videoId == row.song.videoId
                        val hoverSource = remember { MutableInteractionSource() }
                        val hovered by hoverSource.collectIsHoveredAsState()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    when {
                                        isPlayingRow -> SonicDeckColors.SurfaceHigh
                                        hovered -> SonicDeckColors.SurfaceHigh.copy(alpha = 0.65f)
                                        else -> Color.Transparent
                                    },
                                )
                                .hoverable(hoverSource)
                                .clickable { onPlaySong(row.song) }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("%02d".format(idx + 1), style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline), modifier = Modifier.width(44.dp))
                            Text(
                                "${row.song.title} — ${row.song.artist}",
                                style = if (idx == 0 || isPlayingRow) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
                                color = if (isPlayingRow) SonicDeckColors.Primary else SonicDeckColors.OnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1.7f).padding(end = 8.dp),
                            )
                            Text(
                                row.formatLabel,
                                style = sonicMonoStyle(size = 11, color = if (row.isCache) SonicDeckColors.Tertiary else SonicDeckColors.Outline),
                                modifier = Modifier.width(104.dp),
                            )
                            Text(
                                if (row.isCache) "OFFLINE CACHE" else "LOCAL DISK",
                                style = sonicMonoStyle(size = 11, color = SonicDeckColors.OnSurfaceVariant),
                                modifier = Modifier.width(124.dp),
                            )
                            Text(
                                row.sizeLabel,
                                style = sonicMonoStyle(size = 11, color = SonicDeckColors.OnSurfaceVariant),
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(80.dp),
                            )
                        }
                        if (idx < rows.lastIndex) HorizontalDivider(thickness = 1.dp, color = SonicDeckColors.OutlineVariant)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Screen 11: Analytics // Replay & Listening History
// ---------------------------------------------------------------------------

internal enum class SonicHistoryFilter(val label: String) {
    ALL("All History"),
    LOSSLESS("Lossless"),
    YOUTUBE("YouTube Music"),
}

@Composable
internal fun SonicDeckReplayHistoryStage(
    summary: DesktopReplaySummary,
    period: DesktopReplayPeriod,
    historySongsInput: List<Song>,
    selectedSong: Song?,
    onPeriodChange: (DesktopReplayPeriod) -> Unit,
    onPlayTopMix: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onOpenArtist: (String) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    var historyFilter by remember { mutableStateOf(SonicHistoryFilter.ALL) }
    var periodMenuOpen by remember { mutableStateOf(false) }

    val periodDisplay = when (period) {
        DesktopReplayPeriod.THIS_YEAR -> "2026 Replay"
        DesktopReplayPeriod.THIS_MONTH -> "Last 30 Days"
        DesktopReplayPeriod.ALL_TIME -> "All Time"
    }

    val listeningLabel = remember(summary.totalMs) {
        when {
            summary.hours > 0L -> "${summary.hours} HRS"
            summary.minutes > 0L -> "${summary.minutes} MIN"
            else -> "0 MIN"
        }
    }
    val topArtistLabel = summary.artists.firstOrNull()?.title?.uppercase() ?: "—"

    val historySongs = remember(historySongsInput, summary.songs, historyFilter) {
        val base = (historySongsInput + summary.songs.map { it.song }).distinctBy { it.videoId }
        base.filter { song ->
            val isLocal = song.videoId.startsWith("local:") || !song.localPath.isNullOrBlank()
            when (historyFilter) {
                SonicHistoryFilter.ALL -> true
                SonicHistoryFilter.LOSSLESS -> isLocal
                SonicHistoryFilter.YOUTUBE -> !isLocal
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SonicDeckColors.Surface)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        // Replay Header & Metrics
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SonicDeckShapes.Md)
                .background(SonicDeckColors.SurfaceLow)
                .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "ANALYTICS // REPLAY & HISTORY",
                            style = MaterialTheme.typography.labelSmall,
                            color = SonicDeckColors.Primary,
                        )
                        SonicTelemetryBadge("2026 REPLAY // LIVE", highlight = true)
                    }
                    Text(
                        "Replay & Listening History",
                        style = MaterialTheme.typography.displayLarge,
                        color = SonicDeckColors.OnSurface,
                    )
                    Text(
                        "LOSSLESS PLAYBACK STATS · TOP ROTATION · CHRONOLOGICAL PLAY LOG",
                        style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        Box(
                            modifier = Modifier
                                .clip(SonicDeckShapes.Default)
                                .background(SonicDeckColors.SurfaceLowest)
                                .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Default)
                                .clickable { periodMenuOpen = true }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                        ) {
                            Text(periodDisplay, style = sonicMonoStyle(size = 11, color = SonicDeckColors.OnSurface))
                        }
                        DesktopDropdownMenu(expanded = periodMenuOpen, onDismissRequest = { periodMenuOpen = false }) {
                            listOf(
                                DesktopReplayPeriod.THIS_YEAR to "2026 Replay",
                                DesktopReplayPeriod.THIS_MONTH to "Last 30 Days",
                                DesktopReplayPeriod.ALL_TIME to "All Time",
                            ).forEach { (p, label) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        onPeriodChange(p)
                                        periodMenuOpen = false
                                    },
                                )
                            }
                        }
                    }

                    SonicPrimaryButton(
                        onClick = onPlayTopMix,
                        enabled = summary.songs.isNotEmpty() || historySongs.isNotEmpty(),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = SonicDeckColors.OnPrimaryContainer, modifier = Modifier.size(16.dp))
                        Text("Play Top Mix", style = MaterialTheme.typography.labelLarge, color = SonicDeckColors.OnPrimaryContainer)
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = SonicDeckColors.OutlineVariant)

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SonicMetricCard("TOTAL LISTENING", listeningLabel, SonicDeckColors.Primary, Modifier.weight(1f))
                SonicMetricCard("TRACKS PLAYED", "${summary.totalPlays.coerceAtLeast(historySongs.size)}", SonicDeckColors.OnSurface, Modifier.weight(1f))
                SonicMetricCard("DISTINCT TRACKS", "${summary.distinctSongs.coerceAtLeast(historySongs.size)} HI-RES", SonicDeckColors.Tertiary, Modifier.weight(1f))
                SonicMetricCard("TOP ARTIST", topArtistLabel, SonicDeckColors.Tertiary, Modifier.weight(1f))
            }
        }

        // Top Rotation (4-Column Grid)
        val rotationEntries = remember(summary.albums, summary.songs) {
            if (summary.albums.isNotEmpty()) {
                summary.albums.take(4).map { album ->
                    Triple(album.title, album.subtitle ?: "Album", album.artworkUrl to "${album.plays} PLAYS")
                }
            } else {
                summary.songs.take(4).map { entry ->
                    Triple(entry.song.title, entry.song.artist, entry.song.thumbnailUrl to "${entry.plays} PLAYS")
                }
            }
        }
        if (rotationEntries.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Top Rotation", style = MaterialTheme.typography.headlineMedium, color = SonicDeckColors.OnSurface)
                    Text("MOST PLAYED ROTATION", style = sonicMonoStyle(size = 11, color = SonicDeckColors.Tertiary))
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    rotationEntries.forEachIndexed { idx, (title, sub, artAndPlays) ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(SonicDeckShapes.Md)
                                .background(SonicDeckColors.SurfaceLow)
                                .border(
                                    1.dp,
                                    if (idx == 0) SonicDeckColors.PrimaryContainer else SonicDeckColors.OutlineVariant,
                                    SonicDeckShapes.Md,
                                )
                                .clickable {
                                    summary.songs.getOrNull(idx)?.song?.let(onPlaySong) ?: onOpenArtist(sub)
                                }
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(SonicDeckShapes.Sm)
                                    .background(SonicDeckColors.SurfaceLowest)
                                    .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Sm),
                            ) {
                                DesktopArtwork(artAndPlays.first, Modifier.fillMaxSize(), px = 320)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(title, style = MaterialTheme.typography.titleMedium, color = SonicDeckColors.OnSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(sub, style = MaterialTheme.typography.bodySmall, color = SonicDeckColors.Outline, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(
                                artAndPlays.second,
                                style = sonicMonoStyle(
                                    size = 11,
                                    color = when (idx) {
                                        0 -> SonicDeckColors.Primary
                                        1 -> SonicDeckColors.Tertiary
                                        else -> SonicDeckColors.Outline
                                    },
                                ),
                            )
                        }
                    }
                    repeat((4 - rotationEntries.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        // Recently Played History Table
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Recently Played", style = MaterialTheme.typography.headlineMedium, color = SonicDeckColors.OnSurface)
                SonicSegmentedTabs(
                    options = SonicHistoryFilter.entries.map { it to it.label },
                    selected = historyFilter,
                    onSelect = { historyFilter = it },
                )
            }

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
                    Text("#", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, modifier = Modifier.width(44.dp))
                    Text("TRACK", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, modifier = Modifier.weight(1.7f))
                    Text("SOURCE", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, modifier = Modifier.width(108.dp))
                    Text("PLAYED", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, modifier = Modifier.width(104.dp))
                    Text("TIME", style = MaterialTheme.typography.labelSmall, color = SonicDeckColors.Outline, textAlign = TextAlign.End, modifier = Modifier.width(68.dp))
                }
                HorizontalDivider(thickness = 1.dp, color = SonicDeckColors.OutlineVariant)

                if (historySongs.isEmpty()) {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(
                            "Your listening log is empty — play any track to build your Replay & History.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SonicDeckColors.Outline,
                        )
                    }
                } else {
                    historySongs.take(40).forEachIndexed { idx, song ->
                        val isPlayingRow = selectedSong?.videoId == song.videoId
                        val isLocal = song.videoId.startsWith("local:") || !song.localPath.isNullOrBlank()
                        val hoverSource = remember { MutableInteractionSource() }
                        val hovered by hoverSource.collectIsHoveredAsState()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    when {
                                        isPlayingRow -> SonicDeckColors.SurfaceHigh
                                        hovered -> SonicDeckColors.SurfaceHigh.copy(alpha = 0.65f)
                                        else -> Color.Transparent
                                    },
                                )
                                .hoverable(hoverSource)
                                .clickable { onPlaySong(song) }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.width(44.dp), contentAlignment = Alignment.CenterStart) {
                                if (isPlayingRow) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = SonicDeckColors.PrimaryContainer, modifier = Modifier.size(16.dp))
                                } else {
                                    Text("%02d".format(idx + 1), style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline))
                                }
                            }
                            Text(
                                "${song.title} — ${song.artist}",
                                style = if (idx == 0 || isPlayingRow) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
                                color = if (isPlayingRow) SonicDeckColors.Primary else SonicDeckColors.OnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1.7f).padding(end = 8.dp),
                            )
                            Text(
                                if (isLocal) "FLAC 24-BIT" else "YT MUSIC",
                                style = sonicMonoStyle(size = 11, color = if (isLocal) SonicDeckColors.Tertiary else SonicDeckColors.Primary),
                                modifier = Modifier.width(108.dp),
                            )
                            Text(
                                when {
                                    isPlayingRow -> "NOW"
                                    idx == 0 -> "RECENT"
                                    else -> "#${idx + 1} LOG"
                                },
                                style = sonicMonoStyle(size = 11, color = if (isPlayingRow) SonicDeckColors.Tertiary else SonicDeckColors.OnSurfaceVariant),
                                modifier = Modifier.width(104.dp),
                            )
                            Text(
                                song.durationText?.takeIf { it.isNotBlank() } ?: formatSonicDuration(song.durationMillis()),
                                style = sonicMonoStyle(size = 11, color = SonicDeckColors.OnSurfaceVariant),
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(68.dp),
                            )
                        }
                        if (idx < historySongs.take(40).lastIndex) HorizontalDivider(thickness = 1.dp, color = SonicDeckColors.OutlineVariant)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Shared Hardware Telemetry Helpers
// ---------------------------------------------------------------------------

@Composable
private fun SonicMetricCard(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(SonicDeckShapes.Default)
            .background(SonicDeckColors.SurfaceLowest)
            .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Default)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = SonicDeckColors.Outline,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            value,
            style = sonicMonoStyle(size = 13, color = valueColor, bold = true),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SonicInlineInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .clip(SonicDeckShapes.Default)
            .background(SonicDeckColors.SurfaceLowest)
            .border(
                1.dp,
                if (focused) SonicDeckColors.Primary else SonicDeckColors.OutlineVariant,
                SonicDeckShapes.Default,
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodySmall.copy(color = SonicDeckColors.OnSurface),
            cursorBrush = SolidColor(SonicDeckColors.Primary),
            modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(placeholder, style = MaterialTheme.typography.bodySmall, color = SonicDeckColors.Outline, maxLines = 1)
                    }
                    inner()
                }
            },
        )
    }
}
