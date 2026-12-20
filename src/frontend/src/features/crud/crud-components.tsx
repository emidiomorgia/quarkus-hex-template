import { AlertCircle, MoreHorizontal, Pencil, Power, Trash2 } from 'lucide-react'
import type { ReactNode } from 'react'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { Label } from '@/components/ui/label'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { errorMessage } from '@/lib/api/http'
import { cn } from '@/lib/utils'

export function ActiveBadge({ active }: { active: boolean }) {
  return active ? (
    <Badge className="bg-emerald-600/10 text-emerald-700 dark:bg-emerald-400/10 dark:text-emerald-400">Attivo</Badge>
  ) : (
    <Badge variant="outline" className="text-muted-foreground">
      Non attivo
    </Badge>
  )
}

const activeOptions = { all: 'Tutti', true: 'Attivi', false: 'Non attivi' } as const

/** Filtro tri-stato sul flag `active`: undefined = nessun filtro. */
export function ActiveFilterSelect({
  value,
  onChange,
  id,
}: {
  value: boolean | undefined
  onChange: (value: boolean | undefined) => void
  id?: string
}) {
  return (
    <Select
      value={value === undefined ? 'all' : String(value)}
      onValueChange={(next) => onChange(next === 'all' ? undefined : next === 'true')}
    >
      <SelectTrigger id={id} className="w-full">
        <SelectValue />
      </SelectTrigger>
      <SelectContent>
        {Object.entries(activeOptions).map(([key, label]) => (
          <SelectItem key={key} value={key}>
            {label}
          </SelectItem>
        ))}
      </SelectContent>
    </Select>
  )
}

export function FilterField({ label, htmlFor, children }: { label: string; htmlFor: string; children: ReactNode }) {
  return (
    <div className="grid gap-1.5">
      <Label htmlFor={htmlFor} className="text-xs text-muted-foreground">
        {label}
      </Label>
      {children}
    </div>
  )
}

export function FormField({
  label,
  htmlFor,
  error,
  hint,
  className,
  children,
}: {
  label: string
  htmlFor: string
  error?: string
  hint?: string
  className?: string
  children: ReactNode
}) {
  return (
    <div className={cn('grid gap-1.5', className)}>
      <Label htmlFor={htmlFor}>{label}</Label>
      {children}
      {error ? (
        <p className="text-xs text-destructive" role="alert">
          {error}
        </p>
      ) : (
        hint && <p className="text-xs text-muted-foreground">{hint}</p>
      )}
    </div>
  )
}

export function ErrorBanner({ error, title = 'Operazione non riuscita' }: { error: unknown; title?: string }) {
  if (!error) return null
  return (
    <div
      role="alert"
      className="flex items-start gap-2 rounded-lg border border-destructive/30 bg-destructive/5 p-3 text-sm text-destructive"
    >
      <AlertCircle className="mt-0.5 size-4 shrink-0" />
      <div className="min-w-0">
        <p className="font-medium">{title}</p>
        <p className="break-words">{errorMessage(error)}</p>
      </div>
    </div>
  )
}

export function RowActions({
  label,
  active,
  onEdit,
  onToggleActive,
  onDelete,
}: {
  label: string
  active: boolean
  onEdit: () => void
  onToggleActive: () => void
  onDelete: () => void
}) {
  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <Button variant="ghost" size="icon-sm" aria-label={`Azioni per ${label}`}>
          <MoreHorizontal />
        </Button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end" className="min-w-52">
        <DropdownMenuItem onSelect={onEdit}>
          <Pencil /> Modifica (PUT)
        </DropdownMenuItem>
        <DropdownMenuItem onSelect={onToggleActive}>
          <Power /> {active ? 'Disattiva' : 'Attiva'} (PATCH)
        </DropdownMenuItem>
        <DropdownMenuSeparator />
        <DropdownMenuItem variant="destructive" onSelect={onDelete}>
          <Trash2 /> Elimina
        </DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>
  )
}
