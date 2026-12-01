#!/bin/sh
# Render başlangıç betiği: Neon bağlantı adresini Nakama biçimine çevirir, şemayı günceller ve Nakama'yı başlatır.
set -eu

if [ -z "${DATABASE_URL:-}" ]; then
  echo "HATA: DATABASE_URL tanımlı değil (Neon bağlantı adresi Render ayarlarına girilmeli)." >&2
  exit 1
fi

# postgresql://kullanici:sifre@ep-xxx-pooler.bolge.aws.neon.tech/neondb?sslmode=require&channel_binding=require
#  -> kullanici:sifre@ep-xxx.bolge.aws.neon.tech:5432/neondb?sslmode=require
# - "-pooler" kaldırılır: Nakama hazır sorgular kullanır, PgBouncer işlem modu bunlarla uyumsuzdur.
# - channel_binding kaldırılır: Go sürücüsü bunu sunucu parametresi sanıp bağlantıyı reddettirebilir.
DB=$(printf '%s' "$DATABASE_URL" | sed \
  -e 's#^postgres\(ql\)\{0,1\}://##' \
  -e 's#-pooler\.#.#' \
  -e 's#&channel_binding=[^&]*##' \
  -e 's#?channel_binding=[^&]*&#?#' \
  -e 's#?channel_binding=[^&]*$##')
# Port yoksa 5432 ekle
case "$DB" in
  *@*:[0-9]*/*) ;;
  *) DB=$(printf '%s' "$DB" | sed -e 's#@\([^/]*\)/#@\1:5432/#') ;;
esac
# SSL zorunlu
case "$DB" in
  *sslmode=*) ;;
  *\?*) DB="$DB&sslmode=require" ;;
  *) DB="$DB?sslmode=require" ;;
esac

SERVER_KEY=$(grep -E '^RASTO_NAKAMA_SERVER_KEY=' /nakama/data/istemci.properties | cut -d= -f2- | tr -d '[:space:]')
if [ -z "$SERVER_KEY" ]; then
  echo "HATA: config/istemci.properties içinde RASTO_NAKAMA_SERVER_KEY yok." >&2
  exit 1
fi

echo "Veritabanı şeması güncelleniyor..."
/nakama/nakama migrate up --database.address "$DB"

echo "Nakama başlatılıyor (port ${PORT:-7350})..."
exec /nakama/nakama --config /nakama/data/local.yml \
  --database.address "$DB" \
  --socket.port "${PORT:-7350}" \
  --socket.server_key "$SERVER_KEY" \
  --runtime.http_key "${NAKAMA_HTTP_KEY:?}" \
  --session.encryption_key "${NAKAMA_SESSION_KEY:?}" \
  --session.refresh_encryption_key "${NAKAMA_REFRESH_KEY:?}" \
  --console.username admin \
  --console.password "${NAKAMA_CONSOLE_PASSWORD:?}" \
  --console.signing_key "${NAKAMA_CONSOLE_SIGNING_KEY:?}" \
  "$@"
