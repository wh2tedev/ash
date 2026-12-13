import test from 'node:test'
import assert from 'node:assert/strict'
import { EditorState } from '@codemirror/state'
import { editorSyntaxHighlighting, snippetKeymapExtension } from '../src/extensions.js'

test('editor key bindings and syntax colors are valid CodeMirror extensions', () => {
  assert.doesNotThrow(() => EditorState.create({ extensions: [snippetKeymapExtension, editorSyntaxHighlighting] }))
})
