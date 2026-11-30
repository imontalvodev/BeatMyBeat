# Android Auto (app de medios)

BeatMyBeat se expone como **app de medios** en Android Auto (pantalla del coche, o el emulador DHU).
No tiene UI propia en el coche: Auto usa la plantilla de medios del sistema y el árbol de navegación
que publica `PlaybackService`.

## Qué se hizo

- `service/PlaybackService.kt` pasa de `Service` a `androidx.media3.session.MediaLibraryService`
  (Media3 1.10.1) y crea una `MediaLibrarySession` sobre el mismo `ExoPlayer` de siempre.
- **`onBind`**: `super.onBind(intent)` solo devuelve binder para los intents con acción
  `androidx.media3.session.MediaLibraryService` o `android.media.browse.MediaBrowserService`
  (Auto / MediaBrowser). El bind de la UI (`PlaybackServiceBinding`, Intent sin acción) recibe `null`
  de Media3 y se le entrega el `LocalBinder` de siempre, así que la UI no cambia.
- **Notificación / primer plano**: se mantiene la notificación propia (`buildNotification`). Se
  sobrescribe `onUpdateNotification` (sin llamar a `super`) para que Media3 no publique una segunda.
  Como Auto puede iniciar la reproducción sin UI (nadie llama a `loadQueue`), el listener
  `onIsPlayingChanged(true)` llama a `ensureForegroundWhilePlaying()`: arranca el servicio con
  `startForegroundService` (para que no muera al desconectarse Auto) y lo pasa a primer plano.
- `onTaskRemoved`: Media3 por defecto detendría el servicio al quitar la app de recientes porque él no
  gestiona el primer plano. Se sobrescribe **sin llamar a super y sin hacer nada**, igual que antes de
  Android Auto: el servicio sigue vivo (sonando o en pausa) hasta `ACTION_STOP`.
- **Acciones propias protegidas por token**: el servicio es `exported="true"`, así que cualquier app
  podría enviar `ACTION_STOP`/`PAUSE`/`NEXT`/... Todas las acciones propias se crean con
  `PlaybackService.createActionIntent` (UI, mini-reproductor y `PendingIntent` de la notificación), que
  añade un token aleatorio por proceso; `onStartCommand` ignora (y registra) las que no lo llevan. Un
  `PendingIntent` de una notificación huérfana de un proceso anterior también se ignora.
- **Primer plano**: `promoteToForegroundIfAllowed` llama siempre a `startForeground` (el permiso
  `POST_NOTIFICATIONS` solo afecta a que la notificación se vea) para cumplir el contrato de
  `startForegroundService`. Los fallos se registran con `Logger`.
- **Búsqueda por voz** (`android.media.action.MEDIA_PLAY_FROM_SEARCH`): Media3 no gestiona esa acción,
  así que `onStartCommand` la trata (no requiere token): lee `SearchManager.QUERY`, busca en el hilo de
  fondo y reproduce; consulta vacía = cola guardada o toda la biblioteca. También `playFromSearch` por
  sesión se resuelve en `onSetMediaItems`.
- **Shuffle**: `onConnect` retira `COMMAND_SET_SHUFFLE_MODE` a los controladores externos. El shuffle
  lo resuelve la UI con la cola preordenada; que Auto lo activase en ExoPlayer rompería next/prev.
