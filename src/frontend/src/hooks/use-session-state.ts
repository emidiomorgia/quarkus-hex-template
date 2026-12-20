import { useEffect, useState } from 'react'

/** Come useState, ma persistito in sessionStorage: sopravvive alla navigazione e al refresh della pagina. */
export function useSessionState<T>(key: string, initial: T) {
  const [value, setValue] = useState<T>(() => {
    try {
      const stored = sessionStorage.getItem(key)
      return stored ? (JSON.parse(stored) as T) : initial
    } catch {
      return initial
    }
  })

  useEffect(() => {
    try {
      sessionStorage.setItem(key, JSON.stringify(value))
    } catch {
      // storage pieno o non disponibile: lo stato resta solo in memoria
    }
  }, [key, value])

  return [value, setValue] as const
}
