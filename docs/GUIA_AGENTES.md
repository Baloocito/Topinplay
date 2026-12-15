# Topinplay: guía de la app y de contenido para agentes

Documento de referencia para el dueño de la app y para agentes (Claude u otros) que busquen películas, canales y música y entreguen listas que Topinplay pueda reproducir.

- Repo: https://github.com/Baloocito/Topinplay
- Plataformas: Android 7.0+ (minSdk 24) y Android TV
- Idea central: la app no trae contenido. Es un reproductor al que se le agregan fuentes.

---

## 1. Qué hace la app

1. El usuario agrega una **fuente** (lista M3U, API, servidor, carpeta).
2. La app carga la fuente y muestra sus elementos (canales, películas, canciones).
3. El usuario busca, filtra por grupo, marca favoritos y reproduce.

### Utilidades

| Utilidad | Detalle |
| --- | --- |
| Buscador | Filtra por nombre o grupo. |
| Grupos | Chips para filtrar por `group-title` / grupo de la fuente. |
| Favoritos | Estrella en móvil; mantener OK en TV. Se guardan con su URL. |
| Logos | Se cargan desde la URL de logo del elemento. |
| Segundo plano | Con Inicio el audio sigue sonando; hay controles en la notificación. Con Atrás se detiene. |
| Android TV | Grilla con foco, navegable con control remoto. |
| Reproductor | Pausa, ±5 s / ±15 s, barra de progreso, selección de pistas (engranaje). |

---

## 2. Tipos de fuente

Se agregan desde **Agregar fuente**.

### 2.1 Lista M3U o stream HLS por URL

- Si la URL devuelve una lista M3U con varios elementos, se muestran todos.
- Si la URL es un **stream HLS directo** (un `.m3u8` con `#EXT-X-STREAM-INF` o `#EXT-X-TARGETDURATION`), se muestra como **un solo elemento** con el nombre de la fuente.
- Las rutas relativas se resuelven contra la URL de la lista.

### 2.2 Lista M3U desde archivo

Igual que la anterior, pero desde un archivo del dispositivo. Las rutas relativas **no** se resuelven; usar URLs absolutas.

### 2.3 API JSON propia

La URL devuelve un arreglo, o un objeto con `items` (o `channels`):

```json
{
  "items": [
    {
      "name": "Big Buck Bunny",
      "url": "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
      "logo": "https://example.com/bbb.jpg",
      "group": "Películas"
    }
  ]
}
```

Claves aceptadas (se usa la primera que exista):

| Dato | Claves |
| --- | --- |
| Nombre | `name`, `title` |
| URL de reproducción (obligatoria) | `url`, `stream` |
| Logo | `logo`, `image`, `poster` |
| Grupo | `group`, `category` |

Los elementos sin URL se descartan. Si falta el nombre se usa la URL.

### 2.4 Jellyfin

Datos: URL del servidor, usuario y contraseña. Lista hasta 5000 películas, episodios y canciones. Reproduce el archivo original (direct play), por lo que depende de que el dispositivo soporte su códec.

### 2.5 Subsonic / Navidrome

Datos: URL del servidor, usuario y contraseña. Lista hasta 1000 canciones (búsqueda vacía).

### 2.6 WebDAV

Datos: URL, usuario y contraseña (Basic). Recorre hasta 4 niveles de carpetas y 3000 archivos. Extensiones: `mp3 flac m4a aac ogg opus wav mp4 mkv webm avi mov m3u8 ts`.

### 2.7 Carpeta del dispositivo

Carpeta elegida con el selector del sistema. Hasta 6 niveles y 5000 archivos de audio o video.

---

## 3. Formatos y límites de reproducción

### Se reproduce

| Categoría | Formatos |
| --- | --- |
| Streaming | HLS (`.m3u8`), DASH (`.mpd`) |
| Video | MP4, MKV (Matroska), WebM, MPEG-TS |
| Audio | MP3, AAC/M4A, FLAC, OGG/Opus, WAV |

El soporte final depende de los códecs del dispositivo (H.264 y AAC funcionan en prácticamente todos; HEVC/H.265 y AV1 dependen del equipo).

### No se reproduce

- Páginas web (YouTube, Vimeo, etc.). Se necesita la URL directa del archivo o del stream.
- RTMP, RTSP y Smooth Streaming (no están incluidos).
- Contenido con DRM (Widevine, FairPlay).
- Streams que exigen cabeceras especiales (`Referer`, `User-Agent`, `#EXTVLCOPT`): se ignoran.
- Enlaces con token que caduca: dejan de funcionar al expirar.

HTTP sin cifrar está permitido.

---

## 4. Cómo escribir una lista M3U que la app entienda

```m3u
#EXTM3U
#EXTINF:-1 tvg-logo="https://example.com/logo.png" group-title="Noticias",Nombre del canal
https://example.com/stream/canal.m3u8
#EXTINF:-1 group-title="Películas",Otra película
https://example.com/peliculas/otra.mp4
```

Reglas que usa el parser:

- Cada elemento son **dos líneas**: `#EXTINF...` y luego la URL.
- El **nombre** es el texto después de la **última coma** de la línea `#EXTINF`. No usar comas dentro del nombre. Si queda vacío, se usa `tvg-name`.
- Solo se leen los atributos `tvg-logo` y `group-title`. Los demás (`tvg-id`, `tvg-name` como grupo, EPG) se ignoran.
- Los valores de atributos van entre comillas dobles.
- Las líneas que empiezan con `#` se ignoran, salvo `#EXTINF`.
- Una URL sin `#EXTINF` previo se muestra con el nombre del último segmento de la ruta.
- Guardar en UTF-8.

