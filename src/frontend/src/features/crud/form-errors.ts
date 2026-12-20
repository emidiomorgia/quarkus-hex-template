import type { FieldValues, Path, UseFormReturn } from 'react-hook-form'
import { ApiError } from '@/lib/api/http'

/**
 * Riporta sui campi del form gli errori del backend: le violazioni Bean Validation (400) sul campo
 * corrispondente, il conflitto di unicità (409) sul campo chiave. Restituisce true se l'errore è stato
 * assegnato ad almeno un campo; altrimenti il chiamante lo mostra come errore generale.
 */
export function applyApiError<T extends FieldValues>(
  form: UseFormReturn<T>,
  error: unknown,
  uniqueField: Path<T>,
): boolean {
  if (!(error instanceof ApiError)) return false
  const fields = Object.keys(form.getValues())

  if (error.status === 409) {
    form.setError(uniqueField, { type: 'server', message: error.message })
    return true
  }

  let assigned = false
  for (const violation of error.violations) {
    if (fields.includes(violation.field)) {
      form.setError(violation.field as Path<T>, { type: 'server', message: violation.message })
      assigned = true
    }
  }
  return assigned
}
