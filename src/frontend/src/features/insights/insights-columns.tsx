import { createColumnHelper } from '@tanstack/react-table'
import type { DataTableColumns, DataTableFeatures } from '@/components/data-table/data-table'
import { Badge } from '@/components/ui/badge'
import { Tooltip, TooltipContent, TooltipTrigger } from '@/components/ui/tooltip'
import { parallelSpeedup, type InsightsRun } from '@/features/insights/insights-run'
import { formatDecimal, formatInteger, formatMillis, formatPercent, formatTime } from '@/lib/format'

const helper = createColumnHelper<DataTableFeatures, InsightsRun>()

const millis = (value: number | undefined) => <span className="tabular-nums">{formatMillis(value)}</span>

export const insightsColumns: DataTableColumns<InsightsRun> = helper.columns([
  helper.accessor('startedAt', {
    header: 'Ora',
    cell: (info) => <span className="whitespace-nowrap tabular-nums">{formatTime(info.getValue())}</span>,
  }),
  helper.accessor('category', { header: 'Categoria' }),
  helper.accessor('simulations', {
    header: 'Iterazioni',
    cell: (info) => <span className="tabular-nums">{formatInteger(info.getValue())}</span>,
  }),
  helper.accessor((run) => run.result?.statistics.productCount, {
    id: 'products',
    header: 'Prodotti',
    cell: (info) => <span className="tabular-nums">{formatInteger(info.getValue())}</span>,
  }),
  helper.accessor((run) => run.result?.demandSimulation.stockoutProbability, {
    id: 'stockout',
    header: 'P(stockout)',
    cell: (info) => <span className="tabular-nums">{formatPercent(info.getValue())}</span>,
  }),
  helper.accessor((run) => run.result?.timings.statisticsMillis, {
    id: 'statisticsMillis',
    header: 'DB',
    cell: (info) => millis(info.getValue()),
  }),
  helper.accessor((run) => run.result?.timings.simulationMillis, {
    id: 'simulationMillis',
    header: 'CPU',
    cell: (info) => millis(info.getValue()),
  }),
  helper.accessor((run) => run.result?.timings.totalMillis, {
    id: 'totalMillis',
    header: 'Server',
    cell: (info) => millis(info.getValue()),
  }),
  helper.accessor('roundTripMillis', { header: 'Round-trip', cell: (info) => millis(info.getValue()) }),
  helper.accessor((run) => (run.result ? parallelSpeedup(run.result) : null), {
    id: 'speedup',
    header: 'Speed-up',
    cell: (info) => {
      const value = info.getValue()
      return <span className="tabular-nums">{value ? `${formatDecimal(value)}×` : '—'}</span>
    },
  }),
  helper.display({
    id: 'outcome',
    header: 'Esito',
    cell: ({ row }) =>
      row.original.error ? (
        <Tooltip>
          <TooltipTrigger asChild>
            <Badge variant="destructive" className="cursor-help">
              Errore
            </Badge>
          </TooltipTrigger>
          <TooltipContent className="max-w-xs">{row.original.error}</TooltipContent>
        </Tooltip>
      ) : (
        <Badge className="bg-emerald-600/10 text-emerald-700 dark:bg-emerald-400/10 dark:text-emerald-400">OK</Badge>
      ),
  }),
])

export const insightsColumnClassNames: Record<string, string> = {
  simulations: 'hidden sm:table-cell',
  products: 'hidden lg:table-cell',
  stockout: 'hidden xl:table-cell',
  statisticsMillis: 'hidden md:table-cell',
  simulationMillis: 'hidden md:table-cell',
  roundTripMillis: 'hidden lg:table-cell',
  speedup: 'hidden sm:table-cell',
}
