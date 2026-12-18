#!/usr/bin/env bash
# Inicia o InactiveArchive neste PC (Linux + Docker)
set -e
cd "$(dirname "$0")/.."
docker compose -f docker-compose.local.yml up -d --build
echo "Aplicação iniciando em http://localhost:8080"
