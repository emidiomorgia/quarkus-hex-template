import { z } from 'zod'
import type { Product, ProductInput } from '@/lib/api/types'

/**
 * Valori del form: tutti stringhe/booleani come gli input HTML; la conversione nei tipi del backend avviene
 * in {@link toProductInput}. I vincoli rispecchiano CreateProductRequest/ReplaceProductRequest.
 */
export const productFormSchema = z.object({
  sku: z
    .string()
    .trim()
    .min(1, 'Obbligatorio')
    .max(64, 'Massimo 64 caratteri')
    .regex(/^[A-Za-z0-9_-]+$/, 'Solo lettere, cifre, - e _'),
  name: z.string().trim().min(1, 'Obbligatorio').max(200, 'Massimo 200 caratteri'),
  description: z.string().max(2000, 'Massimo 2000 caratteri'),
  category: z.string().trim().min(1, 'Obbligatoria').max(100, 'Massimo 100 caratteri'),
  price: z
    .string()
    .trim()
    .regex(/^\d{1,10}([.,]\d{1,2})?$/, 'Importo non valido (massimo 2 decimali)'),
  stock: z.string().trim().regex(/^\d+$/, 'Intero maggiore o uguale a 0'),
  active: z.boolean(),
})

export type ProductFormValues = z.infer<typeof productFormSchema>

export const emptyProductForm: ProductFormValues = {
  sku: '',
  name: '',
  description: '',
  category: '',
  price: '',
  stock: '0',
  active: true,
}

export function toProductFormValues(product: Product): ProductFormValues {
  return {
    sku: product.sku,
    name: product.name,
    description: product.description ?? '',
    category: product.category,
    price: String(product.price),
    stock: String(product.stock),
    active: product.active,
  }
}

export function toProductInput(values: ProductFormValues): ProductInput {
  const description = values.description.trim()
  return {
    sku: values.sku.trim(),
    name: values.name.trim(),
    description: description === '' ? null : description,
    category: values.category.trim(),
    price: Number(values.price.replace(',', '.')),
    stock: Number.parseInt(values.stock, 10),
    active: values.active,
  }
}
