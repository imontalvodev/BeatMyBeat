# Changelog

All notable changes to BeatMyBeat are documented here.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

## [1.6] — 2026-12-31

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

## [1.5.3] — 2026-12-30

### Fixed
- **YouTube downloads and search.** Updated NewPipe Extractor from 0.27.2 to 0.27.3 to keep up with YouTube changes.

### Added
- **Three app designs to choose from in Settings.** *Cover* puts your artwork and photos full screen and is the new default, *Cassette* turns your library into tapes with real keys, and *Album* is light and tidy like a photo album. Switching does not stop the music.
- Search results show what is downloading, queued or already in your library.

### Changed
- The previous interface is gone; everyone moves to *Cover*. Your songs, playlists, photos and colour themes are kept. Colour themes apply to *Cover* only.

### Fixed
- Rotating the phone no longer closes the player, the queue or the lyrics.
- Rotating the phone (or changing its text size) right after opening the app no longer loses the restored song and its queue.

## [1.5.2] — 2026-12-30

### Fixed
- **Songs failing to download at random.** YouTube sometimes cuts off an audio link partway through (HTTP 403). BeatMyBeat now asks for a new link and tries again, up to five times, instead of giving up.
- **Downloading a second song cancelled the first one.** Downloads now wait in a queue.
- **The update progress bar got stuck** until you left the app and came back. It now moves on to "Install" by itself. The update to 1.5.2 is still done by the old version, so you may see it stick one last time.
- **Search without a connection said "no results".** It now shows a connection error. Changing tabs during a search no longer shows a false error either.
- **Playlists could be lost** when audio permission was missing, or right after downloading a playlist.
- **Deleting several songs** now asks once on Android 11 and later, and only reports success when they were really deleted.
- **Downloads without notification permission** start correctly.
- The lyrics download notification no longer stays stuck, and very long song titles no longer break saving.

### Changed
- Removed unused code, imports and translations.

## [1.5.1] — 2026-12-21

### Fixed
- **YouTube downloads and search.** Updated NewPipe Extractor from 0.27.1 to 0.27.2 to keep up with YouTube changes. No other changes.

## [1.5] — 2026-11-30

### Added
- **Android Auto.** BeatMyBeat now shows up as a media app in the car. Four tabs with icons: **Recent** (last 50 added), **Favorites**, **Playlists** and **Library** (**Songs** A-Z with letter headers, **Albums** and **Artists**). Covers everywhere (songs, albums, artists, playlists, now playing, lock screen), a **Shuffle** entry at the top of every list, working in-car **search** (songs, albums, artists, playlists), a repeat button on the player, and a message with an "Open on phone" button when music access has not been granted. Pick a song to play its whole list from there, and resume your last queue. Voice search ("play X on BeatMyBeat") is supported too. See `app/docs/android-auto.md` to test it with the Desktop Head Unit.
- **Android Auto guide in Settings.** *Settings → Android Auto* explains step by step how to get BeatMyBeat in the car, including the *Unknown sources* switch Android Auto needs for apps installed outside Google Play, with a button that opens Android Auto and a list of common problems.

### Changed
- The playback service is now a Media3 `MediaLibraryService` so other apps (Android Auto) can connect to it. The in-app player and the notification work as before.

### Fixed
- **Croatian translation.** Added the missing `few` plural form to the active downloads label.

## [1.4] — 2026-11-17

