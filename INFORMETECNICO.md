# Informe Técnico de Arquitectura e Ingeniería — NRadio (v8.5)

* **Identificador de paquete:** `es.jlrn.miradio`
* **Versión actual:** `4.7` (`versionCode = 31`)
* **Plataformas objetivo:** Android (API 26 Oreo – API 35 Vanilla Ice Cream) y Android Auto
* **Stack tecnológico:** Kotlin 2.0, Jetpack Compose (Material 3), Coroutines/Flow, Dagger Hilt, Media3 (ExoPlayer + MediaLibraryService), Room, Retrofit 2, OkHttp 4 y R8.

---

## 1. Visión Arquitectónica: Monolito Modular (Modulith)

**NRadio** está estructurada como un **Modulith** de 6 módulos Gradle independientes. Este enfoque evita la rigidez de los monolitos tradicionales y la sobrecarga de los microservicios, imponiendo fronteras estrictas de compilación y visibilidad (`internal`) en Kotlin:

1. **`:app` (Ensamblador y Punto de Entrada):**
   * Contiene `RadioApplication` (`@HiltAndroidApp`), `MainActivity` (con soporte `enableEdgeToEdge()`) y los recursos estáticos (`emisoras_default.json`, `automotive_app_desc.xml`).
   * Centraliza la configuración de firma criptográfica RSA-2048 y reglas de minificación R8 (`proguard-rules.pro`).
2. **`:core:domain` (Núcleo Puro de Negocio):**
   * Módulo libre de dependencias de UI o frameworks pesados.
   * Define los modelos inmutables (`Emisora`, `BandaRadio`, `EstadoReproduccion`, `PerfilEcualizador`), el mapa territorial estático (`GeografiaEspana`) y las interfaces de contrato (`RadioAudioController`, `EmisorasRepository`, `FavoritosRepository`).
3. **`:core:network` (Conectividad, Sincronización en Caliente y Geografía):**
   * Implementa `EmisorasRepositoryImpl` (`internal`) y el cliente REST `RadioBrowserApi`.
   * Gestiona la descarga del catálogo maestro remoto en GitHub (`https://githubusercontent.com`), el caché local en disco y la resolución geográfica por país, comunidad autónoma y provincia.
4. **`:core:audio` (Motor Multimedia, DSP y Hardware):**
   * Contiene `RadioPlaybackService` (`MediaLibraryService`), `RadioAudioControllerImpl` (`internal`), `EcualizadorHardware` (5 bandas + `BassBoost`), `DetectorAuriculares` (`AudioDeviceCallback`) y `CallerSecurityValidator`.
5. **`:core:database` (Persistencia Local):**
   * Implementa `FavoritosRepositoryImpl` (`internal`), `RadioDatabase` (Room) y el almacenamiento persistente en disco (`favoritos_globales.json`) para favoritos multi-provincia.
6. **`:feature:player` (Capa de Presentación Reactiva):**
   * Contiene `RadioPlayerViewModel` (`@HiltViewModel`) y los componentes declarativos Compose: `RadioPlayerScreen`, `DialComponentes` (`Canvas`), `PanelAjustesSheet` (`ModalBottomSheet`) y el reproductor inferior.

### Matriz de Dependencias
* `:app` $\rightarrow$ `:feature:player`, `:core:audio`, `:core:network`, `:core:database`, `:core:domain`
* `:feature:player` $\rightarrow$ `:core:domain` (desacoplado totalmente de `:core:audio`, `:core:network` y `:core:database`)
* `:core:audio` $\rightarrow$ `:core:domain`
* `:core:network` $\rightarrow$ `:core:domain`
* `:core:database` $\rightarrow$ `:core:domain`
---

## 2. Subsistema Multimedia y Hardware (`:core:audio`)

### 2.1. Enrutamiento Híbrido HLS + Progresivo (`RadioPlaybackService`)
Las emisoras de radio en directo en España emplean dos tecnologías incompatibles entre sí si no se enrutan explícitamente:
* **Flujos adaptativos HLS (`.m3u8`):** Utilizados por RTVE (RNE 1, RNE 3, RNE Clásica, Ràdio 4), 3Cat (Catalunya Ràdio, Catalunya Informació, iCat), Atresmedia (Onda Cero, Europa FM) y StreamTheWorld (SER, LOS40, Cadena Dial).
* **Flujos progresivos (`MP3` / `AAC`):** Utilizados por Grupo Ábside (COPE, Rock FM, Cadena 100), RAC1, Kiss FM y emisoras municipales como Ràdio Cornellà.

