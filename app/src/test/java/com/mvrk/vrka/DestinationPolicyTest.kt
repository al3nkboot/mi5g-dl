package com.mvrk.vrka

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DestinationPolicyTest {

    @Test
    fun api26To28RequireAValidSafTree() {
        for (api in listOf(26, 27, 28)) {
            assertTrue("API $api", DestinationPolicy.requiresSafDestination(api))
            assertFalse("Blank destination on API $api", DestinationPolicy.acceptsDestination(null, api, false))
            assertFalse(DestinationPolicy.acceptsDestination("", api, false))
            assertTrue(
                "A granted tree is valid on API $api",
                DestinationPolicy.acceptsDestination("content://tree/downloads", api, true),
            )
            assertFalse(
                "A revoked tree must be rejected on API $api",
                DestinationPolicy.acceptsDestination("content://tree/downloads", api, false),
            )
        }
    }

    @Test
    fun api29AndAboveKeepTheDefaultDownloadsDestination() {
        for (api in listOf(29, 30, 33, 34, 36)) {
            assertFalse("API $api", DestinationPolicy.requiresSafDestination(api))
            assertTrue(DestinationPolicy.acceptsDestination(null, api, false))
            assertTrue(DestinationPolicy.acceptsDestination("", api, false))
            assertTrue(DestinationPolicy.acceptsDestination("content://tree/downloads", api, true))
            assertFalse(
                "An explicitly selected but revoked tree is still invalid",
                DestinationPolicy.acceptsDestination("content://tree/downloads", api, false),
            )
        }
    }

    @Test
    fun siteHostBecomesASanitizedSubfolder() {
        assertEquals(
            "youtube.com",
            DestinationPolicy.subfolderForUrl("https://www.YouTube.com/watch?v=abc"),
        )
        assertEquals(
            "m.youtube.com",
            DestinationPolicy.subfolderForUrl("http://m.youtube.com/watch?v=abc"),
        )
        assertEquals("example.com", DestinationPolicy.subfolderForUrl("example.com/video"))
        assertEquals("example.com", DestinationPolicy.sanitizeHost("WWW.Example.COM"))
        assertEquals("a-b.c", DestinationPolicy.sanitizeHost("a-b.c"))
    }

    @Test
    fun unsafeOrEmptyHostsProduceNoSubfolder() {
        assertNull(DestinationPolicy.subfolderForUrl(null))
        assertNull(DestinationPolicy.subfolderForUrl(""))
        assertNull(DestinationPolicy.subfolderForUrl("not a url"))
        assertNull(DestinationPolicy.subfolderForUrl("https://.../video"))
        assertNull(DestinationPolicy.sanitizeHost("."))
        assertNull(DestinationPolicy.sanitizeHost(".."))
        assertNull(DestinationPolicy.sanitizeHost("www."))
        assertNull(DestinationPolicy.sanitizeHost("../../etc"))
        assertNull(DestinationPolicy.sanitizeHost("evil\\path"))
        assertNull(DestinationPolicy.sanitizeHost("evil/path"))
    }

    @Test
    fun relativePathOnlyAppendsASafeSubfolderWhenEnabled() {
        val base = "Download/Mi5G Dl"
        assertEquals(
            "$base/youtube.com",
            DestinationPolicy.mediaStoreRelativePath(base, "https://youtube.com/watch?v=1", true),
        )
        assertEquals(
            base,
            DestinationPolicy.mediaStoreRelativePath(base, "https://youtube.com/watch?v=1", false),
        )
        assertEquals(base, DestinationPolicy.mediaStoreRelativePath(base, null, true))
        assertEquals(base, DestinationPolicy.mediaStoreRelativePath(base, "https://.../x", true))
    }
}
