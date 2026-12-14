# Tablet Photo Frame — Design Specification

**Date:** 2026-12-14
**Target Module:** `:app` (`com.example.myapplication`)
**Target Platform:** Android 10+ (`minSdk = 29`, `targetSdk = 36`), optimized for tablets (verified on Lenovo Tab M10 HD `TB-X306F`, Android 11 / API 30, `1280x800 dp`)

---

## 1. Intent and Why

Turn an Android tablet into a dedicated, elegant digital **Photo Frame** written in **Kotlin** with **Jetpack Compose** following official Google Android Architecture guidelines. Users sign in with their Google account on the tablet, select photos from Google Photos (or device gallery), display them in an immersive ambient slideshow with real-time visual filters (such as Black & White) and animated transitions, and control background music playing via **YouTube Music** without leaving the frame.

---

## 2. Goals, Non-Goals, and Anti-Goals

### Goals
- **100% Jetpack Compose & Material 3 Adaptive UI:** Replace the starter XML/Fragment template (`FirstFragment`, `SecondFragment`, ViewBinding layouts) with a pure Compose single-activity architecture optimized for tablet screens in both landscape and portrait orientations.
- **Google Account Sign-In Gate:** Require login before entering the photo library/frame using Android's native Google Account picker (`AccountManager.newChooseAccountIntent` restricted to `"com.google"`), persisted across restarts, with an explicit "Continue in Demo Mode" fallback for devices without a configured Google account.
- **Google Photos & System Picker Integration (Option B):** Let users import multiple photos via Android's Jetpack Photo Picker (`ActivityResultContracts.PickMultipleVisualMedia`) and via a direct **"Pick from Google Photos"** launcher targeting `com.google.android.apps.photos` when installed. Downsample and cache imported images into app-private storage (`filesDir/frame_photos/`) so photos persist across reboots without permission expiry or network dependency. Seed curated starter artwork so the frame can be tested immediately on first launch.
- **Real-Time Photo Filters:** Apply GPU-accelerated `ColorFilter.colorMatrix` presets live while viewing or configuring the slideshow (Original, Black & White, Sepia, Vintage Warm, High-Contrast Noir, Cool Mist).
- **Animated Photo Transitions & Ambient Motion:** Support selectable transitions between photos (`Crossfade`, `Slide`, `Zoom & Fade`, `Flip/Depth Scale`) plus an optional subtle **Ken Burns** slow pan-and-zoom effect while each photo is on screen, configurable display interval (`5s`, `10s`, `30s`, `60s`), and shuffle toggle.
- **YouTube Music Companion Controls (Approach 2):** Provide a built-in music control sheet/bar inside the Photo Frame HUD that launches `com.google.android.apps.youtube.music` directly, never steals `AudioFocus` (so background playback continues uninterrupted), displays live system playback activity (`AudioManager.isMusicActive`), dispatches media transport commands (`Play/Pause`, `Next`, `Previous` via `AudioManager.dispatchMediaKeyEvent`), and adjusts `STREAM_MUSIC` volume.
- **Clear Documentation:** Include a cognitive-load-optimized `README.md` at the repository root explaining how the app works, its architecture, how to build/deploy it, and the Google Photos / YouTube Music platform architecture decisions.

### Non-Goals
- Google Cloud Console OAuth 2.0 setup or `photospicker.googleapis.com` REST polling (ruled out by user choosing Option B).
- Bundled `Media3` / `ExoPlayer` audio playback engine for local MP3s or radio streams (ruled out by user choosing Approach 2).
- Video playback, photo cropping/destructive file editing, or uploading media back to Google Photos.

### Anti-Goals (Failure Conditions Even If Technically Functional)
- **Interrupting background music:** Requesting audio focus or initializing silent media players that pause YouTube Music when the user returns to the Photo Frame.
- **Screen sleep during slideshow:** Allowing the tablet screen to turn off while the Photo Frame slideshow is actively playing.
- **Broken URIs or OOM crashes after restart:** Storing ephemeral `content://` URIs from Google Photos that throw `SecurityException` on reboot, or decoding full 12–50 MP camera bitmaps into memory without subsampling.
- **Permanent UI clutter:** Leaving toolbars, status bars, or navigation chrome visible over the photos during ambient playback.

---

## 3. Platform & Project Constraints

