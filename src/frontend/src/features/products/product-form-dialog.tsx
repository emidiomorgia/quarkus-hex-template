import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { Controller, useForm } from 'react-hook-form'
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
import { Textarea } from '@/components/ui/textarea'
import { ErrorBanner, FormField } from '@/features/crud/crud-components'
import { applyApiError } from '@/features/crud/form-errors'
import {
  emptyProductForm,
  productFormSchema,
  toProductFormValues,
  toProductInput,
  type ProductFormValues,
} from '@/features/products/product-schema'
import type { Product, ProductInput } from '@/lib/api/types'

interface ProductFormDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  /** Prodotto da modificare; assente in creazione. */
  product?: Product
  onSubmit: (input: ProductInput) => Promise<unknown>
}

/**
 * Il form è un componente a parte: DialogContent lo monta a ogni apertura, così parte sempre dai valori
 * dell'elemento selezionato (o vuoto) senza reset in un effect.
 */
export function ProductFormDialog({ open, onOpenChange, product, onSubmit }: ProductFormDialogProps) {
  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-h-[90dvh] overflow-y-auto sm:max-w-xl">
        <ProductFormBody product={product} onSubmit={onSubmit} onClose={() => onOpenChange(false)} />
      </DialogContent>
    </Dialog>
  )
}

function ProductFormBody({
  product,
  onSubmit,
  onClose,
}: Pick<ProductFormDialogProps, 'product' | 'onSubmit'> & { onClose: () => void }) {
  const editing = product !== undefined
  const [submitError, setSubmitError] = useState<unknown>(null)
  const form = useForm<ProductFormValues>({
    resolver: zodResolver(productFormSchema),
    defaultValues: product ? toProductFormValues(product) : emptyProductForm,
  })
  const {
    register,
    control,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = form

  const submit = handleSubmit(async (values) => {
    setSubmitError(null)
    try {
      await onSubmit(toProductInput(values))
      onClose()
    } catch (error) {
      if (!applyApiError(form, error, 'sku')) setSubmitError(error)
    }
  })

  return (
    <>
      <DialogHeader>
        <DialogTitle>{editing ? `Modifica ${product.sku}` : 'Nuovo prodotto'}</DialogTitle>
        <DialogDescription>
          {editing
            ? 'Sostituisce interamente il prodotto (PUT).'
            : 'Crea un prodotto (POST); la creazione pubblica anche l’evento ProductCreated su Kafka.'}
        </DialogDescription>
      </DialogHeader>

      <form id="product-form" onSubmit={submit} noValidate className="grid gap-4 sm:grid-cols-2">
        <FormField label="SKU" htmlFor="sku" error={errors.sku?.message}>
          <Input id="sku" autoComplete="off" aria-invalid={!!errors.sku} {...register('sku')} />
        </FormField>
        <FormField label="Categoria" htmlFor="category" error={errors.category?.message}>
          <Input id="category" autoComplete="off" aria-invalid={!!errors.category} {...register('category')} />
        </FormField>
        <FormField label="Nome" htmlFor="name" error={errors.name?.message} className="sm:col-span-2">
          <Input id="name" aria-invalid={!!errors.name} {...register('name')} />
        </FormField>
        <FormField
          label="Descrizione"
          htmlFor="description"
          error={errors.description?.message}
          className="sm:col-span-2"
        >
          <Textarea id="description" rows={3} aria-invalid={!!errors.description} {...register('description')} />
        </FormField>
        <FormField label="Prezzo (€)" htmlFor="price" error={errors.price?.message}>
          <Input id="price" inputMode="decimal" aria-invalid={!!errors.price} {...register('price')} />
        </FormField>
        <FormField label="Quantità disponibile" htmlFor="stock" error={errors.stock?.message}>
          <Input id="stock" inputMode="numeric" aria-invalid={!!errors.stock} {...register('stock')} />
        </FormField>
        <div className="flex items-center gap-3 sm:col-span-2">
          <Controller
            control={control}
            name="active"
            render={({ field }) => <Switch id="active" checked={field.value} onCheckedChange={field.onChange} />}
          />
          <label htmlFor="active" className="text-sm">
            Prodotto vendibile (attivo)
          </label>
        </div>
      </form>

      <ErrorBanner error={submitError} />

      <DialogFooter>
        <Button type="button" variant="outline" onClick={onClose} disabled={isSubmitting}>
          Annulla
        </Button>
        <Button type="submit" form="product-form" disabled={isSubmitting}>
          {isSubmitting ? 'Salvataggio…' : editing ? 'Salva' : 'Crea'}
        </Button>
      </DialogFooter>
    </>
  )
}
