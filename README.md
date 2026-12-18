<p align="center"><img src="docs/branding/ash-logo.png" width="128" alt="Ash logo"></p>

# Ash

A native Android code editor built to grow into an IDE. Kotlin and Jetpack Compose first, powered by
[Sora Editor](https://github.com/Rosemoe/sora-editor).

## Features

- Tabs with independent undo history, sticky scroll, word wrap, regex find and replace.
- Project tree with compacted folders (`com/example/app`) and long-press actions.
- Go to file, recent projects, symbol bar above the keyboard.
- Highlighting for Kotlin, Java, XML, Python, JavaScript, HTML, Markdown and Lua.
- Kotlin and Compose live templates: `comp`, `prev`, `remember`, `column`, `row`, `box`, `lazy`, `effect`, `fun`.
- Safe saves: UTF-8 only, BOM and line endings preserved, external changes detected.

**Not included yet:** semantic completion, diagnostics, Gradle builds, terminal, Git and Compose preview.

## Install

Every push builds a debug APK: **Actions → latest run → ash-debug-apk**. Signed builds are published
under **Releases** for `v*` tags. Requires Android 8.0 or newer.

## Storage access

Ash asks for *All files access* because an IDE needs real file paths. It cannot see the private
storage of other apps, so projects kept in Termux's home (`~/...`) must be moved or cloned to shared storage.

## Build

```sh
bash scripts/fetch-grammars.sh   # downloads the extra grammars
./gradlew :app:assembleDebug   # JDK 17+ and Android SDK 37.1
```

## Documentation

- [Architecture and roadmap](docs/ARCHITECTURE.md)
- [Design](docs/DESIGN.md)
- [Versioning and releases](docs/VERSIONING.md)
- [Contributing](CONTRIBUTING.md)
- [Third-party notices](THIRD_PARTY_NOTICES.md)

## License

Ash is licensed under the [Apache License 2.0](LICENSE), copyright 2026 wh2tedev.
The modified Sora Editor in `third_party/sora-editor` remains under LGPL-2.1, and other
components keep their own licenses; see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
