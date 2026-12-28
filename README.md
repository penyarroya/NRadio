# NRadio (v2.7)

Sintonizador profesional AM/FM para Android (Kotlin + Jetpack Compose) bajo arquitectura **Modulith**.

## Funcionalidades
* **Sintonizador Dual AM / FM:** Dial analógico interactivo en `Canvas` (87.5–108.0 MHz y 530–1700 kHz) con vibración háptica.
* **Android Auto (`MediaLibraryService`):** Navegación nativa en coche por Presintonías, Favoritas, Banda FM y Banda AM.
* **Ecualizador Hardware DSP:** 5 bandas + Bass Boost vinculados a ExoPlayer (*Plana, Voz, Música, Graves, Rock*).
* **Catálogo Remoto en Caliente + Autorreparación:** Sincronización automática desde GitHub JSON y fallback inteligente ante caídas de stream.
* **Seguridad:** Validación de firma SHA-256 + UID en `MediaSession`, `allowBackup="false"` y firma RSA-2048 con R8.

## APK de Producción
Ubicado en: `app/build/outputs/apk/release/NRadio-v2.7.apk`