**Solución técnica implementada:**
`RadioPlaybackService` inyecta una `MediaSource.Factory` personalizada en `ExoPlayer` que inspecciona la URI de cada `MediaItem`:
* Si la URL contiene `.m3u8`, delega en `HlsMediaSource.Factory` forzando `MimeTypes.APPLICATION_M3U8` y `setAllowChunklessPreparation(true)` para reducir la latencia de arranque.
* En caso contrario, delega en `DefaultMediaSourceFactory`.
* Ambas factorías comparten un `OkHttpDataSource.Factory` respaldado por `OkHttpClient` con `followRedirects(true)`, `followSslRedirects(true)` y cabecera `User-Agent` estándar para superar balanceadores CDN.

### 2.2. Procesamiento Digital de Señal (`EcualizadorHardware`)
* Escucha `Player.Listener.onAudioSessionIdChanged(audioSessionId)` en `ExoPlayer`.
* Instancia `android.media.audiofx.Equalizer` y `android.media.audiofx.BassBoost` sobre esa sesión de audio.
* Calcula dinámicamente el rango de decibelios (`bandLevelRange[0]` a `bandLevelRange[1]`) y el número de bandas físicas del chip de audio del terminal para aplicar 5 curvas: `PLANA`, `VOZ` (realce en bandas medias 1–2 y corte de graves), `MUSICA`, `GRAVES` (realce en subgraves + `BassBoost` a 750 mB) y `ROCK`.

### 2.3. Detección de Auriculares (`DetectorAuriculares`)
* Registra un `AudioDeviceCallback` en `AudioManager` evaluando `GET_DEVICES_OUTPUTS`.
* Detecta en tiempo real conexiones y desconexiones de `TYPE_WIRED_HEADSET`, `TYPE_WIRED_HEADPHONES`, `TYPE_USB_HEADSET`, `TYPE_BLUETOOTH_A2DP` y `TYPE_BLUETOOTH_SCO`.
* Expone `auricularesConectados: StateFlow<Boolean>` a través de `RadioAudioController` para que `RadioPlayerScreen` muestre u oculte el icono vectorial de auriculares sin acoplamiento entre módulos.

### 2.4. Integración con Android Auto (`MediaLibraryService`)
* `RadioPlaybackService` hereda de `androidx.media3.session.MediaLibraryService` y declara los filtros `MediaLibraryService`, `MediaSessionService` y `MediaBrowserService` en `AndroidManifest.xml`, junto con `com.google.android.gms.car.application`.
* Expone un árbol jerárquico mediante `onGetLibraryRoot` y `onGetChildren` con tres nodos navegables desde la pantalla del vehículo:
  1. `cat_favoritas`: Emisoras favoritas globales persistidas.
  2. `cat_fm`: Dial FM (MHz).
  3. `cat_am`: Banda AM / Onda Media (kHz).

### 2.5. Seguridad y Ciclo de Vida en MIUI / HyperOS
* **Validación criptográfica (`CallerSecurityValidator`):** En `onConnect()`, verifica el `uid` y la huella **SHA-256** del certificado del cliente que intenta enlazarse a la sesión, rechazando cualquier aplicación de terceros no autorizada.
* **Apagado limpio de proceso (`v4.7`):** Capas como MIUI / HyperOS mantienen vivos los servicios `foregroundServiceType="mediaPlayback"` tras un `stop()` convencional, bloqueando la actualización de APKs. Al pulsar **`⏻ OFF`**, `RadioAudioControllerImpl.detener()` ejecuta `mediaController.stop()`, `mediaController.release()` y `context.stopService()`, liberando el proceso al instante.
---

## 3. Subsistema de Datos, Geografía e Inmunidad R8 (`:core:network` y `:core:database`)

### 3.1. Catálogo Híbrido y Sincronización Remota en Caliente
El flujo `EmisorasRepositoryImpl.obtenerEmisoras(codigoPais, comunidad, provincia)` opera en 3 fases reactivas mediante `kotlinx.coroutines.flow.flow`:
1. **Carga instantánea local:** Lee `emisoras_default.json` (o la caché reciente en `context.filesDir/emisoras_cache.json` si tiene menos de 1 hora) para ofrecer respuesta en $<15\text{ ms}$ sin depender de red.
2. **Actualización en caliente (*Hot-Sync*):** Descarga el catálogo JSON actualizado desde `https://githubusercontent.com`, validando cada URL antes de sobrescribir la caché.
3. **Expansión dinámica vía Radio Browser API:** Consulta en paralelo las emisoras activas del país y busca por nombre de provincia/comunidad para descubrir emisoras municipales y comarcales.

