package io.github.advaithsrinivas05.banyan.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LinksTest {
    @Test
    fun buildsProfileLinksAndKeepsPastedOnes() {
        assertEquals("https://instagram.com/asha.r", socialUrl("Instagram", " @asha.r "))
        assertEquals("https://x.com/asha", socialUrl("X", "asha"))
        assertEquals("https://example.com/me", socialUrl("Custom", "https://example.com/me"))
        assertNull(socialUrl("Mastodon", "asha"))
        assertNull(socialUrl("Instagram", "@"))
    }

    @Test
    fun whatsAppUsesDigitsOnly() {
        assertEquals("https://wa.me/919845012345", whatsAppUrl("+91 98450 12345"))
        assertNull(whatsAppUrl("12"))
    }
}