- Código nuevo en `playback/`:
  - `AutoBrowseTree.kt`: lógica pura (ids, árbol, paginación, búsqueda, qué reproducir, fuentes de
    carátula). Sin Android.
  - `AutoArtworkProvider.kt`: `ContentProvider` de carátulas (ver más abajo).
  - `AutoPrefsParser.kt`: lectura de favoritos/playlists con el mismo formato que `PlayerViewModel`,
    incluida la migración **de solo lectura** del formato antiguo `playlist_ids` (playlist "Mi Playlist"
    con id sintético; no escribe preferencias).
  - `AutoLibraryRepository.kt`: escaneo con `MediaStoreScanner` (caché 30 s; 5 s si sale vacío) y
    árbol construido una vez por combinación escaneo/preferencias/idioma. Un
    `OnSharedPreferenceChangeListener` (`favorites_ids`, `playlists_json`, `playlist_ids`) invalida el
    árbol al instante; se desregistra en `onDestroy`. Es bloqueante (siempre desde un hilo de fondo).
    Sin permiso de audio devuelve biblioteca vacía.
  - `AutoLibraryCallback.kt`: `MediaLibrarySession.Callback` (`onGetLibraryRoot`, `onGetChildren`,
    `onGetItem`, `onSearch`, `onGetSearchResult`, `onSetMediaItems`, `onAddMediaItems`,
    `onPlaybackResumption`, `onConnect`, `onCustomCommand`).
- Manifest: servicio `exported="true"` con los intent-filter de Media3/MediaBrowserService y
  `MEDIA_PLAY_FROM_SEARCH`; `meta-data com.google.android.gms.car.application` ->
  `res/xml/automotive_app_desc.xml` (`<uses name="media"/>`).
- Cadenas `auto_browse_*`, `auto_permission_*` y `auto_action_repeat` en todos los `values*`.
- Tests: `androidUnitTest/.../playback/AutoBrowseTreeTest.kt` (árbol, ids, aleatorio, agrupación por
  inicial, álbumes/artistas, búsqueda, fuentes de carátula).

## Árbol de navegación

Auto muestra como máximo 4 pestañas en la raíz (solo carpetas). Cada pestaña lleva un icono
monocromo (`res/drawable/ic_auto_*.xml`, `android.resource://`).

```
root (no se muestra)
├── Recientes   (recent)     [Aleatorio] + últimas 50 por fecha de alta (dateAddedMs desc)
├── Favoritos   (favorites)  [Aleatorio] + favoritos A-Z
├── Playlists   (playlists)  cuadrícula con la foto de cada playlist
│   └── <playlist> (playlist:<id>) -> [Aleatorio] + sus canciones, en el orden de la playlist
└── Biblioteca  (library)    categorías (CATEGORY_LIST_ITEM) con icono
    ├── Canciones (songs)    [Aleatorio] + A-Z, agrupadas por inicial (GROUP_TITLE: A..Z, # = números/símbolos)
    ├── Álbumes   (albums)   cuadrícula con carátula
    │   └── <álbum> (album:<clave>) -> [Aleatorio] + canciones (por título)
    └── Artistas  (artists)  lista con imagen
        └── <artista> (artist:<clave>) -> [Aleatorio] + canciones (por título)
```

- **Aleatorio** (`shuffle|<idLista>`): elemento reproducible con icono de shuffle al principio de cada
  lista de pistas (solo si tiene más de una). Pulsarlo reproduce esa lista **barajada por nuestro
  código** (`Random.shuffled`, cola ya en orden definitivo, como el shuffle de la UI): el shuffle de
  Media3 sigue desactivado. No aparece en la búsqueda.
- **Álbum** = nombre + artista de la pista (comparación sin mayúsculas ni acentos); las pistas sin
  álbum no entran en "Álbumes". `DeviceTrack` no tiene número de pista, así que dentro del álbum se
  ordena por título. La clave de álbum/artista es un hash (SHA-1, 16 hex) del nombre normalizado:
  segura para usar en mediaId y para la URI de carátulas.
- **Orden A-Z**: ignora acentos; los títulos que no empiezan por letra van primero, bajo `#`, para
  que los grupos sean bloques contiguos (Auto lo exige).
- **Estilos de contenido**: la raíz (`onGetLibraryRoot`, extras de `LibraryParams`) declara
  `CONTENT_STYLE_SUPPORTED`, carpetas en cuadrícula y canciones en lista; cada carpeta lo sobrescribe
  en los extras de su propio `MediaMetadata` (Biblioteca: categorías en lista; Artistas: lista).
