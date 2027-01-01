# NRadio (v9.4) — Receptor Profesional AM/FM y Digital para Android

**NRadio** es un sintonizador de radio en directo **AM (Onda Media)**, **FM** y **Streaming Digital** desarrollado íntegramente en **Kotlin** y **Jetpack Compose** bajo una arquitectura **Modulith** desacoplada, preparado tanto para dispositivos móviles Android como para **Android Auto**.

---

## Características Principales

### 1. Sintonizador Dual AM / FM y Dial Analógico en `Canvas`
* **Escala graduada interactiva:** Dial analógico dibujado por hardware en `Canvas` con soporte para **FM (87.5 – 108.0 MHz)** y **AM / Onda Media (530 – 1700 kHz)**.
* **Barrido Automático (`◀ SCAN` / `SCAN ▶`):** Búsqueda secuencial animada que recorre las frecuencias activas de la banda y filtro actual con retroalimentación háptica y *auto-scroll* automático en la lista.
* **Control Físico y Ergonomía:**
  * **Interruptor físico `⏻ ON / ⏻ OFF`:** Encendido instantáneo y apagado total del servicio en segundo plano (liberando memoria y procesos en capas como MIUI / HyperOS).
  * **Candado anti-toques (`🔓 / 🔒`):** Bloquea cambios accidentales de dial o emisora mientras permite seguir explorando el listado.
  * **Buscador rápido (`🔍`):** Icono vectorial desplegable en cabecera para filtrar al instante por cadena, ciudad o frecuencia.

### 2. Cobertura Territorial Completa y Catálogo en Caliente
* **España (19 Autonomías y 52 Provincias):** Selector jerárquico en cascada (**País → Comunidad/Ciudad Autónoma → Provincia**) que combina grandes cadenas nacionales, emisoras autonómicas (*3Cat / Catalunya Ràdio, RAC1, Canal Sur, Telemadrid, EITB, À Punt, Radio Galega*) y emisoras locales (*Ràdio Cornellà*, etc.).
* **Internacional:** Acceso directo a emisoras reales de **España, Francia, Reino Unido, EE.UU., Argentina y México**.
* **Sincronización Remota en Caliente:** Actualización dinámica del catálogo maestro JSON directamente desde GitHub (`https://githubusercontent.com`) con caché local en disco y autorreparación automática (*fallback* vía Radio Browser API) ante caídas de *stream*.

### 3. Audio de Alta Fidelidad, Hardware y Android Auto
* **Motor Híbrido Media3 (`ExoPlayer` + `OkHttp`):** Soporte nativo para flujos **HLS (`.m3u8`)** y **HTTP progresivo (`MP3` / `AAC`)** con gestión de redirecciones SSL.
* **Ecualizador Hardware DSP:** Procesamiento de audio de 5 bandas + *Bass Boost* vinculado a la sesión de audio con 5 perfiles (*Plana, Voz, Música, Graves, Rock*).
* **Detección Inteligente de Auriculares:** Monitorización de hardware mediante `AudioDeviceCallback` que muestra un indicador dinámico de auriculares en la cabecera cuando hay cascos conectados por cable o Bluetooth, con auto-encendido y pausa automática al desconectar.
* **Android Auto (`MediaLibraryService`):** Árbol de navegación certificado para el vehículo con acceso directo a **Favoritas**, **Banda FM** y **Banda AM / Onda Media**.
* **Favoritos Globales Persistentes:** Almacenamiento dual en disco y base de datos Room accesible desde cualquier provincia o país y desde el botón `♥` del reproductor inferior.

---


### 4. Suite Premium, Ergonomía y Personalización (`v9.4`)
* **Menú Central `NRadio ▾` y Salpicadero (`🚗`):** Acceso directo desde el logotipo a **Modo Salpicadero** (lista completa en tarjetas extragrandes `68.dp` de alto contraste), **Despertador Musical (`⏰`)** con selector libre `TimePickerDialog` y **4 Estilos Visuales (*Look & Feel*)** (*Estudio Hi-Fi Ámbar, Medianoche Cian, Consola Esmeralda, Aluminio Día*) persistentes en disco.
* **Chasis Perimetral y Bloqueo Focalizado (`🔒` / `🔓`):** Borde luminoso degradado alrededor de toda la pantalla y candado rojo que protege las tarjetas de emisoras frente a toques accidentales manteniendo libre el *scroll*.
* **Telemetría Visual y Salida Universal (`🎧`):** Vúmetro estéreo LED (`L/R`) de 10 segmentos en `Canvas`, metadatos ICY en vivo y detección universal de auriculares (Bluetooth A2DP, BLE Audio, USB-C, cable y Wi-Fi) con selector rápido de salida multimedia.
## Arquitectura del Proyecto (Modulith)

| Módulo | Responsabilidad | Tecnologías Clave |
| :--- | :--- | :--- |
| **`:app`** | Punto de entrada, inyección Hilt, manifiestos Android Auto y firma Release con R8. | Hilt, AndroidX Startup, ProGuard/R8 |
| **`:core:domain`** | Modelos puros (`Emisora`, `BandaRadio`, `GeografiaEspana`, `PerfilEcualizador`), estados y contratos. | Kotlin puro, Coroutines `StateFlow` |
| **`:core:network`** | Cliente REST Radio Browser, sincronización remota JSON en caliente y normalización geográfica. | Retrofit, OkHttp, `org.json` nativo |
| **`:core:audio`** | `RadioPlaybackService` (`MediaLibraryService`), ExoPlayer híbrido, DSP y detector de auriculares. | Media3, AudioManager, AudioEffects |
| **`:core:database`** | Persistencia local de favoritos globales y caché de emisoras. | Room, JSON Storage |
| **`:feature:player`** | Interfaz declarativa Compose: Dial `Canvas`, barra inferior, candado y ajustes en `ModalBottomSheet`. | Jetpack Compose, Material 3 |

---

## Compilación y Despliegue Automatizado

El proyecto incluye el script **`deploy.ps1`** para automatizar la verificación, compilación y publicación en GitHub:

```powershell
.\deploy.ps1 "feat: descripcion de la mejora"
```

1. Compila las variantes `Debug` (instalándola en el emulador/dispositivo conectado) y `Release` firmada con clave RSA-2048.
2. Verifica que `BUILD SUCCESSFUL` se cumpla antes de realizar ninguna operación Git.
3. Genera el artefacto listo para producción en `app/build/outputs/apk/release/NRadio-v9.4.apk`.
4. Ejecuta `git add`, `git commit` y `git push origin main`.