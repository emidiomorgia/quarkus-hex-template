import { useIsFetching, useQueryClient } from '@tanstack/react-query'
import { BookOpen, ExternalLink, FileJson, MessagesSquare, RefreshCw } from 'lucide-react'
import { Fragment } from 'react'
import { Link, useLocation } from 'react-router'
import { BackendStatus } from '@/components/layout/backend-status'
import { ThemeToggle } from '@/components/layout/theme-toggle'
import {
  Breadcrumb,
  BreadcrumbItem,
  BreadcrumbLink,
  BreadcrumbList,
  BreadcrumbPage,
  BreadcrumbSeparator,
} from '@/components/ui/breadcrumb'
import { Button } from '@/components/ui/button'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { Separator } from '@/components/ui/separator'
import { SidebarTrigger } from '@/components/ui/sidebar'
import { Tooltip, TooltipContent, TooltipTrigger } from '@/components/ui/tooltip'
import { modeLabels } from '@/lib/api/types'
import { backendLinks, config } from '@/lib/config'
import { findNavItem } from '@/lib/navigation'
import { cn } from '@/lib/utils'

function useBreadcrumbs(): string[] {
  const { pathname } = useLocation()
  const item = findNavItem(pathname)
  if (!item) return []
  return [modeLabels[item.mode], `${item.title} · ${item.entity}`]
}

/** Toolbar superiore: menù laterale, breadcrumb e funzioni comuni a tutte le pagine. */
export function AppHeader() {
  const crumbs = useBreadcrumbs()
  const queryClient = useQueryClient()
  const fetching = useIsFetching({ predicate: (query) => query.queryKey[0] !== 'health' })

  return (
    <header className="sticky top-0 z-10 flex h-14 shrink-0 items-center gap-2 border-b bg-background/95 px-3 backdrop-blur supports-[backdrop-filter]:bg-background/60 sm:px-4">
      <SidebarTrigger className="-ml-1" />
      <Separator orientation="vertical" className="mr-1 data-[orientation=vertical]:h-4" />

      <Breadcrumb className="min-w-0 flex-1">
        <BreadcrumbList className="flex-nowrap">
          <BreadcrumbItem className={cn(crumbs.length > 0 && 'hidden sm:inline-flex')}>
            {crumbs.length > 0 ? (
              <BreadcrumbLink asChild>
                <Link to="/">Catalog</Link>
              </BreadcrumbLink>
            ) : (
              <BreadcrumbPage>Panoramica</BreadcrumbPage>
            )}
          </BreadcrumbItem>
          {crumbs.map((crumb, index) => {
            const last = index === crumbs.length - 1
            return (
              <Fragment key={crumb}>
                <BreadcrumbSeparator className={last ? 'hidden sm:block' : 'hidden md:block'} />
                <BreadcrumbItem className={cn(!last && 'hidden md:inline-flex', 'min-w-0')}>
                  {last ? <BreadcrumbPage className="truncate">{crumb}</BreadcrumbPage> : crumb}
                </BreadcrumbItem>
              </Fragment>
            )
          })}
        </BreadcrumbList>
      </Breadcrumb>

      <div className="flex items-center gap-1">
        <Tooltip>
          <TooltipTrigger asChild>
            <Button
              variant="ghost"
              size="icon"
              aria-label="Ricarica i dati"
              onClick={() => queryClient.invalidateQueries()}
            >
              <RefreshCw className={cn('size-4', fetching > 0 && 'animate-spin')} />
            </Button>
          </TooltipTrigger>
          <TooltipContent>Ricarica i dati</TooltipContent>
        </Tooltip>

        <BackendStatus />

        <DropdownMenu>
          <DropdownMenuTrigger asChild>
            <Button variant="ghost" size="icon" aria-label="Strumenti del backend">
              <ExternalLink className="size-4" />
            </Button>
          </DropdownMenuTrigger>
          <DropdownMenuContent align="end">
            <DropdownMenuLabel>Strumenti</DropdownMenuLabel>
            <DropdownMenuSeparator />
            <DropdownMenuItem asChild>
              <a href={backendLinks.swaggerUi} target="_blank" rel="noreferrer">
                <BookOpen /> Swagger UI
              </a>
            </DropdownMenuItem>
            <DropdownMenuItem asChild>
              <a href={backendLinks.openApi} target="_blank" rel="noreferrer">
                <FileJson /> OpenAPI
              </a>
            </DropdownMenuItem>
            {config.redpandaConsoleUrl && (
              <DropdownMenuItem asChild>
                <a href={config.redpandaConsoleUrl} target="_blank" rel="noreferrer">
                  <MessagesSquare /> Redpanda Console
                </a>
              </DropdownMenuItem>
            )}
          </DropdownMenuContent>
        </DropdownMenu>

        <ThemeToggle />
      </div>
    </header>
  )
}
