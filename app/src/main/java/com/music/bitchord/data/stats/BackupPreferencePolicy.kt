package com.music.bitchord.data.stats

/** Types of persisted keys consumed directly by AppSettings. Unknown keys remain forward-compatible. */
private val booleanKeys = setOf(
    "animated_canvas", "autoplay", "canvas_over_cellular", "discord_advanced_mode",
    "discord_button_1_visible", "discord_button_2_visible", "discord_info_dismissed", "discord_rpc_enabled",
    "discord_show_audio_quality", "discord_use_details", "dolby_atmos", "dont_repeat_suggestions",
    "equalizer_enabled", "equalizer_focused", "export_downloads", "filter_non_music_audio",
    "full_bleed_artwork", "hide_song_status", "hide_volume_bar", "high_performance_mode",
    "lastfm_enabled", "lastfm_now_playing", "lastfm_primary_artist_only", "lastfm_scrobble_enabled",
    "legacy_mesh_gradient", "liquid_glass", "listenbrainz_enabled", "listenbrainz_primary_artist_only",
    "loudness_normalization", "loudness_off_on_speaker", "lyrics_blur", "prefer_music_only",
    "prefer_usb_dac", "prioritize_spotify_canvas", "prioritize_syllable_sync", "reduce_animation",
    "reduce_dynamic_blur", "replay_genres", "show_cache_folder", "show_nerd_stats",
    "shuffle_enabled", "skip_silence", "smart_fade_enabled", "smart_version_alignment",
    "spatial_audio", "spotify_canvas_auto_hide", "stop_on_task_removed", "swipe_to_play_next",
    "synced_lyrics", "wifi_only_downloads",
)
private val floatKeys = setOf(
    "equalizer_balance", "playback_speed", "scrobble_delay_percent",
)
private val intKeys = setOf(
    "crossfade_seconds", "equalizer_tone_x", "equalizer_tone_y", "last_version_code",
    "lyrics_offset_ms", "performance_refresh_rate", "repeat_mode", "scrobble_delay_seconds",
    "scrobble_min_duration", "upgrade_length_slack_seconds",
)
private val longKeys = setOf(
    "audio_cache_limit_bytes",
)
private val stringKeys = setOf(
    "audio_quality", "audio_quality_download", "automix_performance_mode", "detail_song_sorts",
    "discord_activity_name", "discord_activity_type", "discord_avatar", "discord_button_1_text",
    "discord_button_2_text", "discord_name", "discord_status", "discord_username",
    "equalizer_bands", "equalizer_mode", "last_player_screen", "lastfm_api_key",
    "lastfm_endpoint", "lastfm_secret", "lastfm_session_key", "lastfm_username",
    "library_sort", "listenbrainz_token", "local_music_folder_uri", "lyrics_source_order",
    "lyrics_sources", "lyrics_sources_seen", "output_pcm_mode", "paxsenix_api_key",
    "pinned_playlists", "smb_base_path", "smb_host", "smb_share",
    "smb_username", "spotify_spdc_token", "theme_mode", "translation_language",
    "webdav_url", "webdav_username",
)

internal fun validateBackupPreference(key: String, value: Any?) {
    require(value != null && (value !is Float || value.isFinite())) { "Invalid preference value: $key" }
    val validType = when (key) {
        in booleanKeys -> value is Boolean
        in intKeys -> value is Int
        in longKeys -> value is Long
        in floatKeys -> value is Float
        in stringKeys -> value is String
        else -> true
    }
    require(validType) { "Invalid preference type: $key" }
    when (key) {
        "playback_speed" -> require(value is Float && value > 0f) { "Invalid playback speed" }
        "repeat_mode" -> require(value is Int && value in 0..2) { "Invalid repeat mode" }
    }
}
