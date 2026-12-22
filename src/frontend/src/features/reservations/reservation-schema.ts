import { z } from 'zod'
import type { Reservation, ReservationInput, StockItemInput } from '@/lib/api/types'

const code = z
  .string()
  .trim()
  .min(1, 'Obbligatorio')
  .max(64, 'Massimo 64 caratteri')
  .regex(/^[A-Za-z0-9_-]+$/, 'Solo lettere, cifre, - e _')

/** Il backend usa interi a 32 bit. */
const MAX_INT = 2_147_483_647
const integer = (min: number, message: string) =>
  z
    .string()
    .trim()
    .regex(/^\d+$/, message)
    .refine((value) => Number(value) >= min && Number(value) <= MAX_INT, message)

/** Quota per cliente e disponibilità non si controllano qui: sono regole di dominio, le verifica il backend. */
export const reservationFormSchema = z.object({
  sku: code,
  customerCode: code,
  quantity: integer(1, 'Intero maggiore di 0'),
  note: z.string().max(500, 'Massimo 500 caratteri'),
})

export type ReservationFormValues = z.infer<typeof reservationFormSchema>

export const toReservationFormValues = (reservation?: Reservation): ReservationFormValues => ({
  sku: reservation?.sku ?? '',
  customerCode: reservation?.customerCode ?? '',
  quantity: reservation ? String(reservation.quantity) : '1',
  note: reservation?.note ?? '',
})

export const toReservationInput = (values: ReservationFormValues): ReservationInput => ({
  sku: values.sku.trim(),
  customerCode: values.customerCode.trim(),
  quantity: Number(values.quantity),
  note: values.note.trim() || null,
})

export const stockItemFormSchema = z.object({
  sku: code,
  productName: z.string().trim().min(1, 'Obbligatorio').max(200, 'Massimo 200 caratteri'),
  onHand: integer(0, 'Intero maggiore o uguale a 0'),
})

export type StockItemFormValues = z.infer<typeof stockItemFormSchema>

export const toStockItemInput = (values: StockItemFormValues): StockItemInput => ({
  sku: values.sku.trim(),
  productName: values.productName.trim(),
  onHand: Number(values.onHand),
})
