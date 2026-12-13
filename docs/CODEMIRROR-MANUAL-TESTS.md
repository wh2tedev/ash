# CodeMirror manual test checklist

Run these checks on an Android device with the generated debug APK. Actions validates the build but cannot exercise Android IME or touch behavior.

- Open one Kotlin file with several thousand lines and type quickly near the top and bottom.
- Switch tabs repeatedly; check each tab's text, cursor, scroll position, undo and redo history.
- Enter a Compose snippet and verify all live templates and snippet-field navigation.
- Test keyboard predictions, accents, pair insertion, symbol-bar taps, selection handles and clipboard.
- Search and replace literal text and regular expressions, both case-sensitive and insensitive.
- Open and save LF, CRLF, mixed-ending, BOM, final-newline, and no-final-newline files.
- Edit while a save is in progress and confirm the tab remains dirty for the newer edit.
- Change a file externally and verify the overwrite/reload prompt; test auto-save when leaving.
- Switch engines with unsaved edits and verify the text and dirty marker survive.
- Test airplane mode, renderer-process termination, theme changes, and files close to 4 MB.
