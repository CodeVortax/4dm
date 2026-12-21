# 4DM

**A fast, private, open-source download manager for Android — built with Kotlin, Jetpack Compose and Material 3.**

[![Android CI](https://github.com/CodeVortax/4dm/actions/workflows/android.yml/badge.svg)](https://github.com/CodeVortax/4dm/actions/workflows/android.yml)

4DM is an independent Android download manager focused on the essentials: reliable resumable downloads, a built-in browser for capturing links, a calm Material 3 interface, and zero ads, trackers or accounts. We are building it step by step from a minimal, well-tested core.

## Download the beta

Installable beta APKs are published under [Releases](https://github.com/CodeVortax/4dm/releases). The current beta is **v0.1.0-beta.2**.

## Current status (v0.1.0-beta.2 — early beta)

- [x] Built-in browser tab with back/forward, home, reload/stop, desktop site, external browser, clear data and download capture
- [x] Long-press links and images in the browser to download them
- [x] Browser downloads carry cookies, user agent and referrer for protected links
- [x] Saves to the public **Downloads** folder by default when file access is allowed, with private app storage as a safe fallback
- [x] Rename or overwrite existing files — choose per manual download or set the browser default in Settings
- [x] In-app update checker using GitHub Releases, with APK download shortcut
- [x] Material 3 Compose UI with dynamic color (Material You), light/dark/system themes, Browser/Downloads/Settings tabs
- [x] Add download from a direct HTTP/HTTPS link (bottom sheet with paste support)
- [x] Resumable single-stream HTTP downloads with Range + ETag validation
- [x] Pause, resume, retry and delete with confirmation
- [x] Live progress, speed, ETA and size on each download card
- [x] Foreground service + progress notification (with Pause action)
- [x] Room persistence across app restarts (v2 with browser request metadata and conflict policy)
- [x] Open finished files with the system viewer
- [x] Settings: theme mode, storage info/access, file conflict policy, updates, version and license
- [x] Refreshed adaptive launcher icon with gradient depth, monogram + download arrow, and Android 13+ themed icon support

## Planned

See [ROADMAP.md](ROADMAP.md) for the full phased plan and [TODO.md](TODO.md) for the live checklist.

Highlights coming next: multi-part parallel downloads, scheduler + automation, HLS/M3U8 and DASH, batch downloads, media sniffer, Grabber, torrent support, overlay widget and more.

## Build

Requirements: JDK 17, Android SDK 35, Gradle 8.9+.

```bash
gradle :app:assembleDebug
```

Or simply push to `main` — GitHub Actions builds the debug APK and uploads it as the `fourdm-debug-apk` artifact.

## Project layout

```
app/                    Android app (Compose UI, Room, download engine, browser, storage, updates)
.github/workflows/      CI build and tag-triggered beta releases
docs are kept in README / ROADMAP / TODO
dev/                    local research & notes (git-ignored, not shipped)
```

## License

4DM is released under the **GNU Affero General Public License v3.0 only** (`AGPL-3.0-only`).
Copyright © 2026 **MR.English2008**.

As the copyright holder, MR.English2008 reserves the right to offer future premium features or commercial builds under separate terms. See [LICENSE](LICENSE) for the full text and commercial/premium notice.
