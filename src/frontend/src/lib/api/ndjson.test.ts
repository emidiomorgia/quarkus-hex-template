import { describe, expect, it } from 'vitest'
import { readNdjson } from '@/lib/api/ndjson'

function streamOf(...chunks: string[]): ReadableStream<Uint8Array> {
  const encoder = new TextEncoder()
  return new ReadableStream({
    start(controller) {
      for (const chunk of chunks) controller.enqueue(encoder.encode(chunk))
      controller.close()
    },
  })
}

async function collect<T>(generator: AsyncGenerator<T>): Promise<T[]> {
  const items: T[] = []
  for await (const item of generator) items.push(item)
  return items
}

describe('readNdjson', () => {
  it('ricompone righe spezzate tra chunk diversi', async () => {
    const items = await collect(readNdjson<{ id: number }>(streamOf('{"id":1}\n{"i', 'd":2}\n', '\n{"id":3}')))
    expect(items).toEqual([{ id: 1 }, { id: 2 }, { id: 3 }])
  })

  it('non emette nulla per un corpo vuoto', async () => {
    expect(await collect(readNdjson(streamOf('')))).toEqual([])
  })

  it('gestisce caratteri multibyte divisi tra chunk', async () => {
    const bytes = new TextEncoder().encode('{"name":"caffè"}\n')
    const stream = new ReadableStream<Uint8Array>({
      start(controller) {
        controller.enqueue(bytes.slice(0, 14))
        controller.enqueue(bytes.slice(14))
        controller.close()
      },
    })
    expect(await collect(readNdjson(stream))).toEqual([{ name: 'caffè' }])
  })
})