- Auto no pagina: se devuelve la lista completa si no se pide página (el código sigue respetando
  `page`/`pageSize` si llegan).

### Esquema de `mediaId`

| Elemento | mediaId |
| --- | --- |
| Raíz / pestañas / categorías | `root`, `recent`, `favorites`, `playlists`, `library`, `songs`, `albums`, `artists` |
| Playlist / álbum / artista | `playlist:<idPlaylist>`, `album:<clave>`, `artist:<clave>` |
| Aleatorio de una lista | `shuffle|<idLista>` (p. ej. `shuffle|favorites`, `shuffle|album:ab12...`) |
| Canción en una lista (navegación) | `track|<idPadre>|<idCanción>|<posición>` (idCanción = `DeviceTrack.id`; la posición distingue copias repetidas en una playlist). En resultados de búsqueda el padre es `search`: solo suena la canción elegida |
| Canción en el reproductor | **la URI de la pista**, igual que `parseQueue` |

Los ids `songs`, `favorites`, `playlists`, `recent`, `playlist:<id>` y `track|...` son los de antes. Los
ids nuevos son `library`, `albums`, `artists`, `album:`, `artist:` y `shuffle|`.

La UI compara `PlaybackService.state.currentMediaId` con `track.uri`, por eso los `MediaItem` que
entran al `ExoPlayer` llevan la URI como `mediaId` y los ids compuestos solo existen en navegación.

Al elegir una canción, `onSetMediaItems` reproduce **toda su lista padre** empezando en esa posición
exacta (si la lista cambió, en la primera aparición de la canción). Elegir una carpeta o "Aleatorio"
reproduce sus pistas desde el principio. Con `playFromSearch` (voz) se buscan coincidencias en
título/artista/álbum.

## Carátulas (`AutoArtworkProvider`)

El coche **descarga él mismo** el `artworkUri` de cada elemento de navegación (la sesión no lo carga),
así que hace falta un `ContentProvider` propio: `playback/AutoArtworkProvider.kt`, authority
`${applicationId}.autoart`, `exported="false"`, `grantUriPermissions="true"`.

- **Rutas** (la URI solo lleva claves opacas, nunca rutas de fichero): `/t/<hash(uri pista)>`,
  `/a/<clave álbum>`, `/r/<clave artista>`, `/p/<idPlaylist>`. Cada petición se valida contra el árbol
  último árbol construido (`AutoLibraryRepository.lastTree()`, lectura **no bloqueante**: los hilos
  binder nunca esperan a un escaneo de MediaStore; el escaneo se hace fuera del cerrojo del árbol). Lo
  que no esté da `FileNotFoundException` y dispara un refresco en segundo plano (un hilo, máx. cada
  15 s), así que una pista recién añadida tendrá carátula en la siguiente petición. La validación de la
  URI (authority, dos segmentos, prefijos `t/a/r/p`, id alfanumérico, tamaño) vive en
  `AutoArtworkRules` (puro, con tests).
- **Origen de la imagen**: pista = su carátula (`PlaybackArtworkHelper`: etiqueta embebida y luego
  `.meta.json`); álbum/artista = la primera de sus 6 primeras pistas que tenga imagen; playlist = su
  foto (`cover`, solo si es un fichero dentro de `filesDir` y de como máximo 8 MB) y, si no, la primera
  pista con imagen.
- **Tamaño**: el que pide el coche en las pistas de la raíz (`MEDIA_ART_SIZE_PIXELS`, por defecto
  320 px); `?s=<px>` lo sobrescribe (los `MediaItem` del reproductor piden 512). Recorte cuadrado
  centrado, JPEG calidad 85, múltiplos de 64 entre 128 y 1024.
- **Caché en disco** `cacheDir/auto_artwork/` (clave = ruta + origen + tamaño): máx. 600 ficheros /
  40 MB, se expulsan los menos usados (fecha de modificación actualizada al servir). Escritura a
  temporal + renombrado; máx. 3 generaciones a la vez; los ficheros de menos de 60 s no se expulsan y
  `openFile` reintenta una vez si aun así desaparece. La clave incluye `RENDER_VERSION` (súbela si
  cambias el recorte/calidad).
