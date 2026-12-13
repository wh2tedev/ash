# Architecture

```
app                  composition root: navigation, workbench layout, preferences
feature/editor       shared tabs and chrome, Sora integration, CodeMirror web assets
feature/explorer     project tree UI and state
core/workspace       file system access and tree model (no UI)
core/designsystem    theme, icons, shared components
build-logic          Gradle convention plugins
```

Dependencies point downwards: `app -> feature -> core`. Feature modules never depend on each other;
`app` connects them through callbacks.

## Decisions

- The `editor-web/` TypeScript prototype uses CodeMirror and esbuild without a UI framework or CDN.
  Its web state map retains `EditorState` objects by document id. The Android host and app engine
  selection still need to be connected before this prototype is usable in the workbench.
- Kotlin is highlighted with `@fazelstudio/codemirror-lang-kotlin` 0.3.0. Its grammar has better
  Kotlin and Compose syntax coverage than the legacy C-family stream mode, though it is new and
  does not provide semantic analysis. Its MIT license is recorded in the third-party notices.
- Mixed line-ending files are normalized to LF in memory and written using the majority convention;
  ties use LF. BOM and final-newline presence are retained as ordinary text boundaries.
- **State lives in ViewModels**, disk I/O runs on `Dispatchers.IO`.
- **`java.io.File` over SAF** for speed and for future compilers and tools. A SAF backend behind
  `core/workspace` would add access to document providers.
- **Sora is consumed from Maven Central.** To patch it, include its source as a Gradle composite build
  (`includeBuild`) and keep the changes in a fork so upstream updates remain mergeable.

## Adding a language

1. Add the grammar under `feature/editor/src/main/assets/textmate/<name>/`.
2. Register it in `textmate/languages.json`.
3. Add an entry to `CodeLanguage`.

For CodeMirror, update `editor-web/src/main.ts` and pin any new npm dependency exactly. Commit the
lockfile, but never commit the generated `index.js` bundle.

## CodeMirror integration status

The TypeScript editor prototype is not connected to `Workbench` yet. The Android engine abstraction,
origin-restricted WebView host, engine preference, shared editor chrome, and live save bridge are
follow-up work; until those pieces land, the running Android app continues to use Sora.

## Roadmap

| Version | Goal |
| ------- | ---- |
| 0.2 | Tree-wide search, command palette, session restore, more grammars (JSON, TOML, Groovy) |
| 0.3 | Git status and diff, editorconfig |
| 0.4 | `editor-lsp` integration: completion and diagnostics |
| 0.5 | Terminal and build runner |

Kotlin language servers and Gradle builds are heavy for a phone; 0.4 and 0.5 need a feasibility spike first.
