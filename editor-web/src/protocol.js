export function isEnvelope(value) {
  return value !== null && typeof value === 'object' && value.version === 1 &&
    typeof value.id === 'string' && typeof value.type === 'string'
}

export function normalizeEditorText(value) {
  return value.replace(/\r\n?/g, '\n')
}
