<div align="center">

<br/>

<img src="Logo.png" alt="BitChord app icon" width="168" />

# BitChord-PC-Next

### A YouTube Music desktop workstation, powered by the SonicDeck design system

A desktop player for Windows, macOS and Linux —
uniting Winamp's tactile precision (Top LCD Transport Deck, 16/24-band Spectrum Analyzer, Graphic EQ, Mini & Windowshade Mode), Zune's editorial typography (`Mulish`), and iTunes' 3-pane library (Cover Flow & sortable track table), with support for lossless sources, local libraries, beat-matched Automix and word-synced lyrics.

This fork targets **desktop use**. The active build contains `desktopApp` and its
shared JVM modules; it does not require an Android SDK or build APKs.

<br/>

[![Latest release](https://img.shields.io/github/v/release/thamaago/BitChord-PC-Next?style=for-the-badge&labelColor=170B0C&color=FB5474)](https://github.com/thamaago/BitChord-PC-Next/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/thamaago/BitChord-PC-Next/total?style=for-the-badge&labelColor=170B0C&color=FB5474)](https://github.com/thamaago/BitChord-PC-Next/releases)
[![License](https://img.shields.io/github/license/thamaago/BitChord-PC-Next?style=for-the-badge&labelColor=170B0C&color=64DD90)](LICENSE)
[![Windows](https://img.shields.io/badge/platform-Windows%2010%2F11%20x64-FB5474?style=for-the-badge&labelColor=170B0C)](https://github.com/thamaago/BitChord-PC-Next/releases/latest)

<br/>

<a href="https://github.com/thamaago/BitChord-PC-Next/releases/latest"><img src="https://img.shields.io/badge/Download_for_Windows-Installer-FB5474?style=for-the-badge&logo=windows&logoColor=white&labelColor=170B0C" alt="Download for Windows" height="46" /></a>

<br/>

[**Screenshots**](#screenshots) · [**Features**](#features) · [**Install**](#install) · [**Build**](#build-from-source) · [**Credits**](#credits) · [**Disclaimer**](#disclaimer)

</div>

> [!IMPORTANT]
> BitChord is not affiliated with, endorsed by, or connected to YouTube, Google or Apple.
> Use it at your own discretion.

> [!TIP]
> Need help, want to hear about new releases first, or say what should come next?
> [Join the Discord server](https://discord.gg/cWQSGjpXM).

---

<div align="center">

<h2><a id="screenshots"></a>Screenshots</h2>

<img src="docs/screenshots/player.png" alt="BitChord full-screen player" width="100%" />

<br/><br/>

<table>
  <tr>
    <td width="50%"><img src="docs/screenshots/lyrics.png" alt="Full-screen player with synced lyrics" /></td>
    <td width="50%"><img src="docs/screenshots/deck.png" alt="Turntable artwork mode" /></td>
  </tr>
  <tr>
    <td align="center"><sub><b>Synced lyrics</b> — the sung line holds the anchor, the rest blurs away</sub></td>
    <td align="center"><sub><b>Turntable</b> — the sleeve becomes a spinning record</sub></td>
  </tr>
</table>

</div>

---

<div align="center">

<h2><a id="features"></a>Features</h2>

</div>

<table>
  <tr>
    <td width="50%" valign="top">

#### Playback
- **Anything on YouTube Music** — search, browse, albums, playlists, artist pages.
- **Apple music playlists** - sourced from Apple, played by youtube music.
- **Lossless, Hi-Res audio & Dolby Atmos** — FLAC/ALAC and Dolby Atmos from a configured module source, with YouTube
  Music as the fallback; switch output from the lossless badge.
- **Gapless playback with true crossfade** — 0–12 s, adjustable.
- **Automix** — beat-matched, phrase-aligned DJ transitions with a set of
  transition effects; it mixes on the stream already playing, so skipping never stalls
  waiting for a lossless download.
- **Downloads** — save tracks with embedded metadata, or a whole release at once.
  Separate recordings keep separate files, even when their artist and title match.
  Completed downloads are recorded independently of the downloads screen, with no
  200-track inventory limit. Local-library scans retain their recorded titles.
  Missing files are rechecked when the window regains focus and before a download starts.
- **Local library** — bring in music you already own.
- **SponsorBlock** — skips non-music segments.

#### SonicDeck Workstation Interface (11-Screen Complete Suite)
- **3-Pane Desktop Shell** — persistent **Top Integrated Transport & Digital LCD Deck** (`FLAC/KBPS/KHZ` telemetry + live inline search), **220dp Left Sidebar** with contextual telemetry badges, and **320dp Right Audio Rack**.
- **Right Audio Rack** — live 16-band phosphor **Spectrum Analyzer**, **Graphic Equalizer** with presets, and segmented **Queue / Lyrics** switcher.
- **Catalog: Browse, Search & Radio** — unified search with source filters (`All | Lossless | YouTube Music | Local`), **Seeded Radio Stations**, and **New Releases**.
- **Cover Flow, Artist/Album & Playlist Stages** — Cover Flow / Album Grid library, editorial Artist & Album showcase, and Playlist manager with `BPM` column & Smart Crossfade rules.
- **Workstation Stages** — dedicated main-stage views for **Listen Together Party Sync** (monotonic clock drift, RTT, listeners & shared queue), **Automix & Source Modules** (ordered priority stack + ONNX phrase alignment preview), **Downloads & Local Vault**, **Replay & Listening History**, and **Audio & Output** (`Test Tone`, `Audio Driver`, `Sample Rate`, `ReplayGain`).
- **Now Playing Visualizer & OS Mini/Windowshade Mode** — 24-band stereo spectrum & synced lyrics full view, plus foldable native-resized compact **Mini & Windowshade** player bar.
- **Window snapping**, borderless full-screen, and keyboard-adjustable playback/volume sliders.

    </td>
    <td width="50%" valign="top">

#### Lyrics
- **Word-synced lyrics** from multiple providers, with automatic fallback.
- **Translation and romanisation** built into the player.
- **Apple-style follow-scroll** — the active line holds centre; sung lines fade and blur.
- Lyrics in the full-screen player and in the browse pages' side panel.

#### Accounts & integrations
- **Google sign-in** for your YouTube Music library and recommendations.
- **Spotify library import** — bring playlists and Liked Songs across.
- **Discord Rich Presence** — live track, artist, album and progress.
- **Last.fm scrobbling** — enter your own API key and secret in Settings.
- **ListenBrainz** scrobbling.
- **System media controls** via Windows SMTC, with seek and artwork.
- **Pluggable module sources** — add, edit, test and health-check them.

#### Radio & polish
- **Free live radio** — Apple Music's free stations and the BBC's national stations,
  with live now-playing and artwork.
- **14 interface languages**.
- **Nerd stats** — codec, bit depth, sample rate and more.
- **Bounded caches** — artwork and image caches have size limits.

    </td>
  </tr>
</table>

---

<div align="center">

<h2><a id="install"></a>Install</h2>

<a href="https://github.com/thamaago/BitChord-PC-Next/releases/latest"><img src="https://img.shields.io/badge/Download_BitChord_for_Windows-FB5474?style=for-the-badge&logo=windows&logoColor=white&labelColor=170B0C" alt="Download for Windows" height="46" /></a>

</div>

1. Open the [latest release](https://github.com/thamaago/BitChord-PC-Next/releases/latest).
2. Download **`BitChord-<version>-windows-x64-setup.exe`** (installer),
   **`BitChord-<version>-windows-x64.msi`**, or **`BitChord-<version>-windows-x64-portable.zip`** (portable).
3. Run the installer to install per user and add a Start-menu entry.

For the portable ZIP, extract the archive and run **`BitChord.exe`**. It includes its own Java
runtime and does not require an installation; settings, caches and downloads still use your Windows
profile rather than the extracted folder.

**Requirements:** Windows 10 or 11, 64-bit. Release packages include their Java runtime.

The builds are **not code-signed**, so Windows SmartScreen may show
"Windows protected your PC" — choose **More info → Run anyway**.

The app checks the [configured distribution repository](https://github.com/jackychan4891/BitChord-PC-Continued/releases)
for a newer release on launch and offers a download link when one exists. Forking the source
does not change that update destination. Nothing is installed automatically.

**Your data.** Desktop downloads are saved in `Music/BitChord` under your home folder.
Preferences and caches use your operating system's user profile, including with the
portable ZIP; portable means no installer, not that all data stays beside the executable.
Google and Spotify sessions, plus Last.fm/ListenBrainz credentials, use Windows user
protection or the Linux Secret Service. Existing Spotify cookies are migrated from the
legacy preference on first use. If secure storage is unavailable, credentials stay in memory for that
launch; the sign-in dialogs show a notice that you will need to sign in again.
macOS currently uses this session-only path. Desktop backups omit account credentials
and module-source configurations, whose URLs may contain access tokens.

---

<div align="center">

<h2><a id="build-from-source"></a>Build from source</h2>

</div>

You need **JDK 21** and a working CMake toolchain (the audio analyser is a native module).
All Gradle work is done from the repository root:

```bash
# run it
./gradlew :desktopApp:run

# portable app image -> desktopApp/build/compose/binaries/main/app/BitChord
./gradlew :desktopApp:createDistributable

# self-contained Windows portable ZIP -> desktopApp/build/distributions
./gradlew :desktopApp:windowsPortable

# Windows installer (.exe) and MSI
./gradlew :desktopApp:packageExe :desktopApp:packageMsi
```

Stamp a version with `-Pbitchord.version=2.1.0`. Platform notes for Linux and macOS,
including the libraries Compose Desktop needs and the packaging targets for each
platform, are in [DESKTOP.md](DESKTOP.md). The release-file naming rules the in-app
update check depends on are in [docs/DESKTOP_RELEASES.md](docs/DESKTOP_RELEASES.md).

Before submitting a change, run the shared logic, shared UI and desktop tests together:

```bash
./gradlew verifyDesktopTarget :shared:jvmTest :sharedUi:jvmTest :desktopApp:test

# Listen Together server, from backend/
go test ./...
go vet ./...
```

On Windows, use `gradlew.bat` in place of `./gradlew`. The Go toolchain version is declared
in [backend/go.mod](backend/go.mod). CI runs desktop checks on Linux, Windows and macOS
and the backend tests. The retained `app/` tree contains upstream Android sources and
shared model assets; it is outside this fork's configured build and release targets.
The desktop audit is recorded in [docs/DESKTOP_TARGET.md](docs/DESKTOP_TARGET.md).
Current reliability changes and their
verification limits are recorded in [docs/RELIABILITY.md](docs/RELIABILITY.md).
The desktop agent audit follow-up is documented in
[docs/DESKTOP_AGENT_FIXES.md](docs/DESKTOP_AGENT_FIXES.md).
Current build evidence and remaining readiness gaps are recorded in
[docs/DESKTOP_READINESS.md](docs/DESKTOP_READINESS.md).
The follow-up fixes for the reviewed drawbacks are documented in
[docs/DESKTOP_CON_FIXES.md](docs/DESKTOP_CON_FIXES.md).

Desktop settings backup and restore are available under **Settings → General**.
Restore previews a JSON file before confirmation, closes the app, and applies the
backup at the next launch with a recovery journal. Credentials, downloaded audio,
device-specific folder/output settings and listening-statistics files are outside this settings backup.
The current working tree remains a **developer preview** pending end-to-end audio,
installer and long-session validation.


---

<div align="center">

<h2><a id="credits"></a>Credits</h2>

</div>

BitChord-PC-Next is built on [BitChord](https://github.com/kushagrasinghx/BitChord) by
Kushagra Singh (GPLv3) and [BitChord-PC-Continued](https://github.com/jackychan4891/BitChord-PC-Continued).
This repository introduces the **SonicDeck** retro-modern desktop workstation interface and ongoing PC maintenance.

- Lyrics providers: [LRCLIB](https://lrclib.net), [BiniLyrics](https://github.com/binimum),
  [BetterLyrics](https://github.com/better-lyrics/better-lyrics),
  [PaxSenix](https://lyrics.paxsenix.org), [LyricsPlus](https://github.com/ibratabian17/YouLyPlus),
  [SimpMusic](https://github.com/maxrave-dev/SimpMusic), [Unison](https://unison.boidu.dev),
  [Megalobiz](https://www.megalobiz.com), [KuGou](https://www.kugou.com),
  [Musixmatch](https://www.musixmatch.com), [Genius](https://genius.com) and
  [lrc.red](https://lrc.red).
- Lyrics animation inspired by [binimum/am-lyrics](https://github.com/binimum/am-lyrics).
- Design studied from the Apple Music web player. Apple Music is a trademark of Apple Inc.;
  this project is not affiliated with Apple.

---

<div align="center">

<h2><a id="disclaimer"></a>Disclaimer</h2>

BitChord is an independent, community-run third-party player. It is **not** associated with
Google LLC, YouTube, Apple Inc. or any of their parent companies.

- **No media hosting.** BitChord does not operate a media-hosting service. It connects to
  public or user-authenticated APIs and your own local files; audio you cache or download
  is stored on your device.
- **Fair use.** The software is provided for personal, educational and research use. You are
  responsible for using it in line with your local copyright law and the terms of service of
  any service you connect it to.
- **No guarantees.** BitChord does not promise to bypass ads, DRM, subscriptions or regional
  restrictions, and makes no guarantee about third-party services.

---

<h2><a id="license"></a>License</h2>

This project is licensed under the **GNU General Public License v3.0**. See [LICENSE](LICENSE).

</div>
