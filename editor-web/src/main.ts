import { EditorState, Compartment } from '@codemirror/state'
import { autocompletion, closeBrackets, completeFromList, nextSnippetField, snippetCompletion } from '@codemirror/autocomplete'
import { EditorView, keymap, lineNumbers, highlightActiveLineGutter, drawSelection, rectangularSelection, crosshairCursor } from '@codemirror/view'
import { indentOnInput, bracketMatching } from '@codemirror/language'
import { history, historyKeymap, indentWithTab, undo, redo, undoDepth, redoDepth } from '@codemirror/commands'
import { search, searchKeymap, SearchQuery, setSearchQuery, findNext, findPrevious, replaceNext, replaceAll } from '@codemirror/search'
import { javascript } from '@codemirror/lang-javascript'
import { java } from '@codemirror/lang-java'
import { xml } from '@codemirror/lang-xml'
import { python } from '@codemirror/lang-python'
import { html } from '@codemirror/lang-html'
import { markdown } from '@codemirror/lang-markdown'
import { StreamLanguage } from '@codemirror/language'
import { kotlin } from '@fazelstudio/codemirror-lang-kotlin'
import { lua } from '@codemirror/legacy-modes/mode/lua'
import { editorSyntaxHighlighting, snippetKeymapExtension } from './extensions.js'
import { isEnvelope, normalizeEditorText } from './protocol.js'

type Envelope = { version: 1; id: string; type: string; payload?: Record<string, unknown> }
declare global { interface Window { LumenBridge?: { postMessage(message: string): void } } }
const states = new Map<string, EditorState>()
const scrollPositions = new Map<string, number>()
const revisions = new Map<string, number>()
const id = new Compartment(), settings = new Compartment(), theme = new Compartment(), language = new Compartment()
let view: EditorView | null = null
let currentId = ''
const changeTimers = new Map<string, number>()
let nativePort: MessagePort | null = null

const send = (type: string, payload: Record<string, unknown> = {}, targetId = currentId || 'bootstrap') => {
  const message = JSON.stringify({ version: 1, id: targetId, type, payload })
  if (nativePort) nativePort.postMessage(message)
  else window.LumenBridge?.postMessage(message)
}
window.addEventListener('error', event => send('error', { message: event.message || 'Unknown editor script error' }))
window.addEventListener('unhandledrejection', event => send('error', { message: String(event.reason ?? 'Unhandled editor promise rejection') }))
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
const templates = [
  ['comp', '@Composable\nfun ${1:Name}(modifier: Modifier = Modifier) {\n\t$0\n}'],
  ['prev', '@Preview(showBackground = true)\n@Composable\nprivate fun ${1:Name}Preview() {\n\t$0\n}'],
  ['remember', 'var ${1:value} by remember { mutableStateOf(${2:initial}) }$0'],
  ['column', 'Column(modifier = ${1:Modifier}) {\n\t$0\n}'],
  ['row', 'Row(modifier = ${1:Modifier}) {\n\t$0\n}'],
  ['box', 'Box(modifier = ${1:Modifier}) {\n\t$0\n}'],
  ['lazy', 'LazyColumn {\n\titems(${1:list}) { ${2:item} ->\n\t\t$0\n\t}\n}'],
  ['effect', 'LaunchedEffect(${1:Unit}) {\n\t$0\n}'],
  ['fun', 'fun ${1:name}(${2}) {\n\t$0\n}'],
].map(([label, template]) => snippetCompletion(template, { label, type: 'keyword' }))

