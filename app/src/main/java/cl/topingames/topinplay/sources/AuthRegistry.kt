package cl.topingames.topinplay.sources

import java.util.concurrent.ConcurrentHashMap

/**
 * Cabeceras Authorization por host, para fuentes que exigen login al reproducir
 * (por ejemplo WebDAV). El servicio de reproducción las agrega a cada petición.
 * Solo vive en memoria.
 */
object AuthRegistry {
    private val headers = ConcurrentHashMap<String, String>()

    fun set(host: String, authorization: String) {
        headers[host] = authorization
    }

    fun get(host: String): String? = headers[host]
}
