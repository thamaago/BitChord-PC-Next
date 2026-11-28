package com.music.bitchord.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.io.File

/** Desktop export delegates to logical, filtered, atomically published storage. */
internal object DesktopBackup {
    fun export(): File {
        val directory = File(System.getProperty("user.home"), "Downloads").takeIf { it.isDirectory }
            ?: File(System.getProperty("user.home"))
        return DesktopBackupStorage.export(DesktopPersistence().preferences, directory)
    }
}

internal fun chooseDesktopBackupFile(): File? {
    var selected: File? = null
    val choose = {
        val chooser = javax.swing.JFileChooser().apply {
            dialogTitle = "Restore BitChord settings"
            fileFilter = javax.swing.filechooser.FileNameExtensionFilter("BitChord JSON backup", "json")
        }
        val owner = java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().activeWindow
        if (chooser.showOpenDialog(owner) == javax.swing.JFileChooser.APPROVE_OPTION) selected = chooser.selectedFile
    }
    if (javax.swing.SwingUtilities.isEventDispatchThread()) choose()
    else javax.swing.SwingUtilities.invokeAndWait(choose)
    return selected
}

@Composable
internal fun DesktopRestoreDialog(name: String, count: Int, busy: Boolean, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    DesktopDialogPanel(onDismiss = onDismiss, maxWidth = 440, popup = true) {
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Restore settings?", style = MaterialTheme.typography.titleLarge)
            Text("$name contains $count settings. This replaces backed-up preferences, playlists, favorites and history. Accounts, downloaded files and device settings are preserved.")
            Text("BitChord will close. Open it again to apply the backup before playback starts.")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") }
                TextButton(onClick = onConfirm, enabled = !busy) { Text(if (busy) "Saving…" else "Restore and close") }
            }
        }
    }
}

/** The small confirmation after a backup, carrying the path it was written to. */
@Composable
internal fun DesktopBackupDialog(message: String, failed: Boolean, onDismiss: () -> Unit) {
    DesktopDialogPanel(onDismiss = onDismiss, maxWidth = 440, popup = true) {
        Column(
            Modifier.padding(horizontal = panelInset(22.dp), vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                if (failed) DesktopStrings["d_settings_operation_failed", "Settings operation failed"] else DesktopStrings["d_backup_saved", "Backup saved"],
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(message, color = DesktopSecondary, style = MaterialTheme.typography.bodySmall)
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text(DesktopStrings["done", "Done"], color = DesktopAccent) }
            }
        }
    }
}
