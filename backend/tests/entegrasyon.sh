#!/usr/bin/env bash
# Gerçek Nakama + PostgreSQL üzerinde Rasto sunucu modülünün uçtan uca testi.
# Kullanım: BASE=http://127.0.0.1:7350 KEY=<server key> backend/tests/entegrasyon.sh
set -euo pipefail
BASE=${BASE:?}
KEY=${KEY:?}
PASS=0
FAIL=0

ok()   { echo "  ✓ $1"; PASS=$((PASS + 1)); }
bad()  { echo "  ✗ $1"; FAIL=$((FAIL + 1)); }
check() { # $1=açıklama $2=beklenen $3=gerçek
  if [ "$2" = "$3" ]; then ok "$1"; else bad "$1 (beklenen: $2, gelen: $3)"; fi
}

# Cihaz kimliğiyle oturum aç (yalnızca test modunda açık) -> token
device_login() {
  curl -s -u "$KEY:" -H 'Content-Type: application/json' -d "{\"id\":\"$1\"}" \
    "$BASE/v2/account/authenticate/device?create=true" | jq -r .token
}
# RPC: $1=token $2=rpc id $3=json payload -> yanıt gövdesi; HTTP kodu CODE değişkenine
rpc() {
  local body
  body=$(printf '%s' "$3" | jq -Rs .)
  local out
  out=$(curl -s -w '\n%{http_code}' -H "Authorization: Bearer $1" -H 'Content-Type: application/json' \
    -d "$body" "$BASE/v2/rpc/$2")
  CODE=$(printf '%s' "$out" | tail -n1)
  RESP=$(printf '%s' "$out" | sed '$d')
  if [ "$CODE" = "200" ]; then RESP=$(printf '%s' "$RESP" | jq -r .payload); fi
}

echo "1) Sağlık"
check "healthcheck" "200" "$(curl -s -o /dev/null -w '%{http_code}' "$BASE/healthcheck")"

echo "2) Google girişi sahte token'ı reddediyor"
CODE=$(curl -s -o /dev/null -w '%{http_code}' -u "$KEY:" -H 'Content-Type: application/json' \
  -d '{"token":"sahte"}' "$BASE/v2/account/authenticate/google?create=true")
case "$CODE" in 400|401) ok "geçersiz Google token -> $CODE" ;; *) bad "geçersiz Google token -> $CODE" ;; esac

echo "3) Kapalı giriş yöntemleri"
CODE=$(curl -s -o /dev/null -w '%{http_code}' -u "$KEY:" -H 'Content-Type: application/json' \
  -d '{"id":"abcdefghij-custom"}' "$BASE/v2/account/authenticate/custom?create=true")
check "özel kimlik girişi kapalı" "403" "$CODE"
CODE=$(curl -s -o /dev/null -w '%{http_code}' -u "yanlis-anahtar:" -H 'Content-Type: application/json' \
  -d '{"id":"test-cihaz-000000001"}' "$BASE/v2/account/authenticate/device?create=true")
check "yanlış istemci anahtarı reddediliyor" "401" "$CODE"

A=$(device_login "test-cihaz-000000001")
B=$(device_login "test-cihaz-000000002")
[ -n "$A" ] && [ "$A" != "null" ] && ok "test oyuncusu A oturum açtı" || bad "A oturum açamadı"

echo "4) Profil oluşturma doğrulamaları"
rpc "$A" rasto_get_profile '{}'
check "yeni hesap profil tamamlanmamış" "false" "$(echo "$RESP" | jq -r .profile_completed)"
TODAY_MINUS_17=$(date -u -d '17 years ago' +%Y-%m-%d)
rpc "$A" rasto_complete_profile "{\"username\":\"ali_34\",\"gender\":\"male\",\"birth_date\":\"$TODAY_MINUS_17\",\"country\":\"TR\",\"terms_version\":\"2026-12-01\"}"
check "18 yaş altı reddedildi" "400" "$CODE"
rpc "$A" rasto_complete_profile '{"username":"RastoAdmin","gender":"male","birth_date":"1995-05-05","country":"TR","terms_version":"2026-12-01"}'
check "yasaklı kullanıcı adı reddedildi" "400" "$CODE"
rpc "$A" rasto_complete_profile '{"username":"ali_34","gender":"robot","birth_date":"1995-05-05","country":"TR","terms_version":"2026-12-01"}'
check "geçersiz cinsiyet reddedildi" "400" "$CODE"
rpc "$A" rasto_complete_profile '{"username":"ali_34","gender":"male","birth_date":"1995-02-31","country":"TR","terms_version":"2026-12-01"}'
check "geçersiz tarih (31 Şubat) reddedildi" "400" "$CODE"
rpc "$A" rasto_complete_profile '{"username":"ali_34","gender":"male","birth_date":"1995-05-05","country":"TR","terms_version":"eski"}'
check "eski koşul sürümü reddedildi" "400" "$CODE"
rpc "$A" rasto_complete_profile '{"username":"ali_34","gender":"male","birth_date":"1995-05-05","country":"TR","terms_version":"2026-12-01"}'
check "geçerli profil oluşturuldu" "200" "$CODE"
check "profil tamamlandı" "true" "$(echo "$RESP" | jq -r .profile_completed)"
check "kullanıcı adı atandı" "ali_34" "$(echo "$RESP" | jq -r .username)"
A_ID=$(echo "$RESP" | jq -r .user_id)
PNO=$(echo "$RESP" | jq -r .player_no)
[ "$PNO" -ge 100001 ] 2>/dev/null && ok "oyuncu numarası $PNO" || bad "oyuncu numarası yok ($PNO)"
rpc "$A" rasto_complete_profile '{"username":"ali_35","gender":"female","birth_date":"1990-01-01","country":"TR","terms_version":"2026-12-01"}'
check "profil ikinci kez oluşturulamaz" "400" "$CODE"

