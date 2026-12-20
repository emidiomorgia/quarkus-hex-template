import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { ProductsPage } from '@/features/products/products-page'
import type { PagedResponse, Product } from '@/lib/api/types'
import { jsonResponse, mockFetch, renderWithProviders } from '@/test/utils'

const keyboard: Product = {
  id: 1,
  sku: 'SKU-0001',
  name: 'Tastiera meccanica',
  description: 'Layout ITA',
  category: 'peripherals',
  price: 89.9,
  stock: 25,
  active: true,
  createdAt: '2026-12-19T10:15:30Z',
  updatedAt: '2026-12-19T10:15:30Z',
}

const page = (items: Product[]): PagedResponse<Product> => ({
  items,
  page: 0,
  size: 10,
  totalElements: items.length,
  totalPages: 1,
})

describe('ProductsPage', () => {
  it('carica la prima pagina dal path della modalità e mostra le righe', async () => {
    const fetch = mockFetch(() => jsonResponse(page([keyboard])))
    renderWithProviders(<ProductsPage mode="reactive" />)

    expect(await screen.findByText('Tastiera meccanica')).toBeInTheDocument()
    const url = new URL(String(fetch.mock.calls[0]![0]))
    expect(url.pathname).toBe('/api/v1/reactive/products')
    expect(Object.fromEntries(url.searchParams)).toEqual({ page: '0', size: '10', sort: 'name', direction: 'asc' })
    // lo stream NDJSON è disponibile solo nella versione reattiva
    expect(screen.getByRole('button', { name: /stream ndjson/i })).toBeInTheDocument()
  })

  it('applica il filtro per nome e l’ordinamento lato server', async () => {
    const user = userEvent.setup()
    const fetch = mockFetch(() => jsonResponse(page([keyboard])))
    renderWithProviders(<ProductsPage mode="imperative" />)
    await screen.findByText('Tastiera meccanica')
    expect(screen.queryByRole('button', { name: /stream ndjson/i })).not.toBeInTheDocument()

    await user.type(screen.getByLabelText('Nome contiene'), 'tast')
    await waitFor(() => {
      const last = new URL(String(fetch.mock.calls.at(-1)![0]))
      expect(last.searchParams.get('name')).toBe('tast')
    })

    await user.click(screen.getByRole('button', { name: /prezzo/i }))
    await waitFor(() => {
      const last = new URL(String(fetch.mock.calls.at(-1)![0]))
      expect(last.searchParams.get('sort')).toBe('price')
      expect(last.searchParams.get('direction')).toBe('asc')
    })
  })

  it('crea un prodotto e mostra sul campo il conflitto di SKU restituito dal backend', async () => {
    const user = userEvent.setup()
    const posted: unknown[] = []
    mockFetch((_url, init) => {
      if (init?.method === 'POST') {
        posted.push(JSON.parse(String(init.body)))
        return jsonResponse({ status: 409, code: 'DUPLICATE_SKU', message: 'SKU SKU-0001 già esistente' }, 409)
      }
      return jsonResponse(page([keyboard]))
    })
    renderWithProviders(<ProductsPage mode="imperative" />)
    await screen.findByText('Tastiera meccanica')

    await user.click(screen.getByRole('button', { name: /nuovo prodotto/i }))
    const dialog = await screen.findByRole('dialog')
    await user.type(within(dialog).getByLabelText('SKU'), 'SKU-0001')
    await user.type(within(dialog).getByLabelText('Nome'), 'Mouse')
    await user.type(within(dialog).getByLabelText('Categoria'), 'peripherals')
    await user.type(within(dialog).getByLabelText('Prezzo (€)'), '19,90')
    await user.click(within(dialog).getByRole('button', { name: 'Crea' }))

    expect(await within(dialog).findByText('SKU SKU-0001 già esistente')).toBeInTheDocument()
    expect(posted).toEqual([
      {
        sku: 'SKU-0001',
        name: 'Mouse',
        description: null,
        category: 'peripherals',
        price: 19.9,
        stock: 0,
        active: true,
      },
    ])
  })

  it('mostra gli errori di validazione del form senza chiamare il backend', async () => {
    const user = userEvent.setup()
    const fetch = mockFetch(() => jsonResponse(page([])))
    renderWithProviders(<ProductsPage mode="imperative" />)
    expect(await screen.findByText(/nessun prodotto/i)).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: /nuovo prodotto/i }))
    const dialog = await screen.findByRole('dialog')
    await user.click(within(dialog).getByRole('button', { name: 'Crea' }))

    expect(await within(dialog).findAllByText('Obbligatorio')).toHaveLength(2)
    expect(fetch.mock.calls.every(([, init]) => (init as RequestInit | undefined)?.method !== 'POST')).toBe(true)
  })
})
