package com.music.bitchord.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DesktopUpdateCheckerTest {
    private val assets = listOf(
        DesktopUpdateChecker.ReleaseAsset("BitChord-1.9-macos-arm64.dmg", "https://example.test/arm.dmg", "uploaded"),
        DesktopUpdateChecker.ReleaseAsset("BitChord-1.9-macos-x64.dmg", "https://example.test/x64.dmg", "uploaded"),
        DesktopUpdateChecker.ReleaseAsset("BitChord-1.9-windows-x64-setup.exe", "https://example.test/setup.exe", "uploaded"),
        DesktopUpdateChecker.ReleaseAsset("BitChord-1.9-linux-x86_64.AppImage", "https://example.test/linux.AppImage", "uploaded"),
        DesktopUpdateChecker.ReleaseAsset("BitChord-1.9-macos-arm64.dmg", "https://example.test/draft.dmg", "starter"),
    )

    @Test
    fun selectsTheMatchingMacArchitecture() {
        assertEquals("https://example.test/arm.dmg", DesktopUpdateChecker.installerUrl(assets, "Mac OS X", "aarch64"))
        assertEquals("https://example.test/x64.dmg", DesktopUpdateChecker.installerUrl(assets, "macOS", "x86_64"))
    }

    @Test
    fun preservesWindowsAndLinuxAssetPreferences() {
        assertEquals("https://example.test/setup.exe", DesktopUpdateChecker.installerUrl(assets, "Windows 11", "amd64"))
        assertEquals("https://example.test/linux.AppImage", DesktopUpdateChecker.installerUrl(assets, "Linux", "x86_64"))
    }

    @Test
    fun doesNotOfferAssetsForUnsupportedArchitecturesOrUnuploadedFiles() {
        assertNull(DesktopUpdateChecker.installerUrl(assets, "macOS", "ppc"))
        val draftOnly = listOf(DesktopUpdateChecker.ReleaseAsset("BitChord-1.9-macos-arm64.dmg", "https://example.test/draft.dmg", "starter"))
        assertNull(DesktopUpdateChecker.installerUrl(draftOnly, "macOS", "arm64"))
    }
}