### Changed
- **New "Charca" look.** Bricolage Grotesque for titles and Inter for everything else, four corner radii (12 · 20 · 28 · 32) instead of twelve, and a warm amber for favorites, karaoke and the sleep timer. The default Bluewave palette is refreshed (brighter accent, deeper background).
- **Floating navigation bar and mini player.** Tabs are now Download · Library · Settings; the app still opens on Library. The mini player is a floating card with a filled play button and an edge-to-edge progress line.
- **Splash screen** with the pond ripples and an "Enter" button.
- **Library:** outlined chips, outlined *Shuffle* button, song duration on every row, a small amber heart on favorites and animated bars on the song that is playing.
- **Full player:** pond ripples behind the cover while music plays, bigger play button with a glow, amber heart and karaoke mic, and amber lyrics (words you already sang stay lit).
- **Queue:** *Now playing* card with accent outline, outlined *Clear* button and an accent outline while you drag a song.
- **Settings:** header with the frog logo and version, and a quick theme picker with a live preview. New built-in themes: **Estanque** (light), **Brasa** and **Noche**. Your own color profiles are kept; light themes now also switch the status bar icons.
- **Download:** mode selector as chips, a clear (✕) button in the link field, a "Detected" badge on playlist/album previews, an **In progress** section with a thin progress bar, an amber badge with the number of active downloads, and the format chips now wrap instead of being cut off.
- **Favorites:** amber header with the song count, and a friendlier empty state.
- **Playlist photos.** Pick a photo for any playlist from its ⋮ menu (**Change photo** / **Remove photo**) or by tapping the cover inside the playlist. The image is cropped to a square and copied into the app, so it keeps working if you move or delete the original; no permissions needed.
- **Reorder playlists.** Drag the grip on the left of a playlist, or long-press anywhere on its row, to move it (for example to the top). The order is saved and is also used in "Add to playlist".
- **Playlists:** gradient covers with pond rings, card rows, an outlined **Create** button and a round back button in the playlist detail.
- **Sort:** the sort menu is now a bottom sheet with one large row per option, and the list returns to the top after sorting.
- **Queue:** drag handle on the left (like the design) and long-press anywhere on a row to reorder.
- Amber on light themes is now a clearer burnt amber (`#B45309`) instead of a dull brown.
- Motion tokens are now 100 · 180 · 280 ms, with 700 ms reserved for the splash. Ripples and equalizer bars stay still when system animations are off.

### Fixed
- **Queue reorder not sticking.** Dragging or removing songs in the queue only changed the visible list; adding a song, skipping or restarting the app brought the old order back. The session order is now updated too.
- **Library scrolled after sorting.** Sorting A-Z could leave the list scrolled with the first rows hidden.
- **Debug builds.** NewPipe Extractor 0.27 uses `record` and Android Gradle Plugin's per-library dexing failed with "Record desugaring"; debug builds now go through R8 without shrinking or obfuscation.
- **"Play next" order.** Adding several songs with *Play next* used to stack them in reverse (the last one added played first). They now play in the order you added them (FIFO), after the song that is playing.

## [1.3.4] — 2026-11-10

### Fixed
- **YouTube downloads and search.** Updated NewPipe Extractor from 0.27.0 to 0.27.1 to keep up with YouTube changes. No other changes.

## [1.3.3] — 2026-11-07

### Fixed
- **YouTube downloads and search.** Updated NewPipe Extractor from 0.26.5 to 0.27.0 to keep up with YouTube changes. No other changes.

## [1.3.2] — 2026-11-07

### Fixed
- **YouTube downloads and search.** Updated NewPipe Extractor from 0.26.5 to 0.27.0 to keep up with YouTube changes. No other changes.

## [1.3.1] — 2026-11-07

### Fixed
- **YouTube downloads and search.** Updated NewPipe Extractor from 0.26.5 to 0.27.0 to keep up with YouTube changes. No other changes.

## [1.3] — 2026-09-28

### Added
- **Word-by-word lyrics.** When LRCLIB has word-level timing (Lyricsfile), the current line lights up word by word as it is sung.
- **Sleep timer.** Moon button in the full player: stop after 5–90 minutes (with a short fade-out) or at the end of the current song.
- **Add to several playlists at once.** The "Add to playlist" screen now uses checkboxes; pick any number of playlists (and optionally a new one) and add in one go.
- **Mini player on every tab.** Download and Settings now show the mini player too; tapping it opens the full player.

