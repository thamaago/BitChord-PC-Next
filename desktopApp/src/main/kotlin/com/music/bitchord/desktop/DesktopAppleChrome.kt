package com.music.bitchord.desktop

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewSidebar
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bitchord.desktopapp.generated.resources.Res
import bitchord.desktopapp.generated.resources.logo_mark
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.Song
import com.music.bitchord.ui.components.AppleScrollbarBox
import com.music.bitchord.ui.icons.BitChordIcons
import com.music.bitchord.ui.player.rememberMixPulse
import com.music.bitchord.ui.player.adjustableRange
import org.jetbrains.compose.resources.painterResource

@Composable
internal fun DesktopAppleSidebar(
    destination: DesktopDestination,
    settingsOpen: Boolean,
    accountPlaylists: List<ShelfItem>,
    localPlaylists: List<DesktopPlaylist>,
    openedCollectionId: String?,
    /** Which Library shortcut is open on the page, so its row reads as selected. */
    libraryShelf: String?,
    onDestinationSelected: (DesktopDestination) -> Unit,
    onOpenLibraryShelf: (String) -> Unit,
    /** The whole playlist list as one grid, which the site puts at the head of this section. */
    onOpenAllPlaylists: () -> Unit,
    onOpenAccountPlaylist: (ShelfItem) -> Unit,
    onOpenLocalPlaylist: (DesktopPlaylist) -> Unit,
    onCreatePlaylist: (() -> Unit)? = null,
    onOpenSettings: () -> Unit,
    signedIn: Boolean,
    accountAvatar: String?,
    onOpenAccounts: () -> Unit,
    /** Where the app's one back button stands: nothing to pop greys it out. */
    canGoBack: Boolean,
    onBack: () -> Unit,
    settingsPage: DesktopSettingsPage? = null,
    replayOpen: Boolean = false,
    onOpenListenTogether: (() -> Unit)? = null,
    onOpenAutomixSources: (() -> Unit)? = null,
    onOpenAudioOutput: (() -> Unit)? = null,
    statusBadgeTitle: String = "RADIO & SEARCH",
    statusBadgeTag: String = "SYNC",
    statusBadgeDetail: String = "Multi-source indexed",
) {
    val inlineCaption = DesktopPlatform.drawsOwnWindowFrame
    val hidden by DesktopSidebarVisibility.hidden.collectAsState()
    val collapsed by DesktopSidebarVisibility.collapsed.collectAsState()
    DesktopStrings.language.collectAsState()
    if (collapsed) {
        DesktopAppleSidebarRail(
            destination = destination,
            settingsOpen = settingsOpen,
            signedIn = signedIn,
            accountAvatar = accountAvatar,
            hidden = hidden,
            onDestinationSelected = onDestinationSelected,
            onOpenAllPlaylists = onOpenAllPlaylists,
            onOpenSettings = onOpenSettings,
            onOpenAccounts = onOpenAccounts,
        )
        return
    }
    val inMainPages = settingsPage == null && !replayOpen && openedCollectionId == null
    Column(
        Modifier.width(220.dp).fillMaxHeight().background(SonicDeckColors.SurfaceLow)
            .border(1.dp, SonicDeckColors.OutlineVariant),
    ) {
        if (inlineCaption) {
            Box(Modifier.fillMaxWidth().height(34.dp)) {
                DesktopTitleBarDragArea(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().padding(start = 10.dp), contentAlignment = Alignment.CenterStart) { DesktopWindowButtons() }
                }
                Box(Modifier.align(Alignment.CenterEnd).padding(end = 8.dp)) {
                    DesktopSidebarBackButton(canGoBack, onBack)
                }
            }
        }
        Column(Modifier.fillMaxWidth().weight(1f).padding(start = 12.dp, top = if (inlineCaption) 2.dp else 12.dp, end = 12.dp)) {
            DesktopSidebarSection(DesktopStrings["library", "LIBRARY"].uppercase())
            DesktopSidebarItem(
                BitChordIcons.Explore,
                "Browse & Radio",
                inMainPages && (destination == DesktopDestination.LISTEN_NOW || destination == DesktopDestination.EXPLORE || destination == DesktopDestination.SEARCH),
            ) { onDestinationSelected(DesktopDestination.LISTEN_NOW) }
            DesktopSidebarItem(
                BitChordIcons.Library,
                "All Music",
                inMainPages && destination == DesktopDestination.LIBRARY && libraryShelf == null,
            ) { onDestinationSelected(DesktopDestination.LIBRARY) }
            if ("shelf:Albums" !in hidden) DesktopSidebarItem(
                BitChordIcons.Album,
                DesktopStrings["albums", "Albums"],
                inMainPages && destination == DesktopDestination.LIBRARY && libraryShelf == "Albums",
                onHide = { DesktopSidebarVisibility.hide("shelf:Albums", DesktopStrings["albums", "Albums"]) },
            ) { onOpenLibraryShelf("Albums") }
            if ("shelf:Artists" !in hidden) DesktopSidebarItem(
                BitChordIcons.Mic,
                DesktopStrings["artists", "Artists"],
                inMainPages && destination == DesktopDestination.LIBRARY && libraryShelf == "Artists",
                onHide = { DesktopSidebarVisibility.hide("shelf:Artists", DesktopStrings["artists", "Artists"]) },
            ) { onOpenLibraryShelf("Artists") }
            val activeDownloads by DesktopDownloadQueue.active.collectAsState()
            val storageLabel = if (activeDownloads.isEmpty()) "Downloads & Local" else "Downloads · ${activeDownloads.size}"
            if ("dest:DOWNLOADS" !in hidden) DesktopSidebarItem(
                BitChordIcons.Download,
                storageLabel,
                inMainPages && (destination == DesktopDestination.DOWNLOADS || destination == DesktopDestination.LOCAL_MUSIC),
                iconSize = DesktopLucideGlyph,
                onHide = { DesktopSidebarVisibility.hide("dest:DOWNLOADS", "Downloads & Local") },
            ) { onDestinationSelected(DesktopDestination.DOWNLOADS) }
            if ("dest:HISTORY" !in hidden) DesktopSidebarItem(
                BitChordIcons.Clock,
                "Replay & History",
                replayOpen || (inMainPages && destination == DesktopDestination.HISTORY),
                onHide = { DesktopSidebarVisibility.hide("dest:HISTORY", "Replay & History") },
            ) { onDestinationSelected(DesktopDestination.HISTORY) }

            Spacer(Modifier.height(12.dp))
            DesktopSidebarSection("WORKSTATION")
            if (onOpenListenTogether != null) {
                DesktopSidebarItem(
                    Icons.Rounded.Groups,
                    "Listen Together",
                    settingsPage == DesktopSettingsPage.LISTEN_TOGETHER,
                    iconSize = DesktopLucideGlyph,
                    onClick = onOpenListenTogether,
                )
            }
            if (onOpenAutomixSources != null) {
                DesktopSidebarItem(
                    Icons.Rounded.GraphicEq,
                    "Automix & Sources",
                    settingsPage == DesktopSettingsPage.SOURCES,
                    iconSize = DesktopLucideGlyph,
                    onClick = onOpenAutomixSources,
                )
            }
            if (onOpenAudioOutput != null) {
                DesktopSidebarItem(
                    Icons.Rounded.Tune,
                    "Audio & Output",
                    settingsPage == DesktopSettingsPage.AUDIO_OUTPUT,
                    iconSize = DesktopLucideGlyph,
                    onClick = onOpenAudioOutput,
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth().padding(end = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DesktopSidebarSection(DesktopStrings["playlists", "PLAYLISTS"].uppercase())
                if (onCreatePlaylist != null) {
                    Box(
                        Modifier.size(22.dp).clip(SonicDeckShapes.Sm).clickable(onClick = onCreatePlaylist),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(BitChordIcons.Plus, "Create playlist", tint = SonicDeckColors.Outline, modifier = Modifier.size(15.dp))
                    }
                }
            }
            val playlistsState = rememberLazyListState()
            AppleScrollbarBox(playlistsState, Modifier.fillMaxWidth().weight(1f)) {
                LazyColumn(Modifier.fillMaxSize(), state = playlistsState, contentPadding = PaddingValues(bottom = 8.dp)) {
                    item(key = "all-playlists") {
                        DesktopSidebarItem(BitChordIcons.Library, DesktopStrings["d_all_playlists", "All Playlists"], inMainPages && destination == DesktopDestination.LIBRARY && libraryShelf == "Playlists") {
                            onOpenAllPlaylists()
                        }
                    }
                    items(accountPlaylists.filterNot { "account:${it.browseId}" in hidden }, key = { "account:${it.browseId}" }) { playlist ->
                        DesktopSidebarItem(BitChordIcons.Playlist, playlist.title, openedCollectionId == playlist.browseId,
                            onHide = { DesktopSidebarVisibility.hide("account:${playlist.browseId}", playlist.title) }) { onOpenAccountPlaylist(playlist) }
                    }
                    items(localPlaylists.filterNot { "local:${it.id}" in hidden }, key = { "local:${it.id}" }) { playlist ->
                        DesktopSidebarItem(BitChordIcons.Playlist, playlist.title, openedCollectionId == playlist.id,
                            onHide = { DesktopSidebarVisibility.hide("local:${playlist.id}", playlist.title) }) { onOpenLocalPlaylist(playlist) }
                    }
                }
            }

            // Contextual SonicDeck Active Status Badge (matches Stitch sidebar footer)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(SonicDeckShapes.Default)
                    .background(SonicDeckColors.SurfaceContainer)
                    .border(1.dp, SonicDeckColors.PrimaryContainer, SonicDeckShapes.Default)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        statusBadgeTitle.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = SonicDeckColors.Primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        statusBadgeTag.uppercase(),
                        style = sonicMonoStyle(size = 11, color = SonicDeckColors.Tertiary),
                    )
                }
                Text(
                    statusBadgeDetail,
                    style = MaterialTheme.typography.bodySmall,
                    color = SonicDeckColors.OnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = SonicDeckColors.OutlineVariant)
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, top = 8.dp, end = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (signedIn) {
                Row(
                    Modifier.weight(1f).desktopHoverFill(corner = 6.dp, alpha = 0.05f).clip(SonicDeckShapes.Default)
                        .clickable(onClick = onOpenAccounts).padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(24.dp).clip(CircleShape), contentAlignment = Alignment.Center) {
                        if (accountAvatar != null) DesktopArtwork(accountAvatar, Modifier.fillMaxSize())
                        else Icon(BitChordIcons.PersonCircle, null, tint = SonicDeckColors.OnSurfaceVariant)
                    }
                    Text(DesktopStrings["d_account", "Account"], Modifier.weight(1f).padding(start = 8.dp), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = SonicDeckColors.OnSurface, maxLines = 1)
                    Icon(BitChordIcons.ChevronRight, null, tint = SonicDeckColors.Outline, modifier = Modifier.size(14.dp))
                }
            } else {
                Box(Modifier.clip(SonicDeckShapes.Default).background(SonicDeckColors.PrimaryContainer).clickable(onClick = onOpenAccounts).padding(horizontal = 12.dp, vertical = 5.dp)) {
                    Text(DesktopStrings["sign_in", "Sign in"], fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SonicDeckColors.OnPrimaryContainer)
                }
                Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.width(6.dp))
            if (!inlineCaption) {
                DesktopSidebarBackButton(canGoBack, onBack)
                Spacer(Modifier.width(2.dp))
            }
            val settingsHover = remember { MutableInteractionSource() }
            val overSettings by settingsHover.collectIsHoveredAsState()
            Box(
                Modifier.size(28.dp).clip(SonicDeckShapes.Default)
                    .background(if (overSettings || settingsOpen) SonicDeckColors.SurfaceHigh else Color.Transparent)
                    .hoverable(settingsHover).clickable(onClick = onOpenSettings),
                contentAlignment = Alignment.Center,
            ) {
                Icon(BitChordIcons.CogIcon, DesktopDestination.SETTINGS.label, tint = if (settingsOpen) SonicDeckColors.Primary else if (overSettings) SonicDeckColors.OnSurface else SonicDeckColors.OnSurfaceVariant, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/**
 * The app's back button, in the corner the sidebar's collapse control used to hold.
 *
 * Two arrows that popped the same history read as two different ways out, so the one in the page
 * header went and this took its place. With nothing behind it the glyph dims rather than vanishing,
 * because the button is the anchor of that corner and a hole in it moves the settings gear.
 */
@Composable
private fun DesktopSidebarBackButton(canGoBack: Boolean, onBack: () -> Unit) {
    DesktopToolbarButton(onBack, enabled = canGoBack, size = 28.dp) {
        Icon(
            BitChordIcons.ChevronLeft,
            DesktopStrings["back", "Back"],
            tint = if (canGoBack) DesktopAppleText else DesktopAppleSecondary.copy(alpha = 0.4f),
            modifier = Modifier.size(16.dp),
        )
    }
}

/**
 * The sidebar folded down to its glyphs, for a window that is wide enough for a rail but not for
 * the full 260dp list. Every destination that has a glyph is still one click away; the playlist
 * rows are the part that waits for the sidebar to be opened again.
 */
@Composable
private fun DesktopAppleSidebarRail(
    destination: DesktopDestination,
    settingsOpen: Boolean,
    signedIn: Boolean,
    accountAvatar: String?,
    hidden: Map<String, String>,
    onDestinationSelected: (DesktopDestination) -> Unit,
    onOpenAllPlaylists: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAccounts: () -> Unit,
) {
    val inlineCaption = DesktopPlatform.drawsOwnWindowFrame
    DesktopStrings.language.collectAsState()
    Column(
        Modifier.width(72.dp).fillMaxHeight().background(SonicDeckColors.SurfaceLow)
            .border(1.dp, SonicDeckColors.OutlineVariant),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (inlineCaption) {
            DesktopTitleBarDragArea(Modifier.fillMaxWidth().height(40.dp)) {
                Box(Modifier.fillMaxSize().padding(start = 4.dp), contentAlignment = Alignment.CenterStart) { DesktopWindowButtons() }
            }
        } else {
            Spacer(Modifier.height(12.dp))
        }
        Column(
            Modifier.fillMaxWidth().weight(1f).padding(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            DesktopSidebarRailItem(BitChordIcons.Search, DesktopDestination.SEARCH.label, destination == DesktopDestination.SEARCH) {
                onDestinationSelected(DesktopDestination.SEARCH)
            }
            DesktopSidebarRailItem(BitChordIcons.Home, DesktopDestination.LISTEN_NOW.label, destination == DesktopDestination.LISTEN_NOW) {
                onDestinationSelected(DesktopDestination.LISTEN_NOW)
            }
            DesktopSidebarRailItem(BitChordIcons.Explore, DesktopDestination.EXPLORE.label, destination == DesktopDestination.EXPLORE) {
                onDestinationSelected(DesktopDestination.EXPLORE)
            }
            Spacer(Modifier.height(14.dp))
            DesktopSidebarRailItem(BitChordIcons.Library, DesktopStrings["d_all_playlists", "All Playlists"], false) {
                onOpenAllPlaylists()
            }
            if ("dest:HISTORY" !in hidden) {
                DesktopSidebarRailItem(BitChordIcons.Clock, DesktopDestination.HISTORY.label, destination == DesktopDestination.HISTORY) {
                    onDestinationSelected(DesktopDestination.HISTORY)
                }
            }
            if ("dest:DOWNLOADS" !in hidden) {
                DesktopSidebarRailItem(BitChordIcons.Download, DesktopDestination.DOWNLOADS.label, destination == DesktopDestination.DOWNLOADS) {
                    onDestinationSelected(DesktopDestination.DOWNLOADS)
                }
            }
            if ("dest:LOCAL_MUSIC" !in hidden) {
                DesktopSidebarRailItem(BitChordIcons.Library, DesktopDestination.LOCAL_MUSIC.label, destination == DesktopDestination.LOCAL_MUSIC) {
                    onDestinationSelected(DesktopDestination.LOCAL_MUSIC)
                }
            }
        }
        Column(
            Modifier.padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            DesktopSidebarRailItem(
                BitChordIcons.ChevronRight,
                DesktopStrings["d_expand_sidebar", "Expand sidebar"],
                selected = false,
            ) { DesktopSidebarVisibility.setCollapsed(false) }
            DesktopSidebarRailItem(BitChordIcons.CogIcon, DesktopDestination.SETTINGS.label, settingsOpen, onOpenSettings)
            Box(
                Modifier.size(42.dp).clip(CircleShape).clickable(onClick = onOpenAccounts),
                contentAlignment = Alignment.Center,
            ) {
                if (signedIn) {
                    Box(Modifier.size(26.dp).clip(CircleShape), contentAlignment = Alignment.Center) {
                        if (accountAvatar != null) DesktopArtwork(accountAvatar, Modifier.fillMaxSize())
                        else Icon(BitChordIcons.PersonCircle, null, tint = DesktopSecondary, modifier = Modifier.size(24.dp))
                    }
                } else {
                    Icon(
                        BitChordIcons.PersonCircle,
                        DesktopStrings["sign_in", "Sign in"],
                        tint = DesktopSecondary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

/** One glyph in the rail: the row [DesktopSidebarItem] draws, with the label left to its tooltip. */
@Composable
private fun DesktopSidebarRailItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(42.dp)
            .desktopHoverFill(corner = 10.dp, alpha = 0.05f)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Color.White.copy(alpha = 0.06f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, tint = if (selected) DesktopAccent else DesktopSecondary, modifier = Modifier.size(21.dp))
    }
}

@Composable
internal fun DesktopAppleFloatingPlayer(
    song: Song?,
    isPlaying: Boolean,
    isLoading: Boolean,
    previousEnabled: Boolean,
    progress: Float,
    positionMs: Long,
    durationMs: Long,
    volume: Float,
    shuffle: Boolean,
    repeatMode: DesktopRepeatMode,
    liked: Boolean,
    onToggleLike: (() -> Unit)?,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onShuffleChange: (Boolean) -> Unit,
    onRepeatModeChange: (DesktopRepeatMode) -> Unit,
    onSeek: (Long) -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onOpenAudioOutput: () -> Unit,
    sidePanel: DesktopSidePanel?,
    liveRadio: Boolean,
    onStopRadio: () -> Unit,
    streamFormat: DesktopStreamFormat? = null,
    onOpenSearch: (() -> Unit)? = null,
    searchQuery: String = "",
    onSearchQueryChange: ((String) -> Unit)? = null,
    onSearchSubmit: (() -> Unit)? = null,
    onToggleMiniMode: (() -> Unit)? = null,
    rackOpen: Boolean = true,
    onToggleRack: (() -> Unit)? = null,
) {
    val currentProgress by rememberUpdatedState(progress)
    val (codecBadge, rateBadge) = remember(streamFormat) { formatSonicCodecBadge(streamFormat) }
    DesktopStrings.language.collectAsState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SonicDeckColors.SurfaceLow)
            .border(1.dp, SonicDeckColors.OutlineVariant)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Brand & Transport Controls
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(end = 4.dp),
            ) {
                Box(
                    Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(SonicDeckColors.PrimaryContainer),
                )
                Text(
                    "BITCHORD",
                    style = MaterialTheme.typography.headlineMedium,
                    color = SonicDeckColors.OnSurface,
                )
            }
            Box(Modifier.width(1.dp).height(24.dp).background(SonicDeckColors.OutlineVariant))

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SonicRoundIconButton(
                    onClick = { onShuffleChange(!shuffle) },
                    enabled = !liveRadio,
                    tint = if (shuffle) SonicDeckColors.Primary else SonicDeckColors.Outline,
                    background = Color.Transparent,
                ) {
                    Icon(BitChordIcons.TransportShuffle, DesktopStrings["shuffle", "Shuffle"], modifier = Modifier.size(18.dp))
                }
                SonicRoundIconButton(
                    onClick = onPrevious,
                    enabled = previousEnabled && song != null,
                ) {
                    Icon(BitChordIcons.TransportPrevious, DesktopStrings["widget_previous", "Previous"], modifier = Modifier.size(20.dp))
                }
                SonicRoundIconButton(
                    onClick = onPlayPause,
                    enabled = song != null,
                    tint = SonicDeckColors.OnPrimaryContainer,
                    background = SonicDeckColors.PrimaryContainer,
                ) {
                    Icon(
                        if (isPlaying || isLoading) BitChordIcons.TransportPause else BitChordIcons.TransportPlay,
                        if (isPlaying) DesktopStrings["pause", "Pause"] else DesktopStrings["play", "Play"],
                        modifier = Modifier.size(22.dp),
                    )
                }
                SonicRoundIconButton(
                    onClick = if (liveRadio) onStopRadio else onNext,
                    enabled = song != null,
                ) {
                    Icon(
                        if (liveRadio) BitChordIcons.Stop else BitChordIcons.TransportNext,
                        if (liveRadio) DesktopStrings["d_stop_radio", "Stop radio"] else DesktopStrings["widget_next", "Next"],
                        modifier = Modifier.size(20.dp),
                    )
                }
                SonicRoundIconButton(
                    onClick = { onRepeatModeChange(repeatMode.next()) },
                    enabled = !liveRadio,
                    tint = if (repeatMode == DesktopRepeatMode.OFF) SonicDeckColors.Outline else SonicDeckColors.Tertiary,
                    background = Color.Transparent,
                ) {
                    Icon(
                        if (repeatMode == DesktopRepeatMode.ONE) BitChordIcons.TransportRepeatOne else BitChordIcons.TransportRepeat,
                        repeatMode.menuLabel(),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // Winamp + iTunes Digital LCD Now Playing Readout
        Row(
            modifier = Modifier
                .weight(1f)
                .widthIn(min = 280.dp, max = 672.dp)
                .clip(SonicDeckShapes.Default)
                .background(SonicDeckColors.SurfaceLowest)
                .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Default)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(SonicDeckShapes.Sm)
                    .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Sm)
                    .clickable(enabled = song != null, onClick = onOpenNowPlaying),
            ) {
                if (song != null) {
                    DesktopArtwork(song.thumbnailUrl, Modifier.fillMaxSize(), px = 160)
                } else {
                    Image(painterResource(Res.drawable.logo_mark), "BitChord", Modifier.padding(8.dp).fillMaxSize())
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        Modifier.weight(1f).clickable(enabled = song != null, onClick = onOpenNowPlaying),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Text(
                            song?.title ?: "BitChord",
                            style = MaterialTheme.typography.titleMedium,
                            color = SonicDeckColors.OnSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Text(
                            song?.artist ?: DesktopStrings["d_not_playing", "Not Playing"],
                            style = MaterialTheme.typography.bodySmall,
                            color = SonicDeckColors.Outline,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 8.dp),
                    ) {
                        SonicTelemetryBadge(
                            codecBadge,
                            highlight = true,
                            bordered = false,
                            background = SonicDeckColors.SurfaceContainer,
                        )
                        Text(
                            rateBadge,
                            style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline),
                            maxLines = 1,
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        formatSonicDuration(positionMs),
                        style = sonicMonoStyle(size = 11, color = SonicDeckColors.Tertiary),
                    )
                    SonicHardwareSlider(
                        value = currentProgress,
                        onValueChange = { pos -> if (!liveRadio && durationMs > 0L) onSeek((pos * durationMs).toLong()) },
                        enabled = !liveRadio && song != null && durationMs > 0L,
                        accentColor = SonicDeckColors.PrimaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        formatSonicDuration(durationMs),
                        style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline),
                    )
                }
            }
        }

        // Volume, Inline Search & Mode Toggles (matches Stitch <header>)
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.width(116.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val volIcon = when {
                    volume <= 0f -> Icons.AutoMirrored.Rounded.VolumeOff
                    volume < 0.5f -> Icons.AutoMirrored.Rounded.VolumeDown
                    else -> Icons.AutoMirrored.Rounded.VolumeUp
                }
                Icon(
                    volIcon,
                    contentDescription = "Volume",
                    tint = SonicDeckColors.OnSurfaceVariant,
                    modifier = Modifier.size(18.dp).clickable(onClick = onOpenAudioOutput),
                )
                SonicHardwareSlider(
                    value = volume,
                    onValueChange = onVolumeChange,
                    accentColor = SonicDeckColors.PrimaryContainer,
                    modifier = Modifier.weight(1f),
                )
            }

            if (onSearchQueryChange != null) {
                var searchFocused by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .width(184.dp)
                        .clip(SonicDeckShapes.Default)
                        .background(SonicDeckColors.SurfaceLowest)
                        .border(
                            1.dp,
                            if (searchFocused) SonicDeckColors.Primary else SonicDeckColors.OutlineVariant,
                            SonicDeckShapes.Default,
                        )
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(BitChordIcons.Search, null, tint = SonicDeckColors.Outline, modifier = Modifier.size(15.dp))
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = SonicDeckColors.OnSurface),
                        cursorBrush = SolidColor(SonicDeckColors.Primary),
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { searchFocused = it.isFocused }
                            .onPreviewKeyEvent { event ->
                                if (event.type == KeyEventType.KeyUp && event.key == Key.Enter) {
                                    onSearchSubmit?.invoke()
                                    true
                                } else {
                                    false
                                }
                            },
                        decorationBox = { innerTextField ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        "Search library...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SonicDeckColors.Outline,
                                        maxLines = 1,
                                    )
                                }
                                innerTextField()
                            }
                        },
                    )
                }
            } else if (onOpenSearch != null) {
                Row(
                    modifier = Modifier
                        .width(172.dp)
                        .clip(SonicDeckShapes.Default)
                        .background(SonicDeckColors.SurfaceLowest)
                        .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Default)
                        .clickable(onClick = onOpenSearch)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(BitChordIcons.Search, null, tint = SonicDeckColors.Outline, modifier = Modifier.size(15.dp))
                    Text(
                        "Search library...",
                        style = MaterialTheme.typography.bodySmall,
                        color = SonicDeckColors.Outline,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (onToggleMiniMode != null || onToggleRack != null) {
                Row(
                    modifier = Modifier.padding(start = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.width(1.dp).height(24.dp).background(SonicDeckColors.OutlineVariant))
                    Spacer(Modifier.width(4.dp))
                    if (onToggleMiniMode != null) {
                        SonicRoundIconButton(
                            onClick = onToggleMiniMode,
                            size = 40,
                            tint = SonicDeckColors.OnSurfaceVariant,
                            background = Color.Transparent,
                        ) {
                            Icon(Icons.Rounded.PictureInPictureAlt, "Mini & Windowshade mode", modifier = Modifier.size(18.dp))
                        }
                    }
                    if (onToggleRack != null) {
                        SonicRoundIconButton(
                            onClick = onToggleRack,
                            size = 40,
                            tint = if (rackOpen) SonicDeckColors.Tertiary else SonicDeckColors.OnSurfaceVariant,
                            background = Color.Transparent,
                        ) {
                            Icon(Icons.Rounded.ViewSidebar, "Toggle Audio Rack", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

/** A transport glyph's box: 28 square on a 6px corner, no hover fill. */
@Composable
private fun PillTransportButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier.size(28.dp).clip(RoundedCornerShape(6.dp))
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** An action glyph's box: 24×28 on a 4px corner, no hover fill, white until pressed pink. */
@Composable
private fun PillActionButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier.size(24.dp, 28.dp).clip(RoundedCornerShape(4.dp))
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun MiniPlayerLcd(
    song: Song?,
    progress: () -> Float,
    mixPulse: com.music.bitchord.ui.player.MixPulse,
    durationMs: Long,
    positionMs: Long,
    seekable: Boolean,
    onSeek: (Long) -> Unit,
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stripHover = remember { MutableInteractionSource() }
    val overStrip by stripHover.collectIsHoveredAsState()
    var scrub by remember { mutableStateOf<Float?>(null) }
    var stripFocused by remember { mutableStateOf(false) }
    val currentOnSeek by rememberUpdatedState(onSeek)
    DesktopStrings.language.collectAsState()
    val scrubbing = seekable && (overStrip || stripFocused || scrub != null)
    val focus by animateFloatAsState(if (scrubbing) 1f else 0f, tween(100), label = "lcdScrub")
    // The cover's own hover darkens the sleeve and fades in the expand glyph —
    // the cue that the artwork is the way up into the full player.
    val coverHover = remember { MutableInteractionSource() }
    val overCover by coverHover.collectIsHoveredAsState()
    val expand by animateFloatAsState(if (overCover) 1f else 0f, tween(200), label = "lcdExpand")
    Box(modifier.clip(RoundedCornerShape(6.dp))) {
        Row(
            Modifier.fillMaxSize().padding(bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .hoverable(coverHover)
                    .clickable(onClick = onOpenNowPlaying),
            ) {
                if (song != null) {
                    // Two sleeves crossfade on a skip: the outgoing one holds
                    // its frame while the incoming one dissolves over it, so a
                    // change of song is one continuous blend rather than a pop
                    // to the placeholder and back.
                    var coverUrl by remember { mutableStateOf<String?>(null) }
                    var coverOld by remember { mutableStateOf<String?>(null) }
                    val coverFade = remember { Animatable(1f) }
                    LaunchedEffect(song.thumbnailUrl) {
                        val url = song.thumbnailUrl
                        if (url != coverUrl) {
                            coverOld = coverUrl
                            coverUrl = url
                            coverFade.snapTo(0f)
                            coverFade.animateTo(1f, tween(600, easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)))
                            coverOld = null
                        }
                    }
                    Box(Modifier.fillMaxSize()) {
                        coverOld?.let { DesktopArtwork(it, Modifier.fillMaxSize(), px = 160) }
                        coverUrl?.let {
                            DesktopArtwork(it, Modifier.fillMaxSize().graphicsLayer { alpha = coverFade.value }, px = 160)
                        }
                    }
                } else Image(painterResource(Res.drawable.logo_mark), "BitChord", Modifier.padding(5.dp).size(24.dp))
                // The site's hover: the sleeve drops under a half-black scrim
                // while its own 14 dp white maximize-2 (2.25 pen) fades in at
                // the centre — the cue that the art is the way up.
                Box(
                    Modifier.fillMaxSize()
                        .graphicsLayer { alpha = expand }
                        .background(Color.Black.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        BitChordIcons.Maximize2, DesktopStrings["d_now_playing", "Now playing"],
                        tint = Color.White, modifier = Modifier.size(14.dp),
                    )
                }
            }
            // Hovering the strip dims the titles to 30% and blurs them, the
            // site's group/scrub trick for handing the eye to the times.
            Column(
                Modifier.weight(1f).padding(start = 8.dp)
                    .graphicsLayer { alpha = 1f - 0.7f * focus }
                    .then(if (focus > 0.01f) Modifier.blur(3.dp * focus) else Modifier),
            ) {
                Text(song?.title ?: "BitChord", color = WebPrimary, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song?.artist ?: DesktopStrings["d_not_playing", "Not Playing"], color = WebSecondary, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        // The hover times: elapsed on the left, the remaining as a minus time on
        // the right, both reading the drag position while a scrub is in flight.
        if (seekable && focus > 0f) {
            val shownMs = (scrub?.let { (it * durationMs).toLong() } ?: positionMs).coerceAtLeast(0L)
            Text(
                webTime(shownMs),
                modifier = Modifier.align(Alignment.BottomStart).padding(bottom = 11.dp).graphicsLayer { alpha = focus },
                color = WebPrimary, fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.SemiBold,
            )
            Text(
                "-" + webTime(durationMs - shownMs),
                modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 11.dp).graphicsLayer { alpha = focus },
                color = WebPrimary, fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.SemiBold,
            )
        }
        // The bar rides the bottom of the pill rather than the middle of the
        // LCD: laid over the sleeve it read as a scratch across the artwork.
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(14.dp)
                .hoverable(stripHover, enabled = seekable)
                .onFocusChanged { stripFocused = it.isFocused }
                .then(if (seekable && durationMs > 0L) Modifier.adjustableRange(
                    value = scrub ?: progress(),
                    onValueChange = { currentOnSeek((it * durationMs).toLong()) },
                    onFinished = null,
                    label = DesktopStrings["playback_position", "Playback position"],
                ) else Modifier)
                .pointerInput(seekable, durationMs) {
                    if (!seekable) return@pointerInput
                    // Full width, so the line begins at the sleeve's left edge
                    // and ends at the LCD's right one instead of stopping short
                    // of the artwork it sits under.
                    fun fraction(x: Float) = (x / size.width.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        scrub = fraction(down.position.x)
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            change.consume()
                            scrub = fraction(change.position.x)
                        }
                        scrub?.let { currentOnSeek((it * durationMs).toLong()) }
                        scrub = null
                    }
                }
                .drawBehind {
                    // 2px on the 6px line at rest; 4px dropped to the 5px line
                    // while the pointer is on it — the site's hover growth.
                    val barHeight = (2.dp + 2.dp * focus).toPx()
                    val bottomInset = (6.dp - 1.dp * focus).toPx()
                    val top = size.height - bottomInset - barHeight
                    val width = size.width
                    val base = (scrub ?: progress()).coerceIn(0f, 1f)
                    val fill = base + (1f - base) * mixPulse.cover
                    val radius = androidx.compose.ui.geometry.CornerRadius(barHeight / 2f)
                    drawRoundRect(WebPageQuaternary, Offset(0f, top), Size(width, barHeight), radius)
                    drawRoundRect(Color.White.copy(alpha = mixPulse.alpha(0.64f)), Offset(0f, top), Size(width * fill, barHeight), radius)
                },
        )
    }
}
