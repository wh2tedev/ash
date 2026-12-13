import { EditorState, Compartment } from '@codemirror/state'
import { EditorView, keymap, lineNumbers, highlightActiveLineGutter, drawSelection, rectangularSelection, crosshairCursor } from '@codemirror/view'
import { defaultHighlightStyle, syntaxHighlighting, indentOnInput, bracketMatching } from '@codemirror/language'
import { history, historyKeymap, indentWithTab, undo, redo, undoDepth, redoDepth } from '@codemirror/commands'
import { search, searchKeymap, openSearchPanel, closeSearchPanel } from '@codemirror/search'
import { javascript } from '@codemirror/lang-javascript'
import { java } from '@codemirror/lang-java'
import { xml } from '@codemirror/lang-xml'
import { python } from '@codemirror/lang-python'
import { html } from '@codemirror/lang-html'
import { markdown } from '@codemirror/lang-markdown'
import { StreamLanguage } from '@codemirror/language'
import { kotlin } from '@fazelstudio/codemirror-lang-kotlin'
import { lua } from '@codemirror/legacy-modes/mode/lua'
import { isEnvelope, normalizeEditorText } from './protocol.js'

type Envelope = { version: 1; id: string; type: string; payload?: Record<string, unknown> }
declare global { interface Window { LumenBridge?: { postMessage(message: string): void } } }
const states = new Map<string, EditorState>()
const id = new Compartment(), settings = new Compartment(), theme = new Compartment(), language = new Compartment()
let view: EditorView | null = null
let currentId = ''
let revision = 0

const send = (type: string, payload: Record<string, unknown> = {}) => {
  window.LumenBridge?.postMessage(JSON.stringify({ version: 1, id: currentId, type, payload }))
}
const languageExtension = (name: string) => {
  switch (name.toLowerCase()) {
    case 'kt': case 'kts': case 'kotlin': return kotlin()
    case 'java': return java()
    case 'xml': return xml()
    case 'py': case 'python': return python()
    case 'js': case 'jsx': case 'ts': case 'tsx': case 'javascript': return javascript({ jsx: true, typescript: name.startsWith('ts') })
    case 'html': case 'htm': return html()
    case 'md': case 'markdown': return markdown()
    case 'lua': return StreamLanguage.define(lua)
    default: return []
  }
}
const baseExtensions = [
  id.of([]), settings.of([]), theme.of([]), language.of([]), history(), search(), drawSelection(), rectangularSelection(), crosshairCursor(),
  indentOnInput(), bracketMatching(), syntaxHighlighting(defaultHighlightStyle, { fallback: true }),
  keymap.of([...historyKeymap, ...searchKeymap, indentWithTab]),
  EditorView.updateListener.of(update => {
    if (update.docChanged) { revision++; states.set(currentId, update.state); send('changed', { text: update.state.doc.toString(), revision }) }
    if (update.selectionSet || update.docChanged) send('selection', { line: update.state.doc.lineAt(update.state.selection.main.head).number - 1, column: update.state.selection.main.head - update.state.doc.lineAt(update.state.selection.main.head).from, canUndo: undoDepth(update.state) > 0, canRedo: redoDepth(update.state) > 0, revision })
  }),
  EditorView.theme({ '&': { height: '100%' }, '.cm-content': { caretColor: 'var(--editor-caret)' }, '&.cm-focused .cm-cursor': { borderLeftColor: 'var(--editor-caret)' } }),
]

function configure(payload: Record<string, unknown>) {
  const extensions: unknown[] = []
  if (payload.lineNumbers) extensions.push(lineNumbers(), highlightActiveLineGutter())
  extensions.push(EditorView.editorAttributes.of({ autocorrect: 'off', autocapitalize: 'off', spellcheck: 'false', inputmode: 'text' }))
  extensions.push(EditorView.lineWrapping ? (payload.wordWrap ? EditorView.lineWrapping : []) : [])
  const size = Number(payload.fontSize ?? 14), tab = Number(payload.tabWidth ?? 4)
  extensions.push(EditorState.tabSize.of(Math.max(1, Math.min(tab, 16))))
  extensions.push(EditorView.theme({ '.cm-content, .cm-gutter': { fontSize: `${size}px` } }))
  view?.dispatch({ effects: [settings.reconfigure(extensions)] })
}
function receive(raw: string) {
  let message: Envelope
  try { message = JSON.parse(raw) } catch { return }
  if (!isEnvelope(message)) return
  const p = message.payload ?? {}
  switch (message.type) {
    case 'open': {
      const docId = message.id
      currentId = docId
      const state = states.get(docId) ?? EditorState.create({ doc: normalizeEditorText(String(p.text ?? '')), extensions: baseExtensions })
      states.set(docId, state)
      if (!view) view = new EditorView({ state, parent: document.querySelector('#editor')! })
      else view.setState(state)
      view.dispatch({ effects: [language.reconfigure(languageExtension(String(p.language ?? '')))] })
      configure(p)
      send('ready')
      break
    }
    case 'close': states.delete(message.id); if (currentId === message.id) { currentId = ''; view?.setState(EditorState.create({ extensions: baseExtensions })) }; break
    case 'settings': configure(p); break
    case 'theme': {
      const root = document.documentElement
      root.style.setProperty('--editor-bg', String(p.background ?? '#ffffff'))
      root.style.setProperty('--editor-fg', String(p.foreground ?? '#1b1b1f'))
      root.style.setProperty('--editor-caret', String(p.caret ?? p.foreground ?? '#1b1b1f'))
      root.style.colorScheme = String(p.dark ? 'dark' : 'light')
      break
    }
    case 'text': if (view) { view.dispatch({ changes: { from: 0, to: view.state.doc.length, insert: normalizeEditorText(String(p.text ?? '')) } }); view.focus() }; break
    case 'undo': if (view) undo(view); break
    case 'redo': if (view) redo(view); break
    case 'focus': view?.focus(); break
    case 'getText': send('text', { request: p.request, text: view?.state.doc.toString() ?? '' }); break
    case 'find': if (view) { openSearchPanel(view); view.focus() }; break
    case 'closeFind': if (view) closeSearchPanel(view); break
    case 'replace': if (view) { const { from, to } = view.state.selection.main; view.dispatch({ changes: { from, to, insert: String(p.text ?? '') } }) }; break
  }
}
Object.assign(window, { LumenEditor: { receive } })
