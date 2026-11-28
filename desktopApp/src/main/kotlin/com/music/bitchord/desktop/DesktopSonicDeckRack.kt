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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.durationMillis
import com.music.bitchord.playback.EqLayout
import com.music.bitchord.playback.EqualizerPreset
import com.music.bitchord.ui.icons.BitChordIcons
import kotlin.math.roundToInt

/**
 * Right Audio Rack (`320.dp`) from the SonicDeck workstation layout:
 * 1. Winamp-inspired Live Spectrum Analyzer (`STEREO // LIVE`)
 * 2. Graphic Equalizer wired directly to [DesktopEqualizerSettings]
 * 3. Up Next Queue (with quick switch to Lyrics)
 */
@Composable
internal fun DesktopSonicDeckRack(
    isPlaying: Boolean,
    queue: List<Song>,
    queueIndex: Int,
    onJumpToQueue: (Int) -> Unit,
    onOpenFullEqualizer: () -> Unit,
    sidePanel: DesktopSidePanel?,
    onSelectSidePanel: (DesktopSidePanel?) -> Unit,
    lyricsContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val eqEnabled by DesktopEqualizerSettings.enabled.collectAsState()
    val eqBands by DesktopEqualizerSettings.bands.collectAsState()
    val eqPreset by DesktopEqualizerSettings.preset.collectAsState()
    val showingLyrics = sidePanel == DesktopSidePanel.LYRICS

    Column(
        modifier = modifier
            .width(320.dp)
            .fillMaxHeight()
            .background(SonicDeckColors.SurfaceLow)
            .border(1.dp, SonicDeckColors.OutlineVariant)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // 1. Live Spectrum Analyzer
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "SPECTRUM ANALYZER",
                    style = MaterialTheme.typography.labelSmall,
                    color = SonicDeckColors.Outline,
                )
                Text(
                    if (isPlaying) "STEREO // LIVE" else "STEREO // IDLE",
                    style = sonicMonoStyle(
                        size = 11,
                        color = if (isPlaying) SonicDeckColors.Tertiary else SonicDeckColors.Outline,
                    ),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .clip(SonicDeckShapes.Md)
                    .background(SonicDeckColors.SurfaceLowest)
                    .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md)
                    .padding(12.dp),
            ) {
                SonicSpectrumBars(
                    barCount = 16,
                    isPlaying = isPlaying,
                    barSpacing = 4.dp,
                    peakIndices = setOf(5, 11),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // 2. Graphic Equalizer Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SonicDeckShapes.Md)
                .background(SonicDeckColors.SurfaceContainer)
                .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable {
                        DesktopEqualizerSettings.setEnabled(!eqEnabled)
                    },
                ) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (eqEnabled) SonicDeckColors.Tertiary else SonicDeckColors.Outline.copy(alpha = 0.4f)),
                    )
                    Text(
                        "${EqLayout.MANUAL_COUNT}-Band EQ",
                        style = MaterialTheme.typography.labelLarge,
                        color = SonicDeckColors.OnSurface,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    var presetMenuOpen by remember { mutableStateOf(false) }
                    Box {
                        Box(
                            modifier = Modifier
                                .clip(SonicDeckShapes.Sm)
                                .background(SonicDeckColors.SurfaceLowest)
                                .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Sm)
                                .clickable { presetMenuOpen = true }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = sonicPresetLabel(eqPreset),
                                style = sonicMonoStyle(size = 11, color = SonicDeckColors.OnSurface),
                                maxLines = 1,
                            )
                        }
                        DesktopDropdownMenu(
                            expanded = presetMenuOpen,
                            onDismissRequest = { presetMenuOpen = false },
                        ) {
                            listOf(
                                EqualizerPreset.ELECTRONIC,
                                EqualizerPreset.ROCK,
                                EqualizerPreset.SMALL_SPEAKERS,
                                EqualizerPreset.BASS_BOOST,
                                EqualizerPreset.VOCAL,
                                EqualizerPreset.JAZZ,
                                EqualizerPreset.FLAT,
                            ).forEach { preset ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            sonicPresetLabel(preset),
                                            style = sonicMonoStyle(size = 12, color = SonicDeckColors.OnSurface),
                                        )
                                    },
                                    onClick = {
                                        DesktopEqualizerSettings.setEnabled(true)
                                        DesktopEqualizerSettings.setMode(DesktopEqualizerMode.MANUAL)
                                        DesktopEqualizerSettings.setPreset(preset)
                                        presetMenuOpen = false
                                    },
                                )
                            }
                            HorizontalDivider(thickness = 1.dp, color = SonicDeckColors.OutlineVariant)
                            DropdownMenuItem(
                                text = { Text("Full EQ & Tone Pad…") },
                                onClick = {
                                    presetMenuOpen = false
                                    onOpenFullEqualizer()
                                },
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(SonicDeckShapes.Sm)
                            .background(if (eqEnabled) SonicDeckColors.TertiaryContainer else SonicDeckColors.SurfaceLowest)
                            .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Sm)
                            .clickable { DesktopEqualizerSettings.setEnabled(!eqEnabled) }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    ) {
                        Text(
                            if (eqEnabled) "ON" else "OFF",
                            style = sonicMonoStyle(
                                size = 10,
                                color = if (eqEnabled) SonicDeckColors.OnTertiaryContainer else SonicDeckColors.Outline,
                                bold = true,
                            ),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                EqLayout.MANUAL_BANDS_HZ.forEachIndexed { index, hz ->
                    val db = eqBands.getOrElse(index) { 0f }
                    val rounded = db.roundToInt()
                    val fraction = ((db + EqLayout.MANUAL_RANGE_DB) / (EqLayout.MANUAL_RANGE_DB * 2f)).coerceIn(0f, 1f)
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = sonicFreqLabel(hz),
                            style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline),
                            modifier = Modifier.width(44.dp),
                            maxLines = 1,
                        )
                        SonicHardwareSlider(
                            value = fraction,
                            onValueChange = { pos ->
                                if (!eqEnabled) DesktopEqualizerSettings.setEnabled(true)
                                DesktopEqualizerSettings.setMode(DesktopEqualizerMode.MANUAL)
                                val newDb = ((pos * 2f - 1f) * EqLayout.MANUAL_RANGE_DB).roundToInt().toFloat()
                                val updated = eqBands.toMutableList()
                                if (index in updated.indices) {
                                    updated[index] = newDb
                                    DesktopEqualizerSettings.setBands(updated)
                                }
                            },
                            accentColor = if (eqEnabled) SonicDeckColors.Tertiary else SonicDeckColors.Outline,
                            trackColor = SonicDeckColors.SurfaceLowest,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = if (rounded > 0) "+$rounded" else "$rounded",
                            style = sonicMonoStyle(
                                size = 11,
                                color = if (rounded != 0 && eqEnabled) SonicDeckColors.Tertiary else SonicDeckColors.Outline,
                            ),
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(34.dp),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // 3. Up Next Queue / Lyrics Switch
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (showingLyrics) "LYRICS" else "UP NEXT QUEUE",
                        style = MaterialTheme.typography.labelSmall,
                        color = SonicDeckColors.Outline,
                    )
                    Text(
                        text = if (showingLyrics) "QUEUE" else "LYRICS",
                        style = sonicMonoStyle(size = 10, color = SonicDeckColors.Primary),
                        modifier = Modifier
                            .clip(SonicDeckShapes.Sm)
                            .background(SonicDeckColors.SurfaceContainer)
                            .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Sm)
                            .clickable {
                                onSelectSidePanel(if (showingLyrics) DesktopSidePanel.QUEUE else DesktopSidePanel.LYRICS)
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                if (!showingLyrics) {
                    Text(
                        "${queue.size} TRACKS",
                        style = sonicMonoStyle(size = 11, color = SonicDeckColors.Outline),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(SonicDeckShapes.Md)
                    .background(SonicDeckColors.SurfaceLowest)
                    .border(1.dp, SonicDeckColors.OutlineVariant, SonicDeckShapes.Md),
            ) {
                if (showingLyrics) {
                    Box(Modifier.fillMaxSize().padding(4.dp)) {
                        lyricsContent()
                    }
                } else if (queue.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        Text(
                            "Queue is empty",
                            style = MaterialTheme.typography.bodySmall,
                            color = SonicDeckColors.Outline,
                        )
                    }
                } else {
                    LazyColumn(Modifier.fillMaxSize()) {
                        itemsIndexed(queue) { index, song ->
                            val isCurrent = index == queueIndex
                            val hoverSource = remember { MutableInteractionSource() }
                            val hovered by hoverSource.collectIsHoveredAsState()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        when {
                                            isCurrent -> SonicDeckColors.SurfaceHigh
                                            hovered -> SonicDeckColors.SurfaceContainer
                                            else -> Color.Transparent
                                        },
                                    )
                                    .hoverable(hoverSource)
                                    .clickable { onJumpToQueue(index) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "%02d".format(index + 1),
                                    style = sonicMonoStyle(
                                        size = 11,
                                        color = if (isCurrent) SonicDeckColors.Primary else SonicDeckColors.Outline,
                                    ),
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = song.title,
                                        style = if (isCurrent) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
                                        color = if (isCurrent) SonicDeckColors.Primary else SonicDeckColors.OnSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = song.artist,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isCurrent) SonicDeckColors.OnSurfaceVariant else SonicDeckColors.Outline,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = formatSonicDuration(song.durationMillis()),
                                    style = sonicMonoStyle(
                                        size = 11,
                                        color = if (isCurrent) SonicDeckColors.Tertiary else SonicDeckColors.Outline,
                                    ),
                                )
                            }
                            if (index < queue.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = SonicDeckColors.OutlineVariant.copy(alpha = 0.6f))
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun sonicFreqLabel(hz: Float): String = when {
    hz >= 1000f -> {
        val k = hz / 1000f
        if (k % 1f == 0f) "${k.toInt()}KHZ" else "${k}KHZ"
    }
    else -> "${hz.toInt()}HZ"
}

internal fun sonicPresetLabel(preset: EqualizerPreset): String = when (preset) {
    EqualizerPreset.FLAT -> "Flat"
    EqualizerPreset.ELECTRONIC -> "Electronic"
    EqualizerPreset.ROCK -> "Rock"
    EqualizerPreset.SMALL_SPEAKERS -> "Warm Vinyl"
    EqualizerPreset.BASS_BOOST -> "Bass Boost"
    EqualizerPreset.BASS_CUT -> "Bass Cut"
    EqualizerPreset.VOCAL -> "Vocal"
    EqualizerPreset.TREBLE_BOOST -> "Treble+"
    EqualizerPreset.TREBLE_CUT -> "Treble-"
    EqualizerPreset.LOUDNESS -> "Loudness"
    EqualizerPreset.SPOKEN_WORD -> "Spoken"
    EqualizerPreset.HIP_HOP -> "Hip-Hop"
    EqualizerPreset.JAZZ -> "Jazz"
    EqualizerPreset.CLASSICAL -> "Classical"
    EqualizerPreset.ACOUSTIC -> "Acoustic"
    EqualizerPreset.LATE_NIGHT -> "Late Night"
    EqualizerPreset.CUSTOM -> "Custom"
}
