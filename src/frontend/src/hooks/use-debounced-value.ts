import { useEffect, useState } from 'react'

/** Restituisce `value` solo dopo che è rimasto invariato per `delay` ms (per i filtri testuali). */
export function useDebouncedValue<T>(value: T, delay = 300): T {
  const [debounced, setDebounced] = useState(value)
  useEffect(() => {
    const timer = setTimeout(() => setDebounced(value), delay)
    return () => clearTimeout(timer)
  }, [value, delay])
  return debounced
}
