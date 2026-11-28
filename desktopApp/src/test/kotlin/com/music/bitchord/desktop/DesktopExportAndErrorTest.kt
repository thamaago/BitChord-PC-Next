package com.music.bitchord.desktop

import org.junit.Assert.*
import org.junit.Test

class DesktopExportAndErrorTest {
    @Test fun sourceUrlsAndSecretChunksCannotEnterTheBackup() {
        listOf("source_configs", "source_configs.0", "source_configs_dpapi_v1.1", "module_index_url.0", "google_cookie_dummy.0", "credential_blocked_dummy")
            .forEach { assertFalse(it, isBackupPreference(it)) }
        assertTrue(isBackupPreference("audio_quality"))
        assertTrue(isBackupPreference("playlists.0"))
    }

    @Test fun expandedErrorsKeepUsefulContextWithoutPrivateUrlsOrTokens() {
        val message = downloadFailureDetails("HTTP 403 at https://source.example/private-token?api_key=hidden Authorization: Bearer hidden-value")
        assertTrue(message.contains("403"))
        assertTrue(message.contains("source.example"))
        assertFalse(message.contains("private-token"))
        assertFalse(message.contains("hidden"))
    }
}
