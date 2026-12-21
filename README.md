<p align="center">
  <img src="src/main/resources/icons/icon.png" alt="PixelPlayer Desktop Icon" height="160"/>
</p>

<h1 align="center">PixelPlayer Desktop</h1>

<p align="center">
  A modern, high-fidelity local and streaming music player for Linux, macOS, and Windows, crafted with Compose Multiplatform and Material 3 Expressive design.
</p>

<p align="center">
  <a href="https://github.com/adlifarizi/PixelPlayerDesktop/releases/latest">
    <img src="https://img.shields.io/github/v/release/adlifarizi/PixelPlayerDesktop?include_prereleases&logo=github&style=for-the-badge&label=Latest%20Release" alt="Latest release">
  </a>
  <a href="https://github.com/adlifarizi/PixelPlayerDesktop/releases">
    <img src="https://img.shields.io/github/downloads/adlifarizi/PixelPlayerDesktop/total?logo=github&style=for-the-badge" alt="Total downloads">
  </a>
  <img src="https://img.shields.io/badge/Platform-Linux%20%7C%20macOS%20%7C%20Windows-blue?style=for-the-badge&logo=apple&logoColor=white" alt="Platform Linux, macOS, and Windows">
  <img src="https://img.shields.io/badge/License-GPLv3-blue?style=for-the-badge" alt="GPLv3 license">
</p>

---

## Overview

**PixelPlayer Desktop** brings the expressive Material 3 (Material You) music experience from mobile to desktop environments. It focuses on high-fidelity offline audio playback, seamless local library management, streaming server synchronization, and an intuitive desktop workflow.

- **Offline-First & Private**: Works completely offline with zero telemetry and no proprietary lock-in.
- **Native Audio Performance**: Low-latency, gapless audio playback powered by `libmpv`.
- **Dynamic Theming**: Fluid Material 3 interface that adapts dynamically to your album art or system accent color.
- **Package Identifier**: `com.kayoi.pixelplayerdesktop`

---

## Screenshots

<p align="center">
  <a href="assets/screenshot1.png">
    <img src="assets/screenshot1.png" alt="PixelPlayer Desktop - Home View" width="100%"/>
  </a>
  <br/>
  <em>Home view with personalized mixes, quick access navigation, and recommendations</em>
</p>

<br/>

<p align="center">
  <a href="assets/screenshot2.png">
    <img src="assets/screenshot2.png" alt="PixelPlayer Desktop - Now Playing & Synced Lyrics" width="100%"/>
  </a>
  <br/>
  <em>Now Playing view featuring dynamic Material 3 color extraction, waveform seeker, and synchronized lyrics</em>
</p>

<br/>

<p align="center">
  <a href="assets/screenshot3.png">
    <img src="assets/screenshot3.png" alt="PixelPlayer Desktop - Library & Queue" width="100%"/>
  </a>
  <br/>
  <em>Library view with track browser, persistent bottom player bar, and responsive side queue panel</em>
</p>

---

## Key Features