const baseExtensions = [
  autocompletion({ override: [completeFromList(templates)], activateOnTyping: true }),
  snippetKeymapExtension,
  id.of([]), settings.of([]), theme.of([]), language.of([]), history(), search(), drawSelection(), rectangularSelection(), crosshairCursor(),
  indentOnInput(), bracketMatching(), closeBrackets(), editorSyntaxHighlighting,
  keymap.of([...historyKeymap, ...searchKeymap, indentWithTab]),
  EditorView.updateListener.of(update => {
    if (update.docChanged) {
      states.set(currentId, update.state)
      const nextRevision = (revisions.get(currentId) ?? 0) + 1
      revisions.set(currentId, nextRevision)
      const changedId = currentId
      const oldTimer = changeTimers.get(changedId)
      if (oldTimer) window.clearTimeout(oldTimer)
      changeTimers.set(changedId, window.setTimeout(() => {
        const changedState = states.get(changedId)
        if (changedState) send('changed', { text: changedState.doc.toString(), revision: revisions.get(changedId) ?? nextRevision }, changedId)
        changeTimers.delete(changedId)
      }, 120))
    }
    if (update.selectionSet || update.docChanged) send('selection', { line: update.state.doc.lineAt(update.state.selection.main.head).number - 1, column: update.state.selection.main.head - update.state.doc.lineAt(update.state.selection.main.head).from, canUndo: undoDepth(update.state) > 0, canRedo: redoDepth(update.state) > 0, revision: revisions.get(currentId) ?? 0 })
  }),
  EditorView.theme({ '&': { height: '100%' }, '.cm-content': { caretColor: 'var(--editor-caret)' }, '&.cm-focused .cm-cursor': { borderLeftColor: 'var(--editor-caret)' } }),
]

