# Changelog

Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Versioning: [SemVer](https://semver.org/).

## [Unreleased]

## [0.6.0] - 2026-12-15

### Added
- Source control: Git tab with branch, staged and unstaged changes, diff viewer, stage, unstage, discard, commit and amend.
- Change markers in the editor gutter (can be turned off).
- Requires Android 14 or newer for Git; the rest of the app is unchanged on older versions.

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
- Lumen Dark and Lumen Light syntax themes.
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
