import { describe, expect, it } from 'vitest'
import { emptyProductForm, productFormSchema, toProductInput } from '@/features/products/product-schema'
import { parseCategories, supplierFormSchema, toSupplierInput } from '@/features/suppliers/supplier-schema'

describe('product form', () => {
  const valid = { ...emptyProductForm, sku: 'SKU-1', name: 'Tastiera', category: 'peripherals', price: '89,90' }

  it('accetta la virgola decimale e converte nei tipi del backend', () => {
    const values = productFormSchema.parse(valid)
    expect(toProductInput(values)).toEqual({
      sku: 'SKU-1',
      name: 'Tastiera',
      description: null,
      category: 'peripherals',
      price: 89.9,
      stock: 0,
      active: true,
    })
  })

  it.each([
    ['sku', 'SKU 1'],
    ['price', '1.234'],
    ['price', '-1'],
    ['stock', '1.5'],
    ['name', '  '],
  ])('rifiuta %s = %j', (field, value) => {
    const result = productFormSchema.safeParse({ ...valid, [field]: value })
    expect(result.success).toBe(false)
    expect(result.error?.issues[0]?.path).toEqual([field])
  })
})

describe('supplier form', () => {
  it('normalizza categorie e paese', () => {
    const values = supplierFormSchema.parse({
      code: 'SUP-1',
      name: 'Periferiche Srl',
      email: 'ordini@periferiche.it',
      country: 'it',
      categories: 'audio, peripherals,, audio ',
      active: true,
    })
    expect(toSupplierInput(values)).toMatchObject({ country: 'IT', categories: ['audio', 'peripherals'] })
  })

  it('rifiuta email non valide e paesi non ISO', () => {
    const result = supplierFormSchema.safeParse({
      code: 'SUP-1',
      name: 'X',
      email: 'non-una-email',
      country: 'ITA',
      categories: '',
      active: true,
    })
    expect(result.error?.issues.map((issue) => issue.path[0]).sort()).toEqual(['country', 'email'])
  })

  it('parseCategories scarta vuoti e duplicati', () => {
    expect(parseCategories(' a , b,a,, ')).toEqual(['a', 'b'])
  })
})
