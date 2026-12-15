package cl.topingames.topinplay.core

/** Qué dato pide el diálogo para ubicar la fuente. */
enum class InputKind { URL, FILE, FOLDER }

/** Tipos de fuente soportados. Cada tipo tiene su SourceProvider. */
enum class SourceType(
    val label: String,
    val input: InputKind = InputKind.URL,
    val auth: Boolean = false,
) {
    M3U_URL("Lista M3U por URL"),
    M3U_FILE("Lista M3U desde archivo", InputKind.FILE),
}

/** Un elemento reproducible (canal, película, pista, etc.) devuelto por una fuente. */
data class MediaEntry(
    val name: String,
    val url: String,
    val logo: String? = null,
    val group: String? = null,
)
