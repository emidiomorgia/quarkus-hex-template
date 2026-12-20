import { useTable, type RowData } from '@tanstack/react-table'
import { ArrowDown, ArrowUp, ArrowUpDown } from 'lucide-react'
import type { ReactNode } from 'react'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { dataTableFeatures, type DataTableColumns, type SortState } from '@/components/data-table/data-table-features'
import type { SortDirection } from '@/lib/api/types'
import { cn } from '@/lib/utils'

interface DataTableProps<T extends RowData, TSort extends string> {
  columns: DataTableColumns<T>
  data: T[]
  getRowId: (row: T) => string
  isLoading?: boolean
  /** Dati in aggiornamento: la tabella resta visibile ma attenuata. */
  isRefreshing?: boolean
  emptyMessage?: ReactNode
  /** Colonne ordinabili lato server: id colonna -> campo `sort` del backend. */
  sortable?: Partial<Record<string, TSort>>
  sort?: SortState<TSort>
  onSortChange?: (sort: SortState<TSort>) => void
  /**
   * Classi per colonna (applicate a intestazione e celle), es. `hidden md:table-cell` per
   * nascondere le colonne secondarie su phone.
   */
  columnClassNames?: Record<string, string>
  skeletonRows?: number
}

export function DataTable<T extends RowData, TSort extends string = string>({
  columns,
  data,
  getRowId,
  isLoading = false,
  isRefreshing = false,
  emptyMessage = 'Nessun risultato.',
  sortable = {},
  sort,
  onSortChange,
  columnClassNames = {},
  skeletonRows = 5,
}: DataTableProps<T, TSort>) {
  const table = useTable({
    features: dataTableFeatures,
    columns,
    data,
    getRowId: (row: T) => getRowId(row),
  })

  const leafColumns = table.getAllLeafColumns()

  function toggleSort(field: TSort) {
    if (!onSortChange) return
    const direction: SortDirection = sort?.field === field && sort.direction === 'asc' ? 'desc' : 'asc'
    onSortChange({ field, direction })
  }

  return (
    <div className="overflow-hidden rounded-lg border">
      <Table className={cn('transition-opacity', isRefreshing && 'opacity-60')}>
        <TableHeader className="bg-muted/50">
          {table.getHeaderGroups().map((group) => (
            <TableRow key={group.id}>
              {group.headers.map((header) => {
                const sortField = sortable[header.column.id]
                const active = sortField !== undefined && sort?.field === sortField
                const content = header.isPlaceholder ? null : <table.FlexRender header={header} />
                return (
                  <TableHead
                    key={header.id}
                    className={cn('whitespace-nowrap', columnClassNames[header.column.id])}
                    aria-sort={active ? (sort.direction === 'asc' ? 'ascending' : 'descending') : undefined}
                  >
                    {sortField ? (
                      <Button
                        variant="ghost"
                        size="sm"
                        className="-ml-2 h-8 px-2"
                        onClick={() => toggleSort(sortField)}
                      >
                        {content}
                        {active ? (
                          sort.direction === 'asc' ? (
                            <ArrowUp className="size-3.5" />
                          ) : (
                            <ArrowDown className="size-3.5" />
                          )
                        ) : (
                          <ArrowUpDown className="size-3.5 opacity-40" />
                        )}
                      </Button>
                    ) : (
                      content
                    )}
                  </TableHead>
                )
              })}
            </TableRow>
          ))}
        </TableHeader>
        <TableBody>
          {isLoading ? (
            Array.from({ length: skeletonRows }, (_, rowIndex) => (
              <TableRow key={`skeleton-${rowIndex}`}>
                {leafColumns.map((column) => (
                  <TableCell key={column.id} className={columnClassNames[column.id]}>
                    <Skeleton className="h-5 w-full max-w-32" />
                  </TableCell>
                ))}
              </TableRow>
            ))
          ) : table.getRowModel().rows.length === 0 ? (
            <TableRow>
              <TableCell colSpan={leafColumns.length} className="h-24 text-center text-muted-foreground">
                {emptyMessage}
              </TableCell>
            </TableRow>
          ) : (
            table.getRowModel().rows.map((row) => (
              <TableRow key={row.id}>
                {row.getAllCells().map((cell) => (
                  <TableCell key={cell.id} className={columnClassNames[cell.column.id]}>
                    <table.FlexRender cell={cell} />
                  </TableCell>
                ))}
              </TableRow>
            ))
          )}
        </TableBody>
      </Table>
    </div>
  )
}

export type { DataTableColumns, DataTableFeatures, SortState } from '@/components/data-table/data-table-features'
