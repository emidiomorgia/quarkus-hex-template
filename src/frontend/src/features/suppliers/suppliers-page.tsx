import { Filter, Plus, X } from 'lucide-react'
import { useMemo, useState } from 'react'
import { ConfirmDeleteDialog } from '@/components/confirm-delete-dialog'
import { DataTable } from '@/components/data-table/data-table'
import { DataTablePagination } from '@/components/data-table/data-table-pagination'
import { PageHeader } from '@/components/page-header'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { ActiveFilterSelect, ErrorBanner, FilterField } from '@/features/crud/crud-components'
import { StreamSheet } from '@/features/crud/stream-sheet'
import { useCrudList } from '@/features/crud/use-crud-list'
import {
  supplierColumnClassNames,
  supplierColumns,
  supplierDataColumns,
  supplierSortable,
} from '@/features/suppliers/supplier-columns'
import { SupplierFormDialog } from '@/features/suppliers/supplier-form-dialog'
import { supplierApi } from '@/lib/api/resources'
import {
  apiPrefix,
  type Mode,
  type Supplier,
  type SupplierFilters,
  type SupplierInput,
  type SupplierSort,
} from '@/lib/api/types'
import { cn } from '@/lib/utils'

const emptyFilters: SupplierFilters = {}

// Il backend accetta solo codici paese completi (2 lettere): un valore parziale non filtra.
const isCountry = (value: string | undefined) => !!value && /^[A-Za-z]{2}$/.test(value)

function normalizeFilters(filters: SupplierFilters): SupplierFilters {
  return { ...filters, country: isCountry(filters.country) ? filters.country : undefined }
}

function countFilters(filters: SupplierFilters): number {
  return Object.values(filters).filter((value) => value !== undefined && value !== '').length
}

