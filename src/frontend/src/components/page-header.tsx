import type { ReactNode } from 'react'
import { Badge } from '@/components/ui/badge'
import { apiPrefix, modeLabels, type Mode } from '@/lib/api/types'

interface PageHeaderProps {
  title: string
  description: string
  mode?: Mode
  /** Path della risorsa sotto il prefisso della modalità, mostrato come riferimento all'API. */
  resource?: string
  actions?: ReactNode
}

export function PageHeader({ title, description, mode, resource, actions }: PageHeaderProps) {
  return (
    <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
      <div className="min-w-0 space-y-1">
        <div className="flex flex-wrap items-center gap-2">
          <h1 className="text-xl font-semibold tracking-tight sm:text-2xl">{title}</h1>
          {mode && <Badge variant={mode === 'reactive' ? 'default' : 'secondary'}>{modeLabels[mode]}</Badge>}
        </div>
        <p className="text-sm text-muted-foreground">{description}</p>
        {mode && resource && (
          <code className="inline-block max-w-full truncate rounded bg-muted px-1.5 py-0.5 text-xs">
            {apiPrefix(mode)}/{resource}
          </code>
        )}
      </div>
      {actions && <div className="flex shrink-0 flex-wrap gap-2">{actions}</div>}
    </div>
  )
}
