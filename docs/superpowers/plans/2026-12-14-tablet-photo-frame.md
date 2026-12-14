# Tablet Photo Frame Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build an Android 10+ tablet digital Photo Frame app ("Aura Frame") in Kotlin and Jetpack Compose featuring native Google account login, Google Photos & system picker image import with local downsampled caching, real-time GPU color filters, animated photo transitions, and YouTube Music Companion background controls, verified directly on the connected Lenovo Tab M10 HD (`HA1QFMR3`).

**Architecture:** Single-activity 100% Jetpack Compose + Material 3 application following Google's official UI Layer + Data Layer architecture with unidirectional data flow (`PhotoFrameViewModel` exposing immutable `PhotoFrameUiState` via `StateFlow`). Data repositories persist user session and frame settings in Jetpack Preferences DataStore, cache imported downsampled images (`<= 1920px`) in app-private storage (`filesDir/frame_photos/`), and control background YouTube Music via Android's `AudioManager` media key dispatch without requesting audio focus.

**Tech Stack:** Kotlin `2.5.0`, Android Gradle Plugin `9.5.3`, Jetpack Compose BOM (`Material 3`, `AnimatedContent`, `ColorMatrix`), Coil Compose `2.7.0`, Preferences DataStore `1.3.0`, AndroidX Lifecycle ViewModel Compose, ExifInterface `1.4.2`, JUnit 4 + `kotlinx-coroutines-test` `1.11.0`.

**Spec:** `docs/superpowers/specs/2026-12-14-tablet-photo-frame-design.md`

## Global Constraints

- `minSdk = 29` (Android 10), `targetSdk = 36`, `compileSdk = 36` (minor `1`), AGP `9.5.3` (do not upgrade AGP; do not disable `checkDebugAarMetadata`).
- 100% Kotlin + Jetpack Compose UI; remove legacy XML Fragment navigation (`FirstFragment`, `SecondFragment`, ViewBinding layouts).
- Generated code, UI labels, comments, commit messages, and `README.md` must be in clean English; conventional commits only, never add `Co-Authored-By`.
- Never request `AudioFocus` anywhere in the app so YouTube Music background playback is never paused when returning to the Photo Frame.
- Declare `<queries>` in `AndroidManifest.xml` for `com.google.android.apps.photos` and `com.google.android.apps.youtube.music` for Android 11+ (API 30+) package visibility.
- Keep screen awake (`FLAG_KEEP_SCREEN_ON`) and hide system bars (`WindowInsetsControllerCompat`) strictly while on `SlideshowScreen`.

## Review Focus

1. **Advancing or playing slideshow when all photos (including samples) are deleted (`photos.isEmpty()`):** Must never throw `ArithmeticException` / `IndexOutOfBoundsException`; `currentIndex` stays `0` and `isPlaying` resets to `false` (pinned in Task 4).
2. **Deleting the currently displayed last photo (`currentIndex == photos.lastIndex`):** Must clamp `currentIndex` to `(newPhotos.size - 1).coerceAtLeast(0)` so `SlideshowScreen` never reads past bounds (pinned in Task 4).
3. **Shuffle mode repeating the exact same photo back-to-back (`shuffleEnabled = true`, `photos.size >= 2`):** `nextPhoto()` must choose an index different from `currentIndex` so every transition visibly changes photos (pinned in Task 4).
4. **Corrupt or unreadable URI in a multi-photo batch import:** `PhotoRepository` must skip unreadable streams and still persist all valid photos in the batch rather than failing the whole import (pinned in Task 3).
5. **Color filter matrices altering alpha transparency:** Every `PhotoFilter` 4x5 matrix must keep row 3 equal to `[0f, 0f, 0f, 1f, 0f]` so filtered photos remain 100% opaque over the frame canvas (pinned in Task 2).

---

### Task 1: Gradle Compose Setup, Manifest Package Visibility & Legacy XML Cleanup

