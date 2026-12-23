package com.mvrk.vrka

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ClipboardUrlPolicyTest {

    @Test
    fun plainHttpUrlsAreTrimmedAndAccepted() {
        assertEquals(
            "https://example.com/watch?v=1",
            ClipboardUrlPolicy.extract("  https://example.com/watch?v=1 \n"),
        )
        assertEquals("http://example.com", ClipboardUrlPolicy.extract("http://example.com"))
        assertEquals("HTTPS://EXAMPLE.COM/a", ClipboardUrlPolicy.extract("HTTPS://EXAMPLE.COM/a"))
    }

    @Test
    fun nonUrlAndNonHttpTextIsRejected() {
        assertNull(ClipboardUrlPolicy.extract(null))
        assertNull(ClipboardUrlPolicy.extract(""))
        assertNull(ClipboardUrlPolicy.extract("   "))
        assertNull(ClipboardUrlPolicy.extract("not a url"))
        assertNull(ClipboardUrlPolicy.extract("javascript:alert(1)"))
        assertNull(ClipboardUrlPolicy.extract("ftp://example.com/file"))
        assertNull(ClipboardUrlPolicy.extract("https://"))
        assertNull(ClipboardUrlPolicy.extract("https://example.com/a b"))
    }

    @Test
    fun htmlMarkupIsRejected() {
        assertNull(ClipboardUrlPolicy.extract("<a href=\"https://example.com\">link</a>"))
        assertNull(ClipboardUrlPolicy.extract("https://example.com/<b>bold</b>"))
    }
}
