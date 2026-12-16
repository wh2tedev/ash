# Architecture

```
app                  composition root: navigation, workbench layout, preferences
feature/editor       Sora integration, tabs, documents, find bar, languages
feature/explorer     project tree UI and state
feature/home         start page and folder picker
feature/scm          Git panel and diff viewer
core/git             JGit wrapper (no UI)
feature/settings     settings screen
core/settings        preferences model and persistence
core/workspace       file system access and tree model (no UI)
core/designsystem    theme, icons, shared components
third_party/sora-editor  modified Sora Editor core (LGPL-2.1)
build-logic          Gradle convention plugins
```

Dependencies point downwards: `app -> feature -> core`. Feature modules never depend on each other;
`app` connects them through callbacks.

## Decisions

- **One `CodeEditor` view, one `Content` per tab.** Switching tabs swaps the text model, which keeps
  memory flat and preserves each undo stack.
- **State lives in ViewModels**, disk I/O runs on `Dispatchers.IO`.
- **`java.io.File` over SAF** for speed and for future compilers and tools. A SAF backend behind
  `core/workspace` would add access to document providers.
- **Sora's core is vendored** in `third_party/sora-editor` so it can be modified; TextMate support still
  comes from Maven Central. Keep local changes small and listed in that folder's README.

- **Git runs in-process with JGit 7**, which needs Java 17 APIs (Android 14+). On older versions the Git tab
  is hidden. JGit does not run hooks and has no LFS support.

## Adding a language

1. Add the grammar under `feature/editor/src/main/assets/textmate/<name>/`.
2. Register it in `textmate/languages.json`.
3. Add an entry to `CodeLanguage`.

## Roadmap

| Version | Goal |
| ------- | ---- |
| 0.2 | Tree-wide search, command palette, session restore, more grammars (JSON, TOML, Groovy) |
| 0.3 | Git status and diff, editorconfig |
| 0.4 | `editor-lsp` integration: completion and diagnostics |
| 0.5 | Terminal and build runner |

Kotlin language servers and Gradle builds are heavy for a phone; 0.4 and 0.5 need a feasibility spike first.
