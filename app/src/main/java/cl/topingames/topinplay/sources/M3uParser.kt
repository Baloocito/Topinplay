package cl.topingames.topinplay.sources

import cl.topingames.topinplay.core.MediaEntry
import java.net.URI

object M3uParser {
    private val attrRegex = Regex("""([\w-]+)="([^"]*)"""")

    /**
     * Un playlist HLS (master o de segmentos) es un stream directo, no una lista de canales.
     * Se reconoce por sus etiquetas #EXT-X-*.
     */
    fun isHlsPlaylist(text: String): Boolean =
        text.lineSequence().any {
            val l = it.trim()
            l.startsWith("#EXT-X-STREAM-INF") ||
                l.startsWith("#EXT-X-TARGETDURATION") ||
                l.startsWith("#EXT-X-MEDIA-SEQUENCE") ||
                l.startsWith("#EXT-X-MEDIA:")
        }

    /** Si [baseUrl] viene, las rutas relativas se resuelven contra ella. */
    fun parse(text: String, baseUrl: String? = null): List<MediaEntry> {
        val out = mutableListOf<MediaEntry>()
        var name: String? = null
        var logo: String? = null
        var group: String? = null

        for (raw in text.lineSequence()) {
            val line = raw.trim().removePrefix("﻿")
            if (line.isEmpty()) continue

            if (line.startsWith("#EXTINF")) {
                val attrs = attrRegex.findAll(line)
                    .associate { it.groupValues[1].lowercase() to it.groupValues[2] }
                logo = attrs["tvg-logo"]?.ifBlank { null }
                group = attrs["group-title"]?.ifBlank { null }
                val title = line.substringAfterLast(',', "").trim()
                name = title.ifEmpty { attrs["tvg-name"] ?: "Sin nombre" }
            } else if (!line.startsWith("#")) {
                out += MediaEntry(
                    name = name ?: line.substringAfterLast('/'),
                    url = resolve(line, baseUrl),
                    logo = logo,
                    group = group,
                )
                name = null
                logo = null
                group = null
            }
        }
        return out
    }

    private fun resolve(url: String, baseUrl: String?): String {
        if (baseUrl == null || url.contains("://")) return url
        return try {
            URI(baseUrl).resolve(url).toString()
        } catch (e: Exception) {
            url
        }
    }
}
