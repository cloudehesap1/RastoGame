#!/usr/bin/env bash
# Rasto sunucu kurulumu — Ubuntu 22.04 / 24.04 (Oracle Cloud Always Free için hazırlandı).
# Oracle'da sanal makine oluştururken "Cloud-init betiği" alanına yapıştırılan satır bunu çalıştırır:
#   #!/bin/bash
#   curl -fsSL https://raw.githubusercontent.com/cloudehesap1/RastoGame/main/backend/kurulum.sh | bash
# Tekrar çalıştırılması güvenlidir (mevcut .env ve veriler korunur).
set -euo pipefail

LOG=/var/log/rasto-kurulum.log
exec > >(tee -a "$LOG") 2>&1
echo "=== Rasto kurulumu başladı: $(date -u) ==="

REPO_URL="https://github.com/cloudehesap1/RastoGame.git"
DIR=/opt/rasto
export DEBIAN_FRONTEND=noninteractive

if [ "$(id -u)" -ne 0 ]; then echo "root olarak çalıştırın (sudo)"; exit 1; fi

# 1) Takas alanı: 1 GB RAM'li ücretsiz makinelerde (E2.1.Micro) bellek yetmezliğini önler.
if ! swapon --show | grep -q /swapfile; then
  fallocate -l 2G /swapfile || dd if=/dev/zero of=/swapfile bs=1M count=2048
  chmod 600 /swapfile && mkswap /swapfile && swapon /swapfile
  grep -q '/swapfile' /etc/fstab || echo '/swapfile none swap sw 0 0' >> /etc/fstab
fi

# 2) Paketler ve Docker
apt-get update -y
apt-get install -y ca-certificates curl git openssl
if ! command -v docker >/dev/null 2>&1; then
  curl -fsSL https://get.docker.com | sh
fi
systemctl enable --now docker

# 3) Oracle Ubuntu imajları 22 dışındaki portları iptables ile kapatır; gerekenleri aç.
open_port() { # $1=proto $2=port(lar)
  if ! iptables -C INPUT -p "$1" -m multiport --dports "$2" -j ACCEPT 2>/dev/null; then
    iptables -I INPUT 1 -p "$1" -m multiport --dports "$2" -j ACCEPT
  fi
}
open_port tcp 80,443,7881
open_port udp 50000:50100
if command -v netfilter-persistent >/dev/null 2>&1; then netfilter-persistent save || true; fi

# 4) Kodu al / güncelle
if [ -d "$DIR/.git" ]; then
  git -C "$DIR" fetch --depth 1 origin main && git -C "$DIR" reset --hard origin/main
else
  git clone --depth 1 "$REPO_URL" "$DIR"
fi
cd "$DIR/backend"

# 5) .env: gizli anahtarlar burada, rastgele üretilir ve sunucudan hiç çıkmaz.
if [ ! -f .env ]; then
  rnd() { openssl rand -hex "${1:-24}"; }
  SERVER_KEY=$(grep -E '^RASTO_NAKAMA_SERVER_KEY=' "$DIR/config/istemci.properties" | cut -d= -f2- | tr -d '[:space:]')
  [ -n "$SERVER_KEY" ] || SERVER_KEY="rasto_$(rnd 16)"
  PUBLIC_IP=$(curl -fsS --max-time 10 https://api.ipify.org || curl -fsS --max-time 10 https://ifconfig.me)
  DASHED=${PUBLIC_IP//./-}
  cat > .env <<ENV
POSTGRES_PASSWORD=$(rnd)
NAKAMA_SERVER_KEY=$SERVER_KEY
NAKAMA_HTTP_KEY=$(rnd)
NAKAMA_SESSION_KEY=$(rnd 16)
NAKAMA_REFRESH_KEY=$(rnd 16)
NAKAMA_CONSOLE_USER=admin
NAKAMA_CONSOLE_PASSWORD=$(rnd 12)
NAKAMA_CONSOLE_SIGNING_KEY=$(rnd)
LIVEKIT_API_KEY=API$(rnd 6)
LIVEKIT_API_SECRET=$(rnd 32)
RASTO_DOMAIN=rasto.$DASHED.sslip.io
RASTO_SES_DOMAIN=ses.$DASHED.sslip.io
ENV
  chmod 600 .env
fi

# 6) Başlat
COMPOSE=(docker compose -f docker-compose.yml -f docker-compose.prod.yml)
"${COMPOSE[@]}" pull
"${COMPOSE[@]}" up -d --remove-orphans

# 7) Depodaki güncellemeleri her 10 dakikada bir otomatik al (sunucuya bağlanmaya gerek kalmasın).
install -m 755 "$DIR/backend/guncelle.sh" /usr/local/bin/rasto-guncelle
echo '*/10 * * * * root /usr/local/bin/rasto-guncelle >> /var/log/rasto-guncelle.log 2>&1' > /etc/cron.d/rasto-guncelle

# 8) Özet
# shellcheck disable=SC1091
. ./.env
for _ in $(seq 1 60); do
  if curl -fsS --max-time 5 "https://$RASTO_DOMAIN/healthcheck" >/dev/null 2>&1; then
    echo "Nakama HTTPS üzerinden erişilebilir."
    break
  fi
  sleep 5
done
cat > /root/RASTO-BILGI.txt <<INFO
Rasto sunucusu kuruldu: $(date -u)
Uygulama adresi : $RASTO_DOMAIN (port 443, SSL açık)
Ses adresi      : $RASTO_SES_DOMAIN
Konsol          : ssh tüneli ile http://127.0.0.1:7351 (kullanıcı: admin, şifre /opt/rasto/backend/.env içinde)
INFO
cat /root/RASTO-BILGI.txt
echo "=== Rasto kurulumu bitti: $(date -u) ==="
