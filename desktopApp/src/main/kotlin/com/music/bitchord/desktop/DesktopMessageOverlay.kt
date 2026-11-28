package com.music.bitchord.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Always mounted at window level, including while Now Playing is closed. */
@Composable
internal fun DesktopMessageOverlay() {
    val message by DesktopPlayerHost.messages.collectAsState()
    LaunchedEffect(message) {
        if (message != null) {
            delay(4_000)
            DesktopPlayerHost.messages.compareAndSet(message, null)
        }
    }
    message?.let { text ->
        Box(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 36.dp)) {
            Text(
                text, color = Color.White, style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.88f))
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            )
        }
    }
}
