package cl.topingames.topinplay.sources

import android.content.Context
import android.net.Uri
import cl.topingames.topinplay.core.MediaEntry
import cl.topingames.topinplay.core.SourceType
import cl.topingames.topinplay.data.SourceEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Contrato de toda fuente de contenido. Para agregar un método nuevo se implementa
 * esta interfaz y se registra en [SourceRegistry].
 */
interface SourceProvider {
    suspend fun load(source: SourceEntity): List<MediaEntry>
}

class M3uUrlProvider : SourceProvider {
    override suspend fun load(source: SourceEntity): List<MediaEntry> {
        val text = Http.get(source.location)
        return if (M3uParser.isHlsPlaylist(text)) {
            // La URL es un stream HLS directo: se reproduce tal cual.
            listOf(MediaEntry(name = source.name, url = source.location))
        } else {
            M3uParser.parse(text, source.location)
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
        SourceType.JSON_API to JsonApiProvider(),
        SourceType.JELLYFIN to JellyfinProvider(),
        SourceType.SUBSONIC to SubsonicProvider(),
        SourceType.WEBDAV to WebDavProvider(),
        SourceType.LOCAL_FOLDER to LocalFolderProvider(context.applicationContext),
    )

    fun providerFor(type: SourceType): SourceProvider =
        providers.getValue(type)
}
