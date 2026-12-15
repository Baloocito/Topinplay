# Topinplay

Super reproductor multimedia para Android y Android TV. La app no trae contenido: tú le agregas tus propias fuentes (listas M3U, archivos, y más adelante APIs y servidores como Jellyfin).

## Estado

MVP 0.1:

- Fuentes: lista M3U por URL o desde archivo.
- Lista de canales con búsqueda.
- Reproductor con Media3 (HLS, DASH, progresivo).
- Funciona en móvil y en Android TV (navegable con control remoto).

## Arquitectura

- `sources/SourceProvider`: interfaz que implementa cada tipo de fuente. Para agregar uno nuevo se implementa y se registra en `SourceRegistry`.
- `data/`: Room guarda las fuentes configuradas.
- `ui/`: Jetpack Compose.

## Compilar

Cada push a `main` ejecuta GitHub Actions (tests, lint y APK debug). El APK queda como artifact del run, en la pestaña Actions.

En local: Android Studio, o `gradle assembleDebug` con Gradle 8.9 y JDK 17.

## Importante

Este repo es público: no subas keystores, claves ni listas de canales de terceros.