### 3.2. Inmunidad frente a Minificación R8
En compilaciones `Release` con `isMinifyEnabled = true`, la deserialización genérica con Gson (`TypeToken<List<Dto>>`) puede sufrir borrado de tipos si no se conservan reglas específicas. Para garantizar inmunidad total en dispositivos físicos, el analizador JSON se implementó con `org.json.JSONArray` y `org.json.JSONObject` nativos del SDK de Android.

### 3.3. Mapa Territorial y Normalización Diacrítica (`GeografiaEspana`)
* `GeografiaEspana` modela un `LinkedHashMap` con las **17 Comunidades Autónomas + 2 Ciudades Autónomas (Ceuta y Melilla)** y las **52 Provincias** de España.
* `EmisorasRepositoryImpl` normaliza todas las cadenas mediante `java.text.Normalizer` (`Form.NFD` eliminando marcas diacríticas) y aplica diccionarios de sinónimos bilingües y locales (ej. *A Coruña / La Coruña*, *Gipuzkoa / Guipúzcoa*, *Bizkaia / Vizcaya*, *Illes Balears / Mallorca / Ibiza*, *Cataluña / Catalunya / 3Cat*, *Cornellà / Baix Llobregat*).

### 3.4. Favoritos Globales y Autorreparación (*Self-Healing*)
* **Persistencia dual (`FavoritosRepositoryImpl`):** Sincroniza los favoritos tanto en Room (`FavoritoEntity`) como en `favoritos_globales.json`, permitiendo que una emisora guardada en cualquier provincia o país esté disponible globalmente en la pestaña **Favoritas** y en Android Auto.
* **Autorreparación:** `RadioPlayerViewModel` monitoriza `EstadoReproduccion.Error`. Si un flujo falla en tiempo de ejecución, busca automáticamente una URL alternativa activa para esa misma emisora en Radio Browser y relanza la sintonización.

---

## 4. Interfaz de Usuario (`:feature:player`) y Ergonomía

* **Dial Analógico en `Canvas` (`DialComponentes.kt`):** Renderiza 40 marcas graduadas, aguja roja iluminada y detecta gestos horizontales (`detectHorizontalDragGestures`) con vibración háptica (`HapticFeedbackType.TextHandleMove`) cada 0.3 MHz en FM o 25 kHz en AM.
* **Barrido Automático (`◀ SCAN` / `SCAN ▶`):** Interpola suavemente la posición de la aguja durante 14 pasos animados sobre las emisoras activas del filtro vigente, sintonizando al llegar y ejecutando `listState.animateScrollToItem(idx)` para centrar la emisora en pantalla.
* **Candado Anti-Toques (`🔓 / 🔒`):** Bloquea interacciones accidentales en el dial y en la selección de tarjetas manteniendo libre el desplazamiento vertical de lectura.
* **Panel Modal de Configuración (`PanelAjustesSheet.kt`):** Agrupa en un `ModalBottomSheet` con tarjetas desplegables unificadas (`TarjetaDesplegable`) la selección de **País, Comunidad Autónoma y Provincia**, el **Ecualizador DSP** y el **Temporizador de Apagado**.

---

## 5. Flujo de Compilación, Hardening y Entrega (`deploy.ps1`)

1. **Seguridad de Manifiesto:** `android:allowBackup="false"` para impedir la extracción de datos locales mediante ADB.
2. **Compilación Verificada:** El script `deploy.ps1` ejecuta `.\gradlew installDebug assembleRelease`, verifica `$LASTEXITCODE -eq 0`, copia el artefacto firmado a `app/build/outputs/apk/release/NRadio-v8.5.apk` y publica los cambios en la rama `main` de GitHub.
---

## 6. Evolución Arquitectónica (`v4.8` – `v7.2` · Diciembre 2026)

### 6.1. Grabador de Radio en Directo y Reproducción Local (`GrabadorRadio` · `v4.9` – `v5.7`)
* **Captura de Streams Remotos (`GrabadorRadio.kt` en `:core:audio`):**
  * Captura flujos HTTP/HTTPS en segundo plano (`Dispatchers.IO` con `SupervisorJob`) directamente en `getExternalFilesDir(Environment.DIRECTORY_MUSIC)/NRadio/`, evitando restricciones de permisos de `MediaStore` en Android 14/15 y MIUI/HyperOS.
  * Soporta tanto flujos progresivos (`MP3` / `AAC`) mediante lectura por bloques (`ByteArray(8192)`) como listas adaptativas **HLS (`.m3u8`)** descargando y concatenando segmentos `.ts` sin duplicación (`HashSet<String>`).
  * Blindado contra URLs locales (`startsWith("http")`) para impedir la creación de archivos vacíos de 0 bytes.
