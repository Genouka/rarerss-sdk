package com.genouka.rarerss.api

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RareRssWireTest {

    @Test
    fun `ok envelope round trips feed info`() {
        val feed = RssFeedInfo(
            id = "f1",
            title = "",
            url = "https://example.com/feed.xml",
            group = "tech",
            lastFetchedAt = 123L,
        )
        val raw = RareRssWire.ok(RssFeedInfo.serializer(), feed)
        val decoded = RareRssWire.decode(RssFeedInfo.serializer(), raw)
        assertEquals(feed, decoded)
        assertEquals("https://example.com/feed.xml", decoded.displayTitle)
    }

    @Test
    fun `error envelope throws with host code and message`() {
        val raw = RareRssWire.error(RareRssApiContract.RESULT_CONSENT_REQUIRED, "需要同意")
        val error = runCatching { RareRssWire.decode(RssFeedInfo.serializer(), raw) }.exceptionOrNull()
        assertTrue(error is RareRssException)
        error as RareRssException
        assertEquals(RareRssApiContract.RESULT_CONSENT_REQUIRED, error.code)
        assertEquals("需要同意", error.message)
    }

    @Test
    fun `decode data handles null and validates result code`() {
        val ok = RareRssWire.decodeEnvelope(RareRssWire.ok())
        assertNull(RareRssWire.decodeData(RssFeedInfo.serializer(), ok))
        assertTrue(RareRssApiContract.permissionFor(RareRssApiContract.CAPABILITY_SCHEDULE) ==
            RareRssApiContract.PERMISSION_MANAGE_SCHEDULES)
        assertNull(RareRssApiContract.permissionFor("unknown"))
        assertFalse(RareRssApiContract.allPermissions().isEmpty())
    }

    @Test
    fun `string list request decoding tolerates blank and rejects malformed`() {
        assertEquals(emptyList<String>(), RareRssWire.decodeStringList(null))
        assertEquals(emptyList<String>(), RareRssWire.decodeStringList(""))
        val json = RareRssWire.encode(ListSerializer(String.serializer()), listOf("a", "b"))
        assertEquals(listOf("a", "b"), RareRssWire.decodeStringList(json))
        assertTrue(runCatching { RareRssWire.decodeStringList("{") }.isFailure)
    }
}
