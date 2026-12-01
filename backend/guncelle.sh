#!/usr/bin/env bash
# Depoda (main) yeni değişiklik varsa sunucuyu günceller. cron ile her 10 dakikada çalışır.
set -euo pipefail
DIR=/opt/rasto
cd "$DIR"
git fetch -q --depth 1 origin main
if [ "$(git rev-parse HEAD)" = "$(git rev-parse origin/main)" ]; then exit 0; fi
echo "$(date -u) güncelleniyor: $(git rev-parse --short HEAD) -> $(git rev-parse --short origin/main)"
git reset -q --hard origin/main
cd backend
docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d --remove-orphans
# Lua modülleri yeniden yüklensin diye Nakama yeniden başlatılır (birkaç saniyelik kesinti).
docker compose -f docker-compose.yml -f docker-compose.prod.yml restart nakama caddy
echo "$(date -u) güncelleme tamam"
