package com.music.bitchord.desktop

import androidx.compose.ui.input.key.KeyEvent

/** Window-level preview still receives shortcuts when a disposed row leaves no focused child. */
internal object DesktopWindowKeys {
    @Volatile var handler: ((KeyEvent) -> Boolean)? = null
    fun dispatch(event: KeyEvent): Boolean = handler?.invoke(event) ?: false
}
