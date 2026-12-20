import { Cpu, Database, Timer } from 'lucide-react'
import type { ReactNode } from 'react'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { parallelSpeedup, type InsightsRun } from '@/features/insights/insights-run'
import { formatCurrency, formatDecimal, formatInteger, formatMillis, formatPercent, formatTime } from '@/lib/format'

function Metric({ label, value }: { label: string; value: ReactNode }) {
  return (
    <div className="flex items-baseline justify-between gap-2 py-1 text-sm">
      <dt className="text-muted-foreground">{label}</dt>
      <dd className="font-medium tabular-nums">{value}</dd>
    </div>
  )
}

function TimingBar({
  label,
  millis,
  max,
  className,
}: {
  label: string
  millis: number
  max: number
  className: string
}) {
  const width = max > 0 ? Math.max((millis / max) * 100, 1) : 0
  return (
    <div className="space-y-1">
      <div className="flex justify-between text-xs">
        <span className="text-muted-foreground">{label}</span>
        <span className="font-medium tabular-nums">{formatMillis(millis)}</span>
      </div>
      <div className="h-2.5 rounded-full bg-muted">
        <div className={`h-full rounded-full ${className}`} style={{ width: `${width}%` }} />
      </div>
    </div>
  )
}

/** Dettaglio dell'ultima esecuzione: i due task paralleli e i loro tempi. */
export function InsightsResult({ run }: { run: InsightsRun & { result: NonNullable<InsightsRun['result']> } }) {
  const { statistics, demandSimulation, timings } = run.result
  const sequential = timings.statisticsMillis + timings.simulationMillis
  const max = Math.max(sequential, timings.totalMillis, run.roundTripMillis)
  const speedup = parallelSpeedup(run.result)

  return (
    <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
      <Card>
        <CardHeader>
          <CardTitle className="flex items-center gap-2 text-base">
            <Database className="size-4" /> Statistiche (task I/O)
          </CardTitle>
          <CardDescription>Aggregati letti dal database per «{run.result.category}»</CardDescription>
        </CardHeader>
        <CardContent>
          <dl className="divide-y">
            <Metric label="Prodotti" value={formatInteger(statistics.productCount)} />
            <Metric label="Attivi" value={formatInteger(statistics.activeCount)} />
            <Metric label="Prezzo medio" value={formatCurrency(statistics.averagePrice)} />
            <Metric
              label="Prezzo min / max"
              value={`${formatCurrency(statistics.minPrice)} / ${formatCurrency(statistics.maxPrice)}`}
            />
            <Metric label="Stock totale" value={formatInteger(statistics.totalStock)} />
          </dl>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle className="flex items-center gap-2 text-base">
            <Cpu className="size-4" /> Simulazione Monte Carlo (task CPU)
          </CardTitle>
          <CardDescription>Domanda giornaliera simulata</CardDescription>
        </CardHeader>
        <CardContent>
          <dl className="divide-y">
            <Metric label="Iterazioni" value={formatInteger(demandSimulation.iterations)} />
            <Metric label="Domanda attesa" value={formatDecimal(demandSimulation.expectedDailyDemand)} />
            <Metric label="Deviazione standard" value={formatDecimal(demandSimulation.standardDeviation)} />
            <Metric label="Probabilità di stockout" value={formatPercent(demandSimulation.stockoutProbability)} />
          </dl>
        </CardContent>
      </Card>

      <Card className="md:col-span-2 xl:col-span-1">
        <CardHeader>
          <CardTitle className="flex items-center gap-2 text-base">
            <Timer className="size-4" /> Tempi
          </CardTitle>
          <CardDescription>Esecuzione delle {formatTime(run.startedAt)}</CardDescription>
        </CardHeader>
        <CardContent className="space-y-3">
          <TimingBar label="Statistiche (DB)" millis={timings.statisticsMillis} max={max} className="bg-chart-2" />
          <TimingBar label="Simulazione (CPU)" millis={timings.simulationMillis} max={max} className="bg-chart-1" />
          <TimingBar
            label="Somma in sequenza (stima)"
            millis={sequential}
            max={max}
            className="bg-muted-foreground/40"
          />
          <TimingBar
            label="Totale lato server (parallelo)"
            millis={timings.totalMillis}
            max={max}
            className="bg-primary"
          />
          <TimingBar label="Round-trip dal browser" millis={run.roundTripMillis} max={max} className="bg-chart-4" />
          <p className="rounded-md bg-muted p-2 text-sm">
            Speed-up del parallelismo:{' '}
            <span className="font-semibold tabular-nums">{speedup ? `${formatDecimal(speedup)}×` : '—'}</span>
            <span className="block text-xs text-muted-foreground">
              (statistiche + simulazione) / totale: vicino a 1 se un task domina, fino a 2 se durano uguale.
            </span>
          </p>
        </CardContent>
      </Card>
    </div>
  )
}
