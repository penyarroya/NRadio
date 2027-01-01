# Bitácora de Desarrollo — Proyecto NRadio

**Última actualización:** 28 de diciembre de 2026 (21:25 CET)  
**Versión estable actual:** `v3.5` (`versionCode = 22`)  
**Repositorio:** `https://github.com`  
**Dispositivos validados:** Emulador Pixel 4 (API 34) y Xiaomi Mi 10 (MIUI / HyperOS)

---

## Estado Actual al Cierre de Sesión (v3.5)

### Lo que ya está terminado y funcionando
1. **Arquitectura Modulith (6 módulos):** `:app`, `:core:domain`, `:core:network`, `:core:database`, `:core:audio` y `:feature:player` desacoplados con Hilt + KSP.
2. **Sintonizador Dual AM / FM con Dial Analógico `Canvas`:**
   * Escala graduada en tiempo real para **FM (87.5 – 108.0 MHz)** y **AM / Onda Media (530 – 1700 kHz)** con aguja roja, indicador LED `FM STEREO / AM MONO` y vibración háptica.
   * **Barrido Automático (`◀ SCAN` / `SCAN ▶`):** Recorre el dial animando la aguja y sintoniza automáticamente la siguiente emisora disponible en la banda activa.
3. **Catálogo JSON Nativo + Sincronización Remota + Autorreparación:**
   * Lectura mediante `org.json.JSONArray` (inmune a ofuscación R8) desde `app/src/main/assets/emisoras_default.json` (18 cadenas FM + 14 cadenas AM/OM verificadas).
   * Sincronización en caliente desde `https://githubusercontent.com`.
   * Sistema de autorreparación automática (*Self-Healing*): si un stream devuelve error, consulta Radio Browser API en tiempo real y sintoniza un enlace alternativo activo.
4. **Audio Avanzado, Ecualizador DSP y Android Auto:**
   * Motor híbrido Media3 (`HlsMediaSource` para `.m3u8` + `DefaultMediaSourceFactory` para MP3/AAC) sobre `OkHttpDataSource`.
   * `EcualizadorHardware` (5 bandas + Bass Boost) con selector visual en cabecera (*Plana, Voz, Música, Graves, Rock*).
   * `RadioPlaybackService` convertido a `MediaLibraryService` compatible con **Android Auto** (carpetas *Favoritas*, *Banda FM* y *Banda AM*).
   * Liberación limpia `onTaskRemoved()` para permitir actualizaciones de APK sin reiniciar el Xiaomi Mi 10.
5. **Interfaz Optimizada y CI/CD Local:**
   * Cabecera limpia con icono vectorial de lupa (`Canvas`) desplegable, selector de País y Comunidad/Provincia, cabecera fija y scroll independiente únicamente sobre la lista de emisoras.
   * Script `deploy.ps1` que compila Debug + Release, genera `NRadio-vX.Y.apk` y hace `git push` automático solo si `BUILD SUCCESSFUL`.

---

## Punto Exacto donde Retomar Mañana
* **Afinado del filtro por Comunidades / Provincias:**
  * *Diagnóstico:* En `EmisorasRepositoryImpl.kt`, aunque ya se filtra localmente por palabras clave de comunidad sobre 160 emisoras de España, algunas emisoras nacionales de Radio Browser (que no incluyen el nombre de la ciudad en su título o etiqueta `state`) o emisoras de comunidades específicas necesitan un mapeo más preciso y evitar duplicados entre emisoras locales y remotas.
  * *Siguiente paso al retomar:* Refinar `EmisorasRepositoryImpl.kt` para separar limpiamente **Emisoras Nacionales** vs **Emisoras Autonómicas/Locales** por comunidad y mostrar el contador de emisoras encontradas junto al filtro.

---

## Historial de Versiones
* **v1.0 – v1.5:** Base Modulith, seguridad SHA-256, firma RSA-2048, Room, CDNs de RTVE (`rtvelivestream.rtve.es`).
* **v2.0 – v2.4:** Dial analógico `Canvas` AM/FM, icono adaptativo propio, catálogo JSON, autorreparación de streams y script `deploy.ps1`.
* **v2.5 – v2.8:** Ecualizador Hardware DSP (5 bandas + Bass Boost), soporte Android Auto (`MediaLibraryService`), sincronización remota GitHub Raw y menú `EQ` en barra superior.
* **v2.9 – v3.1:** Parser JSON nativo inmune a R8, scroll independiente de lista, ampliación a 14 emisoras AM/OM y `onTaskRemoved` para MIUI.
* **v3.2 – v3.5:** Eliminación de presintonías redundantes, icono vectorial de lupa en cabecera, botones visibles `◀ SCAN` / `SCAN ▶` y filtro geográfico por País y Comunidad.
---