- **SDK & Build System:** `minSdk = 29` (Android 10), `targetSdk = 36`, `compileSdk = 36` (minor `1`), Android Gradle Plugin `9.5.3` with Gradle Version Catalog (`gradle/libs.versions.toml`).
- **Google Photos API Constraint (March 31, 2025):** Google permanently removed `photoslibrary.readonly`. Third-party apps cannot silently list a user's entire cloud library; selection must go through explicit user picker flows.
- **YouTube Music Constraint:** Google Play Music was shut down in 2020 and YouTube Music provides no third-party playback SDK. Background playback while another app is in the foreground depends on the user's YouTube Music app/account capabilities (e.g., YouTube Premium or device-file playback in YouTube Music).
- **Android 11+ (API 30+) Package Visibility:** `AndroidManifest.xml` must declare `<queries>` entries for `com.google.android.apps.photos` and `com.google.android.apps.youtube.music` so `PackageManager.getLaunchIntentForPackage(...)` and targeted intents resolve on Android 11+ (including the target Lenovo Tab M10 HD).

---

## 4. Approaches Considered & User Decisions

### Decision 1: Account Login & Google Photos Access
1. **Option A — Cloud OAuth 2.0 + Google Photos Picker REST API (`photospicker.googleapis.com`):** Full OAuth token exchange and Google-hosted web session polling, but blocks development on external Google Cloud Console project creation, consent screen setup, and SHA-1 client registration.
2. **Option B — Native Google Account Sign-In + Android System Photo Picker / Direct Google Photos Intent (Chosen by User):** Zero Google Cloud Console blocker; uses native `"com.google"` account selection on the device plus `PickMultipleVisualMedia` and targeted `com.google.android.apps.photos` multi-image import, caching selected images locally.

### Decision 2: Background Music Architecture
1. **Approach 1 — Hybrid YouTube Music Companion + Internal Jetpack Media3 (`ExoPlayer`):** Supports both external YouTube Music control and built-in ambient/local audio playback, at the cost of extra Media3 dependencies and dual-player state.
2. **Approach 2 — Lightweight YouTube Music Companion Only (Chosen by User):** Keeps dependencies minimal and focused strictly on launching YouTube Music and controlling active system media playback (`AudioManager` transport keys + volume + playback status) from the Photo Frame overlay.

---

## 5. Architecture & Technical Design

Following Google's official **Guide to App Architecture** (UI Layer + Data Layer, Unidirectional Data Flow, Kotlin Coroutines & `StateFlow`):

```
com.example.myapplication
├── MainActivity.kt                  # Edge-to-edge ComponentActivity hosting PhotoFrameApp
├── data/
│   ├── auth/
│   │   └── AuthRepository.kt        # Persists signed-in Google account email / session via DataStore
│   ├── photos/
│   │   ├── PhotoRepository.kt       # Imports content:// URIs, downsamples (<=1920px), stores in filesDir/frame_photos, seeds sample art
│   │   └── ImageDownsampler.kt      # BitmapFactory.Options inSampleSize + EXIF orientation handling on Dispatchers.IO
│   ├── settings/
│   │   └── SettingsRepository.kt    # DataStore persistence for filter, transition, interval, Ken Burns, shuffle, clock overlay
│   └── music/
│       └── MusicCompanionController.kt # Queries/launches YouTube Music, polls AudioManager.isMusicActive, dispatches media KeyEvents, manages STREAM_MUSIC volume
├── model/
│   ├── FramePhoto.kt                # id, uri/filePath, title, addedAtEpochMillis, isSample
│   ├── PhotoFilter.kt               # Enum with display name & 4x5 ColorMatrix definition
│   ├── TransitionEffect.kt          # CROSSFADE, SLIDE, ZOOM_FADE, DEPTH_SCALE
│   ├── FrameSettings.kt             # Immutable settings snapshot
│   └── UserSession.kt               # SignedOut | SignedIn(email, displayName, isDemo)
└── ui/
    ├── PhotoFrameApp.kt             # Root state router (SignInScreen <-> StudioScreen <-> SlideshowScreen)
    ├── PhotoFrameViewModel.kt       # Single source of truth exposing PhotoFrameUiState via StateFlow
    ├── signin/
    │   └── SignInScreen.kt          # Tablet two-column hero login screen launching AccountManager ("com.google") + Demo fallback
    ├── studio/
    │   └── StudioScreen.kt          # Tablet two-pane dashboard: Left/Main = Photo grid + Import buttons; Right rail = Live preview, filter/transition/interval controls, YouTube Music card, "Start Photo Frame" CTA
    ├── slideshow/
    │   ├── SlideshowScreen.kt       # Full-screen immersive frame, FLAG_KEEP_SCREEN_ON, WindowInsetsController hidden system bars, Ken Burns + AnimatedContent transitions, subtle clock/date corner widget
    │   └── SlideshowHudOverlay.kt   # Tap-to-toggle overlay (auto-hides after 4s of inactivity): filter chips, transition chips, play/pause/prev/next photo, YouTube Music quick transport & volume popover, exit button
    └── theme/
        └── Theme.kt                 # Dark-first gallery aesthetic (Material 3 color scheme + tablet typography)
```

