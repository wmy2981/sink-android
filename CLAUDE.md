# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

`AGENTS.md` is a relative symlink to this file; edit `CLAUDE.md` only.

## Workflow

- Commit directly to `main`; do not create branches or pull requests unless asked.
- Do not run Gradle builds or tests locally. Push to `main` and let the `Android CI` workflow run `testDebugUnitTest` and `assembleDebug assembleRelease`; watch it with `gh run watch <run-id> --exit-status` and download APKs with `gh run download <run-id> -D <dir>`.
- Never change `versionCode`/`versionName` or create a version tag without an explicit user request.
- Commit subjects use Conventional Commits in lowercase English, matching history: `feat:`, `fix:`, `ci:`, `test:`, `docs:`, `chore:`, `refactor:`.

## UI, Material 3 & Haptics

- The app uses **Material 3 Expressive** (`MaterialExpressiveTheme` + `MotionScheme.expressive()`) via `androidx.compose.material3:material3:1.5.0-alpha18` while keeping `minSdk = 26`, `targetSdk = 35`, and `compileSdk = 35`. Do not upgrade dependencies to artifacts requiring `compileSdk >= 36` unless asked.
- Prefer native Material 3 icons (`Icons.Rounded.*` / `Icons.Outlined.*`) and shared MD3 wrappers in `ui/components/Common.kt`:
  - `sinkTopAppBarColors()` for seamless borderless top app bars that blend into the transparent edge-to-edge status bar.
  - `SinkSwitch` for high-contrast switches with crisp checkmark/close thumb icons in both light and dark themes.
  - `SinkPullToRefreshBox` for pull-to-refresh (`PullToRefreshDefaults.IndicatorBox` + `CircularWavyProgressIndicator` + native threshold/release haptics).
  - `SinkLoadingIndicator` (`CircularWavyProgressIndicator`) and `LinearWavyProgressIndicator` for loading and progress states (avoid spiky polygon `LoadingIndicator` / `MaterialShapes` blobs).
- Use `rememberAppHaptics()` (`ui/Haptics.kt`) for native Android `HapticFeedbackConstants` (`tap`, `tick`, `toggle`, `thresholdActivate`, `thresholdDeactivate`, `confirm`, `reject`).
- Always animate `ModalBottomSheet` dismissal via `sheetState.hide()` inside a coroutine before clearing sheet state on confirm/action buttons.
- Top-level navigation uses a two-level `NavHost` (`SinkApp` root `NavHost` + `MainShell` inner `NavHost`) with adaptive `NavigationBar` / `NavigationRail` via `LocalAppWidthClass`. Keep Settings in the top app bar on both mobile and tablet layouts.
- Keep `android:hasFragileUserData="true"` in `AndroidManifest.xml` so Android 10+ offers to retain user data on uninstall.

## Localization

- Every user-visible string belongs in `app/src/main/res/values/strings.xml` (English, default) and `app/src/main/res/values-zh-rCN/strings.xml` (Simplified Chinese); keep both files in sync.
- ViewModel and repository messages use `UiText` resource IDs (`util/UiText.kt`), not preformatted strings.
- Update `README.md` and `README.zh-CN.md` together when behavior or setup changes.

## Gotchas

- Sink stores target URLs percent-encoded, so server-side `/api/link/search` cannot match Chinese text. `SinkRepository.searchLinks` deliberately scans active links locally for non-ASCII queries; do not replace it with a direct server search.
- The Sink edit endpoint replaces the whole link. `EditLinkPayload.from` carries over advanced web-only fields; preserve that behavior when touching the editor.
