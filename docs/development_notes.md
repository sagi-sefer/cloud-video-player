# Cloud Video Player - Development Notes & Guide

## 1. Dropbox Authentication & App ID Setup
* Configured via `DROPBOX_VIDEO_APP_KEY=...` in `local.properties`, injected at compile time via Gradle `BuildConfig.DROPBOX_VIDEO_APP_KEY`.
* OAuth redirect scheme: `cloudvideoplayer://oauth` with explicit scopes (`files.metadata.read files.content.read`). Handled in `MainActivity`.
* **Important Dropbox App Console Requirement**: In the [Dropbox App Console](https://www.dropbox.com/developers/apps), select your app (ID: `9492785`), go to the **Permissions** tab, and explicitly check/enable **`files.metadata.read`** and **`files.content.read`**, then click **Submit**. Without enabling these permissions in the Dropbox App Console, Dropbox will reject requests with "No scope requested can be granted for this app."
* **Manual Access Token Entry & `local.properties` Auto-Configuration**: `LoginScreen` provides a manual text field for entering or pasting a Dropbox access token directly. Furthermore, you can define `DROPBOX_ACCESS_TOKEN=your_token` in `local.properties`, which gets automatically injected at compile time via `BuildConfig.DROPBOX_ACCESS_TOKEN` and auto-populated into app storage on first launch—ensuring your token persists permanently across builds, uninstalls, and reinstalls without manual entry or browser OAuth.
* **Dynamic Timestamp Versioning for Seamless TV Updates**: `app/build.gradle.kts` dynamically sets `versionCode` and `versionName` using epoch timestamp seconds (`System.currentTimeMillis() / 1000`). This ensures every new build automatically gets a higher version number, allowing instant over-the-air or side-loaded updates on Android TV without encountering package version conflict or "App not installed" errors.
* **Robust Error Handling**: `LibraryViewModel` restricts automatic logout (`LibraryUiState.Unauthenticated`) strictly to genuine authentication/token errors (`401`, `invalid_access_token`, `expired_access_token`, `DbxAuthException`), preventing transient network errors or timeouts from falsely logging out the user.

## 2. Subtitle Selection & Troubleshooting
* **External Subtitles (`.srt`, `.vtt`)**:
  * Automatically discovered by `GetExternalSubtitlesUseCase` scanning the parent folder of the video in Dropbox.
  * Must be placed in the **exact same Dropbox folder** as the video file.
  * Loaded via temporary secure download links (`getTemporaryLink`).
* **Emulator Network & SSL/TLS Considerations**:
  * If testing on an **Android Emulator**, ensure the emulator has active internet access (test opening browser inside emulator).
  * Ensure the emulator's system date and time are correctly synchronized with host/network; incorrect clock settings cause SSL handshake failures when fetching temporary links from Dropbox (`dl.dropboxusercontent.com`).
* **Embedded Subtitles in MKV/MP4 (VOBSUB, PGS, ASS, SRT)**:
  * Handled natively by LibVLC (`libvlc-all`), which supports all embedded subtitle formats including bitmap/image subtitles (`VOBSUB` / `PGS`) and text subtitles (`ASS`, `SRT`, `VTT`).
* **Track Detection Timing**:
  * Subtitle tracks appear in the Settings dialog once ExoPlayer finishes preparing the media source and firing `onTracksChanged`. If opened immediately upon playback start, allow 1–2 seconds for track discovery.

## 3. Technical Implementation Highlights
* **Domain & Clean Architecture**: Fully structured into `domain`, `application`, `infrastructure`, and `presentation` packages with Hilt dependency injection.
* **Dropbox Integration**: `DropboxStorageRepositoryImpl` queries Dropbox v2 files, folder contents, temporary stream links, and external `.srt`/`.vtt`.
* **Home Folder Selection & Recursive Cataloging**: Allows users to set/save any Dropbox folder as their root video folder via the ⭐ button. Uses `CatalogVideosUseCase` and Dropbox API `withRecursive(true)` to recursively discover all videos across all subfolders and auto-open the cataloged **Video Grid Page** (`LibraryViewMode.GRID`). Includes view mode toggles between Video Grid and Folder Browser.
* **Room Database**: Persists last known playback positions (`PlaybackProgressEntity`, `PlaybackProgressDao`, `CloudVideoDatabase`).
* **LibVLC Video Player Rendering**: Utilizes `VlcPlayerManager` and `VLCVideoLayout` with robust multi-format video streaming and full support for all embedded (VOBSUB, PGS, ASS) and external subtitles.
* **Presentation & Rotation & Popups/Dialogs Contrast**: Supports vertical detail view with dynamic orientation toggling to landscape full-screen player with 5-second auto-hide controls, gradient scrims, resume prompt dialog, playback control buttons, and **High-Contrast Audio & Subtitle Track Selection Dialog** and **Universal Popup CTA Buttons (`PopupCtaButton`)** applied to all dialogs and popups across the app (`PlayerScreen`, `LibraryScreen`, `TvLibraryScreen`, `LoginScreen`) with distinct visual states: focused/D-pad hover (`#FFC107` Amber/Yellow with bold text and white border), primary CTA (`#00B0FF` Bright Cyan), secondary/dismiss CTA (`#2A2D32` Dark Muted Surface), and track selection (`#00B0FF` with checkmark).
* **Android TV**: `TvLibraryScreen` built with Jetpack Compose for TV (`androidx.tv`) featuring D-pad accessible action buttons (**⭐ Set Root**, **🏠 Home**, **⬅️ Back**) and hierarchical folder browsing (Category -> Movie folder -> Video file playback) with Leanback launcher integration. Includes `singleTask` launchMode for TV browser OAuth auto-return and `TvPlayerIconButton` focus requesters/directional properties for full D-Pad remote navigation across player controls, settings, and back buttons, with explicit `onKeyEvent` handling for center D-pad/Enter key events (`KEYCODE_DPAD_CENTER`, `KEYCODE_ENTER`) to reliably trigger actions like opening settings or toggling play/pause. On Android TV, `PlayerScreen` automatically omits the upper left back button (as it is unnecessary for TV) and handles remote Back D-pad presses by stopping playback, saving progress, and returning to the library file browser (`Screen.Library`).
* **Root Folder Selection & Navigation State**:
  * **App First Start**: Upon first app start when no root folder is configured, the app waits for the user to explicitly click the "Select Root Folder" button rather than auto-indexing root.
  * **Visual Green Indicator**: Once a root folder is selected and saved, the Select Root Folder button is highlighted in green (`#4CF50` / `#4CAF50`).
  * **Navigation Selection Preservation**: Hierarchical navigation preserves selection state — navigating into a folder selects the first option (index 0), while navigating back (out) restores selection to the previously selected item.

## 4. Video Image / Thumbnail Discovery (`.jpg`, `.jpeg`)
* **Accompanying Image Files**:
  * Automatically matched with video files based on matching base name (e.g. `movie.mp4` paired with `movie.jpg`) in the same folder or cataloged directory.
  * Resolved via Dropbox temporary secure links (`getTemporaryLink`) and assigned to `VideoItem.thumbnailUrl`.
  * Rendered across mobile and Android TV UI (`LibraryScreen`, `VideoDetailScreen`, `TvLibraryScreen`) using Coil (`AsyncImage`) as posters, grid cards, and banners.