- **Sin imagen**: portada de marca (degradado + logo) generada una vez por tamaño
  (`placeholder_<px>.jpg`). Las pistas sin imagen se recuerdan en memoria 10 min para no reintentar.
- **Permiso de lectura**: el proveedor no está exportado, así que `onConnect` concede a cada
  controlador `grantUriPermission(paquete, content://<authority>/, READ | PREFIX)` en **cada**
  conexión (barato e idempotente: sobrevive a un reinicio del proceso con Auto conectado; se omite el
  propio paquete). El permiso por prefijo cubre todas las rutas y dura hasta
  reiniciar el dispositivo.
- **Dónde se usa**: elementos de navegación (pestañas con icono `android.resource://`, categorías,
  álbumes, artistas, playlists, canciones, "Aleatorio") **y** los `MediaItem` del reproductor
  (`toPlayerItem` y `parseQueue`: la clave sale del hash de la URI de reproducción, que es lo único que
  tiene `parseQueue`). Así la pantalla de reproducción de Auto, el bloqueo y los controles del sistema
  muestran portada; esa carga la hace el `BitmapLoader` de la propia sesión. La notificación sigue
  usando su lógica propia (`scheduleNotificationArtwork`), sin cambios.

## Búsqueda

`onSearch` + `onGetSearchResult` (antes Media3 anunciaba búsqueda pero devolvía `ERROR_NOT_SUPPORTED`).
Resultados agrupados con `GROUP_TITLE`: **Canciones**, **Álbumes**, **Artistas** y **Playlists**
(hasta 30 por grupo; las canciones que empiezan por la consulta van primero). Sin mayúsculas ni
acentos (`AutoBrowseTree.searchGroups`). `onSearch` siempre llama a
`session.notifySearchResultChanged` (en el hilo principal, aunque haya 0 resultados), porque el
navegador legado espera ese aviso para pedir los resultados. Elegir una canción de la búsqueda
reproduce solo esa canción. La búsqueda por voz (`playFromSearch`) usa `AutoBrowseTree.search`, con la
misma normalización.

## Sin permiso de audio

Sin `READ_MEDIA_AUDIO` / `READ_EXTERNAL_STORAGE`, `onGetChildren` (salvo la raíz) y
`onGetSearchResult` devuelven un error `ERROR_SESSION_AUTHENTICATION_EXPIRED` con mensaje localizado
(`auto_permission_message`) y extras `EXTRAS_KEY_ERROR_RESOLUTION_ACTION_LABEL_COMPAT` /
`..._INTENT_COMPAT` (`PendingIntent` inmutable a `MainActivity`). Media3 lo replica al estado de
reproducción de la sesión legada y Auto muestra el mensaje con un botón "Abrir en el móvil". Ese es el
único código de error que Media3 replica a navegadores legados (con otros, Auto solo ve una lista
vacía). El error se limpia solo al devolver la siguiente lista con éxito.

## Botón de repetir en reproducción

`PlaybackService.updateRepeatButton()` publica con `setMediaButtonPreferences` (Media3 1.10) un
botón con un `SessionCommand` propio (`CYCLE_REPEAT`) y el icono según el modo (`ICON_REPEAT_OFF/ALL/
ONE`); `onCustomCommand` ejecuta el mismo ciclo que `ACTION_CYCLE_REPEAT` de la notificación
(`AutoLibraryCallback.cycleRepeatMode`) y `onRepeatModeChanged` actualiza el icono. **No** hay botón de
favorito: `PlayerViewModel` guarda los favoritos en memoria (`_favoriteIds`) y los reescribe enteros;
tocar `favorites_ids` desde el servicio sin que el ViewModel lo recargue provocaría pérdidas de datos.
Haría falta un listener de preferencias en el ViewModel (fuera del alcance de este cambio).

## Reanudar

