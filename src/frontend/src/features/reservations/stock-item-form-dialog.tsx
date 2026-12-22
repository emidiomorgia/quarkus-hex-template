import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Button } from '@/components/ui/button'
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { Input } from '@/components/ui/input'
import { ErrorBanner, FormField } from '@/features/crud/crud-components'
import { applyApiError } from '@/features/crud/form-errors'
import {
  stockItemFormSchema,
  toStockItemInput,
  type StockItemFormValues,
} from '@/features/reservations/reservation-schema'
import { ApiError } from '@/lib/api/http'
import type { StockItem, StockItemInput } from '@/lib/api/types'

interface StockItemFormDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  /** Giacenza da rettificare; assente alla registrazione di un nuovo SKU. */
  stockItem?: StockItem
  onSubmit: (input: StockItemInput) => Promise<unknown>
}

export function StockItemFormDialog({ open, onOpenChange, ...props }: StockItemFormDialogProps) {
  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-h-[90dvh] overflow-y-auto">
        <StockItemFormBody {...props} onClose={() => onOpenChange(false)} />
      </DialogContent>
    </Dialog>
  )
}

function StockItemFormBody({
  stockItem,
  onSubmit,
  onClose,
}: Omit<StockItemFormDialogProps, 'open' | 'onOpenChange'> & { onClose: () => void }) {
  const editing = stockItem !== undefined
  const [submitError, setSubmitError] = useState<unknown>(null)
  const form = useForm<StockItemFormValues>({
    resolver: zodResolver(stockItemFormSchema),
    defaultValues: {
      sku: stockItem?.sku ?? '',
      productName: stockItem?.productName ?? '',
      onHand: String(stockItem?.onHand ?? 100),
    },
  })
  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = form

  const submit = handleSubmit(async (values) => {
    setSubmitError(null)
    try {
      await onSubmit(toStockItemInput(values))
      onClose()
    } catch (error) {
      // In rettifica un 409 è una modifica concorrente; in registrazione è lo SKU duplicato
      const concurrent = editing && error instanceof ApiError && error.status === 409
      if (concurrent || !applyApiError(form, error, 'sku')) setSubmitError(error)
    }
  })
  const ruleViolated = submitError instanceof ApiError && submitError.status === 422

  return (
    <>
      <DialogHeader>
        <DialogTitle>{editing ? `Rettifica ${stockItem.sku}` : 'Nuova giacenza'}</DialogTitle>
        <DialogDescription>
          {editing
            ? `Modifica la giacenza fisica (PATCH); non può scendere sotto la quantità impegnata (${stockItem.allocated}).`
            : 'Registra la giacenza iniziale di uno SKU (POST).'}
        </DialogDescription>
      </DialogHeader>

      <form id="stock-item-form" onSubmit={submit} noValidate className="grid gap-4">
        <FormField label="SKU" htmlFor="stock-sku" error={errors.sku?.message}>
          <Input
            id="stock-sku"
            autoComplete="off"
            readOnly={editing}
            aria-invalid={!!errors.sku}
            {...register('sku')}
          />
        </FormField>
        <FormField label="Prodotto" htmlFor="stock-name" error={errors.productName?.message}>
          <Input id="stock-name" readOnly={editing} aria-invalid={!!errors.productName} {...register('productName')} />
        </FormField>
        <FormField label="Giacenza fisica" htmlFor="stock-on-hand" error={errors.onHand?.message}>
          <Input id="stock-on-hand" inputMode="numeric" aria-invalid={!!errors.onHand} {...register('onHand')} />
        </FormField>
      </form>

      <ErrorBanner error={submitError} title={ruleViolated ? 'Regola di dominio violata' : undefined} />

      <DialogFooter>
        <Button type="button" variant="outline" onClick={onClose} disabled={isSubmitting}>
          Annulla
        </Button>
        <Button type="submit" form="stock-item-form" disabled={isSubmitting}>
          {isSubmitting ? 'Salvataggio…' : editing ? 'Salva' : 'Registra'}
        </Button>
      </DialogFooter>
    </>
  )
}
