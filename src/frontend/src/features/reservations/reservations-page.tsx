import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { Plus } from 'lucide-react'
import { useMemo, useState } from 'react'
import { ConfirmDeleteDialog } from '@/components/confirm-delete-dialog'
import { DataTable } from '@/components/data-table/data-table'
import { DataTablePagination } from '@/components/data-table/data-table-pagination'
import { PageHeader } from '@/components/page-header'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { ErrorBanner, FilterField } from '@/features/crud/crud-components'
import { useCrudList } from '@/features/crud/use-crud-list'
import {
  reservationColumnClassNames,
  reservationColumns,
  reservationSortable,
} from '@/features/reservations/reservation-columns'
import { ReservationFlow } from '@/features/reservations/reservation-flow'
import { ReservationFormDialog } from '@/features/reservations/reservation-form-dialog'
import { StockItemsPanel } from '@/features/reservations/stock-items-panel'
import { reservationApi, stockItemApi } from '@/lib/api/resources'
import type { Reservation, ReservationFilters, ReservationInput, ReservationSort } from '@/lib/api/types'

const emptyFilters: ReservationFilters = {}
const relatedResources = ['stock-items']

/** Sezione DDD + CQS: prenotazioni (primo aggregato) e giacenze (secondo, aggiornato dai domain event). */
export function ReservationsPage() {
  const list = useCrudList<Reservation, string, ReservationInput, ReservationFilters, ReservationSort>({
    mode: 'ddd',
    resource: 'reservations',
    api: reservationApi,
    initialFilters: emptyFilters,
    initialSort: { field: 'createdAt', direction: 'desc' },
    describe: (reservation) => `Prenotazione ${reservation.sku} di ${reservation.customerCode}:`,
    relatedResources,
  })
  const { filters, setFilters, query } = list

  const [stockPage, setStockPage] = useState(0)
  const [stockSize, setStockSize] = useState(10)
  const stockItems = useQuery({
    queryKey: ['stock-items', 'ddd', stockPage, stockSize],
    queryFn: ({ signal }) => stockItemApi.search({ page: stockPage, size: stockSize }, signal),
    placeholderData: keepPreviousData,
  })

  const [formOpen, setFormOpen] = useState(false)
  const [editing, setEditing] = useState<Reservation | undefined>()
  const [deleting, setDeleting] = useState<Reservation | undefined>()

  const openForm = (reservation?: Reservation) => {
    setEditing(reservation)
    setFormOpen(true)
  }
  const columns = useMemo(() => reservationColumns({ onEdit: openForm, onDelete: setDeleting }), [])
  const filtered = !!filters.sku || !!filters.customerCode

  return (
    <div className="space-y-6">
      <PageHeader
        title="Prenotazioni"
        description="Due aggregati, command e query su bus asincrono, domain event nella stessa transazione."
        mode="ddd"
        resource="reservations"
        actions={
          <Button onClick={() => openForm()}>
            <Plus /> Nuova prenotazione
          </Button>
        }
      />

      <ReservationFlow />

      <div className="grid gap-6 xl:grid-cols-[3fr_2fr]">
        <section className="min-w-0 space-y-3" aria-label="Elenco prenotazioni">
          <div className="grid gap-3 sm:grid-cols-2">
            <FilterField label="SKU contiene" htmlFor="filter-sku">
              <Input
                id="filter-sku"
                value={filters.sku ?? ''}
                onChange={(e) => setFilters((current) => ({ ...current, sku: e.target.value }))}
              />
            </FilterField>
            <FilterField label="Cliente contiene" htmlFor="filter-customer">
              <Input
                id="filter-customer"
                value={filters.customerCode ?? ''}
                onChange={(e) => setFilters((current) => ({ ...current, customerCode: e.target.value }))}
              />
            </FilterField>
          </div>
          <ErrorBanner error={query.error} title="Ricerca non riuscita" />
          <DataTable
            columns={columns}
            data={query.data?.items ?? []}
            getRowId={(reservation) => reservation.id}
            isLoading={query.isPending}
            isRefreshing={query.isPlaceholderData}
            sortable={reservationSortable}
            sort={list.sort}
            onSortChange={list.setSort}
            columnClassNames={reservationColumnClassNames}
            emptyMessage={
              filtered ? 'Nessuna prenotazione corrisponde ai filtri.' : 'Nessuna prenotazione: creane una.'
            }
          />
          <DataTablePagination
            page={list.page}
            size={list.size}
            totalPages={query.data?.totalPages ?? 0}
            totalElements={query.data?.totalElements ?? 0}
            onPageChange={list.setPage}
            onSizeChange={list.setSize}
          />
        </section>

        <div className="min-w-0">
          <StockItemsPanel
            query={stockItems}
            page={stockPage}
            size={stockSize}
            onPageChange={setStockPage}
            onSizeChange={(size) => {
              setStockSize(size)
              setStockPage(0)
            }}
          />
        </div>
      </div>

      <ReservationFormDialog
        open={formOpen}
        onOpenChange={setFormOpen}
        reservation={editing}
        skus={stockItems.data?.items.map((item) => item.sku) ?? []}
        onSubmit={(input) =>
          editing ? list.replace.mutateAsync({ id: editing.id, input }) : list.create.mutateAsync(input)
        }
      />

      <ConfirmDeleteDialog
        open={deleting !== undefined}
        onOpenChange={(open) => !open && setDeleting(undefined)}
        title="Eliminare la prenotazione?"
        description={`${deleting?.quantity ?? 0} unità di ${deleting?.sku ?? ''} torneranno disponibili (DELETE).`}
        pending={list.remove.isPending}
        onConfirm={() =>
          deleting &&
          list.remove.mutate(
            { id: deleting.id, label: `Prenotazione ${deleting.sku} di ${deleting.customerCode}:` },
            { onSettled: () => setDeleting(undefined) },
          )
        }
      />
    </div>
  )
}