**Files:**
- Modify: `gradle/libs.versions.toml`
- Modify: `build.gradle.kts`
- Modify: `app/build.gradle.kts`
- Modify: `app/src/main/AndroidManifest.xml`
- Modify: `app/src/main/res/values/strings.xml`
- Modify: `app/src/main/res/values/themes.xml`
- Modify: `app/src/main/res/values-night/themes.xml`
- Modify: `app/src/main/res/values-v23/themes.xml`
- Modify: `app/src/main/java/com/example/myapplication/MainActivity.kt`
- Delete: `app/src/main/java/com/example/myapplication/FirstFragment.kt`, `app/src/main/java/com/example/myapplication/SecondFragment.kt`, `app/src/main/res/layout/*`, `app/src/main/res/menu/*`, `app/src/main/res/navigation/*`

**Interfaces:**
- Consumes: Existing Gradle project (`com.example.myapplication`, `minSdk = 29`, AGP `9.5.3`).
- Produces: Synced Compose-enabled `:app` module passing `:app:checkDebugAarMetadata` and `:app:assembleDebug`, with `<queries>` visibility for Google Photos & YouTube Music and local Git repository initialized.

- [ ] **Step 1: Initialize local Git repository if `.git` is absent**

Run: `git init` (verify `.gitignore` ignores `build/`, `.gradle/`, `local.properties`) and create baseline commit `chore: initialize repository baseline`.

- [ ] **Step 2: Update `gradle/libs.versions.toml`, `build.gradle.kts`, and `app/build.gradle.kts` for Jetpack Compose**

Follow `configure-compose-dependencies`:
- Add `kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }` (`kotlin = "2.5.0"`), Compose BOM (`2026.12.00`, stepping down to `2026.03.01` / lifecycle `2.10.0` / datastore `1.2.0` if `:app:checkDebugAarMetadata` reports `minCompileSdk > 36`), `androidx.activity:activity-compose`, `androidx.compose.ui:ui`, `androidx.compose.ui:ui-graphics`, `androidx.compose.ui:ui-tooling-preview`, `androidx.compose.ui:ui-tooling` (`debugImplementation`), `androidx.compose.material3:material3`, `androidx.compose.material:material-icons-extended`, `androidx.lifecycle:lifecycle-runtime-compose`, `androidx.lifecycle:lifecycle-viewmodel-compose`, `androidx.datastore:datastore-preferences`, `io.coil-kt:coil-compose` (`2.7.0`), `androidx.exifinterface:exifinterface` (`1.4.2`), and `org.jetbrains.kotlinx:kotlinx-coroutines-test` (`1.11.0`).
- Remove unused `constraintlayout`, `navigation-fragment-ktx`, `navigation-ui-ktx`, `material` (XML), and `appcompat` if theme uses `android:Theme.Material.NoActionBar`, keeping strict catalog hygiene (zero unused entries).
- Enable `buildFeatures { compose = true }` and remove `viewBinding = true`.

- [ ] **Step 3: Sync Gradle and verify AAR metadata**

Run `studio_gradle_sync`, then `studio_gradle_build(commandLine = ":app:checkDebugAarMetadata")`.
Expected: `BUILD SUCCESSFUL` with zero AAR metadata or catalog errors (adjust any artifact whose `minCompileSdk` exceeds `36` before proceeding).

- [ ] **Step 4: Update `AndroidManifest.xml`, themes, strings, delete legacy XML/Fragments, and put minimal Compose placeholder in `MainActivity.kt`**

- Add `<queries>` before `<application>`:
  ```xml
  <queries>
      <package android:name="com.google.android.apps.photos" />
      <package android:name="com.google.android.apps.youtube.music" />
  </queries>
  ```
- Set app name in `strings.xml` to `Aura Frame`, theme parent in `res/values*/themes.xml` to `android:Theme.Material.NoActionBar`, remove legacy `FirstFragment.kt`, `SecondFragment.kt`, `res/layout`, `res/menu`, and `res/navigation`, and set `MainActivity` to extend `ComponentActivity` with `enableEdgeToEdge()` and a placeholder `setContent { Text("Aura Frame") }`.

- [ ] **Step 5: Build debug APK and commit**

Run: `studio_gradle_build(commandLine = ":app:assembleDebug")`
Expected: `BUILD SUCCESSFUL`
Commit: `build: migrate app module from XML fragments to Jetpack Compose`

---

### Task 2: Domain Models & GPU ColorFilter Matrices

