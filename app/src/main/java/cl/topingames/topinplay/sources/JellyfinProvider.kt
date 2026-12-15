package cl.topingames.topinplay.sources

import cl.topingames.topinplay.core.MediaEntry
import cl.topingames.topinplay.data.SourceEntity
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

class JellyfinProvider : SourceProvider {
    override suspend fun load(source: SourceEntity): List<MediaEntry> {
        val server = source.location.trimEnd('/')
        val clientInfo = "MediaBrowser Client=\"Topinplay\", Device=\"Android\", " +
            "DeviceId=\"topinplay-android\", Version=\"0.1\""

        val body = JSONObject()
            .put("Username", source.username.orEmpty())
            .put("Pw", source.secret.orEmpty())
            .toString()
            .toRequestBody("application/json".toMediaType())
        val login = JSONObject(
            Http.send(
                Request.Builder()
                    .url("$server/Users/AuthenticateByName")
                    .header("Authorization", clientInfo)
                    .header("X-Emby-Authorization", clientInfo)
                    .post(body)
                    .build(),
            ),
        )
        val token = login.getString("AccessToken")
        val userId = login.getJSONObject("User").getString("Id")

        val query = "Recursive=true&IncludeItemTypes=Movie,Episode,Audio&SortBy=SortName&Limit=5000"
        val items = JSONObject(
            Http.get("$server/Users/$userId/Items?$query", mapOf("X-Emby-Token" to token)),
        ).getJSONArray("Items")

        val out = mutableListOf<MediaEntry>()
        for (i in 0 until items.length()) {
            val o = items.optJSONObject(i) ?: continue
            val id = o.str("Id") ?: continue
            val title = o.str("Name") ?: id
            val type = o.str("Type")
            val series = o.str("SeriesName")

            val streamPath: String
            val group: String
            val name: String
            when (type) {
                "Audio" -> {
                    streamPath = "Audio/$id/stream"
                    group = "Música"
                    name = title
                }
                "Episode" -> {
                    streamPath = "Videos/$id/stream"
                    group = "Series: ${series ?: "Sin nombre"}"
                    name = if (series != null) "$series - $title" else title
                }
                else -> {
                    streamPath = "Videos/$id/stream"
                    group = "Películas"
                    name = title
                }
            }

            val hasPoster = o.optJSONObject("ImageTags")?.has("Primary") == true
            out += MediaEntry(
                name = name,
                url = "$server/$streamPath?static=true&api_key=$token",
                logo = if (hasPoster) "$server/Items/$id/Images/Primary?maxWidth=300" else null,
                group = group,
            )
        }
        return out
    }
}
