# Render.com ücretsiz web servisi için Nakama imajı.
# Veritabanı: Neon (ücretsiz, kalıcı PostgreSQL). Bağlantı adresi DATABASE_URL ortam değişkeninden gelir.
FROM heroiclabs/nakama:3.41.0

COPY backend/nakama/local.yml /nakama/data/local.yml
COPY backend/nakama/modules /nakama/data/modules
COPY config/istemci.properties /nakama/data/istemci.properties
COPY backend/render/entrypoint.sh /nakama/render-entrypoint.sh

EXPOSE 7350
ENTRYPOINT ["/bin/sh", "/nakama/render-entrypoint.sh"]
