package com.opendash.browser

import com.opendash.browser.model.START_PAGE_URL
import com.opendash.browser.model.SearchEngine
import com.opendash.browser.model.UrlNormalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UrlNormalizerTest {
    @Test
    fun blankReturnsStartPage() {
        assertEquals(START_PAGE_URL, UrlNormalizer.normalizeInput("   "))
    }

    @Test
    fun preservesHttpsUrl() {
        assertEquals("https://www.netflix.com/browse", UrlNormalizer.normalizeInput("https://www.netflix.com/browse"))
    }

    @Test
    fun prefixesBareDomainWithHttps() {
        assertEquals("https://primevideo.com", UrlNormalizer.normalizeInput("primevideo.com"))
    }

    @Test
    fun prefixesLocalhostWithHttp() {
        assertEquals("http://localhost:8096", UrlNormalizer.normalizeInput("localhost:8096"))
    }

    @Test
    fun convertsSearchQuery() {
        assertEquals(
            "https://duckduckgo.com/?q=android+auto",
            UrlNormalizer.normalizeInput("android auto", SearchEngine.DUCKDUCKGO)
        )
    }

    @Test
    fun extractsNormalizedHost() {
        assertEquals("netflix.com", UrlNormalizer.extractHost("https://www.netflix.com/watch/123"))
        assertNull(UrlNormalizer.extractHost(START_PAGE_URL))
    }
}
