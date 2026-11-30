# BeatMyBeat 1.5

Notas para el [GitHub Release](https://github.com/imontalvodev/BeatMyBeat/releases/new) · tag `v1.5`

---

## English

**Title:** BeatMyBeat 1.5 — Android Auto

### Added

- **Android Auto.** BeatMyBeat now shows up as a media app in your car. Browse your music from the car screen with four tabs: **Recent** (last 50 added), **Favorites**, **Playlists** and **Library** (**Songs** A-Z with letter headers, **Albums** and **Artists**).
- **Covers in the car.** Song, album, artist and playlist covers in every list, on the now playing screen and on the lock screen. Your custom playlist photos are used too.
- **Shuffle** at the top of every list, and picking a song plays its whole list from that point.
- **In-car search** across songs, albums, artists and playlists, plus voice search ("Play … on BeatMyBeat").
- **Repeat button** on the car player, and your last queue can be resumed when you connect.
- **Clear message when music access is missing,** with an *Open on phone* button that takes you to the permission prompt.
- **Android Auto guide in Settings.** *Settings → Android Auto* explains step by step how to get BeatMyBeat in the car, including the *Unknown sources* switch Android Auto needs for apps installed outside Google Play, and has a button that opens Android Auto.

### Changed

- The playback service now uses Media3 `MediaLibraryService` so Android Auto can connect to it. The in-app player and the notification work as before.

### Fixed

- **Croatian translation:** missing plural form in the active downloads label.

### Using it in the car

Android Auto hides apps that were not installed from Google Play. To see BeatMyBeat:

1. Open Android Auto settings on your phone and tap *Version* about 10 times to enable developer mode.
2. In the ⋮ menu, open *Developer settings* and turn on *Unknown sources*.
3. Reconnect the phone to the car.

The in-app guide (*Settings → Android Auto*) covers this and common problems.

### Install

1. Download `BeatMyBeat.apk` from this release.
2. Allow installation from unknown sources if prompted.

Updating from 1.4 keeps all your data (library, playlists, favorites, lyrics) — no need to uninstall.

### Checksum (SHA-256)

```
(replace after signing the APK — sha256sum BeatMyBeat.apk)
```

### Links

- [Full changelog](https://github.com/imontalvodev/BeatMyBeat/blob/main/CHANGELOG.md)
- [Privacy policy](https://github.com/imontalvodev/BeatMyBeat/blob/main/PRIVACY.md)
- [Source code](https://github.com/imontalvodev/BeatMyBeat)

---

## Español

**Título:** BeatMyBeat 1.5 — Android Auto

### Novedades

- **Android Auto.** BeatMyBeat aparece ahora como app de música en el coche. Navega por tu música desde la pantalla del coche con cuatro pestañas: **Recientes** (las 50 últimas añadidas), **Favoritos**, **Playlists** y **Biblioteca** (**Canciones** de la A a la Z con letras de sección, **Álbumes** y **Artistas**).
- **Carátulas en el coche.** Carátulas de canciones, álbumes, artistas y playlists en todas las listas, en la pantalla de reproducción y en la pantalla de bloqueo. También se usan las fotos que hayas puesto a tus playlists.
- **Aleatorio** al principio de cada lista, y al elegir una canción suena toda su lista desde ese punto.
- **Búsqueda en el coche** por canciones, álbumes, artistas y playlists, y búsqueda por voz («Pon … en BeatMyBeat»).
- **Botón de repetir** en el reproductor del coche, y al conectar puedes retomar tu última cola.
- **Aviso claro si falta el permiso de música,** con un botón *Abrir en el móvil* que te lleva a concederlo.
- **Guía de Android Auto en Ajustes.** *Ajustes → Android Auto* explica paso a paso cómo tener BeatMyBeat en el coche, incluido el interruptor *Fuentes desconocidas* que Android Auto necesita para apps instaladas fuera de Google Play, y tiene un botón para abrir Android Auto.

### Cambios

- El servicio de reproducción usa ahora `MediaLibraryService` de Media3 para que Android Auto pueda conectarse. El reproductor de la app y la notificación funcionan igual que antes.

### Correcciones

- **Traducción al croata:** faltaba una forma de plural en el texto de descargas activas.

### Usarla en el coche

Android Auto oculta las apps que no se han instalado desde Google Play. Para ver BeatMyBeat:

1. Abre los ajustes de Android Auto en el móvil y toca *Versión* unas 10 veces para activar el modo desarrollador.
2. En el menú ⋮, entra en *Ajustes para desarrolladores* y activa *Fuentes desconocidas*.
3. Vuelve a conectar el móvil al coche.

La guía de la app (*Ajustes → Android Auto*) lo explica y recoge los problemas más frecuentes.

### Instalación

1. Descarga `BeatMyBeat.apk` de esta release.
2. Permite la instalación desde orígenes desconocidos si te lo pide.

Actualizar desde la 1.4 conserva todos tus datos (biblioteca, playlists, favoritos, letras): no hace falta desinstalar.

### Checksum (SHA-256)

```
(sustituir tras firmar el APK — sha256sum BeatMyBeat.apk)
```

### Enlaces

- [Registro de cambios completo](https://github.com/imontalvodev/BeatMyBeat/blob/main/CHANGELOG.md)
- [Política de privacidad](https://github.com/imontalvodev/BeatMyBeat/blob/main/PRIVACY.md)
- [Código fuente](https://github.com/imontalvodev/BeatMyBeat)
