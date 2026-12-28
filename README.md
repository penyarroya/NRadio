# NRadio (v1.5) — Sintonizador FM / HD para Android

Aplicación nativa de radio en directo para Android desarrollada en **Kotlin 2.2** y **Jetpack Compose**, diseñada bajo una arquitectura **Modulith (Monolito Modular)** con aislamiento estricto de capas, reproducción multimedia resiliente en segundo plano y blindaje criptográfico contra interferencias externas.

## Características Principales
* **Dial FM Interactivo (87.5 – 108.0 MHz):** Sintonizador deslizante con salto automático a la frecuencia más cercana.
* **6 Presintonías Rápidas Persistentes:** Toca para sintonizar; mantén pulsado 1 segundo para memorizar la emisora actual.
* **Catálogo Verificado + API Global:** Emisoras principales de España y Cataluña (RNE 1, Clásica, 3, Ràdio 4, 5, Cadena SER, COPE, Onda Cero, Catalunya Ràdio, Catalunya Informació, iCat, LOS40, Cadena 100, Cadena Dial, Europa FM, Rock FM y Kiss FM) + búsqueda dinámica sobre más de 150 emisoras reales vía Radio Browser API.
* **Favoritas y Filtros por Género:** Persistencia local mediante **Room (SQLite)** y filtrado en tiempo real.
* **Temporizador de Apagado (Sleep Timer):** Desconexión automática en 15, 30 o 60 minutos.
* **Reproducción en Segundo Plano (Media3):** Controles en pantalla de bloqueo, notificaciones y Bluetooth.

## Estructura del Proyecto (Modulith)
* `:app` — Contenedor principal, MainActivity, CrashActivity, firma Release y R8.
* `:core:domain` — Modelos puros (`Emisora`, `EstadoReproduccion`) y contratos.
* `:core:network` — Cliente Retrofit + OkHttp, DTOs y repositorio de emisoras.
* `:core:database` — Base de datos local Room (Favoritos y Presintonías).
* `:core:audio` — Motor ExoPlayer (HLS + MP3/AAC), MediaSessionService y validador SHA-256.
* `:feature:player` — Interfaz Jetpack Compose (Material 3) y `RadioPlayerViewModel`.

## Compilación desde Terminal
* **Instalar versión Debug en emulador:** `.\gradlew installDebug`
* **Generar APK Release firmado (R8):** `.\gradlew assembleRelease` (Salida: `app/build/outputs/apk/release/NRadio-v1.5.apk`)