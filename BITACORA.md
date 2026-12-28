# Bitácora de Desarrollo — Proyecto NRadio

**Fecha de cierre de versión estable (v1.5):** 28 de diciembre de 2026  
**Dispositivos de validación:** Android Emulator (API 35/37) y Xiaomi Mi 10 (MIUI / HyperOS)

## Hitos Técnicos y Resolución de Incidencias

### 1. Arquitectura Modulith y Gradle 9.6 / AGP 9.5
* Estructuración en 6 módulos aislados con inyección de dependencias **Hilt + KSP**.
* Resolución del conflicto `com.android.library is already on the classpath` declarando plugins con `apply false` en el `build.gradle.kts` raíz.
* Estandarización de escritura de archivos en UTF-8 sin BOM (`[System.Text.UTF8Encoding]::new($false)`) para evitar errores `\ufeff` en `gradle/libs.versions.toml`.

### 2. Blindaje de Seguridad y Servicio de Audio en Segundo Plano
* Implementación de `CallerSecurityValidator` con verificación de huella **SHA-256** y UID en `MediaSession.Callback.onConnect()` para bloquear comandos de terceros.
* Conexión diferida al servicio de audio y solicitud explícita de `POST_NOTIFICATIONS` para evitar bloqueos de arranque en segundo plano en Xiaomi MIUI / HyperOS.

### 3. Diagnóstico en Dispositivo Real y Optimización R8
* Creación de `CrashActivity` en proceso aislado (`:crash`) para visualizar excepciones en pantalla en dispositivos físicos.
* Resolución de `IllegalAccessError` en Xiaomi Mi 10 eliminando `packageScope` experimental sobre `kotlin.**` y protegiendo Kotlin/Coroutines/Media3 en `proguard-rules.pro`.
* Eliminación de claves estáticas duplicadas en `LazyRow`/`LazyColumn` de Compose.

### 4. Motor Híbrido (HLS + MP3/AAC) y Actualización de CDNs (28/12/2026)
* Integración de `OkHttpDataSource.Factory` y fábrica personalizada `HlsMediaSource` en `ExoPlayer`.
* Actualización de servidores oficiales de RTVE / RNE al dominio activo **`rtvelivestream.rtve.es/rtvesec/rne/rne_rX_main.m3u8`**, logrando reproducción simultánea en emulador y Xiaomi Mi 10.

## Historial de Versiones
* **v1.0:** Base modular y lista inicial de emisoras.
* **v1.1 – v1.2:** Firma RSA-2048 (`v1+v2`), Room Database (Favoritas y Presintonías), Dial FM y Sleep Timer.
* **v1.3:** Ajuste de reglas R8/ProGuard para Xiaomi Mi 10.
* **v1.4:** Motor `OkHttpDataSource` y soporte HLS explícito.
* **v1.5:** Actualización definitiva de CDNs de RTVE (`rtvelivestream.rtve.es`) y validación final.