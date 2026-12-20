/// <reference types="vite/client" />

interface ImportMetaEnv {
  readonly VITE_API_BASE_URL?: string
  readonly VITE_REDPANDA_CONSOLE_URL?: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}
