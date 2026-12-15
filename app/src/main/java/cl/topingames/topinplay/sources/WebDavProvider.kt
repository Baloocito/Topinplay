package cl.topingames.topinplay.sources

import android.net.Uri
import android.util.Xml
import cl.topingames.topinplay.core.MediaEntry
import cl.topingames.topinplay.data.SourceEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.URI

/** Recorre un servidor WebDAV (PROPFIND) y lista los archivos de audio y video. */
class WebDavProvider : SourceProvider {
    private data class Resource(val href: String, val isDir: Boolean)

    override suspend fun load(source: SourceEntity): List<MediaEntry> = withContext(Dispatchers.IO) {
        val base = source.location.trimEnd('/') + "/"
        val auth = Credentials.basic(source.username.orEmpty(), source.secret.orEmpty())
        // El reproductor necesita la misma cabecera para abrir cada archivo.
        URI(base).host?.let { AuthRegistry.set(it, auth) }

        val out = mutableListOf<MediaEntry>()
        val queue = ArrayDeque<Pair<String, Int>>()
        queue.add(base to 0)

        while (queue.isNotEmpty() && out.size < MAX_FILES) {
            val (dir, depth) = queue.removeFirst()
            for (res in parse(propfind(dir, auth))) {
                val full = runCatching { URI(dir).resolve(res.href).toString() }.getOrNull() ?: continue
                if (full.trimEnd('/') == dir.trimEnd('/')) continue

                if (res.isDir) {
                    if (depth < MAX_DEPTH) queue.add((full.trimEnd('/') + "/") to (depth + 1))
                } else {
                    val fileName = Uri.decode(full.substringAfterLast('/'))
                    val ext = fileName.substringAfterLast('.', "").lowercase()
                    if (ext in MEDIA_EXTENSIONS) {
                        out += MediaEntry(
                            name = fileName.substringBeforeLast('.'),
                            url = full,
                            group = Uri.decode(full.substringBeforeLast('/').substringAfterLast('/')),
                        )
                    }
                }
            }
        }
        out
    }

    private fun propfind(url: String, auth: String): String {
        val request = Request.Builder()
            .url(url)
            .method("PROPFIND", "".toRequestBody())
            .header("Depth", "1")
            .header("Authorization", auth)
            .build()
        Http.client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IllegalStateException("HTTP ${response.code}")
            return response.body?.string().orEmpty()
        }
    }

    private fun parse(xml: String): List<Resource> {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
        parser.setInput(StringReader(xml))

        val out = mutableListOf<Resource>()
        var href: String? = null
        var isDir = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "response" -> {
                        href = null
                        isDir = false
                    }
                    "href" -> href = parser.nextText().trim()
                    "collection" -> isDir = true
                }
                XmlPullParser.END_TAG -> {
                    val h = href
                    if (parser.name == "response" && h != null) out += Resource(h, isDir)
                }
            }
            event = parser.next()
        }
        return out
    }

    companion object {
        private const val MAX_FILES = 3000
        private const val MAX_DEPTH = 4
        private val MEDIA_EXTENSIONS = setOf(
            "mp3", "flac", "m4a", "aac", "ogg", "opus", "wav",
            "mp4", "mkv", "webm", "avi", "mov", "m3u8", "ts",
        )
    }
}
