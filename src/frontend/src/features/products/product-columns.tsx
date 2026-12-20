import { createColumnHelper } from '@tanstack/react-table'
import type { DataTableColumns, DataTableFeatures } from '@/components/data-table/data-table'
import { ActiveBadge, RowActions } from '@/features/crud/crud-components'
import type { Product, ProductSort } from '@/lib/api/types'
import { formatCurrency, formatDateTime, formatInteger } from '@/lib/format'

const helper = createColumnHelper<DataTableFeatures, Product>()

/** Colonne dati, condivise da lista e stream. */
export const productDataColumns: DataTableColumns<Product> = helper.columns([
  helper.accessor('sku', {
    header: 'SKU',
    cell: (info) => <span className="font-mono text-xs">{info.getValue()}</span>,
  }),
  helper.accessor('name', {
    header: 'Nome',
    cell: (info) => (
      <div className="max-w-64 min-w-32">
        <p className="truncate font-medium">{info.getValue()}</p>
        {info.row.original.description && (
          <p className="truncate text-xs text-muted-foreground">{info.row.original.description}</p>
        )}
      </div>
    ),
  }),
  helper.accessor('category', { header: 'Categoria' }),
  helper.accessor('price', {
    header: 'Prezzo',
    cell: (info) => <span className="tabular-nums">{formatCurrency(info.getValue())}</span>,
  }),
  helper.accessor('stock', {
    header: 'Stock',
    cell: (info) => <span className="tabular-nums">{formatInteger(info.getValue())}</span>,
  }),
  helper.accessor('active', { header: 'Stato', cell: (info) => <ActiveBadge active={info.getValue()} /> }),
  helper.accessor('createdAt', {
    header: 'Creato il',
    cell: (info) => <span className="whitespace-nowrap">{formatDateTime(info.getValue())}</span>,
  }),
])

export interface ProductRowHandlers {
  onEdit: (product: Product) => void
  onToggleActive: (product: Product) => void
  onDelete: (product: Product) => void
}

export function productColumns(handlers: ProductRowHandlers): DataTableColumns<Product> {
  return [
    ...productDataColumns,
    helper.display({
      id: 'actions',
      header: () => <span className="sr-only">Azioni</span>,
      cell: ({ row }) => (
        <RowActions
          label={row.original.sku}
          active={row.original.active}
          onEdit={() => handlers.onEdit(row.original)}
          onToggleActive={() => handlers.onToggleActive(row.original)}
          onDelete={() => handlers.onDelete(row.original)}
        />
      ),
    }),
  ]
}

export const productSortable: Partial<Record<string, ProductSort>> = {
  sku: 'sku',
  name: 'name',
  price: 'price',
  createdAt: 'createdAt',
}

/** Su phone restano SKU/nome/prezzo/azioni; tablet aggiunge stato e stock; desktop tutto. */
export const productColumnClassNames: Record<string, string> = {
  category: 'hidden lg:table-cell',
  stock: 'hidden md:table-cell',
  active: 'hidden md:table-cell',
  createdAt: 'hidden xl:table-cell',
  actions: 'w-10 text-right',
}
