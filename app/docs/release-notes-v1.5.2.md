# BeatMyBeat 1.5.2

Notas para el [GitHub Release](https://github.com/imontalvodev/BeatMyBeat/releases/new) · tag `v1.5.2`

---

## English

**Title:** BeatMyBeat 1.5.2 — Download fixes

### Fixed

- **Songs failing to download at random.** YouTube sometimes cuts off an audio link partway through (HTTP 403). BeatMyBeat now asks for a new link and tries again, up to five times, instead of giving up.
- **Downloading a second song cancelled the first one.** Downloads now wait in a queue.
- **The update progress bar got stuck** until you left the app and came back. It now moves on to "Install" by itself. The update to 1.5.2 is still done by the old version, so you may see it stick one last time.
- **Search without a connection said "no results".** It now shows a connection error. Changing tabs during a search no longer shows a false error either.
- **Playlists could be lost** when audio permission was missing, or right after downloading a playlist.
- **Deleting several songs** now asks once on Android 11 and later, and only reports success when they were really deleted.
- **Downloads without notification permission** start correctly.
- The lyrics download notification no longer stays stuck, and very long song titles no longer break saving.

Updating keeps all your data (library, playlists, favorites, lyrics) — no need to uninstall.

### Links

- [Full changelog](https://github.com/imontalvodev/BeatMyBeat/blob/main/CHANGELOG.md)
- [Privacy policy](https://github.com/imontalvodev/BeatMyBeat/blob/main/PRIVACY.md)
- [Source code](https://github.com/imontalvodev/BeatMyBeat)

---

## Español

**Título:** BeatMyBeat 1.5.2 — Arreglos en las descargas

### Corregido

- **Canciones que fallaban al descargar sin motivo aparente.** A veces YouTube corta un enlace de audio a mitad (HTTP 403). Ahora BeatMyBeat pide un enlace nuevo y lo vuelve a intentar, hasta cinco veces, en lugar de rendirse.
- **Descargar una segunda canción cancelaba la primera.** Ahora las descargas esperan en una cola.
- **La barra de progreso de la actualización se quedaba parada** hasta salir de la app y volver. Ahora pasa sola a «Instalar». La actualización a 1.5.2 todavía la hace la versión antigua, así que puede quedarse parada una última vez.
- **Buscar sin conexión decía «sin resultados».** Ahora muestra un error de conexión. Cambiar de pestaña durante una búsqueda tampoco da ya un falso error.
- **Se podían perder playlists** si faltaba el permiso de audio o justo después de descargar una playlist.
- **Borrar varias canciones** pide confirmación una sola vez en Android 11 o superior, y solo indica éxito si se borraron de verdad.
- **Las descargas sin permiso de notificaciones** arrancan correctamente.
- La notificación de descarga de letras ya no se queda atascada, y los títulos muy largos ya no impiden guardar.

Al actualizar se conservan todos tus datos (biblioteca, playlists, favoritos, letras); no hace falta desinstalar.

### Enlaces

- [Changelog completo](https://github.com/imontalvodev/BeatMyBeat/blob/main/CHANGELOG.md)
- [Política de privacidad](https://github.com/imontalvodev/BeatMyBeat/blob/main/PRIVACY.md)
- [Código fuente](https://github.com/imontalvodev/BeatMyBeat)