### Changed
- **UI redesign.** The app opens straight into the library (the start-up "Download / Go to player" choice screen is gone). Tabs are now Library · Download · Settings, and switch with a fade instead of a sideways slide.
- **Library:** large title with song count, a filled search field, Songs / Favorites / Playlists chips (no more combined dropdown), sort behind an icon, and separate **Play** and **Shuffle** buttons. Empty favorites, empty playlists and searches with no results now explain what to do.
- **Multi-select:** long-pressing a song opens a contextual bar with the count, "select all" and every bulk action, instead of hiding them behind the ⋮ of a selected row.
- **Mini player:** floating card with play/pause and next; tap or swipe up to open the full player. The thin progress line is display-only, so a stray tap no longer seeks.
- **Full player:** the bottom navigation hides while it is open; new favorite (heart) and queue buttons; lyrics actions moved to a ⋮ menu; "repeat one" has its own icon; slimmer seek bar; clear "Find lyrics" button when a song has no lyrics.
- **Queue:** same row style as the library, tap a row to play it, smoother drag-to-reorder with haptics.
- **Download & Settings:** screen titles instead of the repeated logo, settings grouped into sections, a language picker that shows the current language, sentence-case buttons.

- **Downloads keep the original quality.** M4A and AAC are copied straight from YouTube's AAC stream and OGG from its Opus stream, with no re-encoding. MP3/FLAC/WAV are converted in a single pass from the best source, instead of going through an intermediate 192 kbps MP3.
- **Clear download errors.** Age-restricted, region-blocked, private, Premium-only and rate-limited videos now say so instead of "try again".
- **Synced lyrics first.** LRCLIB lookups now prefer time-synced lyrics over plain text, use the real song duration for downloads, remember instrumental tracks, and don't cache a temporary LRCLIB outage as "no lyrics".
- **Cleaner tags.** Songs found on YouTube Music get the right artist and album (the artist used to include "• Album • 2:06"), and video titles like "Artist - Song (Official Video)" are split properly.
- Paste YouTube links without `https://`; "Mix" links download the song instead of failing as a playlist.
- **Half the download size.** The APK only ships the ARM libraries used by phones (about 53 MB instead of 110 MB). x86 devices (emulators, Android on PCs) need ARM translation to install it.
- **Lower memory use.** Cached album art is released when the app goes to the background, so Android is less likely to close it.

### Fixed
- Several strings that were hard-coded in Spanish (favorites menu item, playlist labels) are now translated in every supported language.
- The theme customizer is fully translated (color names, preview and default profile names were hard-coded).
- Songs from channels that title videos "Song - Artist" no longer get title and artist swapped.
- "1 songs found" now reads "1 song found"; playlist song counts and the duplicates warning use proper plurals too.
- **Truncated downloads.** A network hiccup mid-download used to save a cut-off song as if it were complete; chunks are now retried and incomplete files are discarded.
- Cancelling a download now stops it immediately.
- Playlist links pick up every track (not just the first ~100) and no longer include unrelated recommended videos.
- Streams delivered as DASH/HLS manifests or dubbed audio tracks are no longer chosen for download.
- **Downloads on Android 7–9.** Saving to the default `Music/BeatMyBeat/` folder failed on Android 7, 8 and 9; songs are now written there and indexed so they show up in the library.
- **Library permission on first launch.** On Android 13+ the notification and music-access requests were fired at the same time, Android dropped one, and the app treated music access as denied without ever asking. Both are now requested together.
- **Playback position is kept.** If Android closed the app in the background, the song went back to the start; the position is now saved when you leave the app and survives repeated restarts.
- **Album art.** Embedded covers larger than 256 KB appeared corrupted, and the full player could show a blurry cover when the list thumbnail had been loaded first.
- **Create playlist** did nothing the second time (the default name already existed). It now creates "My playlist 2", "My playlist 3"… and asks you to name it.
- **Artist and title capitalization.** Names were rewritten word by word ("AC/DC" → "Ac/dc", "Pharrell Williams y Nile Rodgers" → "… Y …"). Only all-caps or all-lowercase text is normalized now.
- **In-app updates** opened the GitHub release page instead of downloading the APK. The update is now downloaded directly from the latest release.