| Category | Highlights |
| --- | --- |
| **Audio & Playback** | `libmpv` engine, true crossfade, 10-band graphic equalizer with presets and preamp, ReplayGain (volume normalization), sleep timer, queue management, and shuffle/repeat modes |
| **Format Support** | Native decoding for FLAC, MP3, WAV, OGG Vorbis, AAC, M4A, Opus, and ALAC |
| **Library Management** | Recursive folder scanner with multi-directory and exclusion support, fast SQLite caching, Songs, Albums, Artists, Folder tree explorer, Playlists, Favorites, and Daily Mix |
| **Cloud & Streaming** | Account integration with Subsonic / Navidrome and Jellyfin music servers, plus ListenBrainz scrobbling support |
| **Metadata & Tagging** | Single and batch ID3 tag editor (Jaudiotagger), online metadata and cover art fetching via MusicBrainz, multi-artist delimiter parsing |
| **Interactive Lyrics** | Comprehensive format support (Standard & Enhanced LRC, TTML XML, Kugou/Paxsenix, LRCLIB YAML), multi-tag embedded lyrics (`LYRICS`, `SYNCEDLYRICS`, `TTML`, `UNSYNCEDLYRICS`), real-time sync offset adjustment, word-by-word / syllable synchronized playback, interactive line jumping, online lyrics search via LRCLIB, automatic local sidecar discovery (`.lrc`, `.ttml`), file import/export, and multi-language romanization (Pinyin, Romaji, Furigana, Hangul, Cyrillic, Devanagari) |
| **Expressive Theming** | Material 3 dynamic color extraction with customizable palette styles (Vibrant, Expressive, Muted, etc.), light and dark modes, and compact sidebar option |
| **Desktop Experience** | Native OS window frame (snapping, tiling, edge resize), themed title bar, system media key / MPRIS integration, responsive queue side panel, mini player bar, and an immersive fullscreen karaoke stage |

---

## Keyboard Shortcuts

PixelPlayer Desktop includes full keyboard navigation for seamless playback and interface control. You can press <kbd>Ctrl</kbd> + <kbd>/</kbd> (or <kbd>⌘</kbd> + <kbd>/</kbd> on macOS) or <kbd>F1</kbd> anywhere inside the app to view the in-app cheatsheet dialog. On macOS, <kbd>⌘ Command</kbd> replaces <kbd>Ctrl</kbd> for all playback and navigation hotkeys.

| Action | Shortcut |
| --- | --- |
| **Play / Pause** | <kbd>Space</kbd> |
| **Next Track** | <kbd>Ctrl</kbd> + <kbd>→</kbd> |
| **Previous Track** | <kbd>Ctrl</kbd> + <kbd>←</kbd> |
| **Seek Forward (+5s)** | <kbd>→</kbd> |
| **Seek Backward (-5s)** | <kbd>←</kbd> |
| **Volume Up (+5%)** | <kbd>Ctrl</kbd> + <kbd>↑</kbd> |
| **Volume Down (-5%)** | <kbd>Ctrl</kbd> + <kbd>↓</kbd> |
| **Mute / Unmute** | <kbd>M</kbd> |
| **Toggle Shuffle** | <kbd>Ctrl</kbd> + <kbd>S</kbd> |
| **Cycle Repeat Mode** | <kbd>Ctrl</kbd> + <kbd>R</kbd> |
| **Favorite Track** | <kbd>L</kbd> |
| **Search Library** | <kbd>Ctrl</kbd> + <kbd>K</kbd> |
| **Toggle Queue Panel** | <kbd>Ctrl</kbd> + <kbd>Q</kbd> or <kbd>Alt</kbd> + <kbd>Q</kbd> |
| **Fullscreen Player** (immersive now-playing stage) | <kbd>F11</kbd> (exit with <kbd>F11</kbd> or <kbd>Esc</kbd>) |
| **Navigate Back** | <kbd>Alt</kbd> + <kbd>←</kbd> or <kbd>Esc</kbd> |
| **Navigate Forward** | <kbd>Alt</kbd> + <kbd>→</kbd> |
| **Shortcuts Cheatsheet** | <kbd>Ctrl</kbd> + <kbd>/</kbd> or <kbd>F1</kbd> |

## Fullscreen Player

