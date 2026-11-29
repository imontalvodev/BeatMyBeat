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
  - `AutoBrowseTree.kt`: lógica pura (ids, árbol, paginación, búsqueda, qué reproducir). Sin Android.
  - `AutoPrefsParser.kt`: lectura de favoritos/playlists con el mismo formato que `PlayerViewModel`,
    incluida la migración **de solo lectura** del formato antiguo `playlist_ids` (playlist "Mi Playlist"
    con id sintético; no escribe preferencias).
  - `AutoLibraryRepository.kt`: escaneo con `MediaStoreScanner` (caché 30 s; 5 s si sale vacío) y
    árbol construido una vez por combinación escaneo/preferencias/idioma. Un
    `OnSharedPreferenceChangeListener` (`favorites_ids`, `playlists_json`, `playlist_ids`) invalida el
    árbol al instante; se desregistra en `onDestroy`. Es bloqueante (siempre desde un hilo de fondo).
    Sin permiso de audio devuelve biblioteca vacía.
  - `AutoLibraryCallback.kt`: `MediaLibrarySession.Callback` (`onGetLibraryRoot`, `onGetChildren`,
    `onGetItem`, `onSetMediaItems`, `onAddMediaItems`, `onPlaybackResumption`, `onConnect`).
- Manifest: servicio `exported="true"` con los intent-filter de Media3/MediaBrowserService y
  `MEDIA_PLAY_FROM_SEARCH`; `meta-data com.google.android.gms.car.application` ->
  `res/xml/automotive_app_desc.xml` (`<uses name="media"/>`).
- Cadenas `auto_browse_*` en todos los `values*`.
- Tests: `androidUnitTest/.../playback/AutoBrowseTreeTest.kt`.

## Árbol de navegación

```
root (no se muestra)
├── Canciones   (songs)      todas, ordenadas por título
├── Favoritos   (favorites)  favoritos, ordenados por título
├── Playlists   (playlists)
│   └── <playlist> (playlist:<id>) -> sus canciones, en el orden de la playlist
└── Recientes   (recent)     últimas 50 por fecha de alta (dateAddedMs desc)
```

### Esquema de `mediaId`

| Elemento | mediaId |
| --- | --- |
| Raíz / categorías | `root`, `songs`, `favorites`, `playlists`, `recent` |
| Playlist | `playlist:<idPlaylist>` |
| Canción en una lista (navegación) | `track|<idPadre>|<idCanción>|<posición>` (idCanción = `DeviceTrack.id`; la posición distingue copias repetidas en una playlist) |
| Canción en el reproductor | **la URI de la pista**, igual que `parseQueue` |

La UI compara `PlaybackService.state.currentMediaId` con `track.uri`, por eso los `MediaItem` que
entran al `ExoPlayer` llevan la URI como `mediaId` y los ids compuestos solo existen en navegación.

Al elegir una canción, `onSetMediaItems` reproduce **toda su lista padre** empezando en esa posición
exacta (si la lista cambió, en la primera aparición de la canción). Elegir
una carpeta reproduce sus pistas desde el principio. Con `playFromSearch` (voz) se buscan coincidencias
en título/artista/álbum.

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
7. En el DHU abre el lanzador de apps -> **BeatMyBeat**. Navega Canciones / Favoritos / Playlists /
   Recientes y pulsa una canción.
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
- Las listas de navegación **no llevan carátula** (`artworkUri`); Auto muestra un icono genérico.
  La notificación sí usa la carátula como antes.
- Sin permiso de audio (`READ_MEDIA_AUDIO` / `READ_EXTERNAL_STORAGE`) la raíz se muestra pero las
  listas salen vacías. Hay que conceder el permiso desde la app en el móvil.
- Favoritos/playlists se releen al cambiar las preferencias; los archivos nuevos del dispositivo pueden
  tardar hasta 30 s en aparecer (caché del escaneo).
- El servicio es `exported="true"` y `onConnect` **acepta todos los controladores a propósito**: Android
  Auto, el Asistente y el sistema no se pueden enumerar. Solo expone biblioteca local y controles de
  reproducción; el shuffle de Media3 está deshabilitado para controladores externos y las acciones
  propias del servicio exigen el token por proceso.
