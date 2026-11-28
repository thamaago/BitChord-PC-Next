package com.music.bitchord.desktop

internal enum class DesktopRecoveryAction { RETRY, CANCEL_RESTORE, CHOOSE_BACKUP, EXIT }

/** UI-independent startup state machine. No choice can bypass failed rollback/storage checks. */
internal class DesktopRecoveryController(
    private val recover: () -> Unit,
    private val cancelRestore: () -> Unit,
    private val chooseBackup: () -> Boolean,
    private val prompt: (Exception) -> DesktopRecoveryAction,
) {
    fun run(): Boolean {
        var failure = try { recover(); return true } catch (error: Exception) { error }
        while (true) {
            val action = prompt(failure)
            try {
                when (action) {
                    DesktopRecoveryAction.EXIT -> return false
                    DesktopRecoveryAction.RETRY -> Unit
                    DesktopRecoveryAction.CANCEL_RESTORE -> cancelRestore()
                    DesktopRecoveryAction.CHOOSE_BACKUP -> if (!chooseBackup()) continue
                }
                recover()
                return true
            } catch (error: Exception) { failure = error }
        }
    }
}
