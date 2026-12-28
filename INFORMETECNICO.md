# Informe Técnico de Arquitectura y Seguridad — NRadio

**Proyecto:** `es.jlrn.miradio` (NRadio v1.5)  
**Fecha:** 28 de diciembre de 2026  
**Stack Tecnológico:** Kotlin 2.2, Jetpack Compose (Material 3), Media3 (ExoPlayer + MediaSession), Hilt (Dagger + KSP), Retrofit 2, OkHttp 4, Room SQLite.

## 1. Diseño Arquitectónico (Modulith Desacoplado)
* **`:core:domain`:** Entidades de negocio inmutables (`Emisora`, `EstadoReproduccion`) y contratos (`EmisorasRepository`, `FavoritosRepository`, `RadioAudioController`) sin dependencias externas.
* **`:core:network`:** Implementación `internal` de `EmisorasRepositoryImpl` con catálogo curado y consultas sobre `Dispatchers.IO` a Radio Browser API.
* **`:core:database`:** Persistencia local `RadioDatabase` (Room) con tablas `favoritos` y `presintonias` (`1..6`) expuestas vía `Flow`.
* **`:core:audio`:** `RadioPlaybackService` (`MediaSessionService`) con `MediaSource.Factory` híbrido (`HlsMediaSource` para `.m3u8` + `DefaultMediaSourceFactory` para MP3/AAC) sobre `OkHttpDataSource` y gestión automática de `AudioFocus`.
* **`:feature:player`:** Patrón MVVM reactivo (`RadioPlayerViewModel` + `StateFlow`) desacoplado de las implementaciones de datos y audio.

## 2. Matriz de Seguridad Implementada
* **IPC / MediaSession:** `CallerSecurityValidator` verifica certificado SHA-256 y UID del llamante en `onConnect()`.
* **Almacenamiento:** `android:allowBackup="false"` bloquea extracción de datos locales vía ADB.
* **Red:** `network_security_config.xml` confía solo en certificados raíz del sistema (`system`), evitando ataques MITM con certificados de usuario.
* **Binario:** Firma RSA-2048 (`v1 + v2`) y minificación/ofuscación R8 en `NRadio-v1.5.apk`.
* **Resiliencia:** Proceso aislado `:crash` (`CrashActivity`) para captura segura de fallos no controlados.

## 3. Evolución Futura Recomendada
* **Android Auto:** Migrar `RadioPlaybackService` a `MediaLibraryService` para navegar por Favoritas y Presintonías desde el coche.
* **Ecualizador:** Integrar `android.media.audiofx.Equalizer` vinculado al `audioSessionId` de ExoPlayer.
* **Identidad Visual:** Diseñar icono adaptativo vectorial personalizado (`ic_launcher`) para NRadio.