* **Reproducción Multi-Esquema (`DefaultDataSource.Factory`):**
  * `RadioPlaybackService` envuelve `OkHttpDataSource.Factory` dentro de `DefaultDataSource.Factory(this, dataSourceFactory)` y `RadioAudioControllerImpl` acepta esquemas `http`, `https`, `file` y `content`.
* **Gestión Reactiva (`Grabaciones`):**
  * `_grabaciones` se integra como `StateFlow` observado en `combine()` dentro de `RadioPlayerViewModel` para ofrecer borrado instantáneo (`🗑`) y reproducción directa con el Ecualizador DSP activo (ocultando contextualmente el botón `● REC` durante la escucha de archivos grabados).

### 6.2. Historial de Escuchas (`Recientes`) y Ergonomía de Navegación (`v4.8`, `v5.8`, `v6.5`)
* **Historial FIFO Persistente (`historial_recientes.json`):** Almacena las últimas **15 emisoras** únicas sintonizadas (excluyendo archivos grabados `rec_`) y restaura la frecuencia/banda de la última emisora al iniciar la app.
* **Selector Compacto de Géneros (`Todas ▾`):** Agrupación de 9 géneros (*Generalista, Noticias, Deportes, Música, Pop / Hits, Rock, Clásica / Jazz, Cultura, Local*) en un `DropdownMenu` junto a los chips independientes *Favoritas*, *Recientes* y *Grabaciones*, restableciendo su etiqueta automáticamente al cambiar de pestaña.

### 6.3. Arquitectura Híbrida de Fuentes 100% Gratuita y Autorreparación (`v5.9` – `v7.2`)
* **Ingesta Abierta de TDTChannels (`TdtChannelsParser.kt`):** Parser nativo (`org.json`) que descarga y filtra el catálogo público `https://tdtchannels.com` para España sin requerir claves API ni costes.
* **Autorreparación Multi-Intento y Respaldo de Cadena Matriz:** Ante un `EstadoReproduccion.Error`, `RadioPlayerViewModel` normaliza el nombre de la emisora (eliminando `+`, `-`, `FM`, `OM`), rota URLs alternativas sin repetir (`urlsIntentadas`) y recurre a la cadena matriz (*COPE, Cadena SER, Onda Cero, RNE, Onda Vasca, Canal Sur, RAC1*) si la delegación local no responde.
* **Purga de Enlaces Rotos y Deduplicación:** Exclusión preventiva de listas `.pls`/`.m3u`/`.html` incompatibles, soporte `usesCleartextTraffic="true"` para flujos HTTP regionales y prioridad absoluta del catálogo curado (`emisoras_default.json`) frente a copias externas duplicadas.
### 6.4. Telemetría Visual en Tiempo Real y Navegación Inteligente (`v7.3` – `v7.4`)
* **Vúmetro Estéreo LED (`VumetroEstereoLed` en `DialComponentes.kt`):**
  * Componente gráfico en `Canvas` integrado en la cabecera del dial analógico junto al indicador `● STEREO`, renderizando dos canales (`L` y `R`) de 10 segmentos LED con escala cromática de estudio (verde `#00E676` $\rightarrow$ ámbar `#FFC400` $\rightarrow$ rojo pico `#FF1744`) animados mediante `rememberInfiniteTransition` cuando `enDirecto` es activo.
* **Decodificación de Metadatos ICY / ID3 en Directo:**
  * `RadioAudioControllerImpl` escucha `Player.Listener.onMediaMetadataChanged(mediaMetadata)`, extrayendo `artist` y `title` de los flujos en streaming y exponiéndolos mediante `metadatosDirecto: StateFlow<String>` hacia el panel del dial sin requerir permisos adicionales.
* **Memoria de Filtro de Género y Listas Personales Universales (`v7.4`):**
  * La interfaz conserva el estado `ultimoGenero` al navegar hacia `Favoritas`, `Recientes` o `Grabaciones`, permitiendo retornar con un único toque al filtro de género previo sin desplegar el menú innecesariamente.
  * Las vistas `Favoritas` y `Recientes` muestran todas las emisoras almacenadas de forma transversal (independientemente de la banda FM/AM activa).
