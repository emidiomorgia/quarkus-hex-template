import type { RowData } from '@tanstack/react-table'
import { Play, Radio, Square } from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { DataTable, type DataTableColumns } from '@/components/data-table/data-table'
import { Button } from '@/components/ui/button'
import { Sheet, SheetContent, SheetDescription, SheetHeader, SheetTitle, SheetTrigger } from '@/components/ui/sheet'
import { ErrorBanner } from '@/features/crud/crud-components'
import { formatInteger, formatMillis } from '@/lib/format'

interface StreamStats {
  count: number
  firstItemMillis: number | null
  elapsedMillis: number
  running: boolean
  error: unknown
}

const initialStats: StreamStats = { count: 0, firstItemMillis: null, elapsedMillis: 0, running: false, error: null }

/** Aggiorna la tabella al massimo ogni ~100 ms: con migliaia di righe un render per elemento è troppo. */
const FLUSH_INTERVAL_MS = 100

interface StreamSheetProps<T extends RowData> {
  title: string
  /** Riassunto di filtri e ordinamento usati dallo stream. */
  description: string
  endpoint: string
  columns: DataTableColumns<T>
  getRowId: (row: T) => string
  open: (signal: AbortSignal) => AsyncGenerator<T>
}

/**
 * Carica la lista da `GET …/stream` (NDJSON, `Multi` lato backend) mostrando gli elementi man mano che arrivano,
 * con il tempo al primo elemento e il tempo totale.
 */
export function StreamSheet<T extends RowData>({
  title,
  description,
  endpoint,
  columns,
  getRowId,
  open,
}: StreamSheetProps<T>) {
  const [items, setItems] = useState<T[]>([])
  const [stats, setStats] = useState<StreamStats>(initialStats)
  const controller = useRef<AbortController | null>(null)

  useEffect(() => () => controller.current?.abort(), [])

  async function start() {
    controller.current?.abort()
    const current = new AbortController()
    controller.current = current
    setItems([])
    setStats({ ...initialStats, running: true })

    const startedAt = performance.now()
    const buffer: T[] = []
    let firstItemMillis: number | null = null
    let lastFlush = startedAt
    const flush = () => {
      const snapshot = [...buffer]
      setItems(snapshot)
      setStats((s) => ({
        ...s,
        count: snapshot.length,
        firstItemMillis,
        elapsedMillis: Math.round(performance.now() - startedAt),
      }))
    }

    try {
      for await (const item of open(current.signal)) {
        if (firstItemMillis === null) firstItemMillis = Math.round(performance.now() - startedAt)
        buffer.push(item)
        if (performance.now() - lastFlush > FLUSH_INTERVAL_MS) {
          lastFlush = performance.now()
          flush()
        }
      }
      flush()
      setStats((s) => ({ ...s, running: false }))
    } catch (error) {
      flush()
      const aborted = error instanceof DOMException && error.name === 'AbortError'
      setStats((s) => ({ ...s, running: false, error: aborted ? null : error }))
    }
  }

  function stop() {
    controller.current?.abort()
  }

  return (
    <Sheet onOpenChange={(isOpen) => !isOpen && stop()}>
      <SheetTrigger asChild>
        <Button variant="outline">
          <Radio /> Stream NDJSON
        </Button>
      </SheetTrigger>
      <SheetContent side="right" className="w-full gap-0 data-[side=right]:w-full data-[side=right]:sm:max-w-3xl">
        <SheetHeader className="border-b">
          <SheetTitle>{title}</SheetTitle>
          <SheetDescription>{description}</SheetDescription>
          <code className="w-fit max-w-full truncate rounded bg-muted px-1.5 py-0.5 text-xs">GET {endpoint}</code>
        </SheetHeader>

        <div className="flex flex-1 flex-col gap-4 overflow-y-auto p-4">
          <div className="flex flex-wrap items-center gap-2">
            {stats.running ? (
              <Button variant="destructive" onClick={stop}>
                <Square /> Interrompi
              </Button>
            ) : (
              <Button onClick={start}>
                <Play /> Avvia stream
              </Button>
            )}
            {stats.running && <span className="animate-pulse text-sm text-muted-foreground">ricezione in corso…</span>}
          </div>

          <dl className="grid grid-cols-3 gap-2 text-center">
            {[
              ['Elementi', formatInteger(stats.count)],
              ['Primo elemento', formatMillis(stats.firstItemMillis)],
              ['Tempo totale', formatMillis(stats.elapsedMillis)],
            ].map(([label, value]) => (
              <div key={label} className="rounded-lg border p-2">
                <dt className="text-xs text-muted-foreground">{label}</dt>
                <dd className="text-lg font-semibold tabular-nums">{value}</dd>
              </div>
            ))}
          </dl>

          <ErrorBanner error={stats.error} title="Stream interrotto" />

          <div className="overflow-x-auto">
            <DataTable
              columns={columns}
              data={items}
              getRowId={getRowId}
              emptyMessage={stats.running ? 'In attesa del primo elemento…' : 'Avvia lo stream per caricare i dati.'}
            />
          </div>
        </div>
      </SheetContent>
    </Sheet>
  )
}
