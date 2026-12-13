# Changelog

Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Versioning: [SemVer](https://semver.org/).

## [Unreleased]

### Fixed
- Aligned `@codemirror/state` with the version required by `@codemirror/view` so the offline bundle loads a single CodeMirror state runtime.
- Wrapped the snippet key bindings with `keymap.of` so the initial editor state contains only valid CodeMirror extensions.
- Replaced the fixed light syntax palette with theme-aware, high-contrast colors for dark and light editor surfaces.
- Kept the WebView opaque during startup to avoid Android compositor issues with a touchable but transparent editor surface.

## [0.2.0] - 2026-12-13

### Added
- Added CodeMirror 6 as a selectable editor engine, with per-tab history, selection and scroll state.
- Added offline highlighting, live templates, bracket completion, regex search/replace, and a typed secure WebView bridge.
- Added exact npm dependency pins and CI steps to test and package the web editor for build and release.
- Added majority-based CRLF/LF normalization and restoration while preserving UTF-8 BOM and final newline.
- Documented the Kotlin grammar choice, WebView asset constraints, and CodeMirror sticky-scroll limitation.

### Changed
- Bumped the project version to 0.2.0.

## [0.1.0] - 2026-12-12

### Added
- Code editor on Sora Editor 0.24.7 with tabs, per-tab undo history and a symbol bar.
- TextMate highlighting for Kotlin, Java, XML, Python, JavaScript, HTML, Markdown and Lua.
- Kotlin and Jetpack Compose live templates.
- Project explorer with compacted folders and create, rename, delete and copy path actions.
- Go to file, find and replace, recent projects and settings.
- Material 3 Expressive theme, dark and light, with a two-pane layout on wide screens.
- GitHub Actions build and tagged releases.
