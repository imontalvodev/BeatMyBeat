# BeatMyBeat 1.6

Notas para el [GitHub Release](https://github.com/imontalvodev/BeatMyBeat/releases/new) · tag `v1.6`

---

## English

**Title:** BeatMyBeat 1.6 — Three designs and many fixes

### New look (already in 1.5.3, but not mentioned there)

- **Three app designs** to choose from in Settings: *Cover* puts your artwork and photos full screen and is the default, *Cassette* turns your library into tapes with real keys, and *Album* is light and tidy like a photo album. Switching does not stop the music. The previous interface is gone, and colour themes apply to *Cover* only.
- Search results show what is downloading, queued or already in your library.

### Fixed

- **The app closed when opening a playlist** that had the same song twice.
- **The player got stuck** after a damaged file, and play did nothing once the last song had ended.
- **Shuffle lost songs** when turned on, when turned off, or when deleting the song being played.
- **"Play next"** now puts songs in the right place.
- **Android could delete half-finished downloads** when clearing the cache. They are now kept elsewhere, and you are told if the system stops a download for taking too long.
- **Downloading a song again** leaves a single file, and the old copy is only deleted once the new one is written.
- **Audio permission:** if it was permanently denied, the button opens Android settings, and the app notices when you come back.
- **Rotating the phone** no longer loses the selection, the open playlist or the search.

### Changed

- A song can no longer be added twice to the same playlist.
- Deleting the song being played moves on to the next one instead of stopping.
- Colour themes that cannot be read are no longer saved; the app tells you why.

Updating keeps all your data (library, playlists, favorites, lyrics) — no need to uninstall.

### Links

- [Full changelog](https://github.com/imontalvodev/BeatMyBeat/blob/main/CHANGELOG.md)
- [Privacy policy](https://github.com/imontalvodev/BeatMyBeat/blob/main/PRIVACY.md)
- [Source code](https://github.com/imontalvodev/BeatMyBeat)

---

## Español

**Título:** BeatMyBeat 1.6 — Tres diseños y muchos arreglos

### Nuevo aspecto (ya venía en la 1.5.3, pero sus notas no lo decían)

- **Tres diseños** a elegir en Ajustes: *Portada* pone tus carátulas y fotos a pantalla completa y es el que viene por defecto, *Casete* convierte tu biblioteca en cintas con teclas de verdad, y *Álbum* es claro y ordenado como un álbum de fotos. Cambiar no corta la música. La interfaz anterior desaparece y los temas de color solo se aplican a *Portada*.
- Los resultados de búsqueda muestran qué se está descargando, qué espera y qué ya está en tu biblioteca.

### Corregido

- **La app se cerraba al abrir una playlist** que tenía la misma canción dos veces.
- **El reproductor se quedaba bloqueado** tras un archivo dañado, y play no hacía nada al terminar la última canción.
- **El modo aleatorio perdía canciones** al activarlo, al quitarlo o al borrar la que sonaba.
- **«Reproducir siguiente»** ya coloca las canciones en su sitio.
- **Android podía borrar descargas a medias** al limpiar la caché. Ahora se guardan en otro lugar, y se avisa si el sistema corta una descarga por tardar demasiado.
- **Volver a descargar una canción** deja un solo archivo, y la copia antigua solo se borra cuando la nueva ya está escrita.
- **Permiso de audio:** si se denegó para siempre, el botón abre los ajustes de Android, y la app lo detecta al volver.
- **Girar el móvil** ya no pierde la selección, la playlist abierta ni la búsqueda.

### Cambiado

- Ya no se puede añadir dos veces la misma canción a una playlist.
- Al borrar la canción que suena, se pasa a la siguiente en vez de parar.
- Los temas de color que no se leen ya no se guardan; la app avisa del motivo.

Al actualizar se conservan todos tus datos (biblioteca, playlists, favoritos, letras); no hace falta desinstalar.

### Enlaces

- [Changelog completo](https://github.com/imontalvodev/BeatMyBeat/blob/main/CHANGELOG.md)
- [Política de privacidad](https://github.com/imontalvodev/BeatMyBeat/blob/main/PRIVACY.md)
- [Código fuente](https://github.com/imontalvodev/BeatMyBeat)
