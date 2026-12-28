# Informe Técnico de Arquitectura y Seguridad — NRadio (v3.5)

**Proyecto:** `es.jlrn.miradio` (NRadio v3.5)  
**Fecha:** 28 de diciembre de 2026  
**Stack:** Kotlin 2.2, Jetpack Compose (Material 3), Media3 (`ExoPlayer` + `MediaLibraryService`), Hilt + KSP, Retrofit 2, OkHttp 4, Room SQLite.

---

## 1. Arquitectura Modulith
* **`:core:domain`:** Modelos inmutables (`Emisora`, `BandaRadio`, `EstadoReproduccion`, `PerfilEcualizador`) e interfaces (`EmisorasRepository`, `FavoritosRepository`, `RadioAudioController`) sin dependencias de plataforma.
* **`:core:network`:** `EmisorasRepositoryImpl` con parser nativo `org.json.JSONArray` (inmune a R8), sincronización remota en caliente desde GitHub Raw JSON y consulta dinámica a Radio Browser API por país y zona.
* **`:core:database`:** Base de datos `RadioDatabase` (Room) para persistencia reactiva (`Flow`) de emisoras favoritas.
* **`:core:audio`:**
  * `RadioPlaybackService` (`MediaLibraryService`) con árbol de navegación para **Android Auto** (*Favoritas*, *Banda FM*, *Banda AM*) y liberación automática en `onTaskRemoved()`.
  * `MediaSource.Factory` híbrido (`HlsMediaSource` + `DefaultMediaSourceFactory`) respaldado por `OkHttpDataSource`.
  * `EcualizadorHardware` (`Equalizer` de 5 bandas + `BassBoost`) vinculado dinámicamente al `audioSessionId` de ExoPlayer.
* **`:feature:player`:** Interfaz Compose reactiva (`RadioPlayerViewModel` + `StateFlow`) con dial analógico `Canvas`, barrido automático `SCAN`, buscador desplegable con icono vectorial y scroll aislado en lista.

## 2. Seguridad y Despliegue
* **Control de Acceso IPC:** `CallerSecurityValidator` verifica huella **SHA-256** y UID en `MediaLibrarySession.Callback.onConnect()`.
* **Protección de Datos y Red:** `android:allowBackup="false"`, `network_security_config.xml` limitado a certificados raíz del sistema (`system`) y firma RSA-2048 (`v1 + v2`) con minificación R8.
* **Automatización (`deploy.ps1`):** Compilación verificada (`installDebug` + `assembleRelease`), empaquetado versionado `NRadio-vX.Y.apk` y publicación automática en GitHub únicamente tras `BUILD SUCCESSFUL`.