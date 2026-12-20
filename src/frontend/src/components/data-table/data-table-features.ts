import { tableFeatures, type ColumnDef, type RowData } from '@tanstack/react-table'
import type { SortDirection } from '@/lib/api/types'

/**
 * Le tabelle dell'app non registrano feature di TanStack Table: filtri, ordinamento e paginazione
 * sono del backend, quindi la tabella si limita al modello colonne/righe.
 */
export const dataTableFeatures = tableFeatures({})
export type DataTableFeatures = typeof dataTableFeatures
// eslint-disable-next-line @typescript-eslint/no-explicit-any
export type DataTableColumns<T extends RowData> = Array<ColumnDef<DataTableFeatures, T, any>>

export interface SortState<TSort extends string> {
  field: TSort
  direction: SortDirection
}