**Files:**
- Create: `app/src/main/java/com/example/myapplication/model/FramePhoto.kt`
- Create: `app/src/main/java/com/example/myapplication/model/PhotoFilter.kt`
- Create: `app/src/main/java/com/example/myapplication/model/TransitionEffect.kt`
- Create: `app/src/main/java/com/example/myapplication/model/FrameSettings.kt`
- Create: `app/src/main/java/com/example/myapplication/model/UserSession.kt`
- Test: `app/src/test/java/com/example/myapplication/model/PhotoFilterTest.kt`

**Interfaces:**
- Consumes: Kotlin stdlib & `androidx.compose.ui.graphics.ColorMatrix`.
- Produces:
  - `data class FramePhoto(val id: String, val filePath: String, val title: String, val addedAtEpochMillis: Long, val isSample: Boolean = false)`
  - `enum class PhotoFilter(val label: String, val matrixValues: FloatArray)` with entries `ORIGINAL`, `BLACK_AND_WHITE`, `SEPIA`, `VINTAGE_WARM`, `HIGH_CONTRAST_NOIR`, `COOL_MIST`, and helper `fun toComposeColorMatrix(): ColorMatrix`
  - `enum class TransitionEffect(val label: String)` with entries `CROSSFADE`, `SLIDE`, `ZOOM_FADE`, `DEPTH_SCALE`
  - `enum class SlideInterval(val seconds: Int, val label: String)` with entries `FIVE_SEC(5, "5s")`, `TEN_SEC(10, "10s")`, `THIRTY_SEC(30, "30s")`, `SIXTY_SEC(60, "1m")`
  - `data class FrameSettings(val filter: PhotoFilter = PhotoFilter.ORIGINAL, val transition: TransitionEffect = TransitionEffect.CROSSFADE, val interval: SlideInterval = SlideInterval.TEN_SEC, val kenBurnsEnabled: Boolean = true, val shuffleEnabled: Boolean = false, val showClockOverlay: Boolean = true)`
  - `sealed interface UserSession { data object SignedOut : UserSession; data class SignedIn(val email: String, val displayName: String, val isDemo: Boolean = false) : UserSession }`

- [ ] **Step 1: Write the failing unit tests in `PhotoFilterTest.kt`**

