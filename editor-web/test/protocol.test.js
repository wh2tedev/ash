import test from 'node:test'
import assert from 'node:assert/strict'
import { isEnvelope, normalizeEditorText } from '../src/protocol.js'

test('accepts only versioned messages with string document ids and types', () => {
  assert.equal(isEnvelope({ version: 1, id: 'tab-1', type: 'open' }), true)
  assert.equal(isEnvelope({ version: 2, id: 'tab-1', type: 'open' }), false)
  assert.equal(isEnvelope({ version: 1, id: 7, type: 'open' }), false)
})

test('normalizes CRLF and bare CR to LF while retaining a final newline', () => {
  assert.equal(normalizeEditorText('a\r\nb\rc\n'), 'a\nb\nc\n')
})
