# Lumen (working name)

A native Android code editor built to grow into an IDE. Kotlin and Jetpack Compose first, currently
powered by Sora Editor, with a CodeMirror 6 web editor prototype in `editor-web/`.

## Features

- Tabs with independent undo history, word wrap, regex find and replace.
- Project tree with compacted folders (`com/example/app`) and long-press actions.
- Go to file, recent projects, symbol bar above the keyboard.
- Highlighting for Kotlin, Java, XML, Python, JavaScript, HTML, Markdown and Lua.
- Kotlin and Compose live templates: `comp`, `prev`, `remember`, `column`, `row`, `box`, `lazy`, `effect`, `fun`.
- Safe saves: UTF-8 only, BOM and line endings preserved, external changes detected.

**Not included yet:** semantic completion, diagnostics, Gradle builds, terminal, Git and Compose preview.

## Install

Every push builds a debug APK: **Actions → latest run → lumen-debug-apk**. Signed builds are published
under **Releases** for `v*` tags. Requires Android 8.0 or newer.

## Storage access

Lumen asks for *All files access* because an IDE needs real file paths. It cannot see the private
storage of other apps, so projects kept in Termux's home (`~/...`) must be moved or cloned to shared storage.

## Build

```sh
cd editor-web && npm ci && npm test && npm run build && cd ..
./gradlew :app:assembleDebug   # JDK 17+ and Android SDK 37.1
```

The generated CodeMirror bundle is intentionally excluded from Git. Build it before Gradle; the
GitHub Actions build and release workflows do this automatically. Sticky scroll is unsupported by
CodeMirror and remains available only while comparing with Sora.

## Documentation

- [Architecture and roadmap](docs/ARCHITECTURE.md)
- [Design](docs/DESIGN.md)
- [Versioning and releases](docs/VERSIONING.md)
- [Contributing](CONTRIBUTING.md)
- [Third-party notices](THIRD_PARTY_NOTICES.md)
