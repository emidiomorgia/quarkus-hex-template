import { ApiError, apiUrl, request, toApiError } from '@/lib/api/http'
import { readNdjson } from '@/lib/api/ndjson'
import {
  apiPrefix,
  type CategoryInsights,
  type Mode,
  type PagedResponse,
  type PageRequest,
  type Product,
  type ProductFilters,
  type ProductInput,
  type ProductSort,
  type Reservation,
  type ReservationFilters,
  type ReservationInput,
  type ReservationSort,
  type StockItem,
  type StockItemInput,
  type Supplier,
  type SupplierFilters,
  type SupplierInput,
  type SupplierSort,
} from '@/lib/api/types'

/**
 * Client CRUD generico: product e supplier espongono gli stessi verbi, sia nella versione bloccante
 * sia in quella reattiva; cambia solo il prefisso del path.
 */
export interface CrudApi<T, TId, TInput, TFilters, TSort extends string> {
  search(filters: TFilters, page: PageRequest<TSort>, signal?: AbortSignal): Promise<PagedResponse<T>>
  getById(id: TId): Promise<T>
  create(input: TInput): Promise<T>
  replace(id: TId, input: TInput): Promise<T>
  patch(id: TId, changes: Partial<TInput>): Promise<T>
  remove(id: TId): Promise<void>
  /** Solo reattivo: `GET /stream` in NDJSON, stessi filtri e ordinamento della ricerca, senza paginazione. */
  stream(filters: TFilters, sort: Omit<PageRequest<TSort>, 'page' | 'size'>, signal?: AbortSignal): AsyncGenerator<T>
}

function crudApi<T, TId extends string | number, TInput, TFilters extends object, TSort extends string>(
  mode: Mode,
  resource: string,
): CrudApi<T, TId, TInput, TFilters, TSort> {
  const base = `${apiPrefix(mode)}/${resource}`
  return {
    search: (filters, page, signal) => request<PagedResponse<T>>(base, { params: { ...filters, ...page }, signal }),
    getById: (id) => request<T>(`${base}/${encodeURIComponent(id)}`),
    create: (input) => request<T>(base, { method: 'POST', body: input }),
    replace: (id, input) => request<T>(`${base}/${encodeURIComponent(id)}`, { method: 'PUT', body: input }),
    patch: (id, changes) => request<T>(`${base}/${encodeURIComponent(id)}`, { method: 'PATCH', body: changes }),
    remove: (id) => request<void>(`${base}/${encodeURIComponent(id)}`, { method: 'DELETE' }),
    async *stream(filters, sort, signal) {
      const response = await fetch(apiUrl(`${base}/stream`, { ...filters, ...sort }), {
        headers: { Accept: 'application/x-ndjson' },
        signal,
      }).catch((error: unknown) => {
        if (error instanceof DOMException && error.name === 'AbortError') throw error
        throw new ApiError(0, 'NETWORK_ERROR', 'Backend non raggiungibile')
      })
      if (!response.ok) throw await toApiError(response)
      if (!response.body) return
      yield* readNdjson<T>(response.body)
    },
  }
}

export type ProductApi = CrudApi<Product, number, ProductInput, ProductFilters, ProductSort>
export type SupplierApi = CrudApi<Supplier, string, SupplierInput, SupplierFilters, SupplierSort>

export const productApi = (mode: Mode): ProductApi =>
  crudApi<Product, number, ProductInput, ProductFilters, ProductSort>(mode, 'products')

export const supplierApi = (mode: Mode): SupplierApi =>
  crudApi<Supplier, string, SupplierInput, SupplierFilters, SupplierSort>(mode, 'suppliers')

export type ReservationApi = CrudApi<Reservation, string, ReservationInput, ReservationFilters, ReservationSort>

export const reservationApi: ReservationApi = {
  ...crudApi<Reservation, string, ReservationInput, ReservationFilters, ReservationSort>('ddd', 'reservations'),
  // PUT accetta solo i campi modificabili: SKU e cliente non cambiano dopo la creazione
  replace: (id, { quantity, note }) =>
    request<Reservation>(`${apiPrefix('ddd')}/reservations/${encodeURIComponent(id)}`, {
      method: 'PUT',
      body: { quantity, note },
    }),
}

const stockItemsPath = `${apiPrefix('ddd')}/stock-items`

export const stockItemApi = {
  search: (params: { page: number; size: number }, signal?: AbortSignal) =>
    request<PagedResponse<StockItem>>(stockItemsPath, { params, signal }),
  register: (input: StockItemInput) => request<StockItem>(stockItemsPath, { method: 'POST', body: input }),
  adjust: (sku: string, onHand: number) =>
    request<StockItem>(`${stockItemsPath}/${encodeURIComponent(sku)}`, { method: 'PATCH', body: { onHand } }),
}

export function getCategoryInsights(
  mode: Mode,
  category: string,
  simulations: number,
  signal?: AbortSignal,
): Promise<CategoryInsights> {
  return request<CategoryInsights>(`${apiPrefix(mode)}/category-insights/${encodeURIComponent(category)}`, {
    params: { simulations },
    signal,
  })
}

export type HealthStatus = 'UP' | 'DOWN'

export interface HealthReport {
  status: HealthStatus
  checks: Array<{ name: string; status: HealthStatus; data?: Record<string, unknown> }>
}

/** `/q/health` risponde 503 con lo stesso corpo quando un check è DOWN: non è un errore di rete. */
export async function getHealth(signal?: AbortSignal): Promise<HealthReport> {
  const response = await fetch(apiUrl('/q/health'), { headers: { Accept: 'application/json' }, signal })
  if (response.ok || response.status === 503) return (await response.json()) as HealthReport
  throw await toApiError(response)
}
