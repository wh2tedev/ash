import test from 'node:test'
import assert from 'node:assert/strict'
import { EditorState } from '@codemirror/state'
import { snippetKeymapExtension } from '../src/extensions.js'

test('snippet key bindings are installed as a valid CodeMirror extension', () => {
  assert.doesNotThrow(() => EditorState.create({ extensions: [snippetKeymapExtension] }))
})
