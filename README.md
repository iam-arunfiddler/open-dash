<div align="center">

<img src="assets/logo.png" alt="OpenDash Browser Logo" width="112" height="112" />

# OpenDash Browser

**Your drive. Your browser. Zero tracking.**

A 100% free, local-first, open-source **Android Auto WebView browser & offline video hub** built with Kotlin, Jetpack Compose, and Material 3 — with **no subscriptions, no accounts, and zero telemetry**. 

[![Download APP](https://img.shields.io/badge/Download-APK%20v1.0.0-brightgreen?style=for-the-badge&logo=android)](https://github.com/iam-arunfiddler/open-dash/releases/download/v2.0.5/open-dash.apk)

[![Get it with Obtainium](https://img.shields.io/badge/Get%20it%20with-Obtainium-6750A4?style=for-the-badge)](https://github.com/ImranR98/Obtainium)
To automatically download and update to the latest release, add this repository to [Obtainium](https://apps.obtainium.imranr.dev/).


[![Android](https://img.shields.io/badge/Android-15%2B_(API_35)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://www.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.1.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Compose-Material_3-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Telemetry](https://img.shields.io/badge/Telemetry-Zero-10B981?style=for-the-badge)](#why-opendash-browser-vs-aa-browser)
[![License](https://img.shields.io/badge/License-GPL--3.0-blue?style=for-the-badge)](LICENSE)

</div>

---

## Screenshots

<table>
  <tr>
    <td align="center" width="50%">
      <img src="assets/screenshots/01-day-cockpit.jpg" alt="OpenDash Browser Day Mode Cockpit" width="100%" /><br />
      <sub><b>Day Mode Cockpit</b> — Clean daylight 4×2 grid with brand logos &amp; live clock</sub>
    </td>
    <td align="center" width="50%">
      <img src="assets/screenshots/02-dark-cockpit.jpg" alt="OpenDash Browser Dark Mode Cockpit" width="100%" /><br />
      <sub><b>Dark Mode Cockpit</b> — High-contrast night view with ambient gradients</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="assets/screenshots/03-mx-player.jpg" alt="MX Player Offline Video Library" width="100%" /><br />
      <sub><b>MX Player (Offline Videos)</b> — Thumbnails, folder filters &amp; resume progress</sub>
    </td>
    <td align="center" width="50%">
      <img src="assets/screenshots/04-equalizer.jpg" alt="Built-in 5-Band Audio Equalizer" width="100%" /><br />
      <sub><b>Audio Equalizer</b> — 5-band EQ, presets, Bass Boost &amp; Loudness</sub>
    </td>
  </tr>
</table>

---

## Feature Matrix

| Feature | Details |
| :--- | :--- |
| **Zero Telemetry & Zero Lock-in** | No analytics SDKs, no Umami pings, no accounts, no subscriptions, no remote license servers. All data stays strictly on your device in Room (SQLite) & SharedPreferences. |
| **Cockpit Start Page** | Balanced 4×2 widescreen Bento grid (2-column on portrait phones) with live clock & date, single unified search/URL bar, and crisp vector brand logos (**YouTube**, **Netflix**, **Prime Video**, **Twitch**, **Plex**, **Jellyfin**). Add, edit, delete, and reorder tiles. |
| **Offline Phone Video Player (`MX Player`)** | Built-in offline player — browse device videos with thumbnails, folder chips, search, and **Open File** picker. Car-friendly controls (`Play/Pause`, `±10s`, scrub bar, `0.75x–2x` speed, `Fit/Zoom/Fill`) with locally saved **resume progress**. |
| **Built-in 5-Band Audio Equalizer** | `60 Hz`, `230 Hz`, `910 Hz`, `3.6 kHz`, `14 kHz` (`-12` to `+12 dB`), **Bass Boost (`0–100%`)**, **Loudness/Preamp (`0–+6 dB`)**, and 6 presets (`Flat`, `Car Bass`, `Vocal`, `Cinema`, `Treble Lift`, `Night Drive`). Applies to offline videos and YouTube/non-DRM web videos, plus a 1-tap **System / Dolby Atmos** shortcut for protected streams. |
| **Auto-Fullscreen Videos** | Automatically triggers native fullscreen (`onShowCustomView`) or full-viewport cinema mode on `play` / `playing` / YouTube SPA navigation, hiding the toolbar until you exit. |
| **Reliable Streaming & Sign-In** | Dynamically reads your phone's real Chromium WebView version and syncs `Sec-CH-UA` Client Hints for smooth Google / YouTube Premium sign-in. Keeps Widevine L3 compatibility silently enabled under the hood with zero technical jargon in Settings. |
| **Day / Night Themes** | **Car / System** (follows Android Auto headlights & DHU `day`/`night`/`N`), **Auto (Clock)** with customizable Day/Night start hours and optional AMOLED Black at night, plus manual **Day (Light)**, **Night (Dark)**, and **AMOLED Black**. |
| **Multi-Tab & Local Library** | Persistent multi-tab switcher with reopen-recently-closed, searchable local bookmarks & history, per-site Desktop/Mobile overrides, and page text scaling (`75%–160%`). |

---

## Why OpenDash Browser vs. AA Browser

Based on publicly documented features on [`kododake/AABrowser`](https://github.com/kododake/AABrowser):

| Capability | OpenDash Browser | AA Browser |
| :--- | :---: | :---: |
| **Price & License** | Free, GPL-3.0 | Free, GPL-3.0 |
| **Telemetry / Analytics** | **None (0 network pings)** | Self-hosted Umami *(anonymous open count & version)* |
| **Offline Phone Video Player** | **Built-in (with resume)** | Not included |
| **5-Band Audio Equalizer & Bass Boost** | **Built-in (with Dolby shortcut)** | Not included |
| **Auto-Fullscreen on Video Play** | **Automatic (native + cinema-mode fallback)** | Manual tap |
| **Clock-Based Auto Day / Night Theme** | **Yes (`Auto (Clock)` + `Car / System`)** | System / manual |
| **Chromium Version & Client Hints Sync** | **Dynamic (reads device WebView version)** | Hardcoded version constant |
| **Start Page Brand Logos & Single Bar** | **Built-in vector logos + unified search bar** | Cached favicons + quick links |
| **Clean, Jargon-Free Settings** | **Yes (Widevine L3 handled silently)** | Exposes technical toggles |
| **Multi-Language UI** | English | 26 languages |

> *Fairness note:* AA Browser's docs state its Umami instance does **not** log URLs, browsing history, or IP addresses. OpenDash simply eliminates telemetry altogether so the app makes zero background requests of its own.

---

<details>
<summary><b>Android Auto Setup & Sideloading</b></summary>

1. Install **`open-dash.apk`** on your **Android 15 (API 35)+** phone (allow *Install unknown apps* if prompted).
2. Open **Android Auto Settings** on your phone.
3. Scroll to **Version** and tap it **10 times** to unlock Developer Mode.
4. Tap the top-right **⋮** menu → **Developer settings** → enable **Unknown sources**.
5. Connect to your car head unit (or run `launch-dhu.bat` with **Start head unit server** enabled) and launch **OpenDash Browser**.

</details>

<details>
<summary><b>Troubleshooting</b></summary>

- **App not starting or closing with *"not available while driving"*?**
  If the app fails to launch or closes because of a Google Maps conflict, **try opening a non-Google Maps navigation app (such as Waze or Mappls) first**, then launch **OpenDash Browser**. The same Android Auto platform limitation affects both OpenDash Browser and AA Browser.
- **Can I run native Waze / Mappls / Google Maps side-by-side with OpenDash?**
  No on an unrooted phone — Android Auto's Coolwalk split-screen only allows one `NAVIGATION` slot at a time, and OpenDash uses that slot to project a full interactive WebView/video `Activity`. You can keep Waze or Mappls running in the background for voice turn-by-turn audio.
- **Google / YouTube sign-in says *"This browser or app may not be secure"*?**
  Open **Settings → Browser User-Agent Profile → Android Chrome**, tap **Clear Site Data**, and try signing in again. If needed, try **Desktop Firefox** as a fallback.
- **Audio Equalizer doesn't affect Netflix / Prime Video?**
  DRM-protected EME streams block Web Audio processing by design. Tap **Open System / Dolby Atmos Audio** inside the Equalizer sheet to tune protected streams via your phone's system EQ.

</details>

<details>
<summary><b>Permissions Explained</b></summary>

| Permission | Why it's used |
| :--- | :--- |
| `INTERNET` / `ACCESS_NETWORK_STATE` | Load websites and streaming services inside the WebView. |
| `READ_MEDIA_VIDEO` | Scan phone folders & thumbnails in **MX Player** *(optional — you can still use **Open File** without granting it)*. |
| `RECORD_AUDIO` / `MODIFY_AUDIO_SETTINGS` | Optional site microphone requests and **Audio Equalizer** processing. |
| `androidx.car.app.ACCESS_SURFACE` / `MAP_TEMPLATES` | Android Auto projection metadata for displaying the app on your head unit. |

</details>

---

## Contributing & Issues

Contributions are welcome! Direct pushes to `main` are restricted — please follow the standard Pull Request workflow:

1. **Fork** [`iam-arunfiddler/open-dash`](https://github.com/iam-arunfiddler/open-dash) to your GitHub account.
2. **Create a branch** locally (`git checkout -b feature/my-change`).
3. **Make your changes** and verify the build/tests pass.
4. **Push to your fork** and open a **Pull Request (PR)** against `main`.

Found a bug or have a feature idea? Open an [**Issue**](https://github.com/iam-arunfiddler/open-dash/issues) with your phone model, Android version, and steps to reproduce.

---

## Driver Safety Disclaimer

> **Stationary / Passenger Use Only.**
> Watching videos or interacting with a web browser while operating a motor vehicle is dangerous and prohibited by traffic laws in most jurisdictions. Use **OpenDash Browser** only while safely parked or for passengers, and rely on dedicated navigation apps (**Google Maps**, **Waze**, **Mappls**) while driving. This software is provided under the GPL-3.0 license **as is**, without warranty or liability for misuse.

---

## License

Licensed under the **GNU General Public License v3.0 (GPL-3.0)** — see [LICENSE](LICENSE).

*Note: Third-party brand names/logos (**YouTube**, **Netflix**, **Prime Video**, **Twitch**, **Plex**, **Jellyfin**, and the personal-build **MX Player** label) belong to their respective trademark owners.*
