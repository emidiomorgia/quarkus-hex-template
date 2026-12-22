import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { ReservationsPage } from '@/features/reservations/reservations-page'
import type { Reservation, StockItem } from '@/lib/api/types'
import { jsonResponse, mockFetch, renderWithProviders } from '@/test/utils'

const now = '2026-12-19T10:15:30Z'
const reservation: Reservation = {
  id: '6f1c2a4e-0000-4000-8000-000000000001',
  sku: 'SKU-1',
  productName: 'Mouse',
  customerCode: 'CUST-1',
  quantity: 10,
  note: null,
  createdAt: now,
  updatedAt: now,
}
const stock = (allocated: number): StockItem => ({
  sku: 'SKU-1',
  productName: 'Mouse',
  onHand: 100,
  allocated,
  available: 100 - allocated,
  createdAt: now,
  updatedAt: now,
})
const page = (items: unknown[]) =>
  jsonResponse({ items, page: 0, size: 10, totalElements: items.length, totalPages: 1 })

/** Backend finto: ogni scrittura riuscita cambia anche la giacenza, come fa il domain event. */
function backend(write: (url: URL, init: RequestInit) => Response, allocatedAfterWrite = 10) {
  let allocated = 10
  return mockFetch((url, init) => {
    if (init?.method && init.method !== 'GET') {
      const response = write(url, init)
      if (response.ok) allocated = allocatedAfterWrite
      return response
    }
    return url.pathname.endsWith('/stock-items') ? page([stock(allocated)]) : page([reservation])
  })
}

const stockPanel = () => screen.getByRole('region', { name: 'Giacenze' })

describe('ReservationsPage', () => {
  it('dopo la creazione ricarica anche le giacenze', async () => {
    const user = userEvent.setup()
    const posted: unknown[] = []
    backend((_url, init) => {
      posted.push(JSON.parse(String(init.body)))
      return jsonResponse(reservation, 201)
    }, 33)
    renderWithProviders(<ReservationsPage />)
    expect(await screen.findByText('CUST-1')).toBeInTheDocument()
    expect(await within(stockPanel()).findByText('90')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: /nuova prenotazione/i }))
    const dialog = await screen.findByRole('dialog')
    await user.type(within(dialog).getByLabelText('SKU'), 'SKU-1')
    await user.type(within(dialog).getByLabelText('Codice cliente'), 'CUST-2')
    await user.clear(within(dialog).getByLabelText('Quantità'))
    await user.type(within(dialog).getByLabelText('Quantità'), '23')
    await user.click(within(dialog).getByRole('button', { name: 'Crea' }))

    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
    expect(posted).toEqual([{ sku: 'SKU-1', customerCode: 'CUST-2', quantity: 23, note: null }])
    expect(await within(stockPanel()).findByText('67')).toBeInTheDocument()
  })

  it('mostra nel form la regola di dominio violata (422)', async () => {
    const user = userEvent.setup()
    backend(() =>
      jsonResponse({ status: 422, code: 'CUSTOMER_SHARE_EXCEEDED', message: 'can reserve at most 50 units' }, 422),
    )
    renderWithProviders(<ReservationsPage />)
    await user.click(await screen.findByRole('button', { name: 'Modifica SKU-1 di CUST-1' }))
    const dialog = await screen.findByRole('dialog')
    await user.click(within(dialog).getByRole('button', { name: 'Salva' }))

    expect(await within(dialog).findByText('Regola di dominio violata')).toBeInTheDocument()
    expect(within(dialog).getByText('can reserve at most 50 units')).toBeInTheDocument()
  })

  it('in modifica invia solo quantità e nota', async () => {
    const user = userEvent.setup()
    const fetch = backend(() => jsonResponse(reservation))
    renderWithProviders(<ReservationsPage />)
    await user.click(await screen.findByRole('button', { name: 'Modifica SKU-1 di CUST-1' }))
    const dialog = await screen.findByRole('dialog')
    expect(within(dialog).getByLabelText('SKU')).toHaveAttribute('readonly')
    await user.click(within(dialog).getByRole('button', { name: 'Salva' }))

    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
    const [url, init] = fetch.mock.calls.find(([, options]) => options?.method === 'PUT')!
    expect(new URL(String(url)).pathname).toBe(`/api/v1/ddd/reservations/${reservation.id}`)
    expect(JSON.parse(String(init!.body))).toEqual({ quantity: 10, note: null })
  })

  it('elimina dopo conferma e libera la giacenza', async () => {
    const user = userEvent.setup()
    backend(() => jsonResponse(null, 204), 0)
    renderWithProviders(<ReservationsPage />)
    await user.click(await screen.findByRole('button', { name: 'Elimina SKU-1 di CUST-1' }))
    await user.click(within(await screen.findByRole('alertdialog')).getByRole('button', { name: 'Elimina' }))

    await waitFor(() => expect(within(stockPanel()).getByText('0')).toBeInTheDocument())
  })
})
