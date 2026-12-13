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

- The `editor-web/` TypeScript application uses CodeMirror and esbuild without a UI framework or CDN.
  `CodeMirrorEngine` loads it from `WebViewAssetLoader`; the web state map retains an `EditorState`
  and scroll position per document id, while native Workbench chrome uses the shared `EditorEngine`
  contract for CodeMirror and Sora.
- Kotlin uses [`@fazelstudio/codemirror-lang-kotlin`](https://www.npmjs.com/package/@fazelstudio/codemirror-lang-kotlin)
  0.3.0, a community Lezer parser under MIT. It was published recently, so it has less field history
  than CodeMirror's official `@codemirror/legacy-modes` Kotlin StreamParser. The Lezer grammar covers
  Kotlin constructs such as annotations, string templates, and KDoc, which fits Compose source; the
  legacy mode is the lower-risk fallback if parser gaps appear. Both provide syntax highlighting only,
  and this integration has not been benchmarked on device. The choice is based on Kotlin grammar
  coverage and Lezer's incremental parser architecture, not a measured speed claim.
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

## CodeMirror host

The local WebView is restricted to the asset origin, disables network/file/content access, and uses a
versioned JSON bridge over a `WebMessagePort`. Text snapshots are mirrored to the open document after
a short debounce and requested from the active engine when saving. CodeMirror has no sticky-scroll
feature, so Settings explains the limitation and Sora remains available for comparison.

## Roadmap

| Version | Goal |
| ------- | ---- |
| 0.2 | Tree-wide search, command palette, session restore, more grammars (JSON, TOML, Groovy) |
| 0.3 | Git status and diff, editorconfig |
| 0.4 | `editor-lsp` integration: completion and diagnostics |
| 0.5 | Terminal and build runner |

Kotlin language servers and Gradle builds are heavy for a phone; 0.4 and 0.5 need a feasibility spike first.
