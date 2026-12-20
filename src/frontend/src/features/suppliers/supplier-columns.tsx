import { createColumnHelper } from '@tanstack/react-table'
import type { DataTableColumns, DataTableFeatures } from '@/components/data-table/data-table'
import { Badge } from '@/components/ui/badge'
import { ActiveBadge, RowActions } from '@/features/crud/crud-components'
import type { Supplier, SupplierSort } from '@/lib/api/types'
import { formatDateTime } from '@/lib/format'

const helper = createColumnHelper<DataTableFeatures, Supplier>()

export const supplierDataColumns: DataTableColumns<Supplier> = helper.columns([
  helper.accessor('code', {
    header: 'Codice',
    cell: (info) => <span className="font-mono text-xs">{info.getValue()}</span>,
  }),
  helper.accessor('name', {
    header: 'Ragione sociale',
    cell: (info) => (
      <div className="max-w-64 min-w-32">
        <p className="truncate font-medium">{info.getValue()}</p>
        <p className="truncate text-xs text-muted-foreground">{info.row.original.email}</p>
      </div>
    ),
  }),
  helper.accessor('country', {
    header: 'Paese',
    cell: (info) => <Badge variant="outline">{info.getValue()}</Badge>,
  }),
  helper.accessor('categories', {
    header: 'Categorie',
    cell: (info) => (
      <div className="flex max-w-72 flex-wrap gap-1">
        {info.row.original.categories.map((category) => (
          <Badge key={category} variant="secondary">
            {category}
          </Badge>
        ))}
      </div>
    ),
  }),
  helper.accessor('active', { header: 'Stato', cell: (info) => <ActiveBadge active={info.getValue()} /> }),
  helper.accessor('createdAt', {
    header: 'Creato il',
    cell: (info) => <span className="whitespace-nowrap">{formatDateTime(info.getValue())}</span>,
  }),
])

export interface SupplierRowHandlers {
  onEdit: (supplier: Supplier) => void
  onToggleActive: (supplier: Supplier) => void
  onDelete: (supplier: Supplier) => void
}

export function supplierColumns(handlers: SupplierRowHandlers): DataTableColumns<Supplier> {
  return [
    ...supplierDataColumns,
    helper.display({
      id: 'actions',
      header: () => <span className="sr-only">Azioni</span>,
      cell: ({ row }) => (
        <RowActions
          label={row.original.code}
          active={row.original.active}
          onEdit={() => handlers.onEdit(row.original)}
          onToggleActive={() => handlers.onToggleActive(row.original)}
          onDelete={() => handlers.onDelete(row.original)}
        />
      ),
    }),
  ]
}

export const supplierSortable: Partial<Record<string, SupplierSort>> = {
  code: 'code',
  name: 'name',
  createdAt: 'createdAt',
}

export const supplierColumnClassNames: Record<string, string> = {
  country: 'hidden sm:table-cell',
  categories: 'hidden lg:table-cell',
  active: 'hidden md:table-cell',
  createdAt: 'hidden xl:table-cell',
  actions: 'w-10 text-right',
}
