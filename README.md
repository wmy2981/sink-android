# Sink for Android

![Android CI](https://github.com/wmy2981/sink-android/actions/workflows/android.yml/badge.svg)

A third-party native Android client for [Sink](https://github.com/miantiao-me/Sink), the Cloudflare Workers short-link service. Built with Kotlin and Jetpack Compose, it follows Material Design 3 and connects to any self-hosted Sink instance through the Sink REST API.

**English** | [简体中文](README.zh-CN.md)

## Features

- **Connect an instance** — enter the instance URL and `NUXT_SITE_TOKEN`; the app validates them with `/api/verify` before saving.
- **Link list** — custom/site favicons (with memory + disk caching), comment titles, and usage counters in the web dashboard style, total link count, configurable cursor pagination (20 / 30 / 50 per page), incremental multi-tag pagination, pull to refresh, and infinite scrolling; search by slug, URL, or note; sort by date or slug; filter by status (active, expired, all), custom domain, owner (admin), and multi-select tags (match all or match any); owner reassignment and optional R2 asset cleanup on delete.
- **Create, edit, delete** — target URL, custom domain, custom slug, note, expiration date, up to 10 tags, safer masked password protection with explicit clear, global-aware query forwarding and disable-OpenGraph switches, cloaking, reverse proxy, unsafe warnings, custom favicon (URL or R2 upload), social preview fields (title, description, image), app-store redirects, geo routing, and an unsaved-changes discard confirmation prompt.
- **Editing helpers** — random slugs that follow the instance's configured length, AI-suggested slugs, AI-generated social title and description, a UTM builder, and OpenGraph image upload.
- **Analytics & per-link stats** — global and per-link analytics with date presets, domain filter, searchable multi-slug filtering, full-screen custom date range picker, visit/visitor/referrer counters, trend area/line/bar chart, weekly hour heatmap, and full metric breakdowns (domain, country, region, city, referrer, slug, language, timezone, device, OS, browser).
- **Realtime traffic** — live-polling traffic view with configurable refresh interval (5s / 10s / 30s / 60s), selectable windows (5m to 24h / today), domain and searchable multi-slug filters, pause/resume toggle, bar trend chart, active locations, and recent visit stream.
- **Link health check** — batch target URL availability checker with configurable batch size and timeout, progress bar, dynamic status-code filter tabs, and quick edit/analytics/delete actions.
- **Data & migration** — export links (all/active/expired) as JSON, import links in batches (supporting both Sink export objects and minimal JSON arrays) with validation and failed-item export, export access stats as CSV, trigger manual R2 backup, and run/monitor KV-to-D1 migration.
- **Quick actions & in-app browser** — copy the short link, open links in an in-app browser (Custom Tabs, with an option for external browser), share with other apps, or show and save a color-customizable QR code PNG.
- **Appearance & settings** — Material 3 Expressive design (`MaterialExpressiveTheme` + expressive spring motion), immersive edge-to-edge system bars with borderless top bars, native Android haptic feedback across navigation/switches/pull-to-refresh/actions, Material You dynamic color enabled by default on Android 12+, 6 built-in Material 3 tonal palettes, system/light/dark theme switcher, configurable page size, realtime polling interval, favicon toggle & cache cleanup, per-app language shortcut (Android 13+), web dashboard link, and project info.
- **Tablet & wide-screen layout** — adaptive `NavigationRail`, responsive multi-column grids for Links, Analytics, Realtime, and Link Check, and centered readable containers for Connect, Link Editor, Migrate, and Settings.
- **Localized UI** — English and Simplified Chinese, following the system language.
- **Private & safe by default** — credentials stay in the app's private DataStore and are never uploaded anywhere else; Android 10+ offers to retain user data on uninstall (`hasFragileUserData`).

## Tech stack

- Kotlin 2.1 + Jetpack Compose (Material 3 Expressive `1.5.0-alpha18`, Compose BOM 2025.10)
- MVVM: `ViewModel` + `StateFlow` + a small hand-written `AppContainer`
- Retrofit + OkHttp + kotlinx.serialization
- DataStore Preferences (instance URL, token, theme)
- ZXing core (QR codes)

## Build

Requirements: JDK 17, Android SDK Platform 35, Build-Tools 35.0.0.

```bash
# Optional: create a signing config (release falls back to debug signing when absent)
cat > keystore.properties <<PROPS
storeFile=keystore/sink-release.jks
storePassword=******
keyAlias=sink
keyPassword=******
PROPS

./gradlew assembleRelease
# Output: app/build/outputs/apk/release/app-release.apk
```

Debug build: `./gradlew assembleDebug`.

Unit tests: `./gradlew testDebugUnitTest` (API client, URL normalization, tags, link validation, UTM parameters, payload mapping).

## Localization

The app ships with English (default) and Simplified Chinese. It follows the system language; on Android 13 and later you can also pick a language just for Sink in **Settings → Apps → Sink → App language**. Interface strings live in `app/src/main/res/values/strings.xml` and `app/src/main/res/values-zh-rCN/strings.xml`. To add a language, create `app/src/main/res/values-<qualifier>/strings.xml` and add the locale to `app/src/main/res/xml/locales_config.xml`.

## CI and APK artifacts

The GitHub Actions workflow in `.github/workflows/android.yml` runs on pushes to `main`, pull requests, and manual dispatches. It:

1. runs the unit tests;
2. builds debug and release APKs;
3. uploads both APKs as the `sink-android-<run_number>` artifact, available under **Artifacts** on the run page.

Release signing is injected through repository secrets: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD`. Without those secrets (for example on pull requests from forks) the release build falls back to debug signing.

## Releasing

`.github/workflows/release.yml` publishes a release automatically when a `v*` tag is pushed. The tag must match `versionName` in `app/build.gradle.kts` (for example tag `v1.2.0` with `versionName = "1.2.0"`), otherwise the workflow fails. It runs the unit tests, builds the release APK with the release signing secrets, and creates a GitHub Release titled `Sink for Android <version>` with auto-generated notes and the APK attached as `sink-android-<version>.apk`. These secrets are mandatory there, so a release is never published with a debug-signed APK.

## Sink API used

| Endpoint | Purpose |
| --- | --- |
| `GET /api/verify` | Validate the token and read the current identity |
| `GET /api/link/list` | List links with pagination (sort/status/tag/cursor) |
| `GET /api/link/count` | Count links matching status, tag, or keyword filters |
| `GET /api/link/search` | Keyword search |
| `GET /api/link/tags` | Tags and their counts |
| `GET /api/link/owners` | List link owners and counts (admin) |
| `POST /api/link/owner` | Reassign link owner (admin) |
| `GET /api/stats/counters` | Visits, visitors, and referrers (global, filtered, or per-link) |
| `GET /api/stats/views` | Time-bucketed visits and visitors trend |
| `GET /api/stats/heatmap` | Weekday-by-hour activity heatmap |
| `GET /api/stats/metrics` | Breakdown metrics (country, region, city, referrer, slug, device, OS, browser, etc.) |
| `GET /api/stats/export` | Export per-link access statistics as CSV |
| `GET /api/logs/events` | Recent visit event log stream |
| `GET /api/logs/locations` | Active geographic locations for realtime traffic |
| `POST /api/link/check` | Batch check target URL reachability and HTTP status |
| `GET /api/link/export` | Paginated JSON export of links |
| `POST /api/link/import` | Batch JSON import of links |
| `POST /api/backup` | Trigger manual backup to R2 |
| `GET /api/link/migration/status` | Read KV-to-D1 migration status |
| `POST /api/link/migration/run` | Run one page of KV-to-D1 migration |
| `GET /api/link/query` | Read one link before editing or viewing stats |
| `POST /api/link/create` | Create a link |
| `PUT /api/link/edit` | Edit a link (preserving advanced fields set on the web) |
| `POST /api/link/delete` | Delete a link |
| `GET /api/link/ai` | Suggest a slug with Workers AI |
| `GET /api/link/og-ai` | Suggest a social title and description with Workers AI |
| `POST /api/upload/image` | Upload a social preview image (requires R2) |

Authentication uses the `Authorization: Bearer <NUXT_SITE_TOKEN>` header.

## Known limitations

- Site-token authentication only; interactive Cloudflare Access browser login is not supported.
- The 3D WebGL globe on the web Realtime page and the GeoJSON world choropleth map on the web Analytics page are omitted on mobile; active location chips and full country/region/city breakdowns are provided instead.
- Image upload requires R2, AI suggestions require Workers AI, and reverse proxy mode must be enabled on the instance; the app shows a clear error when a feature is unavailable.
- The random-slug button follows the instance's `NUXT_PUBLIC_SLUG_DEFAULT_LENGTH`. If the dashboard page cannot be read (for example behind Cloudflare Access), it falls back to 6 characters.
- Link icons are loaded from `favicon.domain.pizza`, matching Sink v0.3.4's web dashboard (or from each link's custom `favicon` when set).
- Card usage counters need the instance's analytics engine; when it is not available the counters are hidden.
- The device must be able to reach the instance directly. For LAN-only instances, keep the phone on the same network.

## Project structure

```
app/src/main/java/cool/sink/mobile
├── data/          # Models, Retrofit API, DataStore, repository
├── ui/            # Compose theme, charts & components, screens, view models
├── util/          # Formatting, analytics time, import/export, URL validation, QR codes
├── MainActivity.kt
└── SinkApplication.kt
```
