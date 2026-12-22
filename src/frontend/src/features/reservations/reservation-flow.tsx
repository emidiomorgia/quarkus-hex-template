import { Card, CardContent } from '@/components/ui/card'
import { config } from '@/lib/config'

const steps = [
  { title: 'Command', text: 'Il controller lo invia al bus, che apre la transazione.' },
  { title: 'Domain service', text: 'Verifica la quota del cliente su giacenza e altre prenotazioni.' },
  { title: 'Prenotazione', text: 'Il salvataggio genera il domain event.' },
  { title: 'Giacenza', text: 'L’handler dell’evento impegna la merce; se non basta, annulla tutto.' },
  { title: 'Commit e Kafka', text: 'L’integration event parte solo a transazione confermata.' },
]

/** Promemoria di ciò che accade nel backend a ogni modifica di una prenotazione. */
export function ReservationFlow() {
  return (
    <Card className="py-4">
      <CardContent className="space-y-3 px-4">
        <ol className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
          {steps.map((step, index) => (
            <li key={step.title} className="flex gap-2 text-sm">
              <span className="flex size-5 shrink-0 items-center justify-center rounded-full bg-muted text-xs font-medium">
                {index + 1}
              </span>
              <div>
                <p className="font-medium">{step.title}</p>
                <p className="text-xs text-muted-foreground">{step.text}</p>
              </div>
            </li>
          ))}
        </ol>
        {config.redpandaConsoleUrl && (
          <a
            href={`${config.redpandaConsoleUrl}/topics/catalog.stock-reservation.v1`}
            target="_blank"
            rel="noreferrer"
            className="inline-block text-sm font-medium text-primary hover:underline"
          >
            Messaggi su Redpanda Console
          </a>
        )}
      </CardContent>
    </Card>
  )
}
