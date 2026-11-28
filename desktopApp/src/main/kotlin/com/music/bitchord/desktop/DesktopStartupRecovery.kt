package com.music.bitchord.desktop

import java.util.prefs.Preferences
import javax.swing.JOptionPane
import javax.swing.SwingUtilities

/** Runs before Compose/player services; all dialogs use the Swing event thread. */
internal object DesktopStartupRecovery {
    private fun <T> dialog(action: () -> T): T {
        if (SwingUtilities.isEventDispatchThread()) return action()
        var result: T? = null
        SwingUtilities.invokeAndWait { result = action() }
        @Suppress("UNCHECKED_CAST")
        return result as T
    }

    fun run(preferences: Preferences): Boolean = DesktopRecoveryController(
        recover = { DesktopBackupStorage.recover(preferences) },
        cancelRestore = { DesktopBackupStorage.cancelPendingRestore(preferences) },
        chooseBackup = {
            val file = chooseDesktopBackupFile()
            if (file == null) false else {
                val values = DesktopBackupStorage.read(file)
                val confirmed = dialog {
                    JOptionPane.showConfirmDialog(null,
                        "${file.name}\n${values.size} settings will replace portable preferences, playlists, favorites and history.\n" +
                            "Accounts and downloaded audio are preserved. Apply this backup now?",
                        "Choose another backup", JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.OK_OPTION
                }
                if (confirmed) {
                    // schedule() atomically replaces the request. Keep any undo journal so a prior
                    // interrupted restore first returns to its baseline before applying this backup.
                    DesktopBackupStorage.schedule(preferences, values)
                }
                confirmed
            }
        },
        prompt = { failure ->
            val selection = dialog {
                JOptionPane.showOptionDialog(null,
                    "Settings recovery could not finish. Your recovery journal is retained.\n" +
                        "Retry after fixing storage access, cancel the pending restore, or select another backup.\n" +
                        "Canceling first restores the previous snapshot when an undo journal is available.\n\n" +
                        (failure.message ?: failure.javaClass.simpleName),
                    "BitChord settings recovery", JOptionPane.DEFAULT_OPTION, JOptionPane.ERROR_MESSAGE, null,
                    arrayOf("Retry", "Cancel pending restore", "Choose backup…", "Exit"), "Retry")
            }
            when (selection) {
                0 -> DesktopRecoveryAction.RETRY
                1 -> DesktopRecoveryAction.CANCEL_RESTORE
                2 -> DesktopRecoveryAction.CHOOSE_BACKUP
                else -> DesktopRecoveryAction.EXIT
            }
        },
    ).run()
}
