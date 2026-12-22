import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useMemo, useState } from 'react'
import { toast } from 'sonner'
import type { SortState } from '@/components/data-table/data-table'
import { useDebouncedValue } from '@/hooks/use-debounced-value'
import { errorMessage } from '@/lib/api/http'
import type { CrudApi } from '@/lib/api/resources'
import type { Mode } from '@/lib/api/types'

interface UseCrudListOptions<T, TId, TInput, TFilters, TSort extends string> {
  mode: Mode
  resource: string
  api: CrudApi<T, TId, TInput, TFilters, TSort>
  initialFilters: TFilters
  initialSort: SortState<TSort>
  /** Etichetta di un elemento per i messaggi (es. lo SKU). */
  describe: (item: T) => string
  /** Scarta i valori che il backend rifiuterebbe con 400 mentre l'utente sta ancora scrivendo. */
  normalizeFilters?: (filters: TFilters) => TFilters
  /** Altre risorse che il backend modifica insieme a questa: le loro query si ricaricano dopo ogni mutation. */
  relatedResources?: string[]
}

/**
 * Stato e operazioni di una pagina CRUD: filtri (con debounce), paginazione e ordinamento lato server,
 * query di ricerca e mutation con invalidazione della lista e notifiche.
 */
export function useCrudList<T, TId, TInput, TFilters, TSort extends string>({
  mode,
  resource,
  api,
  initialFilters,
  initialSort,
  describe,
  normalizeFilters = (filters) => filters,
  relatedResources = [],
}: UseCrudListOptions<T, TId, TInput, TFilters, TSort>) {
  const queryClient = useQueryClient()
  const [filters, setFilters] = useState<TFilters>(initialFilters)
  const [page, setPage] = useState(0)
  const [size, setSize] = useState(10)
  const [sort, setSort] = useState<SortState<TSort>>(initialSort)

  const debounced = useDebouncedValue(filters)
  // useMemo: i filtri normalizzati devono restare stabili tra un render e l'altro (finiscono nella query key)
  const debouncedFilters = useMemo(() => normalizeFilters(debounced), [debounced]) // eslint-disable-line react-hooks/exhaustive-deps
  // Un cambio di filtri riparte dalla prima pagina (aggiornamento durante il render, senza effect).
  const filtersKey = JSON.stringify(debouncedFilters)
  const [lastFiltersKey, setLastFiltersKey] = useState(filtersKey)
  if (filtersKey !== lastFiltersKey) {
    setLastFiltersKey(filtersKey)
    setPage(0)
  }

  const listKey = [resource, mode] as const
  const query = useQuery({
    queryKey: [...listKey, 'search', debouncedFilters, page, size, sort],
    queryFn: ({ signal }) =>
      api.search(debouncedFilters, { page, size, sort: sort.field, direction: sort.direction }, signal),
    placeholderData: keepPreviousData,
  })

  const invalidate = () =>
    Promise.all(
      [listKey, ...relatedResources.map((name) => [name, mode])].map((queryKey) =>
        queryClient.invalidateQueries({ queryKey }),
      ),
    )

  const create = useMutation({
    mutationFn: (input: TInput) => api.create(input),
    onSuccess: (item) => {
      toast.success(`${describe(item)} creato`)
      return invalidate()
    },
  })

  const replace = useMutation({
    mutationFn: ({ id, input }: { id: TId; input: TInput }) => api.replace(id, input),
    onSuccess: (item) => {
      toast.success(`${describe(item)} aggiornato`)
      return invalidate()
    },
  })

  const patch = useMutation({
    mutationFn: ({ id, changes }: { id: TId; changes: Partial<TInput> }) => api.patch(id, changes),
    onSuccess: (item) => {
      toast.success(`${describe(item)} aggiornato (PATCH)`)
      return invalidate()
    },
    onError: (error) => toast.error(errorMessage(error)),
  })

  const remove = useMutation({
    mutationFn: (item: { id: TId; label: string }) => api.remove(item.id),
    onSuccess: (_, item) => {
      toast.success(`${item.label} eliminato`)
      return invalidate()
    },
    onError: (error) => toast.error(errorMessage(error)),
  })

  return {
    filters,
    setFilters,
    /** Filtri effettivamente applicati alla query (dopo il debounce): usati anche dallo stream. */
    appliedFilters: debouncedFilters,
    page,
    setPage,
    size,
    setSize: (value: number) => {
      setSize(value)
      setPage(0)
    },
    sort,
    setSort: (value: SortState<TSort>) => {
      setSort(value)
      setPage(0)
    },
    query,
    create,
    replace,
    patch,
    remove,
  }
}
