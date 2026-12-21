# 4DM TODO

Live checklist for the current milestone (v0.1.0-beta.1 minimal MVP).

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
- [ ] Add Gradle wrapper (`gradlew`) after local/CI validation
- [ ] Add screenshots to README

## App scaffold
- [x] `settings.gradle.kts`, root `build.gradle.kts`, `gradle.properties`
- [x] Version catalog `gradle/libs.versions.toml`
- [x] `app` module with Compose + Material 3 + Room + OkHttp + DataStore
- [x] Application class + manual DI
- [x] AndroidManifest with minimal permissions (INTERNET, FGS dataSync, POST_NOTIFICATIONS)
- [x] Adaptive launcher icon + notification icon
- [x] FileProvider for opening finished downloads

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

## Next (after CI green)
- [ ] Multi-part parallel download engine + part table
- [ ] Speed limiter
- [ ] Duplicate policy setting
- [ ] SHA-256 + MD5 checksums
- [ ] SAF folder picker
- [ ] Share-sheet / VIEW intent capture
- [ ] Wi-Fi only mode
- [ ] Unit tests (engine helpers, filename, formatters)
- [ ] Download details sheet
- [ ] Snackbar/undo for delete
- [ ] Screenshot & UI polish pass
