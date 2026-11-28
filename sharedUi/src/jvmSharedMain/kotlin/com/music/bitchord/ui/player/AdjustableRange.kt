package com.music.bitchord.ui.player

import androidx.compose.foundation.focusable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress

/** Keyboard and accessibility interaction for the custom-rendered normalized sliders. */
fun Modifier.adjustableRange(
    value: Float,
    onValueChange: (Float) -> Unit,
    onFinished: (() -> Unit)?,
    label: String,
): Modifier = composed {
    val current by rememberUpdatedState(value.takeIf(Float::isFinite)?.coerceIn(0f, 1f) ?: 0f)
    val change by rememberUpdatedState(onValueChange)
    val finish by rememberUpdatedState(onFinished)
    fun update(requested: Float): Boolean {
        if (!requested.isFinite()) return false
        val next = requested.coerceIn(0f, 1f)
        if (next == current) return false
        change(next)
        finish?.invoke()
        return true
    }
    this.semantics {
        contentDescription = label
        progressBarRangeInfo = ProgressBarRangeInfo(current, 0f..1f)
        setProgress { update(it) }
    }.onKeyEvent { event ->
        val target = when (event.key) {
            Key.DirectionLeft, Key.DirectionDown -> current - 0.02f
            Key.DirectionRight, Key.DirectionUp -> current + 0.02f
            Key.PageDown -> current - 0.1f
            Key.PageUp -> current + 0.1f
            Key.MoveHome -> 0f
            Key.MoveEnd -> 1f
            else -> null
        }
        if (target == null) false else {
            if (event.type == KeyEventType.KeyDown) update(target)
            true
        }
    }.focusable()
}
