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
  productColumnClassNames,
  productColumns,
  productDataColumns,
  productSortable,
} from '@/features/products/product-columns'
import { ProductFormDialog } from '@/features/products/product-form-dialog'
import { productApi } from '@/lib/api/resources'
import {
  apiPrefix,
  type Mode,
  type Product,
  type ProductFilters,
  type ProductInput,
  type ProductSort,
} from '@/lib/api/types'
import { cn } from '@/lib/utils'

const emptyFilters: ProductFilters = {}

const isAmount = (value: string | undefined) => !!value && /^\d+(\.\d+)?$/.test(value)

/** Un prezzo incompleto o non numerico (es. "12.") non viene inviato: il backend risponderebbe 400. */
function normalizeFilters(filters: ProductFilters): ProductFilters {
  return {
    ...filters,
    minPrice: isAmount(filters.minPrice) ? filters.minPrice : undefined,
    maxPrice: isAmount(filters.maxPrice) ? filters.maxPrice : undefined,
  }
}

function countFilters(filters: ProductFilters): number {
  return Object.values(filters).filter((value) => value !== undefined && value !== '').length
}

/** CRUD dei prodotti su PostgreSQL, uguale per la versione bloccante e reattiva del backend. */
export function ProductsPage({ mode }: { mode: Mode }) {
  const api = useMemo(() => productApi(mode), [mode])
  const list = useCrudList<Product, number, ProductInput, ProductFilters, ProductSort>({
    mode,
    resource: 'products',
    api,
    initialFilters: emptyFilters,
    initialSort: { field: 'name', direction: 'asc' },
    describe: (product) => `Prodotto ${product.sku}`,
    normalizeFilters,
  })
  const { filters, setFilters, query } = list

  const [formOpen, setFormOpen] = useState(false)
  const [editing, setEditing] = useState<Product | undefined>()
  const [deleting, setDeleting] = useState<Product | undefined>()
  const [filtersOpen, setFiltersOpen] = useState(false)

  const patchMutate = list.patch.mutate
  const columns = useMemo(
    () =>
      productColumns({
        onEdit: (product) => {
          setEditing(product)
          setFormOpen(true)
        },
        onToggleActive: (product) => patchMutate({ id: product.id, changes: { active: !product.active } }),
        onDelete: setDeleting,
      }),
    [patchMutate],
  )

  const update = (changes: Partial<ProductFilters>) => setFilters((current) => ({ ...current, ...changes }))
  const activeFilters = countFilters(filters)
  const pageData = query.data

  return (
    <div className="space-y-4">
      <PageHeader
        title="Prodotti"
        description="CRUD su PostgreSQL: ricerca con filtri, ordinamento e paginazione lato server."
        mode={mode}
        resource="products"
        actions={
          <>
            {mode === 'reactive' && (
              <StreamSheet
                title="Stream dei prodotti"
                description="Il backend emette un prodotto per riga (Multi → NDJSON) con i filtri e l'ordinamento correnti, senza paginazione."
                endpoint={`${apiPrefix(mode)}/products/stream`}
                columns={productDataColumns}
                getRowId={(product) => String(product.id)}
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
              <Plus /> Nuovo prodotto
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
              'grid grid-cols-1 gap-3 sm:grid-cols-2 md:grid-cols-3 lg:grid-cols-[2fr_1.5fr_1fr_1fr_1fr_auto] lg:items-end',
              !filtersOpen && 'hidden md:grid',
            )}
          >
            <FilterField label="Nome contiene" htmlFor="filter-name">
              <Input
                id="filter-name"
                placeholder="es. tastiera"
                value={filters.name ?? ''}
                onChange={(e) => update({ name: e.target.value })}
              />
            </FilterField>
            <FilterField label="Categoria" htmlFor="filter-category">
              <Input
                id="filter-category"
                placeholder="es. peripherals"
                value={filters.category ?? ''}
                onChange={(e) => update({ category: e.target.value })}
              />
            </FilterField>
            <FilterField label="Prezzo min" htmlFor="filter-min">
              <Input
                id="filter-min"
                inputMode="decimal"
                placeholder="0"
                value={filters.minPrice ?? ''}
                onChange={(e) => update({ minPrice: e.target.value.replace(',', '.') })}
              />
            </FilterField>
            <FilterField label="Prezzo max" htmlFor="filter-max">
              <Input
                id="filter-max"
                inputMode="decimal"
                placeholder="∞"
                value={filters.maxPrice ?? ''}
                onChange={(e) => update({ maxPrice: e.target.value.replace(',', '.') })}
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
        getRowId={(product) => String(product.id)}
        isLoading={query.isPending}
        isRefreshing={query.isPlaceholderData}
        sortable={productSortable}
        sort={list.sort}
        onSortChange={list.setSort}
        columnClassNames={productColumnClassNames}
        skeletonRows={list.size > 10 ? 10 : list.size}
        emptyMessage={activeFilters > 0 ? 'Nessun prodotto corrisponde ai filtri.' : 'Nessun prodotto: creane uno.'}
      />

      <DataTablePagination
        page={list.page}
        size={list.size}
        totalPages={pageData?.totalPages ?? 0}
        totalElements={pageData?.totalElements ?? 0}
        onPageChange={list.setPage}
        onSizeChange={list.setSize}
      />

      <ProductFormDialog
        open={formOpen}
        onOpenChange={setFormOpen}
        product={editing}
        onSubmit={(input) =>
          editing ? list.replace.mutateAsync({ id: editing.id, input }) : list.create.mutateAsync(input)
        }
      />

      <ConfirmDeleteDialog
        open={deleting !== undefined}
        onOpenChange={(open) => !open && setDeleting(undefined)}
        title={`Eliminare ${deleting?.sku ?? ''}?`}
        description={`Il prodotto "${deleting?.name ?? ''}" verrà eliminato definitivamente (DELETE).`}
        pending={list.remove.isPending}
        onConfirm={() =>
          deleting &&
          list.remove.mutate(
            { id: deleting.id, label: `Prodotto ${deleting.sku}` },
            { onSettled: () => setDeleting(undefined) },
          )
        }
      />
    </div>
  )
}
