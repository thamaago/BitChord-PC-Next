package com.music.bitchord.desktop

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertNotNull

class DesktopWindowsCryptoTest {

    @Test
    fun `windows source credentials round trip through current user DPAPI`() {
        org.junit.Assume.assumeTrue("Windows runtime test", DesktopPlatform.isWindows)
        val plain = "https://addon.example/private-token".toByteArray()
        val sealed = assertNotNull(DesktopWindowsCrypto.protect(plain))

        assertContentEquals(plain, DesktopWindowsCrypto.unprotect(sealed))
    }
}
