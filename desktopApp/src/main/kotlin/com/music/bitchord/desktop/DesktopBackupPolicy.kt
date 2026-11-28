package com.music.bitchord.desktop

import java.util.Locale

/** Source URLs can carry credentials even when their preference key doesn't say token. */
internal fun isBackupPreference(key: String): Boolean {
    if (DesktopPreferenceChunks.isInternalKey(key)) return false
    val root = key.lowercase(Locale.ROOT).replace(Regex("\\.\\d+$"), "")
    if (root in setOf("source_configs", "source_configs_dpapi_v1", "module_index_url", "downloads", "queue", "local_music_folder", "audio_output_device", "presence_install_id", "restore_undo_v1", "restore_pending_v1")) return false
    return listOf("token", "secret", "password", "cookie", "session", "credential", "api_key", "apikey", "auth", "account", "sp_dc")
        .none { it in root }
}
