package cl.topingames.topinplay.sources

import cl.topingames.topinplay.core.MediaEntry
import cl.topingames.topinplay.data.SourceEntity
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.UUID

/** Subsonic y compatibles (Navidrome, Airsonic, etc.). Autenticación por token + salt. */
class SubsonicProvider : SourceProvider {
    override suspend fun load(source: SourceEntity): List<MediaEntry> {
        val server = source.location.trimEnd('/')
        val salt = UUID.randomUUID().toString().replace("-", "").take(12)
        val token = md5(source.secret.orEmpty() + salt)
        val user = URLEncoder.encode(source.username.orEmpty(), "UTF-8")
        val auth = "u=$user&t=$token&s=$salt&v=1.16.1&c=topinplay"

        // query="" devuelve todo en Navidrome; otros servidores pueden devolver menos.
        val url = "$server/rest/search3?$auth&f=json&query=%22%22" +
            "&songCount=1000&artistCount=0&albumCount=0"
        val response = JSONObject(Http.get(url)).getJSONObject("subsonic-response")
        if (response.optString("status") != "ok") {
            val message = response.optJSONObject("error")?.optString("message")
            throw IllegalStateException(message ?: "Error del servidor Subsonic")
        }

        val songs = response.optJSONObject("searchResult3")?.optJSONArray("song") ?: JSONArray()
        val out = mutableListOf<MediaEntry>()
        for (i in 0 until songs.length()) {
            val o = songs.optJSONObject(i) ?: continue
            val id = o.str("id") ?: continue
            val cover = o.str("coverArt")
            out += MediaEntry(
                name = o.str("title") ?: id,
                url = "$server/rest/stream?id=$id&$auth",
                logo = cover?.let { "$server/rest/getCoverArt?id=$it&size=300&$auth" },
                group = o.str("artist"),
            )
        }
        return out
    }

    private fun md5(text: String): String =
        MessageDigest.getInstance("MD5")
            .digest(text.toByteArray())
            .joinToString("") { "%02x".format(it) }
}
