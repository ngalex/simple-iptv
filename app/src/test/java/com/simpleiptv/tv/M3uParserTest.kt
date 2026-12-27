package com.simpleiptv.tv

import com.simpleiptv.tv.data.parser.M3uParser
import com.simpleiptv.tv.data.parser.ParsedChannel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class M3uParserTest {

    @Test
    fun parsesExtInfPlaylistWithAttributesAndBom() {
        val raw = """
            |﻿ #EXTM3U
            |#EXTINF:-1 tvg-id="n24" tvg-logo="https://example.com/n24.png" group-title="Noticias",Noticias 24 HD
            |https://example.com/live/n24.m3u8
            |#EXTINF:-1,Canal Sin Grupo
            |https://example.com/live/sin-grupo.ts
        """.trimMargin().replace("﻿ ", "\uFEFF")

        val result = M3uParser.parse(raw, fallbackTitle = "Prueba")

        assertFalse(result.isDirectStream)
        assertEquals(2, result.channels.size)

        val first = result.channels[0]
        assertEquals("Noticias 24 HD", first.name)
        assertEquals("Noticias", first.groupTitle)
        assertEquals("https://example.com/n24.png", first.logoUrl)
        assertEquals("n24", first.tvgId)
        assertEquals("https://example.com/live/n24.m3u8", first.url)

        val second = result.channels[1]
        assertEquals("Canal Sin Grupo", second.name)
        assertEquals(ParsedChannel.DEFAULT_GROUP, second.groupTitle)
    }

    @Test
    fun detectsDirectHlsManifest() {
        val hls = """
            |#EXTM3U
            |#EXT-X-VERSION:3
            |#EXT-X-STREAM-INF:BANDWIDTH=1280000,RESOLUTION=1280x720
            |stream_720.m3u8
        """.trimMargin()

        val result = M3uParser.parse(
            content = hls,
            fallbackTitle = "Señal Directa",
            localFilePath = "/data/user/0/com.simpleiptv.tv/files/playlists/direct.m3u8"
        )

        assertTrue(result.isDirectStream)
        assertEquals(1, result.channels.size)
        assertEquals("Señal Directa", result.channels[0].name)
        assertTrue(result.channels[0].url.startsWith("file://"))
    }
}