## Sesión de Cierre Documental y Consolidación (`v4.7` · 29/12/2026)
* **Reconstrucción de Documentación Técnica:** Redacción exhaustiva de `README.md`, `INFORMETECNICO.md` (desglose de los 6 módulos Modulith, motor híbrido Media3 HLS/MP3, DSP, Android Auto, seguridad SHA-256 + R8 y mapa territorial de 19 Autonomías / 52 Provincias) y `BITACORA.md` completa.
* **Verificación de Producción:** Artefacto final `app/build/outputs/apk/release/NRadio-v4.7.apk` (`versionCode = 31`) validado en dispositivo físico Xiaomi Mi 10 (MIUI/HyperOS) con apagado limpio de proceso en `⏻ OFF`, favoritos globales persistentes y candado anti-toques.
* **Estado del Repositorio:** Rama `main` sincronizada al 100% en `penyarroya/NRadio`.
---

## Sesión de Mejora Continua (`v4.8` · 29/12/2026)
* **Historial de Escuchas (`Recientes`):** Incorporación de la pestaña **Recientes** en la barra de categorías con persistencia local en `historial_recientes.json` (límite rotativo FIFO de las últimas 15 emisoras únicas sin duplicados).
* **Memoria de Última Emisora:** Al abrir NRadio, el dial analógico se posiciona automáticamente en la frecuencia y banda (FM/AM) de la última emisora escuchada, lista para arrancar con un toque en `⏻ ON` o `Play`.
* **Artefacto Release:** `app/build/outputs/apk/release/NRadio-v4.8.apk` (`versionCode = 32`).
---

## Grabador de Radio en Directo (4.9 · 29/12/2026)
* **Grabador ● REC HLS + MP3/AAC (GrabadorRadio):** Captura flujos en directo directamente en Música/NRadio/ mediante MediaStore con contador en tiempo real (■ mm:ss), sin permisos invasivos.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v4.9.apk (ersionCode = 33).
---

## Reproductor y Gestor Integrado de Grabaciones (5.0 · 29/12/2026)
* **Pestaña Grabaciones:** Consulta directa a MediaStore (Music/NRadio/) para listar, reproducir con el Ecualizador DSP activo y eliminar (🗑) grabaciones sin salir de NRadio.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v5.0.apk (ersionCode = 34).
---