/** CRUD dei fornitori su MongoDB, uguale per la versione bloccante e reattiva del backend. */
export function SuppliersPage({ mode }: { mode: Mode }) {
  const api = useMemo(() => supplierApi(mode), [mode])
  const list = useCrudList<Supplier, string, SupplierInput, SupplierFilters, SupplierSort>({
    mode,
    resource: 'suppliers',
    api,
    initialFilters: emptyFilters,
    initialSort: { field: 'name', direction: 'asc' },
    describe: (supplier) => `Fornitore ${supplier.code}`,
    normalizeFilters,
  })
  const { filters, setFilters, query } = list

  const [formOpen, setFormOpen] = useState(false)
  const [editing, setEditing] = useState<Supplier | undefined>()
  const [deleting, setDeleting] = useState<Supplier | undefined>()
  const [filtersOpen, setFiltersOpen] = useState(false)

  const patchMutate = list.patch.mutate
  const columns = useMemo(
    () =>
      supplierColumns({
        onEdit: (supplier) => {
          setEditing(supplier)
          setFormOpen(true)
        },
        onToggleActive: (supplier) => patchMutate({ id: supplier.id, changes: { active: !supplier.active } }),
        onDelete: setDeleting,
      }),
    [patchMutate],
  )

  const update = (changes: Partial<SupplierFilters>) => setFilters((current) => ({ ...current, ...changes }))
  const activeFilters = countFilters(filters)
  const countryInvalid = !!filters.country && !isCountry(filters.country)
  const pageData = query.data

  return (
    <div className="space-y-4">
      <PageHeader
        title="Fornitori"
        description="CRUD su MongoDB: ricerca con filtri, ordinamento e paginazione lato server; l'id è un ObjectId."
        mode={mode}
        resource="suppliers"
        actions={
          <>
            {mode === 'reactive' && (
              <StreamSheet
                title="Stream dei fornitori"
                description="Il backend emette un fornitore per riga (Multi → NDJSON) con i filtri e l'ordinamento correnti, senza paginazione."
                endpoint={`${apiPrefix(mode)}/suppliers/stream`}
                columns={supplierDataColumns}
                getRowId={(supplier) => supplier.id}
                open={(signal) =>
                  api.stream(list.appliedFilters, { sort: list.sort.field, direction: list.sort.direction }, signal)
                }
              />
            )}
            <Button
              onClick={() => {
                setEditing(undefined)
                setFormOpen(true)
              }}
            >
              <Plus /> Nuovo fornitore
            </Button>
          </>
        }
      />

      <Card className="py-3 sm:py-4">
        <CardContent className="space-y-3 px-3 sm:px-4">
          <div className="flex items-center justify-between gap-2 md:hidden">
            <Button variant="outline" size="sm" onClick={() => setFiltersOpen((v) => !v)} aria-expanded={filtersOpen}>
              <Filter /> Filtri{activeFilters > 0 && ` (${activeFilters})`}
            </Button>
            {activeFilters > 0 && (
              <Button variant="ghost" size="sm" onClick={() => setFilters(emptyFilters)}>
                <X /> Azzera
              </Button>
            )}
          </div>
          <div
            className={cn(
              'grid grid-cols-1 gap-3 sm:grid-cols-2 md:grid-cols-4 lg:grid-cols-[2fr_1fr_1.5fr_1fr_auto] lg:items-end',
              !filtersOpen && 'hidden md:grid',
            )}
          >
            <FilterField label="Nome contiene" htmlFor="filter-name">
              <Input
                id="filter-name"
                placeholder="es. periferiche"
                value={filters.name ?? ''}
                onChange={(e) => update({ name: e.target.value })}
              />
            </FilterField>
            <FilterField label="Paese" htmlFor="filter-country">
              <Input
                id="filter-country"
                placeholder="IT"
                maxLength={2}
                className="uppercase"
                aria-invalid={countryInvalid}
                value={filters.country ?? ''}
                onChange={(e) => update({ country: e.target.value.toUpperCase() })}
              />
            </FilterField>
            <FilterField label="Categoria fornita" htmlFor="filter-category">
              <Input
                id="filter-category"
                placeholder="es. audio"
                value={filters.category ?? ''}
                onChange={(e) => update({ category: e.target.value })}
              />
            </FilterField>
            <FilterField label="Stato" htmlFor="filter-active">
              <ActiveFilterSelect id="filter-active" value={filters.active} onChange={(active) => update({ active })} />
            </FilterField>
            <Button
              variant="ghost"
              className="hidden md:inline-flex"
              disabled={activeFilters === 0}
              onClick={() => setFilters(emptyFilters)}
            >
              <X /> Azzera
            </Button>
          </div>
        </CardContent>
      </Card>

      <ErrorBanner error={query.error} title="Ricerca non riuscita" />

      <DataTable
        columns={columns}
        data={pageData?.items ?? []}
        getRowId={(supplier) => supplier.id}
        isLoading={query.isPending}
        isRefreshing={query.isPlaceholderData}
        sortable={supplierSortable}
        sort={list.sort}
        onSortChange={list.setSort}
        columnClassNames={supplierColumnClassNames}
        skeletonRows={list.size > 10 ? 10 : list.size}
        emptyMessage={activeFilters > 0 ? 'Nessun fornitore corrisponde ai filtri.' : 'Nessun fornitore: creane uno.'}
      />

      <DataTablePagination
        page={list.page}
        size={list.size}
        totalPages={pageData?.totalPages ?? 0}
        totalElements={pageData?.totalElements ?? 0}
        onPageChange={list.setPage}
        onSizeChange={list.setSize}
      />

      <SupplierFormDialog
        open={formOpen}
        onOpenChange={setFormOpen}
        supplier={editing}
        onSubmit={(input) =>
          editing ? list.replace.mutateAsync({ id: editing.id, input }) : list.create.mutateAsync(input)
        }
      />

      <ConfirmDeleteDialog
        open={deleting !== undefined}
        onOpenChange={(open) => !open && setDeleting(undefined)}
        title={`Eliminare ${deleting?.code ?? ''}?`}
        description={`Il fornitore "${deleting?.name ?? ''}" verrà eliminato definitivamente (DELETE).`}
        pending={list.remove.isPending}
        onConfirm={() =>
          deleting &&
          list.remove.mutate(
            { id: deleting.id, label: `Fornitore ${deleting.code}` },
            { onSettled: () => setDeleting(undefined) },
          )
        }
      />
    </div>
  )
}
