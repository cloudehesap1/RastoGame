# Veritabanı

PostgreSQL şemasını Nakama kendisi yönetir (`nakama migrate up`, docker-compose başlangıcında otomatik çalışır).
Rasto'ya özel veriler Nakama'nın depolama (storage) tablosunda tutulur:

| Koleksiyon / anahtar | İçerik | Okuma izni |
|---|---|---|
| `rasto_private/identity` | doğum tarihi, ülke, onaylanan koşul sürümü | yalnızca sunucu |
| `rasto_private/privacy` | gizlilik ayarları | sahibi + sunucu |
| `rasto_avatar/current` | 256px JPEG profil fotoğrafı (base64) | yalnızca sunucu (RPC ile sunulur) |
| `rasto_stats/summary` | oyun istatistikleri (Aşama 3+) | yalnızca sunucu |

Ek tablo: `rasto_player_no` sekansı (oyuncu ID numaraları, 100001'den başlar).

Yedekleme örneği:
```sh
docker compose exec postgres pg_dump -U nakama nakama > yedek.sql
```