Test cases:
- `originalFilterIsIdentityMatrix()` asserts `PhotoFilter.ORIGINAL.matrixValues` has `20` elements with `1f` on `[0, 6, 12, 18]` and `0f` elsewhere.
- `blackAndWhiteFilterProducesEqualRgbWeightsForPureWhite()` asserts transforming `(R=1, G=1, B=1)` yields equal R, G, B luminance (~`1.0f` within `0.02f`) and transforming pure red `(1, 0, 0)` yields equal R=G=B grayscale values.
- `allFiltersHave20ElementsAndPreserveFullAlphaChannel()` asserts every `PhotoFilter.entries` item has `matrixValues.size == 20` and indices `15..19` equal `[0f, 0f, 0f, 1f, 0f]` (Review Focus #5).
- `eachFilterHasDistinctMatrixValues()` asserts all 6 filters produce distinct `matrixValues.toList()`.

- [ ] **Step 2: Run unit test to verify it fails**

Run: `studio_gradle_build(commandLine = ":app:testDebugUnitTest --tests com.example.myapplication.model.PhotoFilterTest")`
Expected: FAIL (unresolved `PhotoFilter`).

- [ ] **Step 3: Implement domain models in `com.example.myapplication.model`**

Use standard Rec. 709 luminance `[0.2126f, 0.7152f, 0.0722f]` for `BLACK_AND_WHITE`, boosted contrast grayscale (`1.35x` scale with `-35f` offset) for `HIGH_CONTRAST_NOIR`, classic warm toning for `SEPIA` and `VINTAGE_WARM`, and subtle blue-cyan balance for `COOL_MIST`, keeping row 3 strictly `[0f, 0f, 0f, 1f, 0f]`.

- [ ] **Step 4: Run unit tests to verify they pass**

Run: `studio_gradle_build(commandLine = ":app:testDebugUnitTest --tests com.example.myapplication.model.PhotoFilterTest")`
Expected: PASS (4/4 tests).

- [ ] **Step 5: Commit**

Commit: `feat(model): add photo frame domain models and color filter matrices`

---

### Task 3: Data Layer — Auth, Settings, Downsampled Photo Storage & Music Companion

**Files:**
- Create: `app/src/main/java/com/example/myapplication/data/auth/AuthRepository.kt`
- Create: `app/src/main/java/com/example/myapplication/data/settings/SettingsRepository.kt`
- Create: `app/src/main/java/com/example/myapplication/data/photos/ImageDownsampler.kt`
- Create: `app/src/main/java/com/example/myapplication/data/photos/SampleArtworkGenerator.kt`
- Create: `app/src/main/java/com/example/myapplication/data/photos/PhotoRepository.kt`
- Create: `app/src/main/java/com/example/myapplication/data/music/MusicCompanionController.kt`
- Test: `app/src/test/java/com/example/myapplication/data/RepositoryPersistenceTest.kt`

**Interfaces:**
- Consumes: Task 2 models (`FramePhoto`, `PhotoFilter`, `TransitionEffect`, `SlideInterval`, `FrameSettings`, `UserSession`).
- Produces:
  - `interface AuthDataSource { val sessionFlow: Flow<UserSession>; suspend fun signInWithGoogle(email: String); suspend fun signInDemo(); suspend fun signOut() }` + `DataStoreAuthRepository(dataStore: DataStore<Preferences>)`
  - `interface SettingsDataSource { val settingsFlow: Flow<FrameSettings>; suspend fun updateFilter(filter: PhotoFilter); suspend fun updateTransition(effect: TransitionEffect); suspend fun updateInterval(interval: SlideInterval); suspend fun setKenBurns(enabled: Boolean); suspend fun setShuffle(enabled: Boolean); suspend fun setShowClock(enabled: Boolean) }` + `DataStoreSettingsRepository(dataStore: DataStore<Preferences>)`
  - `interface PhotoDataSource { val photosFlow: StateFlow<List<FramePhoto>>; suspend fun ensureInitialized(); suspend fun importUris(uris: List<Uri>): Int; suspend fun deletePhoto(photoId: String); suspend fun restoreSamplePhotos() }` + `LocalPhotoRepository(storageDir: File, uriImporter: suspend (Uri, File) -> Boolean, sampleSeeder: suspend (File) -> List<FramePhoto>)`
  - `enum class MediaCommand { PLAY_PAUSE, NEXT, PREVIOUS }`
  - `data class MusicCompanionState(val isYouTubeMusicInstalled: Boolean = false, val isSystemMusicActive: Boolean = false, val currentVolume: Int = 0, val maxVolume: Int = 15)`
  - `interface MusicController { fun readState(): MusicCompanionState; fun dispatchCommand(command: MediaCommand); fun setVolume(volume: Int); fun buildOpenYouTubeMusicIntent(): Intent }` + `AndroidMusicCompanionController(context: Context)`

- [ ] **Step 1: Write failing unit tests in `RepositoryPersistenceTest.kt`**

Using temporary `File` directories and `PreferenceDataStoreFactory.create(produceFile = ...)`:
- `authRepositoryPersistsGoogleSignInDemoAndSignOut()` verifies `SignedOut -> SignedIn(email="alex@gmail.com", displayName="alex", isDemo=false) -> SignedOut -> SignedIn(isDemo=true)`.
- `settingsRepositoryPersistsAllFramePreferences()` verifies updating `BLACK_AND_WHITE`, `ZOOM_FADE`, `THIRTY_SEC`, `kenBurnsEnabled=false`, `shuffleEnabled=true`, `showClockOverlay=false` emits matching `FrameSettings`.
- `photoRepositorySeedsSamplesOnFirstInitAndDeletesFileOnRemove()` verifies `ensureInitialized()` calls `sampleSeeder` once, persists `manifest.json`, and `deletePhoto(id)` deletes both the manifest entry and the file on disk.
- `photoRepositorySkipsUnreadableUriAndPersistsValidOnes()` passes 3 URIs where the 2nd fails (`uriImporter` returns `false`), asserting `importUris` returns `2` and `photosFlow.value` contains the 2 valid photos (Review Focus #4).

- [ ] **Step 2: Run unit test to verify it fails**

Run: `studio_gradle_build(commandLine = ":app:testDebugUnitTest --tests com.example.myapplication.data.RepositoryPersistenceTest")`
Expected: FAIL (missing repository classes).

- [ ] **Step 3: Implement `AuthRepository`, `SettingsRepository`, `ImageDownsampler`, `SampleArtworkGenerator`, `PhotoRepository`, and `MusicCompanionController`**

Key implementation details:
- `ImageDownsampler`: two-pass `BitmapFactory.Options` (`inJustDecodeBounds = true`, compute power-of-two `inSampleSize` targeting `maxDimension = 1920`), apply `ExifInterface` rotation matrix from a temp raw copy, compress JPEG (`quality = 88`) to `targetFile`, recycle temporary bitmaps safely.
- `SampleArtworkGenerator`: renders 4 rich `1600x1000` landscape `Bitmap` artworks using `android.graphics.Canvas` + `LinearGradient` / `RadialGradient` + geometric mountain/sunset/aurora/ocean silhouettes into `frame_photos/` so the tablet has gorgeous wide-gamut photos out of the box to showcase Black & White, Sepia, Noir, and transitions.
- `LocalPhotoRepository`: serializes metadata via `org.json.JSONArray` (or plain delimited/JSON helper resilient in JVM unit tests — write a small pure-Kotlin JSON serializer/parser in `LocalPhotoRepository` so JVM unit tests run without needing `org.json` stubs!).
- `AndroidMusicCompanionController`: checks `packageManager.getLaunchIntentForPackage("com.google.android.apps.youtube.music")`, builds launch intent (fallback `Intent(Intent.ACTION_VIEW, Uri.parse("https://music.youtube.com"))`), reads `audioManager.isMusicActive` and `STREAM_MUSIC` volume, and dispatches `ACTION_DOWN` + `ACTION_UP` `KeyEvent` (`KEYCODE_MEDIA_PLAY_PAUSE`, `KEYCODE_MEDIA_NEXT`, `KEYCODE_MEDIA_PREVIOUS`) via `audioManager.dispatchMediaKeyEvent(...)` — **never** calling `requestAudioFocus`.

- [ ] **Step 4: Run unit tests to verify they pass**

Run: `studio_gradle_build(commandLine = ":app:testDebugUnitTest --tests com.example.myapplication.data.RepositoryPersistenceTest")`
Expected: PASS (4/4 tests).

- [ ] **Step 5: Commit**

Commit: `feat(data): implement auth, settings, photo cache repositories and YouTube Music companion`

---

### Task 4: Presentation State & Slideshow Engine (`PhotoFrameViewModel`)

**Files:**
- Create: `app/src/main/java/com/example/myapplication/ui/PhotoFrameUiState.kt`
- Create: `app/src/main/java/com/example/myapplication/ui/PhotoFrameViewModel.kt`
- Test: `app/src/test/java/com/example/myapplication/ui/PhotoFrameViewModelTest.kt`

**Interfaces:**
- Consumes: Tasks 2 & 3 models and repository interfaces (`AuthDataSource`, `SettingsDataSource`, `PhotoDataSource`, `MusicController`).
- Produces:
  - `enum class AppDestination { SIGN_IN, STUDIO, SLIDESHOW }`
  - `data class PhotoFrameUiState(val isInitialized: Boolean = false, val session: UserSession = UserSession.SignedOut, val destination: AppDestination = AppDestination.SIGN_IN, val photos: List<FramePhoto> = emptyList(), val currentPhotoIndex: Int = 0, val isPlaying: Boolean = true, val isImporting: Boolean = false, val settings: FrameSettings = FrameSettings(), val musicState: MusicCompanionState = MusicCompanionState(), val statusMessage: String? = null)` with computed property `val currentPhoto: FramePhoto? get() = photos.getOrNull(currentPhotoIndex)`
  - `class PhotoFrameViewModel(authRepository: AuthDataSource, settingsRepository: SettingsDataSource, photoRepository: PhotoDataSource, musicController: MusicController, random: Random = Random.Default) : ViewModel()` with methods: `onGoogleAccountPicked(email: String)`, `onContinueAsDemo()`, `onSignOut()`, `openSlideshow(startIndex: Int = 0)`, `exitSlideshow()`, `togglePlayPause()`, `nextPhoto()`, `previousPhoto()`, `selectFilter(filter: PhotoFilter)`, `selectTransition(effect: TransitionEffect)`, `selectInterval(interval: SlideInterval)`, `setKenBurns(enabled: Boolean)`, `setShuffle(enabled: Boolean)`, `setShowClock(enabled: Boolean)`, `importPhotos(uris: List<Uri>)`, `deletePhoto(photoId: String)`, `restoreSamplePhotos()`, `refreshMusicState()`, `sendMusicCommand(command: MediaCommand)`, `setMusicVolume(volume: Int)`, `buildYouTubeMusicIntent(): Intent`, `clearStatusMessage()`, plus companion `Factory(context: Context)`.

- [ ] **Step 1: Write failing unit tests in `PhotoFrameViewModelTest.kt`**

Using in-memory fake `AuthDataSource`, `SettingsDataSource`, `PhotoDataSource`, `MusicController`, and `StandardTestDispatcher`:
- `signingInRoutesFromSignInToStudioAndSigningOutReturnsToSignIn()`
- `advancingWithEmptyPhotoListDoesNotThrowAndStopsPlayback()` (Review Focus #1)
- `deletingLastPhotoClampsCurrentIndexToRemainingBounds()` (Review Focus #2)
- `shuffleWithMultiplePhotosAlwaysChangesCurrentIndex()` runs `nextPhoto()` 20 times on a 3-photo list with `shuffleEnabled = true` and asserts `newIndex != previousIndex` every single time (Review Focus #3)
- `sequentialNextAndPreviousWrapAroundCircularly()`
- `selectingFilterAndTransitionUpdatesUiStateImmediately()`

- [ ] **Step 2: Run unit test to verify it fails**

Run: `studio_gradle_build(commandLine = ":app:testDebugUnitTest --tests com.example.myapplication.ui.PhotoFrameViewModelTest")`
Expected: FAIL (missing `PhotoFrameViewModel`).

- [ ] **Step 3: Implement `PhotoFrameUiState.kt` and `PhotoFrameViewModel.kt`**

Include automatic slideshow timer coroutine inside `PhotoFrameViewModel` (or driven cleanly when `destination == SLIDESHOW && isPlaying && photos.size > 1` using `delay(settings.interval.seconds * 1000L)` -> `nextPhoto()`), clamping `currentPhotoIndex` whenever `photos` changes.

- [ ] **Step 4: Run unit tests to verify they pass**

Run: `studio_gradle_build(commandLine = ":app:testDebugUnitTest")`
Expected: PASS (all unit tests green).

- [ ] **Step 5: Commit**

Commit: `feat(ui): implement PhotoFrameViewModel slideshow engine and state management`

---

### Task 5: Tablet Adaptive UI — Dark Gallery Theme, Sign-In & Two-Pane Studio

**Files:**
- Create: `app/src/main/java/com/example/myapplication/ui/theme/Theme.kt`
- Create: `app/src/main/java/com/example/myapplication/ui/components/FilteredPhotoImage.kt`
- Create: `app/src/main/java/com/example/myapplication/ui/components/MusicCompanionCard.kt`
- Create: `app/src/main/java/com/example/myapplication/ui/signin/SignInScreen.kt`
- Create: `app/src/main/java/com/example/myapplication/ui/studio/StudioScreen.kt`

**Interfaces:**
- Consumes: Task 4 `PhotoFrameUiState` and `PhotoFrameViewModel` callbacks.
- Produces:
  - `@Composable fun AuraFrameTheme(content: @Composable () -> Unit)` (dark museum-grade Material 3 palette with warm gold/amber accents so photos pop).
  - `@Composable fun FilteredPhotoImage(photo: FramePhoto, filter: PhotoFilter, modifier: Modifier = Modifier, contentScale: ContentScale = ContentScale.Crop)` wrapping Coil `AsyncImage(model = File(photo.filePath), colorFilter = ColorFilter.colorMatrix(filter.toComposeColorMatrix()), ...)`.
  - `@Composable fun MusicCompanionCard(musicState: MusicCompanionState, onOpenYouTubeMusic: () -> Unit, onCommand: (MediaCommand) -> Unit, onVolumeChange: (Int) -> Unit, modifier: Modifier = Modifier)`.
  - `@Composable fun SignInScreen(onGoogleSignInSuccess: (String) -> Unit, onDemoSignIn: () -> Unit)` using `rememberLauncherForActivityResult(StartActivityForResult())` with `AccountManager.newChooseAccountIntent(null, null, arrayOf("com.google"), null, null, null, null)` and a tablet two-column layout (`Row` when `maxWidth >= 720.dp`, `Column` otherwise).
  - `@Composable fun StudioScreen(uiState: PhotoFrameUiState, onImportFromGooglePhotos: () -> Unit, onImportFromSystemPicker: () -> Unit, onRestoreSamples: () -> Unit, onDeletePhoto: (String) -> Unit, onPhotoClick: (Int) -> Unit, onStartSlideshow: () -> Unit, onSelectFilter: (PhotoFilter) -> Unit, onSelectTransition: (TransitionEffect) -> Unit, onSelectInterval: (SlideInterval) -> Unit, onToggleKenBurns: (Boolean) -> Unit, onToggleShuffle: (Boolean) -> Unit, onToggleClock: (Boolean) -> Unit, onOpenYouTubeMusic: () -> Unit, onMusicCommand: (MediaCommand) -> Unit, onVolumeChange: (Int) -> Unit, onSignOut: () -> Unit)` with adaptive two-pane tablet dashboard (`width >= 720.dp`: Left 58% photo gallery grid + import actions, Right 42% live filtered preview + effects + YouTube Music card + `"Start Photo Frame"` CTA; compact portrait: scrollable unified layout with persistent `"Start Photo Frame"` FAB).

- [ ] **Step 1: Implement `Theme.kt`, `FilteredPhotoImage.kt`, and `MusicCompanionCard.kt`**

Add semantic `contentDescription` / `testTag` attributes on primary controls (`"btn_google_signin"`, `"btn_demo_signin"`, `"btn_import_google_photos"`, `"btn_import_system_picker"`, `"btn_start_slideshow"`, `"btn_open_yt_music"`, `"filter_chip_<NAME>"`, `"transition_chip_<NAME>"`) to enable deterministic hardware UI verification.

- [ ] **Step 2: Implement `SignInScreen.kt` and `StudioScreen.kt` with `@Preview(device = Devices.TABLET)`**

Ensure all scrollable containers avoid nested infinite-height constraints and respect `systemBarsPadding()`.

- [ ] **Step 3: Compile debug Kotlin & unit tests to verify zero build or Compose compiler errors**

Run: `studio_gradle_build(commandLine = ":app:compileDebugKotlin")`
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 4: Commit**

Commit: `feat(ui): build tablet adaptive sign-in and two-pane studio screens`

---

### Task 6: Immersive Slideshow Screen, Auto-Hiding HUD & Root App Wiring

**Files:**
- Create: `app/src/main/java/com/example/myapplication/ui/slideshow/SlideshowScreen.kt`
- Create: `app/src/main/java/com/example/myapplication/ui/slideshow/SlideshowHudOverlay.kt`
- Create: `app/src/main/java/com/example/myapplication/ui/PhotoFrameApp.kt`
- Modify: `app/src/main/java/com/example/myapplication/MainActivity.kt`

**Interfaces:**
- Consumes: Tasks 4 & 5 ViewModel, screens, and components.
- Produces:
  - `@Composable fun SlideshowScreen(...)` featuring:
    - `DisposableEffect(Unit)` enabling `WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON` and hiding `WindowInsetsCompat.Type.systemBars()` with `BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE`, restoring both on `onDispose`.
    - `AnimatedContent(targetState = currentPhoto, transitionSpec = ...)` implementing all 4 `TransitionEffect` modes:
      - `CROSSFADE`: `fadeIn(tween(900)) togetherWith fadeOut(tween(900))`
      - `SLIDE`: `slideInHorizontally(tween(750)) { it } + fadeIn(tween(750)) togetherWith slideOutHorizontally(tween(750)) { -it } + fadeOut(tween(750))`
      - `ZOOM_FADE`: `(scaleIn(tween(850), initialScale = 1.14f) + fadeIn(tween(850))) togetherWith (scaleOut(tween(850), targetScale = 0.92f) + fadeOut(tween(850)))`
      - `DEPTH_SCALE`: `(scaleIn(tween(800), initialScale = 0.84f) + fadeIn(tween(800))) togetherWith (slideOutHorizontally(tween(800)) { -it / 3 } + fadeOut(tween(800)))`
    - Subtle Ken Burns motion (`rememberInfiniteTransition` or per-photo `Animatable` scaling `1.0f -> 1.08f` with gentle horizontal drift when `kenBurnsEnabled = true`).
    - Bottom-left ambient clock/date overlay (`HH:mm` + formatted date updating every 15s when `showClockOverlay = true` and HUD is hidden).
    - Tap-to-toggle `SlideshowHudOverlay` with 4-second inactivity auto-hide (`LaunchedEffect(hudVisible, lastInteractionTick)`).
  - `@Composable fun PhotoFrameApp(viewModel: PhotoFrameViewModel)` wiring `PickMultipleVisualMedia()` launcher, direct `com.google.android.apps.photos` `ACTION_GET_CONTENT` multi-image launcher (handling both `data.clipData` and `data.data`), `LifecycleResumeEffect` calling `viewModel.refreshMusicState()`, `BackHandler` exiting `SLIDESHOW -> STUDIO`, and `MainActivity` hosting `AuraFrameTheme { PhotoFrameApp() }`.

- [ ] **Step 1: Implement `SlideshowHudOverlay.kt` and `SlideshowScreen.kt`**

Include live filter switcher chips, transition chips, previous/play-pause/next controls, YouTube Music quick transport + volume popover, and exit button (`"btn_exit_slideshow"`).

- [ ] **Step 2: Implement `PhotoFrameApp.kt` and wire `MainActivity.kt`**

Ensure returning from YouTube Music triggers `refreshMusicState()` on `ON_RESUME` without requesting audio focus.

- [ ] **Step 3: Run full unit test suite and assemble debug APK**

Run: `studio_gradle_build(commandLine = ":app:testDebugUnitTest :app:assembleDebug")`
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 4: Commit**

Commit: `feat(slideshow): add immersive tablet slideshow with transitions, filters, and HUD`

---

### Task 7: Live Hardware Verification on Lenovo Tab M10 (`HA1QFMR3`) & Project `README.md`

**Files:**
- Create: `README.md`
- Modify (if device testing reveals UI/layout polish items): `app/src/main/java/com/example/myapplication/ui/**`

**Interfaces:**
- Consumes: Complete `:app` debug APK and connected tablet `HA1QFMR3`.
- Produces: Hardware-verified tablet application running cleanly on `Lenovo_TB_X306F` (Android 11) + root `README.md` structured per `cognitive-doc-design`.

- [ ] **Step 1: Deploy app to Lenovo Tab M10 (`HA1QFMR3`) and verify launch**

Run `studio_deploy(type = "ANDROID_APP", module = "My_Application.app", launchType = "DEFAULT_ACTIVITY", deployMode = "RUN")` (or `:app:installDebug` + `adb shell am start` if module name differs).
Inspect screen with `studio_ui_state` and check `studio_read_logcat` for zero startup errors.

- [ ] **Step 2: Exercise full end-to-end user journey on the physical tablet**

Using `studio_ui_state`, `studio_adb_shell_input`, and `studio_take_screenshot` on `HA1QFMR3` (waking/unlocking screen if asleep and testing landscape tablet posture):
1. Verify `SignInScreen` renders cleanly on the `1280x800` tablet display; test Google Account chooser trigger and Demo/Account login into `StudioScreen`.
2. Verify `StudioScreen` two-pane tablet layout shows the 4 seeded sample photos, live filter preview (select **Black & White** and **Sepia**), transition selector (**Zoom & Fade** / **Slide**), and YouTube Music Companion card (detecting installed `com.google.android.apps.youtube.music`).
3. Tap **Start Photo Frame** -> verify full-screen immersive `SlideshowScreen` hides system bars, applies the selected **Black & White** filter, animates photo transitions, toggles HUD on tap, auto-hides HUD after 4s, and dispatches media controls cleanly without crashes in `studio_read_logcat`.

- [ ] **Step 3: Write `README.md` following `cognitive-doc-design`**

Lead with outcome summary, Quick Path (build, sign in, import from Google Photos, start YouTube Music background companion, launch frame), Architecture & Tech Stack table, Google Photos (March 2025 Picker change) & YouTube Music Companion rationale, Filter & Transition catalog, and Verification checklist.

- [ ] **Step 4: Run final test & build verification and commit**

Run: `studio_gradle_build(commandLine = ":app:testDebugUnitTest :app:assembleDebug")`
Expected: `BUILD SUCCESSFUL`.
Commit: `docs: add comprehensive README explaining architecture and usage`
