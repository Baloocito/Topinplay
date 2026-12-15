package cl.topingames.topinplay.sources

import cl.topingames.topinplay.core.MediaEntry

object M3uParser {
    private val attrRegex = Regex("""([\w-]+)="([^"]*)"""")

    fun parse(text: String): List<MediaEntry> {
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
                    url = line,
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
}
