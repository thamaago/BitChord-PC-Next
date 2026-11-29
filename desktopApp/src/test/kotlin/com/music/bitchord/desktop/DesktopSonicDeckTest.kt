package com.music.bitchord.desktop

import com.music.bitchord.data.model.Song
import com.music.bitchord.playback.EqualizerPreset
import kotlin.test.Test
import kotlin.test.assertEquals

class DesktopSonicDeckTest {

    @Test
    fun sortSonicTracksSortsByTitleArtistAlbumAndTime() {
        val songs = listOf(
            Song(videoId = "1", title = "Solaris Overdrive", artist = "Kaito", thumbnailUrl = null, albumName = "Neon Horizon", durationText = "4:18", fromAutoplay = false),
            Song(videoId = "2", title = "Cassette Rain", artist = "Mina", thumbnailUrl = null, albumName = "Velvet Echoes", durationText = "3:54", fromAutoplay = false),
            Song(videoId = "3", title = "Alpha Wave", artist = "Aether", thumbnailUrl = null, albumName = "Circuit", durationText = "5:12", fromAutoplay = false),
        )
        assertEquals(
            listOf("Alpha Wave", "Cassette Rain", "Solaris Overdrive"),
            sortSonicTracks(songs, SonicTrackSortColumn.TITLE, ascending = true).map { it.title },
        )
        assertEquals(
            listOf("Aether", "Kaito", "Mina"),
            sortSonicTracks(songs, SonicTrackSortColumn.ARTIST, ascending = true).map { it.artist },
        )
        assertEquals(
            listOf("5:12", "4:18", "3:54"),
            sortSonicTracks(songs, SonicTrackSortColumn.TIME, ascending = false).map { it.durationText },
        )
    }

    @Test
    fun formatSonicDurationAndCodecBadgeProduceMonospaceTelemetry() {
        assertEquals("01:42", formatSonicDuration(102_000L))
        assertEquals("04:18", formatSonicDuration(258_000L))
        assertEquals("00:00", formatSonicDuration(0L))

        val (codec, rate) = formatSonicCodecBadge(
            DesktopStreamFormat(codec = "FLAC", kbps = 982, sampleRateHz = 44100, bitDepth = 24),
        )
        assertEquals("FLAC 982 KBPS", codec)
        assertEquals("24-BIT // 44.1 KHZ", rate)
    }

    @Test
    fun sonicFreqAndPresetLabelsMatchHardwareRack() {
        assertEquals("60HZ", sonicFreqLabel(60f))
        assertEquals("1KHZ", sonicFreqLabel(1000f))
        assertEquals("2.5KHZ", sonicFreqLabel(2500f))
        assertEquals("Electronic", sonicPresetLabel(EqualizerPreset.ELECTRONIC))
        assertEquals("Warm Vinyl", sonicPresetLabel(EqualizerPreset.SMALL_SPEAKERS))
        assertEquals("Flat", sonicPresetLabel(EqualizerPreset.FLAT))
    }

    @Test
    fun sonicDeckWorkstationTabsAndWindowMiniModeCallbacksMatchStitchSpec() {
        val scheme = desktopColorScheme()
        assertEquals(SonicDeckColors.Background, scheme.background)
        assertEquals(SonicDeckColors.PrimaryContainer, scheme.primaryContainer)
        assertEquals(SonicDeckColors.Tertiary, scheme.tertiary)

        assertEquals(
            listOf("All", "Lossless", "YouTube Music", "Local"),
            SonicCatalogSourceFilter.entries.map { it.label },
        )
        assertEquals(
            listOf("All Files", "Offline Cache", "Local Disk"),
            SonicStorageFilter.entries.map { it.label },
        )
        assertEquals(
            listOf("All History", "Lossless", "YouTube Music"),
            SonicHistoryFilter.entries.map { it.label },
        )

        var recordedMini: Pair<Boolean, Boolean>? = null
        val actions = DesktopWindowActions(
            minimize = {},
            toggleMaximize = {},
            close = {},
            setMiniMode = { mini, shaded -> recordedMini = mini to shaded },
        )
        actions.setMiniMode?.invoke(true, true)
        assertEquals(true to true, recordedMini)
    }
}
