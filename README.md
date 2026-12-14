# Aura Frame — Android Tablet Digital Photo Frame

**Aura Frame** transforms any Android 10+ tablet (`minSdk = 29`) into a living digital art and photo gallery built with **Kotlin** and **Jetpack Compose** (Material 3 Adaptive). Users sign in with their tablet's Google account, import personal photos from **Google Photos** or the **Android System Photo Picker**, apply live GPU color filters (such as **Black & White**, **Sepia**, and **Noir**), choose cinema-grade transitions, and control background music playing through **YouTube Music** without interrupting audio focus.

---

## Quick Path

1. **Build & deploy to your connected tablet:**
   ```powershell
   .\gradlew.bat :app:installDebug
   adb shell am start -n com.example.myapplication/.MainActivity
   ```
2. **Sign in:** Tap **Sign in with Google Account** to pick a `"com.google"` account configured on the tablet (or **Continue in Demo Mode** to explore immediately with 4 pre-rendered scenic artworks).
3. **Add photos from Google Photos:** In **Aura Frame Studio**, tap **Google Photos** (opens `com.google.android.apps.photos` multi-select directly) or **Photo Picker** (`PickMultipleVisualMedia`). Selected images are automatically downsampled (`<= 1920px`) with EXIF orientation normalized and cached locally for instant offline playback.
4. **Add background music & start the frame:** Tap **Open YouTube Music** to start any playlist in the background, return to Aura Frame, pick your favorite filter and transition, and tap **Start Photo Frame**. Tap anywhere on the slideshow to reveal or hide the floating HUD controls (auto-hides after 4 seconds).

---

## Architecture & Tech Stack

Aura Frame follows Google's official **Guide to App Architecture** (UI Layer + Data Layer with unidirectional data flow and immutable `StateFlow` state):

| Layer / Component | Implementation | Responsibility |
|-------------------|----------------|----------------|
| **UI Layer (`ui/`)** | Jetpack Compose + Material 3 | Adaptive tablet layouts: 2-column `SignInScreen`, 2-pane `StudioScreen` (`>= 840dp` expanded landscape & stacked portrait), and edge-to-edge `SlideshowScreen` with `SlideshowHudOverlay`. |
| **State Holder (`PhotoFrameViewModel`)** | `ViewModel` + `StateFlow<PhotoFrameUiState>` | Single source of truth for navigation (`SIGN_IN`, `STUDIO`, `SLIDESHOW`), non-repeating shuffle, index clamping, live filter/transition updates, and music transport actions. |
| **Photo Cache (`LocalPhotoRepository` & `ImageDownsampler`)** | `BitmapFactory` + `ExifInterface` + Coil `2.7.0` | Streams `content://` URIs into app-private `filesDir/frame_photos/`, normalizes EXIF rotation, downsamples large camera photos to `<= 1920px` to prevent OOM during 24/7 display, and seeds 4 scenic starter artworks. |
| **Persistence (`DataStoreAuthRepository`, `DataStoreSettingsRepository`)** | Jetpack Preferences DataStore `1.2.0` | Persists Google account session, active `PhotoFilter`, `TransitionEffect`, `SlideInterval`, Ken Burns toggle, shuffle state, and ambient clock preference. |
| **Music Integration (`AndroidMusicCompanionController`)** | Android `AudioManager` + `<queries>` visibility | Launches `com.google.android.apps.youtube.music`, monitors `AudioManager.isMusicActive`, dispatches `Play/Pause/Next/Previous` media key events, and controls `STREAM_MUSIC` volume **without ever requesting `AudioFocus`**. |

---

## Platform Architecture Decisions (Google Photos & Music)

> [!IMPORTANT]
> **Why System / Targeted Picker instead of legacy `photoslibrary.readonly`?**
> On **March 31, 2025**, Google permanently removed the `photoslibrary.readonly` scope from the Google Photos Library API (requests now return `403 PERMISSION_DENIED`). Aura Frame uses native `"com.google"` account selection (`AccountManager.newChooseAccountIntent`) paired with Android's Jetpack Photo Picker (`PickMultipleVisualMedia`) and targeted `com.google.android.apps.photos` multi-select intents, caching downsampled copies locally so permissions never expire across tablet reboots.

