import { createColumnHelper } from '@tanstack/react-table'
import { Pencil, Trash2 } from 'lucide-react'
import type { DataTableColumns, DataTableFeatures } from '@/components/data-table/data-table'
import { Button } from '@/components/ui/button'
import type { Reservation, ReservationSort, StockItem } from '@/lib/api/types'
import { formatDateTime, formatInteger } from '@/lib/format'

const reservation = createColumnHelper<DataTableFeatures, Reservation>()

export function reservationColumns(handlers: {
  onEdit: (reservation: Reservation) => void
  onDelete: (reservation: Reservation) => void
}): DataTableColumns<Reservation> {
  return reservation.columns([
    reservation.accessor('sku', {
      header: 'SKU',
      cell: (info) => (
        <div className="max-w-56">
          <p className="font-mono text-xs">{info.getValue()}</p>
          <p className="truncate text-xs text-muted-foreground">{info.row.original.productName}</p>
        </div>
      ),
    }),
    reservation.accessor('customerCode', { header: 'Cliente' }),
    reservation.accessor('quantity', {
      header: 'Quantità',
      cell: (info) => <span className="tabular-nums">{formatInteger(info.getValue())}</span>,
    }),
    reservation.accessor('note', {
      header: 'Nota',
      cell: (info) => <p className="max-w-48 truncate">{info.getValue() ?? '—'}</p>,
    }),
    reservation.accessor('createdAt', {
      header: 'Creata il',
      cell: (info) => <span className="whitespace-nowrap">{formatDateTime(info.getValue())}</span>,
    }),
    reservation.display({
      id: 'actions',
      header: () => <span className="sr-only">Azioni</span>,
      cell: ({ row }) => {
        const label = `${row.original.sku} di ${row.original.customerCode}`
        return (
          <div className="flex justify-end gap-1">
            <Button
              variant="ghost"
              size="icon-sm"
              aria-label={`Modifica ${label}`}
              onClick={() => handlers.onEdit(row.original)}
            >
              <Pencil />
            </Button>
            <Button
              variant="ghost"
              size="icon-sm"
              aria-label={`Elimina ${label}`}
              onClick={() => handlers.onDelete(row.original)}
            >
              <Trash2 />
            </Button>
          </div>
        )
      },
    }),
  ])
}

export const reservationSortable: Partial<Record<string, ReservationSort>> = {
  sku: 'sku',
  customerCode: 'customerCode',
  quantity: 'quantity',
  createdAt: 'createdAt',
}

export const reservationColumnClassNames: Record<string, string> = {
  note: 'hidden lg:table-cell',
  createdAt: 'hidden md:table-cell',
  actions: 'w-20 text-right',
}

const stockItem = createColumnHelper<DataTableFeatures, StockItem>()

const quantity = (value: number) => <span className="tabular-nums">{formatInteger(value)}</span>

export function stockItemColumns(onAdjust: (item: StockItem) => void): DataTableColumns<StockItem> {
  return stockItem.columns([
    stockItem.accessor('sku', {
      header: 'SKU',
      cell: (info) => (
        <div className="max-w-56">
          <p className="font-mono text-xs">{info.getValue()}</p>
          <p className="truncate text-xs text-muted-foreground">{info.row.original.productName}</p>
        </div>
      ),
    }),
    stockItem.accessor('onHand', { header: 'Fisica', cell: (info) => quantity(info.getValue()) }),
    stockItem.accessor('allocated', { header: 'Impegnata', cell: (info) => quantity(info.getValue()) }),
    stockItem.accessor('available', {
      header: 'Disponibile',
      cell: (info) => <span className="font-medium">{quantity(info.getValue())}</span>,
    }),
    stockItem.display({
      id: 'actions',
      header: () => <span className="sr-only">Azioni</span>,
      cell: ({ row }) => (
        <Button
          variant="ghost"
          size="icon-sm"
          aria-label={`Rettifica ${row.original.sku}`}
          onClick={() => onAdjust(row.original)}
        >
          <Pencil />
        </Button>
      ),
    }),
  ])
}
