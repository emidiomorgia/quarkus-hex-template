// Configurazione runtime dell'applicazione.
// In sviluppo resta vuota: valgono le variabili VITE_* (vedi .env.example) o i default di src/lib/config.ts.
// Nel container nginx questo file viene riscritto all'avvio da docker/40-runtime-config.sh.
window.__APP_CONFIG__ = {}
