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
import { Textarea } from '@/components/ui/textarea'
import { ErrorBanner, FormField } from '@/features/crud/crud-components'
import { applyApiError } from '@/features/crud/form-errors'
import {
  reservationFormSchema,
  toReservationFormValues,
  toReservationInput,
  type ReservationFormValues,
} from '@/features/reservations/reservation-schema'
import { ApiError } from '@/lib/api/http'
import type { Reservation, ReservationInput } from '@/lib/api/types'

interface ReservationFormDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  /** Prenotazione da modificare; assente in creazione. */
  reservation?: Reservation
  /** SKU proposti nel campo (giacenze già caricate). */
  skus: string[]
  onSubmit: (input: ReservationInput) => Promise<unknown>
}

export function ReservationFormDialog({ open, onOpenChange, ...props }: ReservationFormDialogProps) {
  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-h-[90dvh] overflow-y-auto sm:max-w-xl">
        <ReservationFormBody {...props} onClose={() => onOpenChange(false)} />
      </DialogContent>
    </Dialog>
  )
}

function ReservationFormBody({
  reservation,
  skus,
  onSubmit,
  onClose,
}: Omit<ReservationFormDialogProps, 'open' | 'onOpenChange'> & { onClose: () => void }) {
  const editing = reservation !== undefined
  const [submitError, setSubmitError] = useState<unknown>(null)
  const form = useForm<ReservationFormValues>({
    resolver: zodResolver(reservationFormSchema),
    defaultValues: toReservationFormValues(reservation),
  })
  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = form

  const submit = handleSubmit(async (values) => {
    setSubmitError(null)
    try {
      await onSubmit(toReservationInput(values))
      onClose()
    } catch (error) {
      // Qui un 409 è una modifica concorrente, non un duplicato: non riguarda un campo
      const conflict = error instanceof ApiError && error.status === 409
      if (conflict || !applyApiError(form, error, 'sku')) setSubmitError(error)
    }
  })
  const ruleViolated = submitError instanceof ApiError && submitError.status === 422

  return (
    <>
      <DialogHeader>
        <DialogTitle>{editing ? 'Modifica prenotazione' : 'Nuova prenotazione'}</DialogTitle>
        <DialogDescription>
          {editing
            ? 'Sostituisce quantità e nota (PUT); SKU e cliente non sono modificabili.'
            : 'Crea la prenotazione (POST) e impegna la giacenza nella stessa transazione.'}
        </DialogDescription>
      </DialogHeader>

      <form id="reservation-form" onSubmit={submit} noValidate className="grid gap-4 sm:grid-cols-2">
        <FormField label="SKU" htmlFor="sku" error={errors.sku?.message}>
          <Input
            id="sku"
            list="reservation-skus"
            autoComplete="off"
            readOnly={editing}
            aria-invalid={!!errors.sku}
            {...register('sku')}
          />
          <datalist id="reservation-skus">
            {skus.map((sku) => (
              <option key={sku} value={sku} />
            ))}
          </datalist>
        </FormField>
        <FormField label="Codice cliente" htmlFor="customerCode" error={errors.customerCode?.message}>
          <Input
            id="customerCode"
            autoComplete="off"
            readOnly={editing}
            aria-invalid={!!errors.customerCode}
            {...register('customerCode')}
          />
        </FormField>
        <FormField
          label="Quantità"
          htmlFor="quantity"
          error={errors.quantity?.message}
          hint="Ogni cliente può prenotare solo una quota della giacenza fisica"
          className="sm:col-span-2"
        >
          <Input id="quantity" inputMode="numeric" aria-invalid={!!errors.quantity} {...register('quantity')} />
        </FormField>
        <FormField label="Nota" htmlFor="note" error={errors.note?.message} className="sm:col-span-2">
          <Textarea id="note" rows={2} aria-invalid={!!errors.note} {...register('note')} />
        </FormField>
      </form>

      <ErrorBanner error={submitError} title={ruleViolated ? 'Regola di dominio violata' : undefined} />

      <DialogFooter>
        <Button type="button" variant="outline" onClick={onClose} disabled={isSubmitting}>
          Annulla
        </Button>
        <Button type="submit" form="reservation-form" disabled={isSubmitting}>
          {isSubmitting ? 'Salvataggio…' : editing ? 'Salva' : 'Crea'}
        </Button>
      </DialogFooter>
    </>
  )
}
