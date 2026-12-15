package cl.topingames.topinplay.sources

import cl.topingames.topinplay.core.MediaEntry
import cl.topingames.topinplay.data.SourceEntity
import org.json.JSONArray
import org.json.JSONObject

/**
 * API propia: la URL devuelve un arreglo JSON, o un objeto con "items" (o "channels").
 * Cada elemento: name|title, url|stream, logo|image|poster, group|category.
 */
class JsonApiProvider : SourceProvider {
    override suspend fun load(source: SourceEntity): List<MediaEntry> {
        val text = Http.get(source.location).trim()
        val array: JSONArray = if (text.startsWith("[")) {
            JSONArray(text)
        } else {
            val obj = JSONObject(text)
            obj.optJSONArray("items")
                ?: obj.optJSONArray("channels")
                ?: throw IllegalStateException("El JSON debe ser una lista o tener \"items\"")
        }

        val out = mutableListOf<MediaEntry>()
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            val url = o.str("url", "stream") ?: continue
            out += MediaEntry(
                name = o.str("name", "title") ?: url,
                url = url,
                logo = o.str("logo", "image", "poster"),
                group = o.str("group", "category"),
            )
        }
        return out
    }
}
