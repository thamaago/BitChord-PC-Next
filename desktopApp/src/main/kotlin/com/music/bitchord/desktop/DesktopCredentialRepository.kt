package com.music.bitchord.desktop

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** A persistent tombstone prevents a failed vault mutation from reviving an older session. */
internal class DesktopCredentialRepository(
    private val lookup: (Map<String, String>) -> String?,
    private val store: (Map<String, String>, String) -> Boolean,
    private val remove: (Map<String, String>) -> Boolean,
    private val legacy: (String) -> String,
    private val clearLegacy: (String) -> Unit,
    private val blocked: (String) -> Boolean,
    private val setBlocked: (String, Boolean) -> Unit,
) {
    private val memory = HashMap<String, String>()
    private val temporary = HashSet<String>()
    private val _sessionOnly = MutableStateFlow(false)
    val sessionOnly: StateFlow<Boolean> = _sessionOnly

    @Synchronized fun read(key: String, attributes: Map<String, String>): String {
        memory[key]?.let { return it }
        if (blocked(key)) return ""
        lookup(attributes)?.takeIf(String::isNotBlank)?.let {
            memory[key] = it
            clearLegacy(key)
            return it
        }
        return legacy(key).also { if (it.isNotBlank()) write(key, it, attributes) }
    }

    @Synchronized fun write(key: String, value: String, attributes: Map<String, String>) {
        // Durable before Delete/Store: neither API is guaranteed to succeed.
        setBlocked(key, true)
        if (value.isBlank()) {
            memory.remove(key)
            temporary.remove(key)
            remove(attributes) // Keep the tombstone even if removal fails.
        } else {
            memory[key] = value
            if (store(attributes, value)) {
                setBlocked(key, false)
                temporary.remove(key)
            } else {
                temporary.add(key)
                remove(attributes)
            }
        }
        clearLegacy(key)
        _sessionOnly.value = temporary.isNotEmpty()
    }
}
