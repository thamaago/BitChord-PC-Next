package com.music.bitchord.desktop

import org.junit.Assert.*
import org.junit.Test

class DesktopCredentialRepositoryTest {
    private val attributes = mapOf("account" to "dummy")
    private class State {
        var vault: String? = "old-session"
        var legacy = ""
        var tombstone = false
        var writable = true
        var removable = true
        fun repository() = DesktopCredentialRepository(
            lookup = { vault },
            store = { _, value -> if (writable) { vault = value; true } else false },
            remove = { if (removable) { vault = null; true } else false },
            legacy = { legacy }, clearLegacy = { legacy = "" },
            blocked = { tombstone }, setBlocked = { _, value -> tombstone = value },
        )
    }

    @Test fun failedVaultDeleteCannotReviveTheSessionAfterRestart() {
        val state = State().apply { removable = false }
        val repository = state.repository()
        assertEquals("old-session", repository.read("session", attributes))
        repository.write("session", "", attributes)
        assertEquals("old-session", state.vault)
        assertEquals("", repository.read("session", attributes))
        assertEquals("", state.repository().read("session", attributes))
    }

    @Test fun failedReplacementKeepsOnlyTheNewSessionInMemory() {
        val state = State().apply { writable = false; removable = false }
        val repository = state.repository()
        repository.write("session", "new-session", attributes)
        assertEquals("new-session", repository.read("session", attributes))
        assertTrue(repository.sessionOnly.value)
        assertEquals("", state.repository().read("session", attributes))
    }

    @Test fun successfulMigrationPersistsAndRemovesLegacyPlaintext() {
        val state = State().apply { vault = null; legacy = "legacy-session" }
        val repository = state.repository()
        assertEquals("legacy-session", repository.read("session", attributes))
        assertEquals("", state.legacy)
        assertFalse(state.tombstone)
        assertEquals("legacy-session", state.repository().read("session", attributes))
    }
}
