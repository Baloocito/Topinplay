package cl.topingames.topinplay.sources

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class M3uParserTest {
    @Test
    fun parsesEntriesWithAttributes() {
        val text = """
            #EXTM3U
            #EXTINF:-1 tvg-logo="http://x/logo.png" group-title="Noticias",Canal Uno
            http://example.com/uno.m3u8
            #EXTINF:-1,Canal Dos
            http://example.com/dos.m3u8
        """.trimIndent()

        val items = M3uParser.parse(text)

        assertEquals(2, items.size)
        assertEquals("Canal Uno", items[0].name)
        assertEquals("http://example.com/uno.m3u8", items[0].url)
        assertEquals("http://x/logo.png", items[0].logo)
        assertEquals("Noticias", items[0].group)
        assertEquals("Canal Dos", items[1].name)
        assertNull(items[1].logo)
        assertNull(items[1].group)
    }

    @Test
    fun urlWithoutExtinfUsesLastPathSegmentAsName() {
        val items = M3uParser.parse("http://example.com/path/video.mp4")
        assertEquals(1, items.size)
        assertEquals("video.mp4", items[0].name)
    }
}
