import { useQuery } from '@tanstack/react-query'
import { Button } from '@/components/ui/button'
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover'
import { getHealth } from '@/lib/api/resources'
import { backendLinks, config } from '@/lib/config'
import { cn } from '@/lib/utils'

type Status = 'up' | 'down' | 'unreachable' | 'loading'

const statusStyle: Record<Status, { label: string; dot: string }> = {
  up: { label: 'Backend attivo', dot: 'bg-emerald-500' },
  down: { label: 'Backend degradato', dot: 'bg-amber-500' },
  unreachable: { label: 'Backend non raggiungibile', dot: 'bg-red-500' },
  loading: { label: 'Verifica in corso', dot: 'bg-muted-foreground animate-pulse' },
}

/** Indicatore nella toolbar: interroga /q/health ogni 15 secondi e mostra il dettaglio dei check. */
export function BackendStatus() {
  const health = useQuery({
    queryKey: ['health'],
    queryFn: ({ signal }) => getHealth(signal),
    refetchInterval: 15_000,
    retry: false,
  })

  const status: Status = health.isPending
    ? 'loading'
    : health.isError
      ? 'unreachable'
      : health.data.status === 'UP'
        ? 'up'
        : 'down'
  const { label, dot } = statusStyle[status]

  return (
    <Popover>
      <PopoverTrigger asChild>
        <Button variant="ghost" size="sm" aria-label={label} className="gap-2">
          <span className={cn('size-2.5 rounded-full', dot)} />
          <span className="hidden text-xs lg:inline">{label}</span>
        </Button>
      </PopoverTrigger>
      <PopoverContent align="end" className="w-72">
        <div className="space-y-3 text-sm">
          <div>
            <p className="font-medium">{label}</p>
            <p className="truncate text-xs text-muted-foreground">{config.apiBaseUrl}</p>
          </div>
          {health.data && (
            <ul className="space-y-1">
              {health.data.checks.map((check) => (
                <li key={check.name} className="flex items-center justify-between gap-2">
                  <span className="truncate">{check.name}</span>
                  <span
                    className={cn(
                      'text-xs font-medium',
                      check.status === 'UP' ? 'text-emerald-600 dark:text-emerald-400' : 'text-red-600',
                    )}
                  >
                    {check.status}
                  </span>
                </li>
              ))}
            </ul>
          )}
          {health.isError && (
            <p className="text-xs text-muted-foreground">
              Avvia il backend (mvn quarkus:dev) e verifica che CORS consenta questa origine.
            </p>
          )}
          <a href={backendLinks.healthUi} target="_blank" rel="noreferrer" className="text-xs underline">
            Apri Health UI
          </a>
        </div>
      </PopoverContent>
    </Popover>
  )
}
