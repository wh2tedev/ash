import { snippetKeymap } from '@codemirror/autocomplete'
import { keymap } from '@codemirror/view'

// snippetKeymap is a list of key bindings, not an EditorState extension by itself.
export const snippetKeymapExtension = keymap.of(snippetKeymap)
