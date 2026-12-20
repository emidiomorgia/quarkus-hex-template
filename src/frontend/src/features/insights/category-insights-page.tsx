import { useQuery } from '@tanstack/react-query'
import { Loader2, Play, Trash2 } from 'lucide-react'
import { useMemo, useState, type FormEvent } from 'react'
import { toast } from 'sonner'
import { DataTable } from '@/components/data-table/data-table'
import { PageHeader } from '@/components/page-header'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { FormField } from '@/features/crud/crud-components'
import { insightsColumnClassNames, insightsColumns } from '@/features/insights/insights-columns'
import { InsightsResult } from '@/features/insights/insights-result'
import { concurrencyPresets, MAX_HISTORY, simulationPresets, type InsightsRun } from '@/features/insights/insights-run'
import { useSessionState } from '@/hooks/use-session-state'
import { errorMessage } from '@/lib/api/http'
import { getCategoryInsights, productApi } from '@/lib/api/resources'
import type { Mode } from '@/lib/api/types'
import { formatInteger, formatMillis } from '@/lib/format'

/** Categorie presenti nei prodotti, proposte come suggerimento (prima pagina da 100, basta per la demo). */
function useKnownCategories(mode: Mode) {
  return useQuery({
    queryKey: ['products', mode, 'categories'],
    queryFn: async ({ signal }) => {
      const page = await productApi(mode).search({}, { page: 0, size: 100, sort: 'name', direction: 'asc' }, signal)
      return [...new Set(page.items.map((product) => product.category))].sort()
    },
  })
}

const newId = () => crypto.randomUUID()

/**
 * Use case di multithreading: per una categoria il backend legge le statistiche dal database e,
 * in parallelo, esegue una simulazione Monte Carlo CPU bound. La pagina permette di lanciare più
 * richieste contemporanee e confrontare i tempi nello storico.
 */
export function CategoryInsightsPage({ mode }: { mode: Mode }) {
  const [category, setCategory] = useState('')
  const [simulations, setSimulations] = useState(1_000_000)
  const [concurrency, setConcurrency] = useState(1)
  const [running, setRunning] = useState(0)
  const [history, setHistory] = useSessionState<InsightsRun[]>(`insights-history-${mode}`, [])
  const categories = useKnownCategories(mode)

  const latest = useMemo(
    () => history.find((run): run is InsightsRun & { result: NonNullable<InsightsRun['result']> } => !!run.result),
    [history],
  )

  async function runOnce(batch: string, value: string): Promise<boolean> {
    const startedAt = Date.now()
    const t0 = performance.now()
    const record = (patch: Partial<InsightsRun>) => {
      const run: InsightsRun = {
        id: newId(),
        batch,
        startedAt,
        category: value,
        simulations,
        roundTripMillis: Math.round(performance.now() - t0),
        ...patch,
      }
      setHistory((current) => [run, ...current].slice(0, MAX_HISTORY))
    }
    try {
      record({ result: await getCategoryInsights(mode, value, simulations) })
      return true
    } catch (error) {
      record({ error: errorMessage(error) })
      return false
    } finally {
      setRunning((n) => n - 1)
    }
  }

  async function submit(event: FormEvent) {
    event.preventDefault()
    const value = category.trim()
    if (!value) return
    const batch = newId()
    const t0 = performance.now()
    setRunning((n) => n + concurrency)
    const outcomes = await Promise.all(Array.from({ length: concurrency }, () => runOnce(batch, value)))
    const ok = outcomes.filter(Boolean).length
    const wall = Math.round(performance.now() - t0)
    const summary = `${ok}/${concurrency} richieste completate in ${formatMillis(wall)}`
    if (ok === concurrency) toast.success(summary)
    else toast.error(summary)
  }

  return (
    <div className="space-y-4">
      <PageHeader
        title="Category insights"
        description={
          mode === 'reactive'
            ? 'Statistiche con Hibernate Reactive sull’event loop e simulazione Monte Carlo spostata sul pool CPU (runSubscriptionOn), combinate con Uni.combine() senza bloccare thread.'
            : 'Statistiche dal database (db-executor) e simulazione Monte Carlo (cpu-executor) avviate in parallelo con CompletableFuture; il worker thread HTTP attende entrambe con timeout.'
        }
        mode={mode}
        resource="category-insights/{category}"
      />

      <Card>
        <CardHeader>
          <CardTitle className="text-base">Esegui l'analisi</CardTitle>
          <CardDescription>
            Aumenta le iterazioni per caricare la CPU e le richieste parallele per mettere sotto pressione il pool di
            thread.
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-3">
          <form onSubmit={submit} className="grid gap-4 sm:grid-cols-2 lg:grid-cols-[2fr_1fr_1fr_auto] lg:items-end">
            <FormField label="Categoria" htmlFor="insights-category">
              <Input
                id="insights-category"
                list="insights-categories"
                placeholder="es. peripherals"
                autoComplete="off"
                value={category}
                onChange={(e) => setCategory(e.target.value)}
                required
              />
              <datalist id="insights-categories">
                {categories.data?.map((c) => (
                  <option key={c} value={c} />
                ))}
              </datalist>
            </FormField>
            <FormField label="Iterazioni simulazione" htmlFor="insights-simulations">
              <Select value={String(simulations)} onValueChange={(v) => setSimulations(Number(v))}>
                <SelectTrigger id="insights-simulations" className="w-full">
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  {simulationPresets.map((preset) => (
                    <SelectItem key={preset} value={String(preset)}>
                      {formatInteger(preset)}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </FormField>
            <FormField label="Richieste parallele" htmlFor="insights-concurrency">
              <Select value={String(concurrency)} onValueChange={(v) => setConcurrency(Number(v))}>
                <SelectTrigger id="insights-concurrency" className="w-full">
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  {concurrencyPresets.map((preset) => (
                    <SelectItem key={preset} value={String(preset)}>
                      {preset}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </FormField>
            <Button type="submit" disabled={!category.trim()} className="sm:col-span-2 lg:col-span-1">
              {running > 0 ? <Loader2 className="animate-spin" /> : <Play />}
              {running > 0 ? `In corso (${running})` : 'Esegui'}
            </Button>
          </form>

          {categories.data && categories.data.length > 0 && (
            <div className="flex flex-wrap items-center gap-1.5">
              <span className="text-xs text-muted-foreground">Categorie dei prodotti:</span>
              {categories.data.map((c) => (
                <Badge key={c} variant={c === category ? 'default' : 'outline'} asChild>
                  <button type="button" onClick={() => setCategory(c)}>
                    {c}
                  </button>
                </Badge>
              ))}
            </div>
          )}
          {categories.data?.length === 0 && (
            <p className="text-xs text-muted-foreground">
              Nessun prodotto: le statistiche saranno vuote ma la simulazione gira comunque.
            </p>
          )}
        </CardContent>
      </Card>

      {latest && <InsightsResult run={latest} />}

      <div className="space-y-2">
        <div className="flex items-center justify-between gap-2">
          <h2 className="text-base font-semibold">
            Storico esecuzioni <span className="font-normal text-muted-foreground">({history.length})</span>
          </h2>
          <Button variant="ghost" size="sm" disabled={history.length === 0} onClick={() => setHistory([])}>
            <Trash2 /> Svuota
          </Button>
        </div>
        <DataTable
          columns={insightsColumns}
          data={history}
          getRowId={(run) => run.id}
          columnClassNames={insightsColumnClassNames}
          emptyMessage="Nessuna esecuzione: scegli una categoria e premi Esegui."
        />
      </div>
    </div>
  )
}
