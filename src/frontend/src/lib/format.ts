const locale = 'it-IT'

const currency = new Intl.NumberFormat(locale, { style: 'currency', currency: 'EUR' })
const integer = new Intl.NumberFormat(locale, { maximumFractionDigits: 0 })
const decimal = new Intl.NumberFormat(locale, { minimumFractionDigits: 2, maximumFractionDigits: 2 })
const percent = new Intl.NumberFormat(locale, { style: 'percent', minimumFractionDigits: 2, maximumFractionDigits: 2 })
const dateTime = new Intl.DateTimeFormat(locale, { dateStyle: 'short', timeStyle: 'short' })
const time = new Intl.DateTimeFormat(locale, { timeStyle: 'medium' })

const dash = '—'

export const formatCurrency = (value: number | null | undefined) => (value == null ? dash : currency.format(value))
export const formatInteger = (value: number | null | undefined) => (value == null ? dash : integer.format(value))
export const formatDecimal = (value: number | null | undefined) => (value == null ? dash : decimal.format(value))
export const formatPercent = (value: number | null | undefined) => (value == null ? dash : percent.format(value))
export const formatMillis = (value: number | null | undefined) => (value == null ? dash : `${integer.format(value)} ms`)
export const formatDateTime = (value: string | null | undefined) => (value ? dateTime.format(new Date(value)) : dash)
export const formatTime = (value: string | number | null | undefined) =>
  value == null ? dash : time.format(new Date(value))
