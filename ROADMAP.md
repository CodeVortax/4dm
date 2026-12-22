# 4DM Roadmap

We build in small, shippable phases. Each phase should end with a working APK built by CI.

## Phase 0 — Foundation (done)
- [x] Public repo, README, ROADMAP, TODO, AGPL-3.0-only license + commercial notice
- [x] Kotlin + Jetpack Compose + Material 3 project scaffold
- [x] GitHub Actions CI producing a debug APK
- [x] Clean modular package structure (`data`, `download`, `ui`, `storage`)

## Phase 1 — Downloader MVP + browser (in progress)
- [x] Add download from URL (validation, paste from clipboard, filename from URL)
- [x] Resumable HTTP download engine with Range / ETag / Last-Modified checks
- [x] Progress persistence in Room across restarts (schema v2 + migration)
- [x] Foreground service + progress notification with Pause action
- [x] Pause / resume / retry / delete
- [x] Progress, speed, ETA, size and percentage
- [x] Material 3 UI (dynamic color, light/dark/system, filter chips, bottom sheet)
- [x] Settings: theme, storage info/access, file conflict policy, version, license
- [x] Open finished file via FileProvider
- [x] Built-in WebView browser (URL bar, back/forward, reload/stop, home, desktop site, external browser, clear data, download capture, long-press links/images)
- [x] Browser request context (cookies, user agent, referer, MIME type, content-disposition filename)
- [x] Save to public `Downloads` by default (file access flow; app-storage fallback)
- [x] Conflict handling: rename or overwrite, per download and global browser default
- [x] In-app GitHub update checker with release notes and APK download
- [x] Refined adaptive icon with monochrome themed icon layer
- [x] Multi-tab browser + tab switcher + bookmarks
- [x] Browser-first layout with configurable toolbar shortcut
- [x] Save page as MHTML in the app + saved pages library
- [x] Browser Grabber for links/images/media with filters and batch download
- [x] Multi-part parallel downloads (up to 8 parts, Range probe, persisted part table, resume)
- [ ] Persistent browser history
- [ ] Browser media sniffer + captured links sheet
- [ ] Speed limiter (global + per download)
- [ ] Skip / ask conflict option in addition to rename/overwrite
- [ ] MD5 + SHA-256 checksum verification
- [ ] Wi-Fi only + metered-network awareness
- [ ] Share-sheet intent intake (`ACTION_SEND` / `VIEW` http/https)
- [ ] SAF folder picker for destination
- [x] Download search + details sheet (link, path, headers, policy, timestamps)
- [ ] Download speed graph and error log in details
- [ ] Unit tests for filename/progress/engine helpers and update version comparison

## Phase 2 — Power features
- [ ] Scheduler (start/stop time, repeat rules, weekdays, Wi-Fi on/off)
- [ ] Automation (move file after finish, remove link after finish, delete links after N days)
- [ ] HLS / M3U8 downloader with AES-128 + Media3 remux (TS → MP4)
- [ ] MPEG-DASH downloader
- [ ] Batch downloader with `*` wildcard
- [ ] Export / import backup (JSON) + import links from text
- [x] Grabber (current-page link/media extraction with filters + batch download)
- [ ] Recursive Grabber with export
- [ ] Floating overlay progress window + Quick Settings tile
- [ ] Browser adblock via hosts/filter lists (runtime fetch + attribution)
- [ ] App widget / launcher shortcuts
- [ ] File name templates and storage insights

## Phase 3 — Advanced
- [ ] Torrent module (magnet + `.torrent`, DHT/PeX/µTP, trackers, file selection, seeding)
- [ ] Cloud folder helpers (Google Drive / Mega)
- [ ] Social/page resolvers (only where legally and platform-safe)
- [ ] Proxy / Orbot / custom DoT DNS
- [ ] Per-domain part limits and per-website concurrent download limits
- [ ] Optional FFmpeg module for conversions (audio extract, etc.)
- [ ] Password manager, reader mode / saved pages (if browser scope grows)

## Non-goals / explicitly skipped
- No ads, VPN promos, analytics or trackers
- No broad device permissions unless a feature strictly needs them
- All code, vector icons, visual assets and branding are original to 4DM
- No bundled EasyList/filter lists without license attribution (fetch from official sources)