Press <kbd>F11</kbd> (or the fullscreen button in the expanded player's header) to enter the
fullscreen stage: the window goes fullscreen and the whole UI becomes the now-playing view.
Press <kbd>F11</kbd> or <kbd>Esc</kbd> to return to the shell. When no song is loaded,
<kbd>F11</kbd> does nothing — the shell and its window-control pill stay as they are.

- **Karaoke lyrics** — word-by-word fill for word-synced lyrics, a per-line sweep for line-synced
  lyrics, pulsing dots for instrumental interludes, plus translations and romanization when
  available. Translations come from the lyric file itself (paired translated lines in LRC, or
  TTML `<x-translation>`); the app does not machine-translate. The active line stays anchored
  around a third of the way down the stage and the surrounding lines shrink away; click any line
  to seek there.
- **Material You stage** — the album art is blurred once into an ambient backdrop, tinted with the
  same dynamic palette as the rest of the app, and works in both light and dark themes. Layout
  adapts from ultrawide down to the 600×400 minimum window. With the transport hidden the artwork
  and metadata are centred and the shared frame relaxes its top inset to match the bottom margin,
  so the Split cards grow upward instead of leaving an empty strip (Ambient and Plain use the same
  frame, so nothing shifts when switching modes). When the controls appear the frame makes room
  for the top bar again and the artwork lifts up to reveal the transport. Motion uses the Material
  3 Expressive spring tokens, and buttons dip on press like the mini player.
- **Backdrop modes** — the button next to search in the stage top bar cycles **Split** (default),
  **Ambient** and **Plain**. All three share the same layout frame, so the artwork, title,
  controls and lyrics never move when you switch modes. **Split** draws the floating rounded
  cards around the song and lyrics (accent song card + low-surface lyrics card, like the expanded
  Now Playing screen); **Ambient** and **Plain** make those cards transparent, leaving the same
  content floating borderless over the blurred cover / plain surface. The choice is remembered
  between sessions. Switching modes crossfades the backdrop and fades the cards and on-accent
  colours over ~600 ms. All modes take their colours from the album's dynamic palette. Tracks
  without a cover fall back to a clean rounded placeholder without the artwork shadow.
- **Fluid track changes** — the previous backdrop and palette stay on screen until the next
  cover is loaded and blurred, then the two blurred bitmaps crossfade and the colour roles
  interpolate together (≈900 ms). The next track's backdrop is pre-blurred while the current one
  plays, and a small LRU avoids re-blurring recent covers.
- **Auto-hiding chrome** — the progress, transport and volume fade out after about three seconds
  of inactivity and the pointer hides too — **including the Exit fullscreen pill**, so the stage
  is pure content for karaoke or a second-screen display. The pill also hides while the window
  is unfocused (like the Now Playing header's collapse control). Move the mouse or press any key
  to bring the chrome back; <kbd>Esc</kbd> / <kbd>F11</kbd> always exit. Controls stay up while
  the pointer rests on them or a slider is being dragged. The frame follows the same fade: the
  top inset breathes down to the bottom margin as the chrome leaves (and back up when it
  returns). The lyric anchor holds its screen position while the card grows, so the line you are
  reading does not jump; the artwork and metadata re-centre in the taller card.
- **Expanded Now Playing** — the whole collapse cluster (back circle + "Now Playing" title) is one
  clickable pill with a hover surface, not just the circle; it hides while the window is unfocused.
- **In-stage controls** — <kbd>Space</kbd> play/pause, <kbd>←</kbd>/<kbd>→</kbd> seek ±5 s,
  <kbd>Ctrl</kbd>+<kbd>←</kbd>/<kbd>→</kbd> previous/next, <kbd>L</kbd> favourite,
  <kbd>M</kbd> mute, <kbd>Ctrl</kbd>+<kbd>K</kbd> search/change lyrics, and the on-screen
  shuffle/repeat/volume controls. Playback errors are surfaced inside the stage.

On Windows, if the window crashes while entering/leaving fullscreen with a Skiko Direct3D error
(`skiko-windows-x64.dll`), launch with `SKIKO_RENDER_API=OPENGL` for GPU rendering, or
`SKIKO_RENDER_API=SOFTWARE` as a slower fallback.

---

## Requirements

| Requirement | Details |
| --- | --- |
| **Operating System** | macOS 12+ (Apple Silicon & Intel), Linux (Ubuntu, Fedora, Arch, etc.), or Windows 10/11 (64-bit) |
| **macOS Runtime** | `libmpv` is bundled into release packages or resolved via Homebrew (`brew install mpv`) |
| **Windows Runtime** | `libmpv` is automatically bundled in release installers and portable archives. No separate installation required. |
| **Linux Runtime** | `libmpv` runtime libraries (`sudo apt install libmpv2 mpv` on Debian/Ubuntu, `sudo dnf install mpv-libs` on Fedora, or distro equivalent) |
| **Build Toolchain** | JDK 21 (for building from source) |

---

## Download & Installation

Pre-built binaries and release installers are available on the [GitHub Releases page](https://github.com/adlifarizi/PixelPlayerDesktop/releases):

- **macOS**:
  - Installer: `.dmg` drag-and-drop installer.
  - Portable: `.tar.gz` archive (`PixelPlayer.app`).
- **Windows**:
  - Installer: `.exe` setup package.
  - Portable: `.zip` archive (extract and launch `PixelPlayer.exe`).
- **Linux**:
  - Debian/Ubuntu: `.deb` package (`sudo dpkg -i pixelplayer-desktop_*.deb`).
  - Fedora/RHEL/openSUSE: `.rpm` package (`sudo dnf install ./pixelplayer-*.rpm`).
  - Portable: `.tar.gz` archive.

---

## Building from Source

```sh
git clone https://github.com/adlifarizi/PixelPlayerDesktop.git
cd PixelPlayerDesktop

# Run in development mode
./gradlew run

# Run tests
./gradlew test

# Build portable binary or OS installer (createDistributable, packageDeb, packageRpm, packageDmg, packageExe)
./gradlew createDistributable
```

---

## Tech Stack

| Component | Technology |
| --- | --- |
| **Language & Toolchain** | Kotlin 2.1 (JVM Toolchain 21) |
| **UI Framework** | Compose Multiplatform (Desktop) |
| **Design System** | Material 3 & MaterialKolor (Dynamic Color Extraction) |
| **Audio Engine** | `libmpv` via JNA binding |
| **Database** | SQLite via `sqlite-jdbc` |
| **Dependency Injection** | Koin Core & Koin Compose |
| **Metadata & Audio Tags** | Jaudiotagger & Vorbis Java |
| **Networking** | OkHttp & Kotlinx Serialization |
| **Interactive Lists** | `sh.calvin.reorderable` |
| **Concurrency** | Kotlin Coroutines & Asynchronous Flows |

---

## Contributing

Contributions, bug reports, and feature suggestions are welcome! Feel free to open an issue or submit a pull request.

Before creating a pull request, ensure tests and build verification pass:

```sh
./gradlew check
```

---

## License & Credits

PixelPlayer Desktop is licensed under the [GNU General Public License v3.0](LICENSE) (`SPDX-License-Identifier: GPL-3.0-or-later`).

Portions of this software were originally contributed under the MIT License by PixelPlayer contributors. For full open-source library licenses, font notices, and contributor acknowledgments, see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) and [PIXELPLAYER_CONTRIBUTORS.txt](src/main/resources/licenses/PIXELPLAYER_CONTRIBUTORS.txt).

```text
PixelPlayer Desktop
Copyright (C) 2026 Adli Farizi
Portions Copyright (C) 2026 Theo Vilardo & PixelPlayer Contributors

This program is free software: you can redistribute it and/or modify
it under the terms of the GNU General Public License as published by
the Free Software Foundation, either version 3 of the License, or
(at your option) any later version.

This program is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
GNU General Public License for more details.

You should have received a copy of the GNU General Public License
along with this program.  If not, see <https://www.gnu.org/licenses/>.
```

- **Desktop app:** [adlifarizi](https://github.com/adlifarizi)
- **Original Android app:** [theovilardo](https://github.com/theovilardo) ([PixelPlayer](https://github.com/PixelPlayerHQ/PixelPlayer)) and [PixelPlayer Contributors](https://github.com/PixelPlayerHQ/PixelPlayer/graphs/contributors)