---

## 5. Dónde alojar las listas

La app necesita una URL pública directa al archivo. Opciones:

- Un **Gist** de GitHub (usar la URL `raw`).
- Un repositorio propio y la URL `raw.githubusercontent.com/...`.
- Un sitio estático (Vercel, GitHub Pages).
- Un servidor propio (Jellyfin, Navidrome).

Un repositorio o Gist público hace pública la lista. Si la lista es privada, usar un servidor con login o un Gist secreto (accesible solo con el enlace).

---

## 6. Qué contenido buscar

Solo contenido que se pueda reproducir legalmente. Fuentes razonables:

- **Señales abiertas y canales gratuitos que su emisor publica por internet** (televisión pública, canales de noticias con transmisión oficial). El proyecto iptv-org mantiene catálogos públicos de canales; hay que revisar cada URL y quedarse con las oficiales.
- **Películas libres**: películas abiertas de Blender (Big Buck Bunny, Sintel, Tears of Steel), dominio público y Creative Commons en el Internet Archive.
- **Radios por internet** con stream oficial (por ejemplo desde el directorio Radio Browser).
- **Podcasts** con enlace directo al audio en su feed RSS.
- **Música y video propios** del usuario, servidos desde Jellyfin, Navidrome, WebDAV o una carpeta.
- **Streams de prueba**: `https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8` (Big Buck Bunny), `https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8` (Apple), `https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8` (Tears of Steel).

No agregar contenido pirata ni listas que redistribuyan señales de pago sin autorización. Topinplay es un reproductor; qué se carga en él es responsabilidad de quien lo usa.

---

## 7. Instrucciones para agentes

Copiar y pegar a un agente:

> Eres un asistente que prepara listas de contenido para la app Android Topinplay. Lee la guía adjunta. Tu tarea: buscar `<tema: p. ej. canales de noticias de Chile, películas de dominio público, radios de jazz>` y entregar una lista en formato M3U (sección 4) o JSON (sección 2.3).
>
> Reglas:
> 1. Solo contenido legal y de acceso libre: fuentes oficiales del emisor, dominio público, Creative Commons o streams de prueba.
> 2. Cada URL debe ser un enlace **directo** al stream o archivo (`.m3u8`, `.mpd`, `.mp4`, `.mkv`, `.mp3`, etc.), no una página web.
> 3. Verifica cada URL antes de incluirla: que responda HTTP 200 y que el contenido sea reproducible. Descarta las que fallen y las que usen RTMP/RTSP o DRM.
> 4. Rellena `tvg-logo` con una URL de logo directa cuando exista, y `group-title` con una categoría corta y consistente.
> 5. Nombres sin comas, sin duplicados, en UTF-8.
> 6. Entrega el archivo completo en un bloque de código, más una tabla con: nombre, URL, estado de la verificación y fuente de donde salió.
> 7. Indica qué entradas descartaste y por qué.

### Lista de comprobación antes de entregar

- [ ] Empieza con `#EXTM3U` (o es JSON válido).
- [ ] Cada `#EXTINF` va seguido de su URL.
- [ ] No hay comas dentro de los nombres.
- [ ] Las URLs son directas y respondieron 200.
- [ ] No hay URLs con token caducable, ni RTMP/RTSP, ni DRM.
- [ ] Los grupos son consistentes (mismo texto para la misma categoría).

### Cómo verificar una URL

```bash
# ¿responde y qué tipo de contenido es?
curl -sI -L "URL" | head -20

# ¿es un playlist HLS válido?
curl -s -L "URL" | head -5        # debe empezar con #EXTM3U

# ¿el contenido es decodificable?
ffprobe -v error -show_entries stream=codec_name,codec_type "URL"
```

---

## 8. Cómo cargar lo que entregue el agente

1. Subir el archivo a un Gist o repo y copiar la URL `raw`.
2. En Topinplay: **Agregar fuente** → *Lista M3U o stream HLS por URL* (o *API JSON propia*) → pegar la URL → **Guardar**.
3. Tocar la fuente para ver los elementos. Si algo no reproduce, la pantalla de error muestra el código y la URL que falló.

### Errores frecuentes

| Mensaje | Causa probable |
| --- | --- |
| `ERROR_CODE_IO_FILE_NOT_FOUND` | URL relativa sin resolver, o archivo inexistente. |
| `ERROR_CODE_IO_BAD_HTTP_STATUS` | El servidor responde 403/404 (token caducado, bloqueo, enlace muerto). |
| `ERROR_CODE_PARSING_CONTAINER_MALFORMED` | La URL no es un stream, es una página web u otro formato. |
| `ERROR_CODE_DECODER_INIT_FAILED` | El dispositivo no soporta el códec. |
| `HTTP 4xx/5xx` al abrir la fuente | La URL de la lista no responde o pide login. |

---

## 9. Para quien desarrolla

Los tipos de fuente están en `app/src/main/java/cl/topingames/topinplay/sources/`. Para agregar uno: implementar `SourceProvider`, sumarlo a `SourceType` (`core/Models.kt`) y registrarlo en `SourceRegistry`. Más detalles de compilación y release en el `README.md`.
