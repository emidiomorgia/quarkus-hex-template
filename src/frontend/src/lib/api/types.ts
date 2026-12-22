/**
 * Sezioni del backend: bloccante (`/api/v1`), reattiva (`/api/v1/reactive`) e DDD + CQS (`/api/v1/ddd`).
 */
export type Mode = 'imperative' | 'reactive' | 'ddd'

/** Le due sezioni che implementano gli stessi use case; quella DDD ha pagine proprie. */
export const MODES: Array<Exclude<Mode, 'ddd'>> = ['imperative', 'reactive']

export const modeLabels: Record<Mode, string> = {
  imperative: 'Imperativo',
  reactive: 'Reattivo',
  ddd: 'DDD + CQS',
}

export function apiPrefix(mode: Mode): string {
  return mode === 'imperative' ? '/api/v1' : `/api/v1/${mode}`
}

export type SortDirection = 'asc' | 'desc'

export interface PagedResponse<T> {
  items: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface PageRequest<TSort extends string> {
  page: number
  size: number
  sort: TSort
  direction: SortDirection
}

// --------------------------------------------------------------- Product (PostgreSQL)

export interface Product {
  id: number
  sku: string
  name: string
  description: string | null
  category: string
  price: number
  stock: number
  active: boolean
  createdAt: string
  updatedAt: string
}

export type ProductInput = Omit<Product, 'id' | 'createdAt' | 'updatedAt'>

export type ProductSort = 'name' | 'price' | 'sku' | 'createdAt'

export interface ProductFilters {
  name?: string
  category?: string
  minPrice?: string
  maxPrice?: string
  active?: boolean
}

// --------------------------------------------------------------- Supplier (MongoDB)

export interface Supplier {
  id: string
  code: string
  name: string
  email: string
  country: string
  categories: string[]
  active: boolean
  createdAt: string
  updatedAt: string
}

export type SupplierInput = Omit<Supplier, 'id' | 'createdAt' | 'updatedAt'>

export type SupplierSort = 'name' | 'code' | 'createdAt'

export interface SupplierFilters {
  name?: string
  country?: string
  category?: string
  active?: boolean
}

// --------------------------------------------------------------- Category insights (multithreading)

export interface CategoryInsights {
  category: string
  statistics: {
    productCount: number
    activeCount: number
    averagePrice: number | null
    minPrice: number | null
    maxPrice: number | null
    totalStock: number
  }
  demandSimulation: {
    iterations: number
    expectedDailyDemand: number
    standardDeviation: number
    stockoutProbability: number
  }
  timings: {
    statisticsMillis: number
    simulationMillis: number
    totalMillis: number
  }
}

// --------------------------------------------------------------- Prenotazioni e giacenze (DDD + CQS)

export interface Reservation {
  id: string
  sku: string
  productName: string
  customerCode: string
  quantity: number
  note: string | null
  createdAt: string
  updatedAt: string
}

/** SKU e cliente si inviano solo in creazione: dopo sono immutabili. */
export type ReservationInput = Pick<Reservation, 'sku' | 'customerCode' | 'quantity' | 'note'>

export type ReservationSort = 'createdAt' | 'sku' | 'customerCode' | 'quantity'

export interface ReservationFilters {
  sku?: string
  customerCode?: string
}

export interface StockItem {
  sku: string
  productName: string
  onHand: number
  allocated: number
  available: number
  createdAt: string
  updatedAt: string
}

export type StockItemInput = Pick<StockItem, 'sku' | 'productName' | 'onHand'>
