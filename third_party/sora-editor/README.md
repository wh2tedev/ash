# Sora Editor (modified)

The `editor` module of [Sora Editor 0.24.7](https://github.com/Rosemoe/sora-editor), LGPL-2.1, with local changes.
Keep this list up to date and mark changed code with a `Lumen:` comment so upstream updates can be merged.

| Change | Files |
| ------ | ----- |
| Expressive completion list, text action bar and magnifier | `widget/component/*`, `res/layout`, `res/drawable` |
| `TypingAssistant` input hook | `TypingAssistant.java`, `CodeEditor.java` |
| Version control gutter marks | `CodeEditor.java`, `EditorRenderer.java` |
| Delete empty pairs (`DirectAccessProps.deleteEmptyPairs`) | `CodeEditor.java`, `DirectAccessProps.java` |
| `deleteMultiSpaces = -1` aligns to tab stops | `CodeEditor.java` |
| Skip closing pairs (`DirectAccessProps.skipClosingPairs`) | `ClosingPairTracker.java`, `CodeEditor.java`, `EditorInputConnection.java`, `DirectAccessProps.java` |
