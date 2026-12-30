# Diseños de la app (Portada, Casete, Álbum)

Rutas relativas a `composeApp/src/androidMain/kotlin/com/imontalvodev/beatmybeat/`.

## Cómo está montado

- Cada pantalla tiene un **controlador** (estado, efectos y lógica) y un **dibujo** sin estado
  propio de negocio, que solo recibe estado y acciones.
  - `ui/feature/player/PlayerController.kt`, `PlayerUiState.kt`, `PlayerActions.kt`
  - `ui/feature/analyze/DownloadController.kt`, `LyricsBatch.kt`, `DownloadResultStatus.kt`
  - `ui/feature/profile/SettingsController.kt`
  - `ui/design/BarState.kt` (barra inferior)
- `ui/design/DesignScreens.kt` es el contrato. `LocalDesignScreens` entrega el diseño activo.
- Los controladores quedan por encima del cambio de diseño: cambiarlo no reinicia la reproducción
  ni la navegación. El desplazamiento que un dibujo guarde por su cuenta sí se pierde.
- Los tres diseños delegan de momento en `ClasicoScreens`.

## Contrato

```kotlin
internal interface DesignScreens {
    @Composable fun Library(state: PlayerUiState, actions: PlayerActions, modifier: Modifier)
    @Composable fun AddToPlaylist(state: PlayerUiState, actions: PlayerActions)
    @Composable fun LibraryDialogs(state: PlayerUiState, actions: PlayerActions)
    @Composable fun PlaylistPhotoPicker(state: PlayerUiState, actions: PlayerActions)
    @Composable fun NowPlaying(state: PlayerUiState, actions: PlayerActions, modifier: Modifier)
    @Composable fun Lyrics(state: PlayerUiState, actions: PlayerActions, modifier: Modifier)
    @Composable fun Queue(state: PlayerUiState, actions: PlayerActions)
    @Composable fun SleepTimer(state: PlayerUiState, actions: PlayerActions)
    @Composable fun Download(state: DownloadUiState, actions: DownloadActions, modifier: Modifier)
    @Composable fun Settings(state: SettingsUiState, actions: SettingsActions, modifier: Modifier)
    @Composable fun BottomBar(state: BarUiState, actions: BarActions)
    @Composable fun StatusBarBackground(route: String?, playerImmersive: Boolean, modifier: Modifier)
    fun drawsBehindStatusBar(route: String?, playerImmersive: Boolean): Boolean
    fun systemBars(theme: DesignTheme, route: String?, playerImmersive: Boolean): SystemBarStyle
    fun theme(input: DesignThemeInput): DesignTheme
}
```

Cuándo se llama cada parte: `Library` siempre (incluye los estados sin canciones);
`NowPlaying` con `nowPlaying.expanded`; `Lyrics` con `lyrics.open`; `Queue` con `queue.open`;
`SleepTimer` con `sleepTimer.sheetOpen`; `PlaylistPhotoPicker` con `playlists.photoPicker != null`;
`AddToPlaylist` con `addToPlaylist.open`; `LibraryDialogs` siempre que haya canciones. Las
superpuestas se dibujan en un `Box` sobre `Library` y deben absorber los toques.

## Reglas para implementar un diseño

- `state.progress` es un `State`: leer `.value` solo en el composable más pequeño que lo use.
- Lógica nueva no va en el diseño. Si falta algo en el estado o las acciones, se añade en la base.
- El botón Atrás ya lo gestiona el controlador (reproductor, letra, detalle de playlist, selección,
  selector de foto). La cola y «Añadir a playlist» registran su `BackHandler` en el dibujo clásico:
  un diseño propio debe registrar el suyo.
- Carátulas fuera del reproductor: `rememberTrackArtwork(uri, maxPx)` (`ui/design/DesignArtwork.kt`).
  Foto de playlist: `rememberPlaylistCover`. Mini reproductor global: `rememberMiniPlayer`.
- Pantalla `Lyrics` aparte: abrirla con `actions.lyrics.open()` y cerrarla con `close()`.
- Temporizador: abrirlo con `actions.sleepTimer.openSheet()`.
- Lote de letras en Ajustes: llamar `actions.loadLyricsStats()` al mostrarlo.
- Pintar con `MaterialTheme` y `currentBeatMyBeatThemeProfile()`.

## Activar el tema propio

Cada `*Theme.kt` ya tiene colores, tipografías y perfil, pero `portadaTheme` / `caseteTheme` /
`albumTheme` devuelven todavía el tema clásico. Para activarlo, cambiar esa función por:

