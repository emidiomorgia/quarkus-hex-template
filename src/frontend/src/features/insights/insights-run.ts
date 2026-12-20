import type { CategoryInsights } from '@/lib/api/types'

/** Un'esecuzione di GET /category-insights/{category}, registrata nello storico della pagina. */
export interface InsightsRun {
  id: string
  /** Esecuzioni lanciate insieme (richieste parallele) condividono il batch. */
  batch: string
  startedAt: number
  category: string
  simulations: number
  /** Tempo misurato dal browser: include rete e serializzazione. */
  roundTripMillis: number
  result?: CategoryInsights
  error?: string
}

/**
 * Guadagno del parallelismo lato server: durata che i due task avrebbero avuto in sequenza
 * diviso la durata reale. ~1 = nessun guadagno; tende a 2 quando i task durano uguale.
 */
export function parallelSpeedup(result: CategoryInsights): number | null {
  const { statisticsMillis, simulationMillis, totalMillis } = result.timings
  if (totalMillis <= 0) return null
  return (statisticsMillis + simulationMillis) / totalMillis
}

export const simulationPresets = [10_000, 100_000, 1_000_000, 5_000_000, 10_000_000]
export const concurrencyPresets = [1, 2, 4, 8, 16]
export const MAX_HISTORY = 100
