import { config } from '@/lib/config'

/** Violazione di un vincolo Bean Validation, nel formato di quarkus-hibernate-validator. */
export interface FieldViolation {
  /** Nome del campo, già ripulito dal prefisso del metodo (es. `create.request.sku` -> `sku`). */
  field: string
  message: string
}

/** Errore HTTP del backend, normalizzato a partire da ErrorResponse o dal ViolationReport di Quarkus. */
export class ApiError extends Error {
  readonly status: number
  readonly code: string
  readonly violations: FieldViolation[]

  constructor(status: number, code: string, message: string, violations: FieldViolation[] = []) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.code = code
    this.violations = violations
  }
}

type QueryValue = string | number | boolean | null | undefined

export function buildQuery(params: object): string {
  const search = new URLSearchParams()
  for (const [key, value] of Object.entries(params) as Array<[string, QueryValue]>) {
    if (value === undefined || value === null || value === '') continue
    search.set(key, String(value))
  }
  const query = search.toString()
  return query ? `?${query}` : ''
}

export function apiUrl(path: string, params?: object): string {
  return `${config.apiBaseUrl}${path}${params ? buildQuery(params) : ''}`
}

/** Il path di una violazione è `metodo.parametro.campo`: per il form interessa solo l'ultimo segmento. */
function fieldName(path: string): string {
  const segments = path.split('.')
  return segments[segments.length - 1] ?? path
}

export async function toApiError(response: Response): Promise<ApiError> {
  let body: unknown = null
  try {
    body = await response.json()
  } catch {
    // corpo vuoto o non JSON
  }

  if (body && typeof body === 'object') {
    const b = body as Record<string, unknown>
    if (Array.isArray(b.violations)) {
      const violations = (b.violations as Array<{ field?: string; message?: string }>).map((v) => ({
        field: fieldName(v.field ?? ''),
        message: v.message ?? 'valore non valido',
      }))
      const message = violations.map((v) => `${v.field}: ${v.message}`).join('; ')
      return new ApiError(response.status, 'VALIDATION_ERROR', message || 'Richiesta non valida', violations)
    }
    if (typeof b.message === 'string') {
      return new ApiError(response.status, typeof b.code === 'string' ? b.code : 'ERROR', b.message)
    }
  }
  return new ApiError(response.status, 'HTTP_ERROR', `HTTP ${response.status} ${response.statusText}`.trim())
}

export interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'
  body?: unknown
  /** Parametri in querystring: undefined, null e stringa vuota vengono omessi. */
  params?: object
  signal?: AbortSignal
}

export async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { method = 'GET', body, params, signal } = options
  let response: Response
  try {
    response = await fetch(apiUrl(path, params), {
      method,
      signal,
      headers: {
        Accept: 'application/json',
        ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}),
      },
      body: body !== undefined ? JSON.stringify(body) : undefined,
    })
  } catch (error) {
    if (error instanceof DOMException && error.name === 'AbortError') throw error
    throw new ApiError(0, 'NETWORK_ERROR', `Backend non raggiungibile (${config.apiBaseUrl})`)
  }

  if (!response.ok) throw await toApiError(response)
  if (response.status === 204) return undefined as T
  return (await response.json()) as T
}

export function errorMessage(error: unknown): string {
  if (error instanceof Error) return error.message
  return String(error)
}