- Portada: `DesignTheme(portadaThemeProfile(input), PortadaTypography)`
- Casete: `DesignTheme(caseteThemeProfile(), CaseteTypography)`
- Álbum: `DesignTheme(albumThemeProfile(), AlbumTypography)`

Portada usa su paleta mientras el usuario no haya elegido o creado un tema
(`SettingsUiState.usingDesignPalette`, `actions.useDesignPalette()` para volver). Casete y Álbum
usan paleta fija.

## Reparto de archivos

En `ui/design/`. Nadie necesita editar `*Screens.kt` ni los archivos comunes.

| Agente | Archivos Kotlin | Textos (`res/values*/`) |
| --- | --- | --- |
| Portada A: biblioteca y barra | `portada/PortadaLibrary.kt`, `PortadaPlaylists.kt`, `PortadaBar.kt`, `PortadaTheme.kt` | `strings_portada_biblioteca.xml` |
| Portada B: reproductor | `portada/PortadaNowPlaying.kt`, `PortadaLyrics.kt`, `PortadaQueue.kt`, `PortadaSleepTimer.kt` | `strings_portada_reproductor.xml` |
| Portada C: descargar y ajustes | `portada/PortadaDownload.kt`, `PortadaSettings.kt` | `strings_portada_descargar.xml` |
| Casete | todo `casete/` salvo `CaseteScreens.kt` | `strings_casete.xml` |
| Álbum | todo `album/` salvo `AlbumScreens.kt` | `strings_album.xml` |

Se pueden crear archivos nuevos dentro del propio paquete, con el prefijo del diseño (y, en
Portada, sin reutilizar nombres de otro agente).

Comunes (no editar): `ui/design/*.kt`, `ui/feature/**`, `ui/theme/**`, `MainActivity.kt`,
`res/font/`, `strings.xml`, `strings_design.xml`.

`PortadaTheme.kt` es de A: B y C ven los colores propios cuando A active el tema (o si se activa
antes en la base).

## Añadir un texto

1. Ponerlo en el archivo propio en las **seis** carpetas: `values`, `values-es`, `values-en`,
   `values-de`, `values-hr`, `values-pt`. `values` está en español.
2. Nombre con prefijo del diseño (`portada_bib_…`, `portada_rep_…`, `portada_des_…`, `casete_…`,
   `album_…`) para que no choque.
3. Reutilizar antes lo que ya existe en `strings.xml` y `strings_design.xml`.

## Fuentes

Instrument Sans (Portada), Shantell Sans y Barlow Semi Condensed (Casete), Familjen Grotesk y
Figtree (Álbum). TTF estáticas, licencia OFL en `docs/licenses/`. A Barlow Semi Condensed le falta
la ẞ mayúscula (U+1E9E): no escribir en mayúsculas textos alemanes con ß en esa fuente.

## Funciones que todo diseño debe conservar

### Biblioteca (`Library`)

- Sin permiso de audio: explicación y botón para concederlo (aviso si se deniega).
- Cargando: esqueletos. Sin canciones: invitación que lleva a Descargar.
- Pestañas Canciones, Favoritas y Playlists.
- Buscador con botón para borrar y acción de teclado; «sin resultados».
- Orden: recientes, antiguas, nombre A-Z, nombre Z-A.
- Reproducir y Aleatorio sobre la lista visible. Número de canciones.
- Índice alfabético para saltar (ordenando por nombre), tocando o arrastrando.
- Fila de canción: carátula, título, artista, duración, marca de favorita, indicador de «sonando».
  Toque para reproducir; pulsación larga para entrar en selección.
- Menú de fila: Reproducir a continuación, Añadir a la cola, añadir o quitar de favoritas, Añadir a
  playlist, Quitar de la playlist (en su detalle), Eliminar del dispositivo.
- Favoritas: estado vacío.
- Selección múltiple: contador, cerrar, Seleccionar todo, marcar o desmarcar; acciones: cola,
  reproducir a continuación, favoritas, playlist, quitar de la playlist, eliminar.
- Playlists: estado vacío con «crear la primera», botón de crear, foto o portada automática,
  número de canciones, abrir, reordenar (asa o pulsación larga, con vibración).