### Internal
- Shared, platform-independent logic (LRCLIB and lyrics.ovh clients on Ktor, lyrics matching, LRC parsing, YouTube link/metadata parsing, stream selection, ffmpeg arguments, ranged downloads) moved to Kotlin Multiplatform `commonMain` with `commonTest` coverage.
- NewPipe Extractor 0.26.5.
- CI on GitHub Actions: unit tests and a debug APK on every pull request.
- The Gradle daemon pins JDK 21 and downloads it (foojay) when missing, so builds work even when the system Java is newer.

## [1.2] — 2026-07-28

### Added
- **Playback queue screen.** "Up next" is now a dedicated full-screen view instead of a bottom sheet, with drag-to-reorder on the up-next list (long-press the handle and drag).
- **Add to playlist screen.** Also a dedicated full-screen view now: search when you have many playlists, a collapsible "create new playlist" row kept separate from picking an existing one, and each playlist shows a cover mosaic built from its first songs.
- **Screen stays on** while BeatMyBeat is in the foreground.

### Changed
- **Karaoke Mode is voice-recording-free.** Recording your own takes over a song — added in 1.1 — has been removed, along with the **microphone** permission. Pitch/speed transposition and synced-lyrics highlighting are unaffected.

### Removed
- **Microphone permission** and everything that used it (recording, saved takes, per-song takes list, storage usage in Profile).

## [1.0.4] — 2026-07-17

### Added
- **In-app updates:** old pending/downloaded APK is now removed before starting a new update download; after downloading, the app asks for confirmation before installing (in-app dialog + notification action) instead of launching the installer automatically; the download now shows a graphical progress indicator

### Fixed
- **Playback:** playback errors (moved/deleted file, unsupported format) and a corrupted playback queue now show a clear message instead of silently doing nothing
- **Downloads:** M4A tags (title/artist/cover art) are now written in the correct place inside the file — previous downloads showed no metadata in most players despite the app reporting success
- **Downloads:** chunked downloads can no longer duplicate/corrupt the output file when the source doesn't support partial content (HTTP range) requests
- **Library & lyrics:** fixed a few background race conditions in library sync and lyrics fetching that could show stale data or waste network requests
- **Update check:** version comparison is now more robust against non-standard release tags

### Security
- **In-app updates:** the downloaded APK is now verified to be BeatMyBeat's own package before installing (an unexpected release asset is rejected), and the installer no longer exposes raw `file://` URIs

## [1.0.3] — 2026-06-11

### Fixed
- **Playback queue:** adding tracks to the end of the queue and **Play next** work correctly again (session queue stays in sync with the UI and ExoPlayer)
- **Library metadata:** artist names no longer show mojibake from YouTube tags (e.g. `Â€¢` instead of a bullet separator)

## [1.0.2] — 2026-06-11

### Added
- **In-app updates:** **Download update** fetches `BeatMyBeat.apk` from GitHub Releases and opens the system installer when the download finishes

### Fixed
- **Playback queue:** resuming the app no longer resets the queue to the first track; shuffle order and position are restored
- **Queue counter:** “tracks in queue” and “Up next” counts update correctly while shuffle is on
- **Analyze screen:** toast when URL or song field is empty before running analysis

## [1.0.1] — 2026-06-12

### Added
- In-app update check via GitHub Releases (on startup, max. every 12 h)
- **Profile → Check for updates** for an immediate version check
- Update dialog opens [beatmybeat.com](https://beatmybeat.com) to download the new APK

### Fixed
- Profile screen layout on small devices (scroll + responsive header)
- Update check no longer blocks retries for 12 h when the GitHub API request fails

## [1.0] — 2026-06-09

### Added
- Local music player with queue, shuffle, repeat, playlists, and favorites
- YouTube / YouTube Music search and audio download (multiple formats)
- Synced lyrics (LRCLIB) with on-device cache and batch download
- Custom themes, multilingual UI (ES, EN, PT, DE, HR)
- Background download and lyrics batch services

### Notes
- First public release on GitHub (`v1.0.0`)
- License: GPL-3.0-only
