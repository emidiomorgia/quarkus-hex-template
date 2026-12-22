import { useMutation, useQueryClient, type UseQueryResult } from '@tanstack/react-query'
import { Plus } from 'lucide-react'
import { useMemo, useState } from 'react'
import { toast } from 'sonner'
import { DataTable } from '@/components/data-table/data-table'
import { DataTablePagination } from '@/components/data-table/data-table-pagination'
import { Button } from '@/components/ui/button'
import { ErrorBanner } from '@/features/crud/crud-components'
import { stockItemColumns } from '@/features/reservations/reservation-columns'
import { StockItemFormDialog } from '@/features/reservations/stock-item-form-dialog'
import { stockItemApi } from '@/lib/api/resources'
import type { PagedResponse, StockItem, StockItemInput } from '@/lib/api/types'

interface StockItemsPanelProps {
  query: UseQueryResult<PagedResponse<StockItem>>
  page: number
  size: number
  onPageChange: (page: number) => void
  onSizeChange: (size: number) => void
}

/** Secondo aggregato: qui si vede l'effetto dei domain event delle prenotazioni. */
export function StockItemsPanel({ query, page, size, onPageChange, onSizeChange }: StockItemsPanelProps) {
  const queryClient = useQueryClient()
  const [formOpen, setFormOpen] = useState(false)
  const [editing, setEditing] = useState<StockItem | undefined>()

  const save = useMutation({
    mutationFn: (input: StockItemInput) =>
      editing ? stockItemApi.adjust(editing.sku, input.onHand) : stockItemApi.register(input),
    onSuccess: (item) => {
      toast.success(`Giacenza ${item.sku} ${editing ? 'rettificata' : 'registrata'}`)
      return queryClient.invalidateQueries({ queryKey: ['stock-items', 'ddd'] })
    },
  })

  const openForm = (item?: StockItem) => {
    setEditing(item)
    setFormOpen(true)
  }
  const columns = useMemo(() => stockItemColumns(openForm), [])

  return (
    <section className="space-y-3" aria-labelledby="stock-items-title">
      <div className="flex items-center justify-between gap-2">
        <h2 id="stock-items-title" className="text-lg font-semibold">
          Giacenze
        </h2>
        <Button variant="outline" onClick={() => openForm()}>
          <Plus /> Nuova giacenza
        </Button>
      </div>
      <ErrorBanner error={query.error} title="Caricamento delle giacenze non riuscito" />
      <DataTable
        columns={columns}
        data={query.data?.items ?? []}
        getRowId={(item) => item.sku}
        isLoading={query.isPending}
        isRefreshing={query.isPlaceholderData}
        columnClassNames={{ actions: 'w-10 text-right' }}
        emptyMessage="Nessuna giacenza: registrane una per poter prenotare."
      />
      <DataTablePagination
        page={page}
        size={size}
        totalPages={query.data?.totalPages ?? 0}
        totalElements={query.data?.totalElements ?? 0}
        onPageChange={onPageChange}
        onSizeChange={onSizeChange}
      />
      <StockItemFormDialog
        open={formOpen}
        onOpenChange={setFormOpen}
        stockItem={editing}
        onSubmit={(input) => save.mutateAsync(input)}
      />
    </section>
  )
}
