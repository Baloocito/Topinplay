package cl.topingames.topinplay.core

/** Qué dato pide el diálogo para ubicar la fuente. */
enum class InputKind { URL, FILE, FOLDER }

/** Tipos de fuente soportados. Cada tipo tiene su SourceProvider. */
enum class SourceType(
    val label: String,
    val input: InputKind = InputKind.URL,
    val auth: Boolean = false,
) {
    M3U_URL("Lista M3U o stream HLS por URL"),
    M3U_FILE("Lista M3U desde archivo", InputKind.FILE),
    JSON_API("API JSON propia"),
    JELLYFIN("Jellyfin", auth = true),
    SUBSONIC("Subsonic / Navidrome (música)", auth = true),
    WEBDAV("WebDAV", auth = true),
    LOCAL_FOLDER("Carpeta del dispositivo", InputKind.FOLDER),
}

/** Un elemento reproducible (canal, película, pista, etc.) devuelto por una fuente. */
data class MediaEntry(
    val name: String,
    val url: String,
    val logo: String? = null,
    val group: String? = null,
)
