#!/bin/sh
# Scrive la configurazione runtime letta da index.html (window.__APP_CONFIG__), così la stessa immagine
# può puntare a backend diversi senza ricompilare.
set -eu

json_escape() {
  printf '%s' "$1" | sed 's/\\/\\\\/g; s/"/\\"/g'
}

cat > /usr/share/nginx/html/config.js <<CONFIG
window.__APP_CONFIG__ = {
  apiBaseUrl: "$(json_escape "${API_BASE_URL:-}")",
  redpandaConsoleUrl: "$(json_escape "${REDPANDA_CONSOLE_URL:-}")"
}
CONFIG

echo "runtime config: apiBaseUrl=${API_BASE_URL:-} redpandaConsoleUrl=${REDPANDA_CONSOLE_URL:-}"
