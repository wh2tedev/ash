import test from 'node:test'
import assert from 'node:assert/strict'
import { EditorState } from '@codemirror/state'
import { SearchQuery } from '@codemirror/search'

function matches(query, source) {
  const state = EditorState.create({ doc: source })
  return [...query.getCursor(state)].map(({ from, to }) => [from, to])
}

test('search respects case sensitivity', () => {
  assert.deepEqual(matches(new SearchQuery({ search: 'foo' }), 'Foo foo'), [[0, 3], [4, 7]])
  assert.deepEqual(matches(new SearchQuery({ search: 'foo', caseSensitive: true }), 'Foo foo'), [[4, 7]])
})

test('regular expression search finds matches and reports invalid patterns', () => {
  assert.deepEqual(matches(new SearchQuery({ search: 'item\\d+', regexp: true }), 'item1 item22'), [[0, 5], [6, 12]])
  assert.equal(new SearchQuery({ search: '(', regexp: true }).valid, false)
})
