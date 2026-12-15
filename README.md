# Topinplay

Super reproductor multimedia para Android y Android TV. La app no trae contenido: tú le agregas tus propias fuentes.

## Fuentes soportadas

| Tipo | Qué necesita |
| --- | --- |
| Lista M3U o stream HLS por URL | URL. Si la URL es un stream `.m3u8` directo, se reproduce tal cual. |
| Lista M3U desde archivo | Archivo del dispositivo. |
| API JSON propia | URL que devuelve JSON (ver abajo). |
| Jellyfin | URL del servidor, usuario y contraseña. Lista películas, episodios y música. |
| Subsonic / Navidrome | URL del servidor, usuario y contraseña. Lista canciones. |
| WebDAV | URL, usuario y contraseña. Recorre carpetas (hasta 4 niveles) buscando audio y video. |
| Carpeta del dispositivo | Carpeta elegida con el selector del sistema. |

Para agregar un tipo nuevo: implementar `SourceProvider` (`sources/`), agregarlo a `SourceType` y registrarlo en `SourceRegistry`.

### Formato de la API JSON

Un arreglo, o un objeto con `items` (o `channels`):

```json
{
  "items": [
    { "name": "Mi canal", "url": "https://.../stream.m3u8", "logo": "https://.../logo.png", "group": "Noticias" }
  ]
}
```

Claves aceptadas: `name`/`title`, `url`/`stream`, `logo`/`image`/`poster`, `group`/`category`.

## Funciones

- Logos, buscador, filtro por grupo y favoritos (mantén presionado OK en TV).
- Reproducción con Media3 (HLS, DASH, progresivo) dentro de un servicio: al salir con Inicio el audio sigue sonando, con controles en la notificación.
- Interfaz en grilla con foco para Android TV, navegable con control remoto.

Las contraseñas de las fuentes se guardan en la base de datos local de la app, sin cifrar. Úsalo con cuentas propias.

## Compilar

Cada push a `main` ejecuta GitHub Actions (tests, lint y APKs). El APK debug queda como artifact del run, en la pestaña Actions.

En local: Android Studio, o `gradle assembleDebug` con Gradle 8.9 y JDK 17.

## Release firmado

Un tag `vX.Y.Z` genera un APK firmado y lo publica en Releases (`.github/workflows/release.yml`).

1. Crear el keystore una sola vez (guárdalo en un lugar seguro; si lo pierdes no podrás actualizar la app instalada):

   ```
   keytool -genkeypair -v -keystore topinplay.keystore -alias topinplay -keyalg RSA -keysize 2048 -validity 10000
   base64 -w0 topinplay.keystore
   ```

2. En GitHub: Settings → Secrets and variables → Actions → New repository secret:

   - `KEYSTORE_BASE64`: la salida del comando `base64`.
   - `KEYSTORE_PASSWORD`: contraseña del keystore.
   - `KEY_ALIAS`: `topinplay` (o el alias elegido).
   - `KEY_PASSWORD`: contraseña de la clave.

3. Crear el release: en GitHub, Releases → Draft a new release → tag `v0.2.0`, o por consola `git tag v0.2.0 && git push --tags`.

## Importante

Este repo es público: no subas keystores, claves ni listas de canales de terceros.
