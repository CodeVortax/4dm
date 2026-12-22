# 4DM TODO

Live checklist for the current milestone (v0.1.0-beta.3 beta).

## Repo & docs
- [x] Create GitHub repo `4dm` with description
- [x] Move research/plan material into git-ignored `dev/`
- [x] Add `.gitignore`
- [x] README with app description
- [x] ROADMAP.md
- [x] TODO.md checklist
- [x] AGPL-3.0-only LICENSE with commercial/premium notice and © MR.English2008
- [x] GitHub Actions Android build workflow
- [x] Verify first CI build is green
- [x] Add tag-triggered beta release workflow (GitHub pre-release with APK)
- [x] Publish `v0.1.0-beta.1` beta release (pre-release, APK attached)
- [x] Download and verify the released beta APK (SHA-256 matches, valid package)
- [x] Publish `v0.1.0-beta.2` beta release (pre-release, APK attached): https://github.com/CodeVortax/4dm/releases/tag/v0.1.0-beta.2
- [x] Download and verify the `v0.1.0-beta.2` APK (17,740,120 bytes, SHA-256 `9b9e5080d2ca9493610760d3c0fd853684cb89f010b3ecd33c843f3343ca09c2`, valid `com.fourdm.app` version `0.1.0-beta.2`)
- [x] Publish `v0.1.0-beta.3` beta release (pre-release, APK attached): https://github.com/CodeVortax/4dm/releases/tag/v0.1.0-beta.3
- [x] Download and verify the `v0.1.0-beta.3` APK (17,920,644 bytes, SHA-256 `d442fb1986027fd8039a6db685c109af66a8a1f461355e095c308a4c2dad9162`, valid `com.fourdm.app` version `0.1.0-beta.3`)
- [ ] Add Gradle wrapper (`gradlew`) after local/CI validation
- [ ] Add screenshots to README

## App scaffold
- [x] `settings.gradle.kts`, root `build.gradle.kts`, `gradle.properties`
- [x] Version catalog `gradle/libs.versions.toml`
- [x] `app` module with Compose + Material 3 + Room + OkHttp + DataStore
- [x] Application class + manual DI
- [x] AndroidManifest with INTERNET, FGS dataSync, POST_NOTIFICATIONS, storage access permissions
- [x] Adaptive launcher icon + notification icon
- [x] Refreshed adaptive icon: gradient background, monogram/download-arrow foreground, Android 13+ monochrome layer
- [x] FileProvider for opening finished downloads (public Downloads + app-storage fallback)

## Minimal features
- [x] Add download sheet with URL validation + paste button
- [x] Filename derived from URL, sanitized, unique on collision
- [x] Resumable HTTP engine (Range, If-Range, ETag/Last-Modified, 416/200 handling)
- [x] Sequential download queue processed by engine
- [x] Room entity/dao/database + repository + Flow
- [x] Foreground service with progress notification + Pause action
- [x] Pause / resume / retry / delete (with confirm dialog)
- [x] Finished file open via system viewer
- [x] Download list with filter chips (All / Active / Finished / Failed)
- [x] Download cards with progress bar, speed, ETA, size, status
- [x] Empty state
- [x] Settings screen: theme mode (System/Light/Dark), storage info, version, license
- [x] Dynamic color (Android 12+) + fallback color scheme
- [x] Persist interrupted downloads as Paused on next app start
- [x] Request POST_NOTIFICATIONS on Android 13+

## v0.1.0-beta.2 milestone
- [x] Browser tab (default tab) with URL bar, back/forward, reload/stop, home, desktop site, open in external browser, clear browsing data
- [x] Browser download listener capturing cookies, user agent, referer, MIME type and content-disposition filename
- [x] Long-press link/image download dialog in browser
- [x] Browser stays composed offscreen to preserve state across tabs
- [x] Public Downloads folder as default destination with all-files access (Android 11+) / legacy write permission (Android 10-)
- [x] Storage access banner, Add sheet prompt, Settings status and Allow action
- [x] Private app-storage fallback when file access is not granted
- [x] ConflictPolicy (rename/overwrite) per download in Add sheet and global default in Settings
- [x] Room schema v2 with `cookie`, `userAgent`, `referer`, `mimeType`, `conflictPolicy` + migration 1→2
- [x] In-app update checker via GitHub Releases API with version comparison, release notes dialog and APK download
- [x] Settings updates section, storage access card, conflict policy card
- [x] Version bumped to `0.1.0-beta.2` (versionCode 2)
- [x] Update release notes and README/ROADMAP/TODO

## v0.1.0-beta.3 milestone
- [x] Remove the bottom navigation panel; browser-first home screen
- [x] Multi-tab browser with tab switcher, per-tab state and desktop mode
- [x] Configurable toolbar quick action (tabs / bookmark / menu / downloads)
- [x] Bookmarks stored locally and managed from the browser
- [x] Persistent browser history with open/delete/clear
- [x] Share-sheet and VIEW link intake into the browser
- [x] Save page as MHTML in app storage; saved-pages library with open/share/delete
- [x] Grabber for links, images and media with filters, search and batch download
- [x] Animated address bar, progress, error banner and screen transitions
- [x] WebView black-screen/focus hardening for floating-window and keyboard resizes
- [x] Multi-part segmented download engine with Range probe, 8 parts, retries and single-stream fallback
- [x] Room schema v3 with `download_parts` table + migration 2→3
- [x] Download search and details sheet
- [x] Refined adaptive icon: smaller “4”, centered arrow over the tray
- [x] Version bumped to `0.1.0-beta.3` (versionCode 3)

## Next
- [ ] Media sniffer + captured links sheet
- [ ] Speed limiter (global + per download)
- [ ] SHA-256 + MD5 checksums
- [ ] SAF folder picker
- [ ] Wi-Fi only mode
- [ ] Unit tests (engine helpers, filename, formatters, update version comparison)
- [ ] Snackbar/undo for delete
- [ ] Screenshot & UI polish pass
