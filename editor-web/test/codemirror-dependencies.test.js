import test from 'node:test'
import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'

const packageJson = JSON.parse(await readFile(new URL('../package.json', import.meta.url), 'utf8'))
const lock = JSON.parse(await readFile(new URL('../package-lock.json', import.meta.url), 'utf8'))

test('CodeMirror state has one shared runtime and satisfies the view peer range', () => {
  const statePaths = Object.keys(lock.packages).filter(path => path.endsWith('/@codemirror/state'))
  assert.deepEqual(statePaths, ['node_modules/@codemirror/state'])
  assert.equal(lock.packages[''].dependencies['@codemirror/state'], packageJson.dependencies['@codemirror/state'])
  assert.equal(lock.packages['node_modules/@codemirror/state'].version, '6.7.6')
  assert.equal(lock.packages['node_modules/@codemirror/view'].dependencies['@codemirror/state'], '^6.7.0')
})
