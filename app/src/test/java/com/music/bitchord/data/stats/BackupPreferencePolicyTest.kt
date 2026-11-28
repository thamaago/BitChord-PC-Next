package com.music.bitchord.data.stats

import org.junit.Assert.assertThrows
import org.junit.Test

class BackupPreferencePolicyTest {
    @Test fun invalidSpeedAndNonFiniteFloatsAreRejected() {
        listOf(0f, -1f, Float.NaN, Float.POSITIVE_INFINITY).forEach { speed ->
            assertThrows(IllegalArgumentException::class.java) { validateBackupPreference("playback_speed", speed) }
        }
        validateBackupPreference("playback_speed", 1.25f)
    }

    @Test fun knownSettingsRequireTheirConsumerTypeAndDomain() {
        assertThrows(IllegalArgumentException::class.java) { validateBackupPreference("autoplay", "true") }
        assertThrows(IllegalArgumentException::class.java) { validateBackupPreference("repeat_mode", 99) }
        assertThrows(IllegalArgumentException::class.java) { validateBackupPreference("playback_speed", 1) }
        validateBackupPreference("autoplay", true)
        validateBackupPreference("repeat_mode", 2)
    }
}
