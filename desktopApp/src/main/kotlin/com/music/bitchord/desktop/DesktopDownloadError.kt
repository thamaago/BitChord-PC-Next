package com.music.bitchord.desktop

/** Details may come from a third-party source; don't display private URLs or auth values. */
internal fun downloadFailureDetails(reason: String): String = reason
    .replace(Regex("https?://[^\\s]+", RegexOption.IGNORE_CASE)) { match ->
        runCatching {
            val uri = java.net.URI(match.value)
            "${uri.scheme}://${uri.host ?: "source"}/…"
        }.getOrDefault("[source URL]")
    }
    .replace(Regex("\\bbearer\\s+[^\\s,;]+", RegexOption.IGNORE_CASE), "Bearer [redacted]")
    .replace(Regex("\\b(bearer|token|api[_-]?key|password|authorization)\\s*[:=]?\\s*[^\\s,;]+", RegexOption.IGNORE_CASE), "$1 [redacted]")
