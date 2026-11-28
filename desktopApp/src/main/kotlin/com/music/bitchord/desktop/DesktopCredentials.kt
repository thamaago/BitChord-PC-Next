package com.music.bitchord.desktop

import com.music.bitchord.download.downloadStorageKey
import kotlinx.coroutines.flow.MutableStateFlow

/** OS-backed secrets with a durable revocation marker and a session-only fallback. */
internal object DesktopCredentials {
    private val persistence by lazy { DesktopPersistence() }
    private fun attributesFor(key: String) = mapOf("application" to "bitchord", "credential" to key)
    private fun blockedKey(key: String) = "credential_blocked_${downloadStorageKey(key)}"
    private val repository by lazy {
        DesktopCredentialRepository(
            lookup = { DesktopSecretStore.lookup(it)?.toString(Charsets.UTF_8) },
            store = { attributes, value -> DesktopSecretStore.store("BitChord credential", attributes, value.toByteArray(Charsets.UTF_8)) },
            remove = DesktopSecretStore::remove,
            legacy = { persistence.string(it) },
            clearLegacy = { DesktopPreferenceChunks.remove(persistence.preferences, it) },
            blocked = { persistence.boolean(blockedKey(it), false) },
            setBlocked = { key, blocked ->
                persistence.preferences.putBoolean(blockedKey(key), blocked)
                persistence.preferences.flush()
            },
        )
    }
    val sessionOnly get() = repository.sessionOnly
    val persistentStorageAvailable = MutableStateFlow<Boolean?>(null)
    fun refreshAvailability() { persistentStorageAvailable.value = DesktopSecretStore.isAvailable() }
    fun read(key: String, attributes: Map<String, String> = attributesFor(key)) = repository.read(key, attributes)
    fun write(key: String, value: String, attributes: Map<String, String> = attributesFor(key)) = repository.write(key, value, attributes)
}
