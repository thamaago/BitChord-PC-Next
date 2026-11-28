package com.music.bitchord.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import com.music.bitchord.ui.icons.BitChordIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object DesktopBackupFileOperations : DesktopBackupOperations {
    override suspend fun export() = withContext(Dispatchers.IO) {
        DesktopVolumeSettings.flush()
        DesktopBackup.export()
    }
    override suspend fun choose() = withContext(Dispatchers.IO) {
        chooseDesktopBackupFile()?.let { DesktopBackupPreview(it.name, DesktopBackupStorage.read(it)) }
    }
    override suspend fun schedule(settings: Map<String, String>) = withContext(Dispatchers.IO) {
        DesktopBackupStorage.schedule(DesktopPersistence().preferences, settings)
    }
}

@Composable
internal fun rememberDesktopBackupActions(onSettingsRestored: () -> Unit): DesktopBackupActions {
    val scope = rememberCoroutineScope()
    val close = rememberUpdatedState(onSettingsRestored)
    return remember(scope) { DesktopBackupActions(scope, DesktopBackupFileOperations) { close.value() } }
}

@Composable
internal fun DesktopBackupSettings(actions: DesktopBackupActions) {
    val state by actions.state.collectAsState()
    SettingsRow(BitChordIcons.Archive,
        DesktopStrings["d_back_up_settings", "Back up settings"],
        if (state.busy) "Working…" else DesktopStrings["d_writes_your_preferences_to_a_json_file", "Writes your preferences to a JSON file in Downloads"],
        onClick = if (state.busy) null else actions::export,
    )
    SettingsRow(BitChordIcons.Archive, "Restore settings", "Select a BitChord JSON backup; review before restoring",
        onClick = if (state.busy) null else actions::choose,
    )
}

/** Mounted at the settings root, outside the scrolling rows, so the scrim covers the full page. */
@Composable
internal fun DesktopBackupDialogs(actions: DesktopBackupActions) {
    val state by actions.state.collectAsState()
    state.preview?.let { DesktopRestoreDialog(it.name, it.settings.size, state.busy, actions::dismissPreview, actions::confirm) }
    state.error?.let { DesktopBackupDialog(it, failed = true, onDismiss = actions::dismissMessage) }
    state.exported?.let {
        DesktopBackupDialog(DesktopStrings.format("d_backup_saved_to", it.absolutePath, fallback = "Saved to %1\$s"),
            failed = false, onDismiss = actions::dismissMessage)
    }
}