### Builder Calls (Default Decisions Made for Clean Execution)
1. **Package & Application ID (`Builder Call`):** Keep `com.example.myapplication` from the existing project so deployment and IDE run configurations work seamlessly without breaking existing workspace state, while setting the user-facing app title to **"Aura Frame"** (or **"Tablet Photo Frame"**).
2. **Starter Sample Gallery (`Builder Call`):** Generate 4 high-resolution procedural/vector scenic artworks into `filesDir` on first launch (removable by the user at any time) so transitions and filters can be demonstrated immediately on the connected tablet even before picking personal photos.
3. **Image Loading & Memory Safety (`Builder Call`):** Use **Coil Compose (`io.coil-kt.coil3:coil-compose` or `io.coil-kt:coil-compose`)** paired with `ImageDownsampler` (`maxDimension = 1920px`, JPEG quality `88`, EXIF rotation normalized on import) so 24/7 slideshows run smoothly at 60 fps on the Lenovo Tab M10 HD (`2–4 GB RAM`, `1280x800` screen).
4. **Immersive System Bars & Screen Wake (`Builder Call`):** Only keep the screen awake (`KEEP_SCREEN_ON`) and hide status/navigation bars (`WindowInsetsControllerCompat` with `BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE`) while on `SlideshowScreen`; restore normal edge-to-edge system bars on `SignInScreen` and `StudioScreen`.
5. **Ambient Clock Overlay (`Builder Call`):** Include an optional, minimal bottom-left digital clock and date overlay on `SlideshowScreen` (enabled by default, toggleable in settings/HUD), matching Google Nest Hub / Pixel Tablet Photo Frame ergonomics.
6. **HUD Auto-Hide Behavior (`Builder Call`):** Tapping anywhere on `SlideshowScreen` toggles `SlideshowHudOverlay`. When visible and idle for `4 seconds` (paused while user interacts with sliders/sheets), the HUD fades out automatically.
7. **Google Photos Direct Import Fallback (`Builder Call`):** Provide two import triggers in `StudioScreen`:
   - **"Import from Google Photos"**: Sends `Intent(Intent.ACTION_GET_CONTENT)` with `type = "image/*"`, `EXTRA_ALLOW_MULTIPLE = true`, and `setPackage("com.google.android.apps.photos")` when Google Photos is installed (falling back to the system picker if absent).
   - **"System Photo Picker"**: Launches `ActivityResultContracts.PickMultipleVisualMedia()`.
   This guarantees direct access to cloud Google Photos albums on Android 10 & 11 devices even when OEM ROMs do not surface cloud providers inside the generic document picker.

---

## 6. Verification & Deployment Plan

- **Unit Tests (`app/src/test`):** Test `PhotoFilter` color matrices, `PhotoFrameViewModel` slideshow index advancement (wrap-around, shuffle, empty-list safety, filter/transition updates), and `SettingsRepository` / `AuthRepository` state transitions.
- **Live Tablet Hardware Verification (`HA1QFMR3` — Lenovo Tab M10 HD, Android 11):**
  - Build and deploy via `studio_deploy` / Gradle install.
  - Inspect rendered UI and screenshots via `studio_ui_state` / `studio_take_screenshot` across Sign-In, Tablet Two-Pane Studio, and Full-Screen Slideshow with filters, transitions, and YouTube Music Companion controls.
  - Check `studio_read_logcat` to verify zero runtime exceptions, zero `SecurityException` on photo reload, and proper YouTube Music launch & media key dispatch.
