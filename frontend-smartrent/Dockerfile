# Etapa 1: Construcción de Angular (local por defecto para exposición EFT; usar BUILD_CONFIG=production para AWS)
FROM node:22-alpine AS build
ARG BUILD_CONFIG=local
WORKDIR /app

COPY package*.json ./
RUN npm ci

COPY . .
RUN NODE_OPTIONS="--max-old-space-size=2048" npx ng build --configuration=${BUILD_CONFIG}

# Etapa 2: Servidor Nginx ligero
FROM nginx:alpine
COPY --from=build /app/dist/frontend-smartrent/browser /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf

EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