`onPlaybackResumption` devuelve la cola guardada por la UI (`player_playback_queue_json`, resuelta con
`resolvePlaybackQueueSnapshot`) con su posición; si no hay, todas las canciones por título.

## Probar con el Desktop Head Unit (DHU)

Requisitos: SDK Manager -> SDK Tools -> **Android Auto Desktop Head Unit Emulator**
(`$ANDROID_SDK/extras/google/auto/desktop-head-unit`), móvil con la app **Android Auto** instalada y
USB con depuración.

1. Instala la build debug de BeatMyBeat en el móvil y concede el permiso de música/audio.
2. En la app **Android Auto**: Ajustes -> toca varias veces "Versión" hasta activar el **modo
   desarrollador**.
3. Menú (⋮) -> **Ajustes de desarrollador** -> activa **Orígenes desconocidos** (Unknown sources), que
   hace falta para apps no instaladas desde Play Store.
4. Menú (⋮) -> **Iniciar servidor de unidad principal** (Start head unit server). Aparece una
   notificación.
5. En el PC: `adb forward tcp:5277 tcp:5277`
6. En el PC: `cd $ANDROID_SDK/extras/google/auto && ./desktop-head-unit`
7. En el DHU abre el lanzador de apps -> **BeatMyBeat**. Navega Recientes / Favoritos / Playlists /
   Biblioteca (Canciones, Álbumes, Artistas), pulsa una canción o "Aleatorio" y prueba la búsqueda
   (lupa). Comprueba que las carátulas y los iconos de las pestañas aparecen.
8. Comprobar: suena, aparece una única notificación, la mini-barra de la app muestra la misma
   canción, siguiente/anterior funcionan, y tras cerrar el DHU la música sigue (o se pausa) sin crash.

Si la app no aparece: revisa que el servicio esté en el manifest fusionado
(`composeApp/build/intermediates/merged_manifests/...`) y que "Orígenes desconocidos" siga activo.
Log útil: `adb logcat | grep -E "AutoLibrary|PlaybackService|MediaSession"` (el `Logger` solo escribe
en debug).

## Limitaciones conocidas

- La cola iniciada desde Auto **no se guarda** en el snapshot de la UI (`PlaybackQueueSnapshot` lo
  escribe `PlayerScreen`): al abrir la app, la UI puede mostrar otra cola hasta que se reproduzca algo
  desde ella. La canción actual sí se refleja (mismo `currentMediaId`).
- Las carátulas se generan al pedirlas (leer etiquetas de audio): la primera vez que se abre una
  cuadrícula grande pueden tardar en aparecer; después salen de la caché en disco. Pistas sin imagen =
  portada de marca. Álbumes/artistas/playlists solo prueban sus 6 primeras pistas.
- El grant por prefijo a los controladores no se ha podido probar en un dispositivo/DHU desde el
  entorno de desarrollo del cambio: si el coche muestra cuadrículas vacías, revisa en logcat
  `AutoArtworkProvider` y `Permission Denial` (que `onConnect` llegó a conceder al paquete del host).
- El álbum se define por nombre + artista de la pista: un álbum de recopilación con artistas distintos
  se reparte en varios álbumes. Sin número de pista, el orden dentro del álbum es por título.
- Sin permiso de audio (`READ_MEDIA_AUDIO` / `READ_EXTERNAL_STORAGE`) las listas devuelven un error con
  botón "Abrir en el móvil" (ver arriba). Hay que conceder el permiso desde la app en el móvil.
- Favoritos/playlists se releen al cambiar las preferencias; los archivos nuevos del dispositivo pueden
  tardar hasta 30 s en aparecer (caché del escaneo).
- El servicio es `exported="true"` y `onConnect` **acepta todos los controladores a propósito**: Android
  Auto, el Asistente y el sistema no se pueden enumerar. Solo expone biblioteca local y controles de
  reproducción; el shuffle de Media3 está deshabilitado para controladores externos y las acciones
  propias del servicio exigen el token por proceso.