## Soporte Universal URI content:// y ile:// (5.1 · 29/12/2026)
* **Reproducción Local de Grabaciones:** Incorporación de DefaultDataSource.Factory envolviendo OkHttpDataSource en RadioPlaybackService para reproducir tanto flujos remotos http/https (HLS/MP3) como archivos grabados localmente vía MediaStore (content://).
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v5.1.apk (ersionCode = 35).
---

## Contenedor MPEG-TS (.ts) para Grabaciones HLS y DefaultDataSource Verificado (5.2 · 29/12/2026)
* **Compatibilidad Total de Grabación y Reproducción:** Las emisoras HLS (.m3u8) se guardan como .ts (udio/mp2t) y RadioPlaybackService usa DefaultDataSource.Factory para decodificar esquemas content:// y ile:// con ExoPlayer.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v5.2.apk (ersionCode = 36).
---

## Separación de Historial y Grabaciones (5.3 · 29/12/2026)
* **Historial Limpio:** Exclusión automática de archivos locales (ec_) en Recientes y purga retroactiva al cargar el historial.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v5.3.apk (ersionCode = 37).
---

## Preservación de URI Local en MediaLibrarySession (5.4 · 29/12/2026)
* **Reproducción Garantizada de Grabaciones:** Implementación explícita de onAddMediaItems en RadioPlaybackService y construcción de MediaItem con Uri.parse() para preservar esquemas content:// en Media3.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v5.4.apk (ersionCode = 38).
---

## Validación Multi-Esquema (http, ile, content) (5.5 · 29/12/2026)
* **Reproducción de Grabaciones Locales:** Actualizada la validación de esquema en RadioAudioControllerImpl para aceptar ile:// y content:// además de http/https, eliminando el error URL no válida al reproducir grabaciones.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v5.5.apk (ersionCode = 39).
---

## UX Contextual en Reproducción de Grabaciones (5.6 · 29/12/2026)
* **Interfaz Limpia:** Ocultación automática del botón ● REC al reproducir archivos grabados locales y eliminación instantánea en UI al pulsar 🗑.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v5.6.apk (ersionCode = 40).
---

## Flujo Reactivo y Blindaje de Grabaciones (5.7 · 29/12/2026)
* **Refresco Instantáneo al Eliminar:** Inclusión de _grabaciones dentro de combine() en RadioPlayerViewModel y blindaje en GrabadorRadio para evitar archivos vacíos de 0 bytes.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v5.7.apk (ersionCode = 41).
---

## Barra Compacta con Desplegable de Géneros (5.8 · 29/12/2026)
* **Menú Desplegable Todas ▾:** Agrupación de los 9 géneros (*Generalista, Noticias, Deportes, Música, Pop / Hits, Rock, Clásica / Jazz, Cultura, Local*) en un desplegable junto a *Favoritas*, *Recientes* y *Grabaciones*, eliminando el desplazamiento horizontal excesivo.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v5.8.apk (ersionCode = 42).
---

## URLs Locales Verificadas y Autorreparación Multi-Intento (5.9 · 29/12/2026)
* **Emisoras Locales y Regionales:** Actualización de *Ràdio Cornellà* (enacast.com), *COPE Sevilla* (lumotion.com) y *Onda Madrid*, habilitación de usesCleartextTraffic para flujos regionales HTTP y rotación en cascada de alternativas ante fallos.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v5.9.apk (ersionCode = 43).
---

## Incorporación de Cadena SER - Radio Valencia (6.1 · 29/12/2026)
* **Catálogo Provincial:** Añadida señal oficial de *Cadena SER - Radio Valencia* (100.4 MHz) en emisoras_default.json con soporte StreamTheWorld AAC.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v6.1.apk (ersionCode = 45).
---

## Depuración de Entradas Fantasma y Stream SER Valencia (6.2 · 29/12/2026)
* **Catálogo Limpio:** Exclusión de registros fantasma sin audio (Local News) en EmisorasRepositoryImpl y actualización de *Cadena SER - Radio Valencia* (CADENASERAAC.aac).
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v6.2.apk (ersionCode = 46).
---

## Integración de Catálogo Abierto TDTChannels (6.4 · 29/12/2026)
* **Fuente Híbrida 100% Gratuita:** Incorporación de TdtChannelsParser para ingerir emisoras nacionales, autonómicas y locales de España verificadas diariamente (https://tdtchannels.com), manteniendo el catálogo curado en GitHub como capa primaria y Radio Browser como respaldo internacional.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v6.4.apk (ersionCode = 48).
---

## Corrección de Estado del Desplegable de Géneros (6.5 · 29/12/2026)
* **Separación Clara de Pestañas:** Al seleccionar Favoritas, Recientes o Grabaciones, el selector desplegable de géneros se restablece a Todas ▾ sin arrastrar el nombre de la pestaña activa.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v6.5.apk (ersionCode = 49).
---

## Auditoría y Reparación Integral del Catálogo (6.7 · 29/12/2026)
* **Verificación HTTP 200 en todo el Catálogo:** Test automatizado sobre todas las emisoras FM y AM/OM de emisoras_default.json y sustitución de flujos caídos por endpoints activos verificados (lastcheckok=1).
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v6.7.apk (ersionCode = 51).
---

## Flujo Directo tvelivestream para RNE Radio 5 Todo Noticias (6.8 · 29/12/2026)
* **Homogeneidad de CDN RTVE:** Actualización de *RNE Radio 5 Todo Noticias* (FM y OM) al servidor directo tvelivestream.rtve.es/rtvesec/rne/rne_r5_madrid_main.m3u8 utilizado por el resto de emisoras de RTVE.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v6.8.apk (ersionCode = 52).
---

## Verificación HTTP 200 en Emisoras Autonómicas y Provinciales (7.0 · 29/12/2026)
* **Catálogo 100% Operativo:** Actualización y validación activa de *COPE Sevilla*, *À Punt Ràdio*, *Radio Popular Herri Irratia* y *Onda Vasca Gipuzkoa* en emisoras_default.json.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v7.0.apk (ersionCode = 54).
---

## Migración a Streams HTTPS Modernos (7.1 · 29/12/2026)
* **Eliminación de Fallos Shoutcast ICY:** Sustitución de flujos antiguos sin cabecera HTTP estándar en *COPE Sevilla (99.6)*, *Radio Popular Herri Irratia (90.0)* y *Onda Vasca Gipuzkoa* por endpoints HTTPS verificados.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v7.1.apk (ersionCode = 55).
---

## Bloqueo de Duplicados Externos Rotos (7.2 · 29/12/2026)
* **Prioridad de Catálogo Curado.** Exclusión de fichas duplicadas externas con servidores caducados para *COPE Sevilla (99.6)*, *Radio Popular Herri Irratia (90.0)* y *Onda Vasca Gipuzkoa (106.9)*, garantizando reproducción HTTPS inmediata.
* **Artefacto Release.** pp/build/outputs/apk/release/NRadio-v7.2.apk (ersionCode = 56).
---

## Vúmetro Estéreo LED y Metadatos ICY en Directo (7.3 · 29/12/2026)
* **Vúmetro Estéreo L/R en Canvas:** Barras LED de 12 segmentos (verde/ámbar/rojo pico) integradas en el panel del dial analógico cuando la señal está en directo.
* **Metadatos ICY / ID3 en Vivo:** Captura de Player.Listener.onMediaMetadataChanged para mostrar canción, artista o programa en tiempo real bajo el dial.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v7.3.apk (ersionCode = 57).
---

## Memoria de Filtro de Género y Listas Universales (7.4 · 29/12/2026)
* **Retorno Inteligente al Último Género:** Al regresar desde Favoritas, Recientes o Grabaciones, pulsar el selector de género restaura inmediatamente la última selección activa (Todas o el género elegido) sin abrir el desplegable.
* **Visibilidad Global en Listas Personales:** Favoritas y Recientes muestran todas las emisoras guardadas independientemente de la banda activa.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v7.4.apk (ersionCode = 58).
---

## Rediseño Visual Hi-Fi, Temas Intercambiables y Bloqueo Total (8.0 · 01/01/2027)
* **Carátula Moderna con Borde Luminoso y 4 Estilos (*Look & Feel*):** Selector de temas (*Estudio Hi-Fi Ámbar, Medianoche Cian, Consola Esmeralda, Aluminio Día*) en Ajustes con borde degradado sutil.
* **Bloqueo Total Anti-Toques (🔒 BLOQUEADO / 🔓):** Escudo visual completo sobre dial, listas y reproductor con indicador rojo inequívoco en cabecera.
* **Inicio en ⏻ OFF:** Estado inicial sincronizado con el silencio real hasta pulsar encendido o sintonizar.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v8.0.apk (ersionCode = 60).
---

## Chasis Exterior Perimetral y Bloqueo Focalizado en Lista (8.1 · 01/01/2027)
* **Marco Exterior Unificado:** Borde sutil degradado alrededor de toda la pantalla acorde al *Look & Feel* elegido, integrando cabecera, dial y lista de emisoras.
* **Bloqueo Inteligente de Lista (🔒 rojo / 🔓):** Permite hacer *scroll* por el catálogo mientras protege las tarjetas frente a toques accidentales sin oscurecer ni bloquear el resto de controles.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v8.1.apk (ersionCode = 61).
---

## Selector Rápido de Temas en Cabecera y Velocidad 1.0x Estricta (8.2 · 01/01/2027)
* **Paleta 🎨 en Cabecera:** Cambio instantáneo entre los 4 estilos visuales (*Estudio Hi-Fi Ámbar, Medianoche Cian, Consola Esmeralda, Aluminio Día*) afectando a toda la aplicación y al marco exterior.
* **Audio a Velocidad 1.00x Estricta:** Desactivación de la aceleración automática de latencia en DefaultLivePlaybackSpeedControl para evitar audio acelerado en emuladores.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v8.2.apk (ersionCode = 62).
---

## Selector Universal de Salida de Audio y Auriculares (8.4 · 01/01/2027)
* **Soporte Universal de Salidas:** Detección automática de auriculares inalámbricos (*Mi True Wireless / Bluetooth A2DP / BLE Audio*), USB-C, cable y Wi-Fi (TYPE_REMOTE_SUBMIX) con forzado de AudioManager.MODE_NORMAL.
* **Acceso Directo 🎧 en Cabecera:** Al tocar 🎧 se abre el selector nativo de dispositivos multimedia/Bluetooth del sistema para cambiar de auricular al instante.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v8.4.apk (ersionCode = 64).
---

## Suite Premium: Despertador Musical, Modo Conducción y Persistencia Visual (8.5 · 01/01/2027)
* **Despertador Musical (⏰):** Programación horaria desde Ajustes para encender automáticamente la radio a la hora elegida.
* **Modo Conducción (🚗):** Interfaz de salpicadero con botones gigantes de alto contraste para acceso directo a emisoras y salto secuencial (⏮ / ⏯ / ⏭).
* **Persistencia de *Look & Feel* y Salida Universal:** Almacenamiento en disco del tema visual seleccionado (🎨) y soporte universal de auriculares inalámbricos/USB/Wi-Fi (🎧).
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v8.5.apk (ersionCode = 65).
---

## Menú Desplegable Central NRadio ▾ (8.7 · 01/01/2027)
* **Cabecera Limpia y Espaciosa:** Conversión del logotipo NRadio ▾ en menú principal interactivo que agrupa *Modo Salpicadero (🚗)*, *Despertador Musical (⏰)* y *Look & Feel (🎨)*, eliminando iconos saturados en la barra superior.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v8.7.apk (ersionCode = 67).
---

## Selector Horario Libre para Despertador (8.8 · 01/01/2027)
* **Reloj Selector Nativo (TimePickerDialog):** Sustitución de horas predefinidas por selección libre de hora y minuto exacta desde el menú NRadio ▾ y desde Ajustes, con opción rápida de apagado.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v8.8.apk (ersionCode = 68).
---

## Indicador Visual de Despertador y Modo Salpicadero Completo (8.9 · 01/01/2027)
* **Aviso Permanente en Cabecera (⏰ HH:mm):** Indicador luminoso interactivo en la barra principal mientras el despertador está programado.
* **Modo Salpicadero Completo:** Lista desplazable (LazyColumn) con todas las emisoras disponibles en botones extragrandes (68.dp) y tipografía de alto contraste.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v8.9.apk (ersionCode = 69).
---

## Control Rápido desde Píldora de Despertador (9.0 · 01/01/2027)
* **Menú Contextual en Píldora ⏰ HH:mm:** Al pulsar el indicador de alarma en la barra superior permite cambiar la hora o cancelar el despertador directamente.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v9.0.apk (ersionCode = 70).
---

## Cierre Consolidado de Arquitectura y Experiencia de Usuario (9.0 · 01/01/2027)
* **Menú Desplegable Unificado NRadio ▾:** Centralización de *Modo Salpicadero*, *Despertador (TimePickerDialog)* y *Look & Feel* liberando espacio en la barra superior.
* **Interacción Directa en Píldora de Alarma (⏰ HH:mm):** Menú contextual inmediato para cambiar la hora o cancelar el despertador desde la cabecera.
* **Documentación Sincronizada:** README.md, BITACORA.md e INFORMETECNICO.md alineados con NRadio-v9.0.apk (ersionCode = 70).
---

## Blindaje de Permisos de Alarma Exacta en Android 12+ / MIUI (9.2 · 01/01/2027)
* **Prevención de SecurityException:** Validación mediante AlarmManager.canScheduleExactAlarms() con respaldo setAndAllowWhileIdle y apertura guiada de ACTION_REQUEST_SCHEDULE_EXACT_ALARM si MIUI requiere activación manual.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v9.2.apk (ersionCode = 72).
---

## Despertador Inmediato Sin Pantallas Externas (9.4 · 01/01/2027)
* **Programación Directa Universal:** Al aceptar la hora en el reloj se programa la alarma silenciosamente mediante setAlarmClock / setAndAllowWhileIdle sin abrir pantallas de ajustes del sistema.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v9.4.apk (ersionCode = 74).
---

## Despertador Híbrido de Precisión Universal (9.5 · 01/01/2027)
* **Doble Motor de Disparo (Inmediato + Segundo Plano):** Temporizador activo de alta precisión (1s) combinado con respaldo AlarmManager + startForeground inmediato para sonar al segundo exacto en cualquier dispositivo Android.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v9.5.apk (ersionCode = 75).
---

## Limpieza Automática del Despertador Tras Sonar (9.6 · 01/01/2027)
* **Auto-Desactivación Inmediata:** Al cumplirse la hora programada, tanto RadioPlaybackService como RadioPlayerViewModel eliminan automáticamente la alarma de SharedPreferences y de la barra superior.
* **Artefacto Release:** pp/build/outputs/apk/release/NRadio-v9.6.apk (ersionCode = 76).
---

## Cierre Documental Integral (9.6 · 01/01/2027)
* **Sincronización Total:** Alineación de README.md, BITACORA.md e INFORMETECNICO.md con la arquitectura final 9.6 (ersionCode = 76, despertador híbrido con auto-limpieza, DespertadorReceiver AOSP y arranque directo en ForegroundService).