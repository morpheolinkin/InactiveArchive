@echo off
REM Inicia o InactiveArchive neste PC (Windows + Docker Desktop)
cd /d %~dp0..
docker compose -f docker-compose.local.yml up -d --build
echo.
echo Aplicacao iniciando em http://localhost:8080
echo Para ver os logs: docker compose -f docker-compose.local.yml logs -f
pause
