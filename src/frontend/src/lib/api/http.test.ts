import { describe, expect, it } from 'vitest'
import { ApiError, buildQuery, request, toApiError } from '@/lib/api/http'
import { jsonResponse, mockFetch } from '@/test/utils'

describe('buildQuery', () => {
  it('omette valori vuoti e serializza booleani e numeri', () => {
    expect(buildQuery({ name: 'tast', category: '', active: false, minPrice: undefined, page: 0 })).toBe(
      '?name=tast&active=false&page=0',
    )
  })

  it('restituisce stringa vuota senza parametri', () => {
    expect(buildQuery({ name: undefined })).toBe('')
  })
})

describe('toApiError', () => {
  it('mappa il ViolationReport di Quarkus sui nomi dei campi', async () => {
    const error = await toApiError(
      jsonResponse(
        {
          title: 'Constraint Violation',
          status: 400,
          violations: [{ field: 'create.request.sku', message: 'must match "^[A-Za-z0-9_-]+$"' }],
        },
        400,
      ),
    )
    expect(error.status).toBe(400)
    expect(error.code).toBe('VALIDATION_ERROR')
    expect(error.violations).toEqual([{ field: 'sku', message: 'must match "^[A-Za-z0-9_-]+$"' }])
  })

  it('usa code e message di ErrorResponse', async () => {
    const error = await toApiError(
      jsonResponse({ status: 409, code: 'DUPLICATE_SKU', message: 'SKU SKU-1 already exists' }, 409),
    )
    expect(error).toMatchObject({ status: 409, code: 'DUPLICATE_SKU', message: 'SKU SKU-1 already exists' })
  })

  it('gestisce un corpo non JSON', async () => {
    const error = await toApiError(new Response('boom', { status: 500, statusText: 'Internal Server Error' }))
    expect(error.message).toBe('HTTP 500 Internal Server Error')
  })
})

describe('request', () => {
  it('invia JSON e restituisce undefined su 204', async () => {
    const fetch = mockFetch(() => new Response(null, { status: 204 }))
    await expect(request('/api/v1/products/1', { method: 'DELETE' })).resolves.toBeUndefined()
    expect(fetch).toHaveBeenCalledWith(
      'http://localhost:8080/api/v1/products/1',
      expect.objectContaining({ method: 'DELETE' }),
    )
  })

  it('trasforma un errore di rete in ApiError NETWORK_ERROR', async () => {
    mockFetch(() => {
      throw new TypeError('Failed to fetch')
    })
    const error = await request('/api/v1/products').catch((e: unknown) => e)
    expect(error).toBeInstanceOf(ApiError)
    expect((error as ApiError).code).toBe('NETWORK_ERROR')
  })
})