> [!NOTE]
> **Why YouTube Music Companion instead of Google Play Music?**
> Google Play Music was shut down in 2020 and replaced by **YouTube Music**, which does not offer a third-party streaming SDK. Aura Frame integrates with the official YouTube Music app installed on the tablet in **Companion Mode**: it never steals `AudioFocus`, exposes transport controls (`Previous`, `Play/Pause`, `Next`) and media volume directly inside the Studio and Slideshow HUD, and lets YouTube Music play continuously in the background (background playback in YouTube Music requires YouTube Premium or local device files).

---

## Live GPU Filters & Transitions

### Filters (`ColorFilter.colorMatrix`)
| Filter | Visual Character |
|--------|------------------|
| **Original** | Unmodified natural colors (identity 4x5 matrix). |
| **Black & White** | Rec. 709 luminance (`0.2126 R + 0.7152 G + 0.0722 B`) monochrome. |
| **Sepia** | Warm archival silver-halide print toning. |
| **Vintage Warm** | Golden-hour highlights with gently lifted warm shadows. |
| **Noir** | High-contrast (`1.35x`) gallery monochrome with deep blacks. |
| **Cool Mist** | Subtle Nordic cyan-blue editorial color balance. |

### Transitions & Motion
- **Crossfade:** Smooth 900 ms optical dissolve.
- **Slide:** 750 ms horizontal gallery pan with opacity blend.
- **Zoom & Fade:** 850 ms optical scale (`1.16x -> 1.0x` incoming, `1.0x -> 0.90x` outgoing).
- **Depth Scale:** 800 ms layered parallax depth reveal.
- **Ken Burns Motion:** Optional continuous slow zoom (`1.0x -> 1.08x`) and gentle pan across each displayed photo, plus selectable `5s`, `10s`, `30s`, and `1m` intervals.

---

## Project Structure

```text
app/src/main/java/com/example/myapplication/
├── MainActivity.kt                      # Edge-to-edge ComponentActivity entry point
├── model/                               # FramePhoto, PhotoFilter, TransitionEffect, FrameSettings, UserSession
├── data/
│   ├── auth/AuthRepository.kt           # Preferences DataStore account session
│   ├── settings/SettingsRepository.kt   # Preferences DataStore filter/transition/interval state
│   ├── photos/
│   │   ├── PhotoRepository.kt           # App-private manifest & photo lifecycle
│   │   ├── ImageDownsampler.kt          # Two-pass <=1920px decoder + EXIF orientation normalizer
│   │   └── SampleArtworkGenerator.kt    # 4 procedural 1600x1000 landscape starter artworks
│   └── music/MusicCompanionController.kt# YouTube Music launcher, volume & media key transport
└── ui/
    ├── PhotoFrameApp.kt                 # Root state router & photo picker launchers
    ├── PhotoFrameViewModel.kt           # Unidirectional state & slideshow engine
    ├── components/                      # FilteredPhotoImage, MusicCompanionCard
    ├── signin/SignInScreen.kt           # Tablet adaptive Google Account login + Demo mode
    ├── studio/StudioScreen.kt           # Two-pane tablet gallery, live filter preview & music card
    ├── slideshow/
    │   ├── SlideshowScreen.kt           # Immersive wake-locked display, transitions, Ken Burns & clock
    │   └── SlideshowHudOverlay.kt       # Auto-hiding floating filter, transition & music controls
    └── theme/Theme.kt                   # Dark museum-grade Material 3 theme
```

---

## Verification Checklist

- [ ] Run unit tests: `.\gradlew.bat :app:testDebugUnitTest` (verifies 4x5 filter matrices, alpha preservation, DataStore persistence, corrupt-URI batch resilience, shuffle non-repetition, and index clamping).
- [ ] Assemble debug APK: `.\gradlew.bat :app:assembleDebug`.
- [ ] Deploy on Android 10+ tablet (`minSdk 29`), sign in, toggle **Black & White** and **Zoom & Fade**, test **YouTube Music Companion** controls, and confirm full-screen immersive slideshow keeps the display awake.
