import { snippetKeymap } from '@codemirror/autocomplete'
import { keymap } from '@codemirror/view'
import { HighlightStyle, syntaxHighlighting } from '@codemirror/language'
import { tags } from '@lezer/highlight'

// snippetKeymap is a list of key bindings, not an EditorState extension by itself.
export const snippetKeymapExtension = keymap.of(snippetKeymap)

// Use theme variables so syntax remains legible on both light and dark surfaces.
const editorHighlightStyle = HighlightStyle.define([
  { tag: tags.keyword, color: 'var(--editor-token-keyword)' },
  { tag: tags.comment, color: 'var(--editor-token-comment)', fontStyle: 'italic' },
  { tag: tags.string, color: 'var(--editor-token-string)' },
  { tag: tags.number, color: 'var(--editor-token-number)' },
  { tag: [tags.bool, tags.null, tags.atom], color: 'var(--editor-token-literal)' },
  { tag: [tags.typeName, tags.className, tags.namespace], color: 'var(--editor-token-type)' },
  { tag: tags.function(tags.variableName), color: 'var(--editor-token-function)' },
  { tag: [tags.operator, tags.punctuation], color: 'var(--editor-fg)' },
])

export const editorSyntaxHighlighting = syntaxHighlighting(editorHighlightStyle)
