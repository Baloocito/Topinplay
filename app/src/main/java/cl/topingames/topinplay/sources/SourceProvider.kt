package cl.topingames.topinplay.sources

import android.content.Context
import android.net.Uri
import cl.topingames.topinplay.core.MediaEntry
import cl.topingames.topinplay.core.SourceType
import cl.topingames.topinplay.data.SourceEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/**
 * Contrato de toda fuente de contenido. Para agregar un método nuevo
 * (Jellyfin, Subsonic, API JSON, etc.) se implementa esta interfaz y se
 * registra en [SourceRegistry].
 */
interface SourceProvider {
    suspend fun load(source: SourceEntity): List<MediaEntry>
}

class M3uUrlProvider : SourceProvider {
    override suspend fun load(source: SourceEntity): List<MediaEntry> = withContext(Dispatchers.IO) {
        val conn = URL(source.location).openConnection() as HttpURLConnection
        conn.connectTimeout = 15_000
        conn.readTimeout = 30_000
        conn.instanceFollowRedirects = true
        try {
            if (conn.responseCode !in 200..299) {
                throw IllegalStateException("HTTP ${conn.responseCode}")
            }
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            if (M3uParser.isHlsPlaylist(text)) {
                // La URL es un stream HLS directo: se reproduce tal cual.
                listOf(MediaEntry(name = source.name, url = source.location))
            } else {
                M3uParser.parse(text, source.location)
            }
        } finally {
            conn.disconnect()
        }
    }
}

class M3uFileProvider(private val context: Context) : SourceProvider {
    override suspend fun load(source: SourceEntity): List<MediaEntry> = withContext(Dispatchers.IO) {
        val stream = context.contentResolver.openInputStream(Uri.parse(source.location))
            ?: throw IllegalStateException("No se pudo abrir el archivo")
        M3uParser.parse(stream.bufferedReader().use { it.readText() })
    }
}

class SourceRegistry(context: Context) {
    private val providers: Map<SourceType, SourceProvider> = mapOf(
        SourceType.M3U_URL to M3uUrlProvider(),
        SourceType.M3U_FILE to M3uFileProvider(context.applicationContext),
    )

    fun providerFor(type: SourceType): SourceProvider =
        providers.getValue(type)
}