echo "5) Benzersiz kullanıcı adı"
rpc "$B" rasto_complete_profile '{"username":"ali_34","gender":"female","birth_date":"1998-08-08","country":"DE","terms_version":"2026-12-01"}'
check "alınmış kullanıcı adı -> 409" "409" "$CODE"
rpc "$B" rasto_complete_profile '{"username":"ayse.k","gender":"female","birth_date":"1998-08-08","country":"DE","terms_version":"2026-12-01"}'
check "B profili oluşturuldu" "200" "$CODE"
B_ID=$(echo "$RESP" | jq -r .user_id)

echo "6) Gizlilik"
rpc "$B" rasto_update_privacy '{"show_stats":"friends","show_country":false,"show_online_status":false}'
check "gizlilik kaydedildi" "friends" "$(echo "$RESP" | jq -r .privacy.show_stats)"
rpc "$B" rasto_update_privacy '{"show_stats":"herkes"}'
check "geçersiz gizlilik değeri reddedildi" "400" "$CODE"
rpc "$A" rasto_get_profile "{\"user_id\":\"$B_ID\"}"
check "başka oyuncu profili okunuyor" "ayse.k" "$(echo "$RESP" | jq -r .username)"
check "gizlenen ülke görünmüyor" "null" "$(echo "$RESP" | jq -r .country)"
check "gizlenen istatistikler görünmüyor" "null" "$(echo "$RESP" | jq -r .stats)"
check "gizlenen çevrimiçi durumu görünmüyor" "null" "$(echo "$RESP" | jq -r .online)"
check "başkasının gizlilik ayarları görünmüyor" "null" "$(echo "$RESP" | jq -r .privacy)"
if echo "$RESP" | grep -q birth; then bad "doğum tarihi sızdı"; else ok "doğum tarihi başkasına gösterilmiyor"; fi
USERS=$(curl -s -H "Authorization: Bearer $A" "$BASE/v2/user?ids=$B_ID")
if echo "$USERS" | grep -q -e birth -e country; then bad "Nakama kullanıcı API'sinde özel bilgi sızdı"; else ok "Nakama kullanıcı API'sinde doğum tarihi/ülke yok"; fi

echo "7) Profil fotoğrafı"
JPEG=$(printf '\xff\xd8\xff\xe0\x00\x10JFIF\x00\x01\x01\x00\x00\x01\x00\x01\x00\x00\xff\xd9' | base64 -w0)
rpc "$A" rasto_set_avatar "{\"data\":\"$JPEG\"}"
check "JPEG fotoğraf kabul edildi" "$JPEG" "$(echo "$RESP" | jq -r .avatar_data)"
PNG=$(printf '\x89PNG\r\n\x1a\nabc' | base64 -w0)
rpc "$A" rasto_set_avatar "{\"data\":\"$PNG\"}"
check "JPEG olmayan dosya reddedildi" "400" "$CODE"
BIG=$(head -c 70000 /dev/zero | tr '\0' 'A')
rpc "$A" rasto_set_avatar "{\"data\":\"$BIG\"}"
check "çok büyük fotoğraf reddedildi" "400" "$CODE"
rpc "$A" rasto_set_avatar '{"remove":true}'
check "fotoğraf kaldırıldı" "null" "$(echo "$RESP" | jq -r .avatar_data)"

echo "8) Filtreyi atlatma denemeleri"
CODE=$(curl -s -o /dev/null -w '%{http_code}' -X PUT -H "Authorization: Bearer $A" -H 'Content-Type: application/json' \
  -d '{"username":"admin"}' "$BASE/v2/account")
check "Nakama UpdateAccount doğrudan kapalı" "403" "$CODE"
rpc "$A" rasto_update_profile '{"username":"yeni_ad","country":"NL"}'
check "profil güncellendi" "yeni_ad" "$(echo "$RESP" | jq -r .username)"
check "ülke güncellendi" "NL" "$(echo "$RESP" | jq -r .country)"

echo "9) Hesap silme"
rpc "$A" rasto_delete_account '{}'
check "hesap silindi" "200" "$CODE"
rpc "$B" rasto_get_profile "{\"user_id\":\"$A_ID\"}"
case "$CODE" in 404|400|500) ok "silinen hesap artık bulunamıyor ($CODE)" ;; *) bad "silinen hesap hâlâ görünüyor ($CODE)" ;; esac

echo
echo "Sonuç: $PASS geçti, $FAIL başarısız"
[ "$FAIL" -eq 0 ]
