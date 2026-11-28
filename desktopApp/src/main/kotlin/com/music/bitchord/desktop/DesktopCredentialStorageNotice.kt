package com.music.bitchord.desktop

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun DesktopCredentialStorageNotice(modifier: Modifier = Modifier) {
    val available by DesktopCredentials.persistentStorageAvailable.collectAsState()
    val temporary by DesktopCredentials.sessionOnly.collectAsState()
    LaunchedEffect(Unit) { withContext(Dispatchers.IO) { DesktopCredentials.refreshAvailability() } }
    if (available == false || temporary) Text(
        DesktopStrings["d_session_only_sign_in", "Your sign-in lasts until BitChord closes. Sign in again next time."],
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = DesktopSecondary,
    )
}
