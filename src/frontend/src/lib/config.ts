/**
 * Configurazione runtime.
 *
 * Ordine di precedenza:
 * 1. `window.__APP_CONFIG__`, scritto in `public/config.js` (nel container nginx viene rigenerato
 *    all'avvio dalle variabili d'ambiente, quindi la stessa immagine funziona in ambienti diversi);
 * 2. variabili Vite `VITE_*` lette in fase di build (`.env`, `.env.local`);
 * 3. default per lo sviluppo locale.
 */
export interface AppConfig {
  /** Origine del backend Quarkus, senza slash finale (es. http://localhost:8080). */
  apiBaseUrl: string
  /** URL di Redpanda Console, mostrato nella toolbar. Vuoto per nasconderlo. */
  redpandaConsoleUrl: string
}

declare global {
  interface Window {
    __APP_CONFIG__?: Partial<AppConfig>
  }
}

function pick(...values: Array<string | undefined>): string | undefined {
  return values.find((value) => value !== undefined && value !== '')
}

const runtime = typeof window !== 'undefined' ? (window.__APP_CONFIG__ ?? {}) : {}

export const config: AppConfig = {
  apiBaseUrl: (pick(runtime.apiBaseUrl, import.meta.env.VITE_API_BASE_URL) ?? 'http://localhost:8080').replace(
    /\/+$/,
    '',
  ),
  redpandaConsoleUrl:
    pick(runtime.redpandaConsoleUrl, import.meta.env.VITE_REDPANDA_CONSOLE_URL) ?? 'http://localhost:8081',
}

export const backendLinks = {
  swaggerUi: `${config.apiBaseUrl}/q/swagger-ui`,
  openApi: `${config.apiBaseUrl}/q/openapi`,
  healthUi: `${config.apiBaseUrl}/q/health-ui`,
}
