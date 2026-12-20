/**
 * Legge un corpo NDJSON (un documento JSON per riga) emettendo gli oggetti man mano che arrivano.
 * Le righe vuote vengono ignorate; l'ultima riga può non terminare con `\n`.
 */
export async function* readNdjson<T>(body: ReadableStream<Uint8Array>): AsyncGenerator<T> {
  const reader = body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''
  try {
    while (true) {
      const { value, done } = await reader.read()
      if (done) break
      buffer += decoder.decode(value, { stream: true })
      let newline = buffer.indexOf('\n')
      while (newline >= 0) {
        const line = buffer.slice(0, newline).trim()
        buffer = buffer.slice(newline + 1)
        if (line) yield JSON.parse(line) as T
        newline = buffer.indexOf('\n')
      }
    }
    buffer += decoder.decode()
    const last = buffer.trim()
    if (last) yield JSON.parse(last) as T
  } finally {
    // interrompe la richiesta se il consumatore smette di iterare prima della fine
    await reader.cancel().catch(() => {})
  }
}
