# Immagine del frontend: build con Node, servita da nginx.
#   docker build -t catalog-frontend .
#   docker run -p 3000:80 -e API_BASE_URL=http://localhost:8080 catalog-frontend

# ---------------------------------------------------------------- build
FROM node:26-alpine AS build
WORKDIR /app

COPY package.json package-lock.json ./
RUN npm ci

COPY . .
RUN npm run build

# ---------------------------------------------------------------- runtime
FROM nginx:1.29-alpine

COPY docker/nginx.conf /etc/nginx/conf.d/default.conf
# Gli script in /docker-entrypoint.d/ vengono eseguiti dall'entrypoint di nginx prima dell'avvio
COPY --chmod=755 docker/40-runtime-config.sh /docker-entrypoint.d/40-runtime-config.sh
COPY --from=build /app/dist /usr/share/nginx/html

# URL raggiungibili dal BROWSER (non dal container): finiscono in config.js
ENV API_BASE_URL=http://localhost:8080 \
    REDPANDA_CONSOLE_URL=http://localhost:8081

EXPOSE 80
HEALTHCHECK --interval=10s --timeout=3s --retries=3 CMD wget -qO- http://127.0.0.1/healthz || exit 1
