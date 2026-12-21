# 4DM

**A fast, private, open-source download manager for Android — built with Kotlin, Jetpack Compose and Material 3.**

[![Android CI](https://github.com/CodeVortax/4dm/actions/workflows/android.yml/badge.svg)](https://github.com/CodeVortax/4dm/actions/workflows/android.yml)

4DM is an independent Android download manager focused on the essentials: reliable resumable downloads, a calm Material 3 interface, and zero ads, trackers or accounts. We are building it step by step from a minimal, well-tested core.

## Download the beta

Installable beta APKs are published under [Releases](https://github.com/CodeVortax/4dm/releases). The current beta is **v0.1.0-beta.1**.

## Current status (v0.1.0-beta.1 — early MVP)

- [x] Material 3 Compose UI with dynamic color (Material You), light/dark/system themes
- [x] Add download from a direct HTTP/HTTPS link (bottom sheet with paste support)
- [x] Resumable single-stream HTTP downloads with Range + ETag validation
- [x] Pause, resume, retry and delete with confirmation
- [x] Live progress, speed, ETA and size on each download card
- [x] Foreground service + progress notification (with Pause action)
- [x] Room persistence across app restarts
- [x] Saved in app storage, open finished files with the system viewer
- [x] Settings: theme mode, storage info, version and license

## Planned

See [ROADMAP.md](ROADMAP.md) for the full phased plan and [TODO.md](TODO.md) for the live checklist.

Highlights coming next: multi-part parallel downloads, scheduler + automation, HLS/M3U8 and DASH, batch downloads, media capture browser, Grabber, torrent support, overlay widget and more.

## Build

Requirements: JDK 17, Android SDK 35, Gradle 8.9+.

```bash
gradle :app:assembleDebug
```

Or simply push to `main` — GitHub Actions builds the debug APK and uploads it as the `fourdm-debug-apk` artifact.

## Project layout

```
app/                    Android app (Compose UI, Room, download engine)
.github/workflows/      CI build
docs are kept in README / ROADMAP / TODO
dev/                    local research & notes (git-ignored, not shipped)
```

## License

4DM is released under the **GNU Affero General Public License v3.0 only** (`AGPL-3.0-only`).
Copyright © 2026 **MR.English2008**.

As the copyright holder, MR.English2008 reserves the right to offer future premium features or commercial builds under separate terms. See [LICENSE](LICENSE) for the full text and commercial/premium notice.
