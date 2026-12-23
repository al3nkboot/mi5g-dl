package com.mvrk.vrka

import java.net.URI
import java.util.Collections
import java.util.Locale

internal object ClipboardUrlPolicy {
    fun extract(text: String?): String? {
        val trimmed = text?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        if (trimmed.any { it.isWhitespace() }) return null
        if (trimmed.any { it == '<' || it == '>' }) return null
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase(Locale.US) ?: return null
        if (scheme != "http" && scheme != "https") return null
        if (uri.host.isNullOrBlank()) return null
        return trimmed
    }
}

internal object ClipboardPromptSession {
    private val prompted = Collections.synchronizedSet(mutableSetOf<String>())

    fun markPrompted(url: String): Boolean = prompted.add(url)
}
