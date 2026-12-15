package cl.topingames.topinplay.sources

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import cl.topingames.topinplay.core.MediaEntry
import cl.topingames.topinplay.data.SourceEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Lista audio y video de una carpeta del dispositivo elegida con el selector del sistema. */
class LocalFolderProvider(private val context: Context) : SourceProvider {
    override suspend fun load(source: SourceEntity): List<MediaEntry> = withContext(Dispatchers.IO) {
        val root = DocumentFile.fromTreeUri(context, Uri.parse(source.location))
            ?: throw IllegalStateException("No se pudo abrir la carpeta")
        val out = mutableListOf<MediaEntry>()
        walk(root, root.name ?: "Carpeta", out, 0)
        out.sortedBy { it.name.lowercase() }
    }

    private fun walk(dir: DocumentFile, group: String, out: MutableList<MediaEntry>, depth: Int) {
        if (depth > MAX_DEPTH || out.size >= MAX_FILES) return
        for (file in dir.listFiles()) {
            val fileName = file.name ?: continue
            if (file.isDirectory) {
                walk(file, fileName, out, depth + 1)
            } else {
                val mime = file.type.orEmpty()
                val ext = fileName.substringAfterLast('.', "").lowercase()
                if (mime.startsWith("audio/") || mime.startsWith("video/") || ext in MEDIA_EXTENSIONS) {
                    out += MediaEntry(
                        name = fileName.substringBeforeLast('.'),
                        url = file.uri.toString(),
                        group = group,
                    )
                }
            }
        }
    }

    companion object {
        private const val MAX_FILES = 5000
        private const val MAX_DEPTH = 6
        private val MEDIA_EXTENSIONS = setOf(
            "mp3", "flac", "m4a", "aac", "ogg", "opus", "wav",
            "mp4", "mkv", "webm", "avi", "mov", "ts",
        )
    }
}
