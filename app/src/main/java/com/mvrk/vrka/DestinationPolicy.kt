package com.mvrk.vrka

import android.os.Build
import java.net.URI
import java.util.Locale

/**
 * Destination rules for the declared API range.
 *
 * API 29+ can publish through the scoped `MediaStore.Downloads` collection with no extra
 * permission. API 26-28 would fall back to `MediaStore.Files` on external storage, which
 * needs `WRITE_EXTERNAL_STORAGE`; VRKA does not request that broad permission. Those versions
 * therefore require a user-selected SAF tree before a download is accepted.
 */
internal object DestinationPolicy {
    const val SCOPED_STORAGE_MIN_API = Build.VERSION_CODES.Q

    fun requiresSafDestination(sdkInt: Int): Boolean = sdkInt < SCOPED_STORAGE_MIN_API

    /**
     * @param hasPersistedWritePermission result of checking the persisted URI permission for
     * a non-blank tree URI. Ignored when the tree is blank.
     */
    fun acceptsDestination(
        treeUri: String?,
        sdkInt: Int,
        hasPersistedWritePermission: Boolean,
    ): Boolean = when {
        !treeUri.isNullOrBlank() -> hasPersistedWritePermission
        else -> !requiresSafDestination(sdkInt)
    }

    fun subfolderForUrl(url: String?): String? = sanitizeHost(hostFromUrl(url))

    fun mediaStoreRelativePath(basePath: String, url: String?, autoSubfolder: Boolean): String {
        if (!autoSubfolder) return basePath
        val subfolder = subfolderForUrl(url) ?: return basePath
        return "${basePath.trimEnd('/')}/$subfolder"
    }

    private fun hostFromUrl(url: String?): String? {
        val trimmed = url?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        val candidate = if (trimmed.contains("://")) trimmed else "https://$trimmed"
        return runCatching { URI(candidate).host }.getOrNull()
    }

    internal fun sanitizeHost(rawHost: String?): String? {
        val host = rawHost?.trim().orEmpty()
        if (host.isEmpty()) return null
        if (host.contains('/') || host.contains('\\')) return null
        val filtered = host
            .lowercase(Locale.US)
            .removePrefix("www.")
            .filter { it in 'a'..'z' || it in '0'..'9' || it == '.' || it == '-' }
            .trim('.', '-')
        if (filtered.isEmpty() || filtered == "." || filtered == "..") return null
        return filtered
    }
}