- Menú de playlist: cambiar nombre, cambiar foto, quitar foto (si tiene), eliminar.
- Detalle de playlist: volver, tocar la portada para cambiar la foto, menú, lista vacía.
- Foto de playlist: hoy se abre la galería (`actions.playlists.changeCover`). Nuevo para los
  diseños: `openPhotoPicker` + `PlaylistPhotoPicker` (galería, carátula de una canción de la lista
  con `useSongCover`, quitar foto, cargando y «sin carátulas»). Error si la imagen no se puede leer.
- Mini reproductor de la biblioteca: tocar o deslizar arriba para abrir, reproducir/pausar,
  siguiente, progreso, «sin canción».
- Avisos (toasts) de cola, favoritas, playlists, borrado y errores: los emite el controlador.

### Añadir a playlist

Cancelar y Atrás; buscador cuando hay más de 6 playlists; «sin coincidencias»; crear una nueva en
el sitio (nombre opcional); selección múltiple; botón «Añadir» o «Añadir a N».

### Diálogos

Confirmar borrado de canciones (una o varias; después Android puede pedir su propia aprobación),
duplicados al añadir (añadir igualmente u omitir), eliminar playlist, renombrar playlist (errores
de nombre vacío o repetido).

### Reproductor (`NowPlaying`)

- Cerrar (y Atrás). Cabecera «reproduciendo desde la biblioteca».
- Temporizador de apagado (con su estado visible) y botón de cola.
- Carátula (con las ondas animadas del clásico), título, artista.
- Favorita, barra de avance con tiempos (arrastrar y soltar), aleatorio, anterior,
  reproducir/pausar, siguiente, repetición (no, lista, una).

### Letra y karaoke (`Lyrics` o dentro del reproductor)

- Letra sincronizada (tocar una línea salta a ella) o plana.
- Cargando; sin letra, con botón «buscar letra»; sin red; instrumental; no disponible.
- Menú: volver a buscar y eliminar letra.
- Karaoke (solo con letra sincronizada): activar y desactivar, resaltado por palabra o aviso de
  «solo por líneas», tono de -6 a +6, velocidad y restablecer.

### Cola

Volver (y Atrás), número de canciones, vaciar, sonando ahora, aviso de cola vacía, «a
continuación» (indica si es aleatorio), tocar para reproducir; reordenar y quitar solo sin
aleatorio.

### Temporizador

5, 15, 30, 45, 60 y 90 minutos (`SleepTimer.PRESET_MINUTES`), al terminar la canción, desactivar,
tiempo restante y cancelar el diálogo.

### Descargar

- Indicador con el número de descargas en la cabecera.
- Modos URL, Canción y Letras.
- URL: campo con borrado y errores (formato, dominio no permitido, falta URL de playlist),
  resolviendo, vista previa con distintivo, descargar todo o una sola.
- Canción: título, artista y álbum; aviso si falta el dato obligatorio; lista de resultados con
  miniatura, fuente (YouTube o YT Music) y duración; diálogo de confirmación; esqueletos; errores
  de conexión y sin resultados.
- Formato de audio (todos los de `DownloadFormat.entries`).
- Letras: analizando, sin canciones, resumen, iniciar el lote, progreso (contador, encontradas,
  canción actual, fase), cancelar, nota de que sigue en segundo plano y aviso sin permiso de
  notificaciones.
- En curso: título, porcentaje, barra, fase, contador en lotes, cancelar (cancela todo) y número
  en cola.
- Disponible para los diseños: `downloadResultStatus` («Descargando», «En cola», «En tu
  biblioteca»). Es una estimación: el servicio no publica qué canciones esperan ni permite
  cancelar una sola.

### Ajustes

- Versión de la app.
- Ubicación de las canciones (elegir carpeta) y abrir la carpeta (aviso si no se puede).
- Selector de diseño (**imprescindible**: sin él no se puede salir del diseño).
- Selector de tema de color, personalizar fondo y personalizar texto.
- Idioma (diálogo). Android Auto.
- Buscar actualizaciones (en curso, al día, error, diálogo de versión nueva).
- Nota de uso responsable, código fuente, política de privacidad, licencia.

### Barra inferior (`BottomBar`)

- Pestañas Biblioteca, Descargar y Ajustes (solo en esas rutas y sin reproductor a pantalla
  completa).
- Barra global de descarga (fuera de Descargar y del reproductor): abrir Descargar y cancelar.
- Mini reproductor global en Descargar y Ajustes mientras haya una canción cargada.

### Fuera del contrato (comunes a todos)

Pantalla de inicio, avisos de versión nueva y de su descarga, personalizador de temas y los
mensajes del sistema. Toman los colores del tema activo.