---

## 7. Suite Premium y Ergonomía Avanzada (`v8.0` – `v8.5` · Enero 2027)

### 7.1. Sistema de Temas Intercambiables (*Look & Feel*) y Chasis Perimetral
* **Paleta Dinámica (`TemaVisual.kt`):** Cuatro temas completos (*Estudio Hi-Fi Ámbar, Medianoche Cian, Consola Esmeralda, Aluminio Día*) accesibles desde el botón `🎨` en cabecera o desde Ajustes, con persistencia automática en `SharedPreferences` (`nradio_ui_prefs`) y marco exterior luminoso unificado (`BorderStroke` con degradado vertical).
* **Bloqueo Focalizado en Lista (`🔒` rojo / `🔓`):** Protege las tarjetas del catálogo frente a pulsaciones accidentales manteniendo libre el desplazamiento (`LazyColumn`) y los controles principales.

### 7.2. Salida Universal de Auriculares y Control Estricto de Velocidad (`v8.2` – `v8.4`)
* **Monitorización Multi-Perfil (`MonitorAuriculares.kt`):** Detección en tiempo real mediante `AudioDeviceCallback` de auriculares Bluetooth A2DP, BLE Audio (`TYPE_BLE_HEADSET`, `TYPE_BLE_SPEAKER`), USB-C, cable y submix Wi-Fi con forzado de `AudioManager.MODE_NORMAL` y acceso directo `🎧` al selector multimedia del sistema.
* **Velocidad 1.00x Estricta:** Configuración de `DefaultLivePlaybackSpeedControl` (`1.0f`) en `ExoPlayer` para evitar desviaciones de reloj en entornos virtualizados.

### 7.3. Despertador Musical (`⏰`) y Modo Conducción (`🚗`) (`v8.5`)
* **Despertador con Radio:** Corrutina supervisada en `RadioPlayerViewModel` vinculada al reloj del sistema (`Calendar`) que sintoniza automáticamente la emisora activa a la hora programada.
* **Modo Conducción (`PanelModoConduccion`):** Vista alternativa de alto contraste con botones táctiles extragrandes (`56.dp`–`64.dp`) para cambio rápido de emisora y transporte (`⏮ / ⏯ / ⏭`) en vehículo.
### 7.4. Menú Central `NRadio ▾`, Selector Horario Libre y Modo Salpicadero Completo (`v8.6` – `v9.0`)
* **Cabecera Despejada con Menú Unificado (`NRadio ▾`):** El distintivo principal actúa como disparador de `DropdownMenu` centralizando el acceso al **Modo Salpicadero**, la programación del **Despertador Musical** y la selección de **Look & Feel**, optimizando el espacio horizontal en pantallas móviles.
* **Despertador con Reloj Nativo (`TimePickerDialog`) y Píldora Contextual (`⏰ HH:mm`):** Selección libre de hora y minuto exacta; mientras la alarma está armada, la cabecera muestra una píldora luminosa interactiva que permite modificar la hora o cancelar la alarma en un toque.
* **Modo Salpicadero Desplazable (`PanelModoConduccion`):** Renderiza el catálogo filtrado completo mediante `LazyColumn` con botones táctiles de `68.dp` y controles de transporte de alto contraste (`⏮ / ⏯ / ⏭`).
### 7.5. Despertador Universal AOSP y Auto-Limpieza (`v9.1` – `v9.6`)
* **Arquitectura de Disparo Universal (`DespertadorReceiver` + `AlarmManager`):**
  * Combina `AlarmManager.setAlarmClock` / `setAndAllowWhileIdle` (estándar AOSP compatible con Android 8–16+ sin excepciones `SecurityException` en instalaciones externas) con un supervisor de precisión al segundo en `RadioPlayerViewModel`.
  * Al cumplirse la hora programada, `DespertadorReceiver` lanza `RadioPlaybackService` con `ACTION_DESPERTADOR_PLAY`, iniciando notificación `Foreground` inmediata (`startForeground`) y sintonizando automáticamente la emisora favorita o activa.
* **Auto-Desactivación en Disco y UI (`v9.6`):**
  * Tanto el servicio de audio como el `ViewModel` eliminan la clave `alarma_hora` de `SharedPreferences("nradio_ui_prefs")` y cancelan el `PendingIntent` en cuanto se dispara el despertador, retirando al instante la píldora `⏰ HH:mm` de la barra superior.