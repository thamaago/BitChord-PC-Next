package com.music.bitchord

import com.music.bitchord.data.stats.Backup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupValidationTest {
    @Test fun unrelatedOrIncompleteJsonCannotBeRestored() {
        listOf("{}", """{"app":"bitchord","version":1}""",
            """{"app":"other","version":1,"settings":{},"listening":[]}""",
            """{"app":"bitchord","version":0,"settings":{},"listening":[]}""",
        ).forEach { text -> assertThrows(Exception::class.java) { Backup.parseBackup(text) } }
    }

    @Test fun anExplicitlyEmptyBackupIsStillValid() {
        val backup = Backup.parseBackup("""{"app":"bitchord","version":1,"settings":{},"listening":[]}""")
        assertEquals(0, backup.listening.size)
        assertEquals(0, backup.settings.size)
    }

    @Test fun invalidMonthsOrPreferenceValuesAreRejectedBeforeRestore() {
        listOf(
            """{"app":"bitchord","version":1,"settings":{},"listening":[{"month":"../../outside"}]}""",
            """{"app":"bitchord","version":1,"settings":{},"listening":[{"month":"2026-11"},{"month":"2026-11"}]}""",
            """{"app":"bitchord","version":1,"settings":{"x":{"type":"int","value":"invalid"}},"listening":[]}""",
        ).forEach { text -> assertThrows(Exception::class.java) { Backup.parseBackup(text) } }
    }

    @Test fun invalidPlaybackSettingsCannotBePersistedByRestore() {
        listOf(
            "\"playback_speed\":{\"type\":\"float\",\"value\":\"0\"}",
            "\"playback_speed\":{\"type\":\"float\",\"value\":\"NaN\"}",
            "\"autoplay\":{\"type\":\"string\",\"value\":\"true\"}",
        ).forEach { setting ->
            assertThrows(Exception::class.java) {
                Backup.parseBackup("""{"app":"bitchord","version":1,"settings":{$setting},"listening":[]}""")
            }
        }
    }
}
