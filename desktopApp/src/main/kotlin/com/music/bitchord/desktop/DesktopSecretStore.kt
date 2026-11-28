package com.music.bitchord.desktop

import com.music.bitchord.desktop.secrets.SecretServiceApi
import org.freedesktop.dbus.DBusPath
import org.freedesktop.dbus.connections.impl.DBusConnection
import org.freedesktop.dbus.connections.impl.DBusConnectionBuilder
import org.freedesktop.dbus.types.Variant
import java.util.Base64
import java.util.prefs.Preferences
import com.music.bitchord.download.downloadStorageKey

/** The platform's own password store, for the credentials this app holds. */
internal object DesktopSecretStore {
    private val windowsPreferences by lazy {
        Preferences.userRoot().node("com.music.bitchord.desktop/credentials")
    }
    private fun windowsKey(attributes: Map<String, String>) = downloadStorageKey(
        attributes.toSortedMap().entries.joinToString("\n") { "${it.key.length}:${it.key}${it.value.length}:${it.value}" },
    )

    /** Plain-text transport. */
    private const val PLAIN = "plain"

    private const val DEFAULT_COLLECTION = "/org/freedesktop/secrets/aliases/default"

    /** Runs [block] with an open Secret Service session, or returns null. */
    private fun <T> withService(
        block: (DBusConnection, SecretServiceApi.Service, DBusPath) -> T?,
    ): T? = runCatching {
        DBusConnectionBuilder.forSessionBus().withShared(false).build().use { connection ->
            val service = connection.getRemoteObject(
                SecretServiceApi.BUS_NAME,
                SecretServiceApi.SERVICE_PATH,
                SecretServiceApi.Service::class.java,
            )
            val session = service.OpenSession(PLAIN, Variant("")).session
            block(connection, service, session)
        }
    }.getOrElse {
        DesktopTrackLog.log("secret store unavailable: ${it.message}")
        null
    }

    /** The first secret stored under [attributes], as bytes. */
    fun lookup(attributes: Map<String, String>): ByteArray? {
        if (DesktopPlatform.isWindows) return runCatching {
            DesktopPreferenceChunks.read(windowsPreferences, windowsKey(attributes))
                ?.let { Base64.getDecoder().decode(it) }?.let(DesktopWindowsCrypto::unprotect)
        }.getOrNull()
        if (!DesktopPlatform.isLinux) return null
        return withService { _, service, session ->
            val found = service.SearchItems(attributes)
            val items = buildList {
                addAll(found.unlocked)
                if (found.locked.isNotEmpty()) {
                    runCatching { service.Unlock(found.locked) }.getOrNull()?.let { addAll(it.unlocked) }
                }
            }
            if (items.isEmpty()) return@withService null
            service.GetSecrets(items, session).values.firstOrNull()?.value
        }
    }

    /** Stores [secret] under [attributes], replacing whatever was there. */
    fun store(label: String, attributes: Map<String, String>, secret: ByteArray): Boolean {
        if (DesktopPlatform.isWindows) return runCatching {
            val sealed = DesktopWindowsCrypto.protect(secret) ?: return false
            DesktopPreferenceChunks.write(windowsPreferences, windowsKey(attributes), Base64.getEncoder().encodeToString(sealed))
            windowsPreferences.flush()
            true
        }.getOrDefault(false)
        if (!DesktopPlatform.isLinux) return false
        return withService { connection, service, session ->
            val collection = runCatching { service.ReadAlias("default")?.path }
                .getOrNull()
                ?.takeIf { it.isNotBlank() && it != "/" }
                ?: DEFAULT_COLLECTION
            val properties = mapOf<String, Variant<*>>(
                "org.freedesktop.Secret.Item.Label" to Variant(label),
                "org.freedesktop.Secret.Item.Attributes" to Variant(attributes, "a{ss}"),
            )
            val item = connection.getRemoteObject(
                SecretServiceApi.BUS_NAME,
                collection,
                SecretServiceApi.Collection::class.java,
            )
            item.CreateItem(
                properties,
                SecretServiceApi.Secret(session, ByteArray(0), secret, "text/plain; charset=utf8"),
                true,
            )
            true
        } ?: false
    }

    /** Forgets everything stored under [attributes]. */
    fun remove(attributes: Map<String, String>): Boolean {
        if (DesktopPlatform.isWindows) return runCatching {
            DesktopPreferenceChunks.remove(windowsPreferences, windowsKey(attributes))
            windowsPreferences.flush()
            true
        }.getOrDefault(false)
        if (!DesktopPlatform.isLinux) return false
        return withService { connection, service, _ ->
            val found = service.SearchItems(attributes)
            (found.unlocked + found.locked).all { path ->
                runCatching {
                    connection.getRemoteObject(
                        SecretServiceApi.BUS_NAME,
                        path.path,
                        SecretServiceApi.Item::class.java,
                    ).Delete()
                }.isSuccess
            }
        } ?: false
    }

    /** Whether a store is actually reachable, for the settings screen to say so. */
    fun isAvailable(): Boolean = when {
        DesktopPlatform.isWindows -> DesktopWindowsCrypto.protect(byteArrayOf(1)) != null
        DesktopPlatform.isLinux -> withService { _, _, _ -> true } == true
        else -> false
    }
}
