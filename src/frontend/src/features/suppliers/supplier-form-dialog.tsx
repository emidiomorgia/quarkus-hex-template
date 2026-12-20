import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { Controller, useForm, useWatch } from 'react-hook-form'
import { Badge } from '@/components/ui/badge'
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
import { Switch } from '@/components/ui/switch'
import { ErrorBanner, FormField } from '@/features/crud/crud-components'
import { applyApiError } from '@/features/crud/form-errors'
import {
  emptySupplierForm,
  parseCategories,
  supplierFormSchema,
  toSupplierFormValues,
  toSupplierInput,
  type SupplierFormValues,
} from '@/features/suppliers/supplier-schema'
import type { Supplier, SupplierInput } from '@/lib/api/types'

interface SupplierFormDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  supplier?: Supplier
  onSubmit: (input: SupplierInput) => Promise<unknown>
}

/**
 * Il form è un componente a parte: DialogContent lo monta a ogni apertura, così parte sempre dai valori
 * dell'elemento selezionato (o vuoto) senza reset in un effect.
 */
export function SupplierFormDialog({ open, onOpenChange, supplier, onSubmit }: SupplierFormDialogProps) {
  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-h-[90dvh] overflow-y-auto sm:max-w-xl">
        <SupplierFormBody supplier={supplier} onSubmit={onSubmit} onClose={() => onOpenChange(false)} />
      </DialogContent>
    </Dialog>
  )
}

function SupplierFormBody({
  supplier,
  onSubmit,
  onClose,
}: Pick<SupplierFormDialogProps, 'supplier' | 'onSubmit'> & { onClose: () => void }) {
  const editing = supplier !== undefined
  const [submitError, setSubmitError] = useState<unknown>(null)
  const form = useForm<SupplierFormValues>({
    resolver: zodResolver(supplierFormSchema),
    defaultValues: supplier ? toSupplierFormValues(supplier) : emptySupplierForm,
  })
  const {
    register,
    control,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = form
  const categories = parseCategories(useWatch({ control, name: 'categories' }) ?? '')

  const submit = handleSubmit(async (values) => {
    setSubmitError(null)
    try {
      await onSubmit(toSupplierInput(values))
      onClose()
    } catch (error) {
      if (!applyApiError(form, error, 'code')) setSubmitError(error)
    }
  })

  return (
    <>
      <DialogHeader>
        <DialogTitle>{editing ? `Modifica ${supplier.code}` : 'Nuovo fornitore'}</DialogTitle>
        <DialogDescription>
          {editing ? 'Sostituisce interamente il documento del fornitore (PUT).' : 'Crea un fornitore (POST).'}
        </DialogDescription>
      </DialogHeader>

      <form id="supplier-form" onSubmit={submit} noValidate className="grid gap-4 sm:grid-cols-2">
        <FormField label="Codice" htmlFor="code" error={errors.code?.message}>
          <Input id="code" autoComplete="off" aria-invalid={!!errors.code} {...register('code')} />
        </FormField>
        <FormField label="Paese" htmlFor="country" error={errors.country?.message} hint="ISO 3166-1 alpha-2">
          <Input
            id="country"
            maxLength={2}
            className="uppercase"
            aria-invalid={!!errors.country}
            {...register('country')}
          />
        </FormField>
        <FormField label="Ragione sociale" htmlFor="name" error={errors.name?.message} className="sm:col-span-2">
          <Input id="name" aria-invalid={!!errors.name} {...register('name')} />
        </FormField>
        <FormField label="Email" htmlFor="email" error={errors.email?.message} className="sm:col-span-2">
          <Input id="email" type="email" aria-invalid={!!errors.email} {...register('email')} />
        </FormField>
        <FormField
          label="Categorie fornite"
          htmlFor="categories"
          error={errors.categories?.message}
          hint="Separate da virgola, es. peripherals, audio"
          className="sm:col-span-2"
        >
          <Input id="categories" aria-invalid={!!errors.categories} {...register('categories')} />
        </FormField>
        {categories.length > 0 && (
          <div className="flex flex-wrap gap-1 sm:col-span-2">
            {categories.map((category) => (
              <Badge key={category} variant="secondary">
                {category}
              </Badge>
            ))}
          </div>
        )}
        <div className="flex items-center gap-3 sm:col-span-2">
          <Controller
            control={control}
            name="active"
            render={({ field }) => <Switch id="active" checked={field.value} onCheckedChange={field.onChange} />}
          />
          <label htmlFor="active" className="text-sm">
            Fornitore attivo
          </label>
        </div>
      </form>

      <ErrorBanner error={submitError} />

      <DialogFooter>
        <Button type="button" variant="outline" onClick={onClose} disabled={isSubmitting}>
          Annulla
        </Button>
        <Button type="submit" form="supplier-form" disabled={isSubmitting}>
          {isSubmitting ? 'Salvataggio…' : editing ? 'Salva' : 'Crea'}
        </Button>
      </DialogFooter>
    </>
  )
}
