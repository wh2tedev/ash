# Changelog

Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Versioning: [SemVer](https://semver.org/).

## [Unreleased]

## [0.11.2] - 2026-12-18

### Fixed
- Packages could not be installed from a regular-user terminal. A root terminal can now be opened beside it.

## [0.11.1] - 2026-12-18

### Added
- Ash is licensed under Apache-2.0: `LICENSE`, `NOTICE` and SPDX headers in every Kotlin source file.

## [0.11.0] - 2026-12-18

### Changed
- The project is now called **Ash** (formerly Lumen). Package and application id are now `dev.ash.*`, so this installs as a new app.
- Official logo: new adaptive launcher icon (with themed monochrome layer) and brand assets in `docs/branding/`.

## [0.10.1] - 2026-12-17

### Changed
- Tabs, tree rows, keys and list items use the Material 3 Expressive motion scheme and press shape morphing.
- Destructive actions are tinted.

## [0.10.0] - 2026-12-17

### Added
- Recovery of unsaved edits after the app is killed.
- Optional regular user when installing Debian, and a Cancel button for the installation.

## [0.9.0] - 2026-12-17

### Added
- Resizable terminal panel with multiple sessions, Material 3 Expressive styling.

## [0.8.0] - 2026-12-17

### Added
- Terminal copy and paste, background service, and command palette entry that opens in the project folder.

## [0.7.1] - 2026-12-17

### Added
- Debian terminal with extra keys.
- Optional memory usage notification.

### Fixed
- PRoot failed to start without libandroid-shmem.

## [0.7.0] - 2026-12-17

### Added
- Experimental, optional Debian 13 environment (arm64) in Settings.

## [0.5.1] - 2026-12-14
### Fixed
- Release build failed during R8 shrinking.

## [0.5.0] - 2026-12-13

### Added
- Highlighting for over 40 languages, loaded on demand (grammars from tm-grammars).
- Smart tag closing for HTML, XML, JSX/TSX, PHP, Vue and Svelte.
- Optional: smart dedent, comment toggling, line moving and session restore.

## [0.4.0] - 2026-12-13

### Added
- Ash Dark and Ash Light syntax themes.
- Motion for screens, tabs, tree, find bar, keyboard accessory and folder navigation.
- Material Symbols Rounded icons.

### Changed
- Editor colors and spacing follow the app theme.
- Expressive completion list, text action bar, magnifier and permission screen.

### Fixed
- Folder picker showed "0" as the storage root title.
- Splash screen now follows the selected theme.
- Pinch zoom was reset when the interface refreshed.

## [0.3.0] - 2026-12-13

### Added
- Optional: delete empty pairs, delete by indent level, delete blank lines and minimap.
- Search everything palette for files and commands.
- Dynamic color.

### Changed
- Interface rebuilt on Material 3 Expressive: home, folder picker, explorer, tabs, toolbars and settings.
- New modules `core/settings`, `feature/home` and `feature/settings`.

## [0.2.0] - 2026-12-13

### Added
- Skip closing pairs: typing an auto inserted `) ] } " '` moves past it. Can be turned off in settings.

### Changed
- Sora Editor's core is now built from vendored, modified source in `third_party/sora-editor`.

## [0.1.0] - 2026-12-12

### Added
- Code editor on Sora Editor 0.24.7 with tabs, per-tab undo history and a symbol bar.
- TextMate highlighting for Kotlin, Java, XML, Python, JavaScript, HTML, Markdown and Lua.
- Kotlin and Jetpack Compose live templates.
- Project explorer with compacted folders and create, rename, delete and copy path actions.
- Go to file, find and replace, recent projects and settings.
- Material 3 Expressive theme, dark and light, with a two-pane layout on wide screens.
- GitHub Actions build and tagged releases.
