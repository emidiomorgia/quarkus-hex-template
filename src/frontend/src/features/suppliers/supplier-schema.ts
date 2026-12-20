import { z } from 'zod'
import type { Supplier, SupplierInput } from '@/lib/api/types'

/** Le categorie si inseriscono separate da virgola; duplicati e spazi vengono rimossi. */
export function parseCategories(value: string): string[] {
  const categories = value
    .split(',')
    .map((category) => category.trim())
    .filter((category) => category !== '')
  return [...new Set(categories)]
}

/** Vincoli di CreateSupplierRequest/ReplaceSupplierRequest. */
export const supplierFormSchema = z.object({
  code: z
    .string()
    .trim()
    .min(1, 'Obbligatorio')
    .max(32, 'Massimo 32 caratteri')
    .regex(/^[A-Za-z0-9_-]+$/, 'Solo lettere, cifre, - e _'),
  name: z.string().trim().min(1, 'Obbligatoria').max(200, 'Massimo 200 caratteri'),
  email: z.string().trim().min(1, 'Obbligatoria').max(254, 'Massimo 254 caratteri').pipe(z.email('Email non valida')),
  country: z
    .string()
    .trim()
    .regex(/^[A-Za-z]{2}$/, 'Codice ISO di 2 lettere (es. IT)'),
  categories: z
    .string()
    .refine((value) => parseCategories(value).length <= 20, 'Massimo 20 categorie')
    .refine((value) => parseCategories(value).every((c) => c.length <= 100), 'Ogni categoria al massimo 100 caratteri'),
  active: z.boolean(),
})

export type SupplierFormValues = z.infer<typeof supplierFormSchema>

export const emptySupplierForm: SupplierFormValues = {
  code: '',
  name: '',
  email: '',
  country: 'IT',
  categories: '',
  active: true,
}

export function toSupplierFormValues(supplier: Supplier): SupplierFormValues {
  return {
    code: supplier.code,
    name: supplier.name,
    email: supplier.email,
    country: supplier.country,
    categories: supplier.categories.join(', '),
    active: supplier.active,
  }
}

export function toSupplierInput(values: SupplierFormValues): SupplierInput {
  return {
    code: values.code.trim(),
    name: values.name.trim(),
    email: values.email.trim(),
    country: values.country.trim().toUpperCase(),
    categories: parseCategories(values.categories),
    active: values.active,
  }
}
