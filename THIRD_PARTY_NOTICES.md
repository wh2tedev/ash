# Third-party notices

Termux terminal-view and terminal-emulator (Apache-2.0). libandroid-shmem (BSD-3-Clause).
PRoot (GPL-2.0) and talloc (LGPL-3.0) are bundled from Termux packages: https://github.com/termux/termux-packages

Ash itself is Apache-2.0 (see `LICENSE`). Because Sora Editor is LGPL-2.1, its source, with our changes, is kept in `third_party/sora-editor` and built from this repository, so you can modify it and rebuild Ash.

PRoot (GPL-2.0) runs as a separate executable and is not linked into Ash.

| Component | License |
| --------- | ------- |
| [Sora Editor](https://github.com/Rosemoe/sora-editor) 0.24.7, (C) Rosemoe and contributors; core modified, see `third_party/sora-editor/README.md` | LGPL-2.1 (`docs/LGPL-2.1.txt`) |
| TextMate grammars and language configurations, copied from the Sora Editor sample app | Their upstream licenses; see files beside `textmate/lua` |
| [JetBrains Mono](https://github.com/JetBrains/JetBrainsMono), (C) The JetBrains Mono Project Authors | SIL OFL 1.1 (https://openfontlicense.org) |
| [Material Symbols](https://github.com/google/material-design-icons) via [Symbols](https://github.com/HLCaptain/symbols) 2.2.0 | Apache-2.0 |
| [tm-grammars](https://github.com/shikijs/textmate-grammars-themes) 1.32.17, downloaded at build time | Per grammar, see `textmate/vendor/NOTICE` in the APK |
| AndroidX, Jetpack Compose, Kotlin, kotlinx.coroutines | Apache-2.0 |

Before a public release, verify and record the upstream source and license of each grammar and theme.
