/** Le due implementazioni del backend: bloccante (`/api/v1`) e reattiva (`/api/v1/reactive`). */
export type Mode = 'imperative' | 'reactive'

export const MODES: Mode[] = ['imperative', 'reactive']

export const modeLabels: Record<Mode, string> = {
  imperative: 'Imperativo',
  reactive: 'Reattivo',
}

export function apiPrefix(mode: Mode): string {
  return mode === 'reactive' ? '/api/v1/reactive' : '/api/v1'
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
