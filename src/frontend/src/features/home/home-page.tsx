import { ArrowRight } from 'lucide-react'
import { Link } from 'react-router'
import { PageHeader } from '@/components/page-header'
import { Badge } from '@/components/ui/badge'
import { Card, CardDescription, CardFooter, CardHeader, CardTitle } from '@/components/ui/card'
import { apiPrefix } from '@/lib/api/types'
import { navGroups } from '@/lib/navigation'

const modeNotes = {
  imperative: 'Endpoint bloccanti su worker thread: JDBC, Hibernate ORM, driver MongoDB sincrono, CompletableFuture.',
  reactive: 'Endpoint non bloccanti sull’event loop: Hibernate Reactive, MongoDB reattivo, Mutiny Uni/Multi.',
  ddd: 'Command e query su un bus in memoria asincrono (eventi CDI), domain service, domain event in transazione e integration event su Kafka.',
} as const

export function HomePage() {
  return (
    <div className="space-y-8">
      <PageHeader
        title="Panoramica"
        description="Frontend del catalogo: ogni sezione esercita uno use case del backend Quarkus: versione imperativa, versione reattiva ed esempio DDD + CQS."
      />

      {navGroups.map((group) => (
        <section key={group.mode} className="space-y-3">
          <div className="space-y-1">
            <div className="flex flex-wrap items-center gap-2">
              <h2 className="text-lg font-semibold">{group.label}</h2>
              <code className="rounded bg-muted px-1.5 py-0.5 text-xs">{apiPrefix(group.mode)}</code>
            </div>
            <p className="text-sm text-muted-foreground">{modeNotes[group.mode]}</p>
          </div>
          <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
            {group.items.map((item) => (
              <Card key={item.path} className="transition-colors hover:border-primary/50">
                <CardHeader>
                  <div className="flex items-center gap-2">
                    <div className="flex size-9 items-center justify-center rounded-lg bg-muted">
                      <item.icon className="size-4" />
                    </div>
                    <div>
                      <CardTitle className="text-base">{item.title}</CardTitle>
                      <Badge variant="outline" className="mt-1">
                        {item.entity}
                      </Badge>
                    </div>
                  </div>
                  <CardDescription className="pt-2">{item.description}</CardDescription>
                </CardHeader>
                <CardFooter>
                  <Link
                    to={item.path}
                    className="inline-flex items-center gap-1 text-sm font-medium text-primary hover:underline"
                  >
                    Apri <ArrowRight className="size-4" />
                  </Link>
                </CardFooter>
              </Card>
            ))}
          </div>
        </section>
      ))}
    </div>
  )
}