function offsetAt(text: string, line: number, column: number) {
  let offset = 0
  for (let current = 0; current < line && offset < text.length; current++) {
    const next = text.indexOf('\n', offset)
    if (next < 0) return text.length
    offset = next + 1
  }
  const end = text.indexOf('\n', offset)
  return Math.min(end < 0 ? text.length : end, offset + column)
}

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
      const previousId = currentId
      if (view) scrollPositions.set(previousId, view.scrollDOM.scrollTop)
      const previousScroll = scrollPositions.get(docId) ?? 0
      currentId = docId
      const normalizedText = normalizeEditorText(String(p.text ?? ''))
      const targetLine = Math.max(0, Number(p.line ?? 0))
      const targetColumn = Math.max(0, Number(p.column ?? 0))
      const state = !p.reset && states.get(docId) ? states.get(docId)! : EditorState.create({
        doc: normalizedText,
        selection: { anchor: offsetAt(normalizedText, targetLine, targetColumn) },
        extensions: baseExtensions,
      })
      revisions.set(docId, revisions.get(docId) ?? 0)
      states.set(docId, state)
      if (!view) view = new EditorView({ state, parent: document.querySelector('#editor')! })
      else view.setState(state)
      requestAnimationFrame(() => { if (view) view.scrollDOM.scrollTop = previousScroll })
      view.dispatch({ effects: [language.reconfigure(languageExtension(String(p.language ?? '')))] })
      configure(p)
      const head = view.state.selection.main.head
      const headLine = view.state.doc.lineAt(head)
      send('selection', {
        line: headLine.number - 1,
        column: head - headLine.from,
        canUndo: undoDepth(view.state) > 0,
        canRedo: redoDepth(view.state) > 0,
        revision: revisions.get(docId) ?? 0,
      })
      send('ready')
      break
    }
    case 'close': { const timer = changeTimers.get(message.id); if (timer) window.clearTimeout(timer); changeTimers.delete(message.id); states.delete(message.id); scrollPositions.delete(message.id); revisions.delete(message.id); if (currentId === message.id) { currentId = ''; view?.setState(EditorState.create({ extensions: baseExtensions })) }; break }
    case 'settings': configure(p); break
    case 'theme': {
      const root = document.documentElement
      root.style.setProperty('--editor-bg', String(p.background ?? '#ffffff'))
      root.style.setProperty('--editor-fg', String(p.foreground ?? '#1b1b1f'))
      root.style.setProperty('--editor-caret', String(p.caret ?? p.foreground ?? '#1b1b1f'))
      root.style.colorScheme = String(p.dark ? 'dark' : 'light')
      root.style.setProperty('--editor-token-keyword', p.dark ? '#d2a8ff' : '#8250df')
      root.style.setProperty('--editor-token-comment', p.dark ? '#8b949e' : '#667085')
      root.style.setProperty('--editor-token-string', p.dark ? '#a5d6ff' : '#0a3069')
      root.style.setProperty('--editor-token-number', p.dark ? '#79c0ff' : '#0550ae')
      root.style.setProperty('--editor-token-literal', p.dark ? '#ff7b72' : '#cf222e')
      root.style.setProperty('--editor-token-type', p.dark ? '#ffa657' : '#953800')
      root.style.setProperty('--editor-token-function', p.dark ? '#d2a8ff' : '#8250df')
      view?.dispatch({ effects: theme.reconfigure(EditorView.theme({
        '&': { backgroundColor: String(p.background ?? '#ffffff'), color: String(p.foreground ?? '#1b1b1f') },
        '.cm-gutters': { backgroundColor: String(p.background ?? '#ffffff'), color: String(p.foreground ?? '#1b1b1f') },
        '.cm-activeLineGutter': { backgroundColor: String(p.background ?? '#ffffff') },
      }, { dark: Boolean(p.dark) })) })
      break
    }
    case 'text': if (view) { view.dispatch({ changes: { from: 0, to: view.state.doc.length, insert: normalizeEditorText(String(p.text ?? '')) } }); view.focus() }; break
    case 'undo': if (view && currentId === message.id) undo(view); break
    case 'redo': if (view && currentId === message.id) redo(view); break
    case 'focus': view?.focus(); break
    case 'getText': send('text', { request: p.request, text: states.get(message.id)?.doc.toString() ?? '' }, message.id); break
    case 'find': if (view && currentId === message.id) { view.dispatch({ effects: setSearchQuery.of(new SearchQuery({ search: String(p.query ?? ''), caseSensitive: Boolean(p.matchCase), regexp: Boolean(p.regex), replace: String(p.replacement ?? '') })) }); if (String(p.query ?? '').length > 0) findNext(view) }; break
    case 'findNext': if (view && currentId === message.id) findNext(view); break
    case 'findPrevious': if (view && currentId === message.id) findPrevious(view); break
    case 'replaceCurrent': if (view && currentId === message.id) replaceNext(view); break
    case 'replaceAll': if (view && currentId === message.id) replaceAll(view); break
    case 'closeFind': if (view && currentId === message.id) view.focus(); break
    case 'replace': if (view) { const { from, to } = view.state.selection.main; view.dispatch({ changes: { from, to, insert: String(p.text ?? '') } }) }; break
    case 'insert': if (view && currentId === message.id) { view.dispatch(view.state.replaceSelection(String(p.text ?? ''))); view.focus() }; break
    case 'indent': if (view && currentId === message.id) { if (!nextSnippetField(view)) indentWithTab(view); view.focus() }; break
    case 'move': if (view && currentId === message.id) {
      const selection = view.state.selection.main
      const line = view.state.doc.lineAt(selection.head)
      const direction = String(p.direction ?? '')
      let head = selection.head
      if (direction === 'ArrowLeft') head = Math.max(0, head - 1)
      else if (direction === 'ArrowRight') head = Math.min(view.state.doc.length, head + 1)
      else if (direction === 'ArrowUp' && line.number > 1) { const target = view.state.doc.line(line.number - 1); head = Math.min(target.to, target.from + selection.head - line.from) }
      else if (direction === 'ArrowDown' && line.number < view.state.doc.lines) { const target = view.state.doc.line(line.number + 1); head = Math.min(target.to, target.from + selection.head - line.from) }
      view.dispatch({ selection: { anchor: head, head } }); view.focus()
    }; break
  }
}
window.addEventListener('message', event => {
  // Native postWebMessage has no browsing-context origin. Trust only the one-port handshake
  // delivered to this locally loaded page; Android pins its target origin to our HTTPS asset origin.
  const port = event.ports?.[0]
  if (event.data !== 'connect' || event.ports?.length !== 1 || !port) return
  nativePort = port
  nativePort.onmessage = message => receive(String(message.data))
  nativePort.start()
})
Object.assign(window, { LumenEditor: { receive } })
