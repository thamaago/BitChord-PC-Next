package com.music.bitchord.desktop

import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class DesktopBackupPreview(val name: String, val settings: Map<String, String>)
internal data class DesktopBackupUiState(
    val busy: Boolean = false,
    val preview: DesktopBackupPreview? = null,
    val exported: File? = null,
    val error: String? = null,
)

internal interface DesktopBackupOperations {
    suspend fun export(): File
    suspend fun choose(): DesktopBackupPreview?
    suspend fun schedule(settings: Map<String, String>)
}

/** Preview never writes settings. Scheduling must succeed before the caller can close the app. */
internal class DesktopBackupActions(
    private val scope: CoroutineScope,
    private val operations: DesktopBackupOperations,
    private val onSettingsRestored: () -> Unit,
) {
    private val mutableState = MutableStateFlow(DesktopBackupUiState())
    val state = mutableState.asStateFlow()

    private fun begin(confirm: Boolean = false): DesktopBackupUiState? {
        while (true) {
            val current = mutableState.value
            if (current.busy || (confirm && current.preview == null) || (!confirm && current.preview != null)) return null
            if (mutableState.compareAndSet(current, current.copy(busy = true, error = null, exported = null))) return current
        }
    }

    private fun operation(action: suspend () -> Unit) {
        scope.launch {
            try { action() }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (failure: Exception) { mutableState.update { it.copy(error = failure.message ?: failure.javaClass.simpleName) } }
            finally { mutableState.update { it.copy(busy = false) } }
        }
    }

    fun export() {
        begin() ?: return
        operation { val file = operations.export(); mutableState.update { it.copy(exported = file) } }
    }

    fun choose() {
        begin() ?: return
        operation { val preview = operations.choose(); mutableState.update { it.copy(preview = preview) } }
    }

    fun confirm() {
        val preview = begin(confirm = true)?.preview ?: return
        operation {
            operations.schedule(preview.settings)
            mutableState.update { it.copy(preview = null) }
            onSettingsRestored()
        }
    }

    fun dismissPreview() { mutableState.update { if (it.busy) it else it.copy(preview = null) } }
    fun dismissMessage() { mutableState.update { it.copy(exported = null, error = null) } }
}
