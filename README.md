# Rasto

Oyna, tanış, konuş. Rasto; mini oyunlar üzerinden gerçek oyuncularla eşleşip sesli ve yazılı sohbet edilen bir Android sosyal oyun platformudur.

- **Android:** Kotlin + Jetpack Compose (min. Android 8.0 / API 26, hedef API 35)
- **Sunucu:** Nakama + PostgreSQL (Docker Compose), sesli sohbet için LiveKit
- **Giriş:** Google Credential Manager → ID token → Nakama'da sunucu tarafı doğrulama
- **Unity kullanılmaz.**

## Durum

| Aşama | İçerik | Durum |
|---|---|---|
| 1 | Proje iskeleti, arayüz, Google giriş, kayıt, profil | Kod hazır, sunucu tarafı 36 entegrasyon testiyle doğrulandı; Google girişi sunucu kurulunca cihazda denenecek |
| — | **Çevrimdışı mod** + oynanabilir oyunlar: XOX, Connect Four, Taş-Kağıt-Makas, Türk Daması, Satranç, Air Hockey, Disc Pool (bilgisayara karşı / aynı telefonda 2 kişi) | Hazır, 25 oyun motoru testi |
| 2 | Nakama gerçek zamanlı bağlantı, çevrimiçi durum, eşleştirme | Başlanmadı |
| 3 | İki cihaz arasında Disc Pool (LibGDX, sunucu doğrulamalı) | Başlanmadı |
| 4 | LiveKit sesli görüşme + oyun içi yazılı sohbet | Sunucu servisi compose'da hazır, istemci yok |
| 5 | Arkadaşlık, davet, özel mesajlaşma | Başlanmadı |
| 6 | Kalan oyunlar (8 Ball Pool, Ludo, Domino, Basketbol, Bowling) + tüm oyunların online sürümü | Başlanmadı |
| 7 | Moderasyon, admin altyapısı, performans | Başlanmadı |
| 8 | Gerçek cihaz testleri, APK teslimi | — |

Uygulamada henüz çalışmayan bölümler (eşleştirme, oyunlar, arkadaşlar, mesajlar) **"Yakında · Aşama N"** olarak açıkça işaretlenir; sahte oyuncu, sahte eşleşme veya tıklanınca çalışmayan "Oyna" butonu yoktur.

### Aşama 1'de olanlar
- Karanlık temalı arayüz, 5 sekmeli alt menü (Ana Sayfa, Oyunlar, Arkadaşlar, Mesajlar, Profil)
- Google ile giriş (Credential Manager). Google parolası veya ID token cihazda saklanmaz; sadece Nakama oturum tokenı saklanır.
- Kayıt akışı: kullanıcı adı (benzersiz, filtreli) → cinsiyet → doğum tarihi (**18+**) → profil fotoğrafı (256px JPEG'e küçültülür) → koşulların onayı
- Profil: fotoğraf, kullanıcı adı, oyuncu ID numarası, cinsiyet, ülke, çevrimiçi durumu, istatistikler, kazanma oranı, en çok oynanan oyunlar, rozetler
- Profil düzenleme, ülke seçimi, gizlilik ayarları, kalıcı hesap silme
- Kullanım Koşulları ve Gizlilik Politikası (taslak — yayından önce hukukçuya kontrol ettirilmeli)
- 12 oyunluk katalog, her oyuna kodla çizilmiş kapak görseli (telifli görsel yok)

### Sunucuda doğrulananlar (`backend/nakama/modules/rasto.lua`)
- Kullanıcı adı kuralları, uygunsuz ad filtresi, benzersizlik
- Yaş ≥ 18, geçerli tarih, cinsiyet/ülke değerleri, koşul sürümü
- Fotoğraf: yalnızca JPEG, en fazla 60 KB
- İstemcinin Nakama'nın genel `UpdateAccount` API'si ile filtreyi atlaması engellendi; Google dışındaki giriş yöntemleri kapalı
- Doğum tarihi ve ülke, Nakama'nın herkese açık metadata alanına **yazılmaz** (diğer oyuncular göremez)
- Başka oyuncu profilinde gizlilik ayarları ve engelleme dikkate alınır

## Teknik kararlar

- **nakama-java yerine Nakama'nın resmi HTTP/WebSocket API'si (OkHttp ile):** nakama-java yalnızca JitPack üzerinden commit bazlı yayımlanıyor ve depo yaklaşık bir yıldır güncellenmemiş. Aynı sunucu API'sini OkHttp + kotlinx.serialization ile kullanmak daha az bağımlılık ve daha öngörülebilir derleme sağlıyor. Sunucu tarafı yine Nakama.
- **LibGDX henüz eklenmedi:** ilk kullanılacağı yer Aşama 3 (Disc Pool). Kullanılmayan kütüphane eklenmedi.
- **Bağımlılık sürümleri:** derleme güvenilirliği için kanıtlanmış kararlı sürümler seçildi (AGP 8.7.3, Kotlin 2.1.0, Compose BOM 2024.12.01, Gradle 8.11.1). Daha yeni sürümlere yükseltme, ilk başarılı CI derlemesinden sonra ayrı bir adım olarak yapılmalı.
- **Debug imza anahtarı depoda (`app/debug.keystore`):** Google girişinin çalışması için Google Cloud'a kayıtlı SHA-1 parmak izi her derlemede aynı olmalı. Bu anahtar sadece debug içindir; release anahtarı asla depoya konmaz (GitHub Secrets).

## Modüller

```
app/                 Uygulama, navigasyon, ana ekranlar, oyun kataloğu, hukuki metinler
core/model/          Saf Kotlin modeller + doğrulama kuralları (birim testli)
core/designsystem/   Tema, renkler, ortak Compose bileşenleri
networking/          Nakama HTTP istemcisi, oturum yönetimi (birim testli, MockWebServer)
authentication/      Google giriş, oturum saklama, giriş ekranı
profile/             Profil deposu, kayıt akışı, profil/düzenleme/gizlilik ekranları
backend/             docker-compose.yml, Nakama modülü + ayarı, LiveKit ayarı
.github/workflows/   APK derleme
```

## Kurulum

APK'nın giriş yapabilmesi için **çalışan bir sunucu** ve **Google OAuth istemcisi** gerekir. Bunlar olmadan derlenen APK açılır ama "Sunucu bağlantısı ayarlanmamış" ekranında kalır (sahte giriş yapılmaz).

### 1) Sunucu
**Ücretsiz deneme (önerilen):** Render (Nakama) + Neon (PostgreSQL), kart gerekmez → [docs/TELEFONDAN-KURULUM.md](docs/TELEFONDAN-KURULUM.md). `render.yaml` ve `backend/render/` bu kurulum içindir. Sınırlar: 15 dk boşta kalınca uyur (~1 dk uyanma), ~10–20 eşzamanlı oyuncu, sesli sohbet sunucusu yok.

**Kendi sunucun / VPS** (Oracle Always Free veya kiralık; hiç uyumaz, LiveKit dahil) → [docs/ORACLE-KURULUM.md](docs/ORACLE-KURULUM.md) ya da elle:
Ücretsiz barındırma garantisi yoktur: Nakama + PostgreSQL + LiveKit için en az ~2 GB RAM'li bir VPS gerekir; trafik ve ses aktarımı ek maliyet doğurabilir.
```sh
git clone https://github.com/cloudehesap1/RastoGame.git
cd RastoGame/backend
cp .env.example .env      # tüm değerleri değiştir (openssl rand -hex 24)
docker compose up -d
docker compose logs nakama | grep "Rasto modülü yüklendi"
```
Üretimde 7350 (Nakama) ve 7880 (LiveKit) portlarının önüne TLS'li bir ters vekil (ör. Caddy) koyun ve APK'yı `RASTO_NAKAMA_SSL=true` ile derleyin. Yönetim konsolu (7351) yalnızca sunucunun kendisinden erişilebilir.

### 2) Google Cloud (Google ile giriş)
1. Google Cloud Console → yeni proje → **OAuth izin ekranı** oluştur.
2. **Kimlik bilgileri → OAuth istemci kimliği → Web uygulaması** oluştur. Bu ID = `RASTO_GOOGLE_WEB_CLIENT_ID`.
3. Aynı projede **Android** türünde bir istemci daha oluştur:
   - Paket adı: `com.rasto.app`
   - SHA-1 (debug): `18:97:65:C2:AD:C4:6C:27:9F:BF:58:FB:73:31:03:7A:BE:0D:90:A4`

### 3) İstemci ayarları
Gizli olmayan APK ayarları (sunucu adresi, Nakama istemci anahtarı, Google Web Client ID) `config/istemci.properties` dosyasındadır; bunlar zaten APK'nın içine girdiği için gizli değildir. Gerçek gizli anahtarlar yalnızca sunucudaki `backend/.env` dosyasındadır ve `kurulum.sh` tarafından rastgele üretilir.

Telefondan adım adım kurulum: **[docs/TELEFONDAN-KURULUM.md](docs/TELEFONDAN-KURULUM.md)**.

İsteğe bağlı olarak aynı değerler GitHub Secrets ile ezilebilir (Settings → Secrets and variables → Actions):

| Secret | Örnek | Not |
|---|---|---|
| `RASTO_NAKAMA_HOST` | `oyun.ornek.com` | sunucu adresi |
| `RASTO_NAKAMA_PORT` | `443` veya `7350` | |
| `RASTO_NAKAMA_SSL` | `true` / `false` | |
| `RASTO_NAKAMA_SERVER_KEY` | `.env` içindeki `NAKAMA_SERVER_KEY` | |
| `RASTO_GOOGLE_WEB_CLIENT_ID` | `xxxx.apps.googleusercontent.com` | |
| `RASTO_RELEASE_KEYSTORE_BASE64` + `_STORE_PASSWORD`, `_KEY_ALIAS`, `_KEY_PASSWORD` | | isteğe bağlı, release için |

### 4) APK
Her başarılı derleme doğrudan indirilebilir APK'yı şuraya koyar: **https://github.com/cloudehesap1/RastoGame/releases/download/son-surum/Rasto.apk** Workflow ayrıca birim testlerini, Lua sözdizimini ve docker-compose dosyasını kontrol eder.

## Bilinen eksikler (Aşama 1)
- Kod bu ortamda Android SDK olmadığı için **derlenemedi**; ilk doğrulama GitHub Actions'ta olacak. `core/model` modülü yerelde derlendi ve testleri geçti.
- Gerçek cihazda Google giriş + sunucu akışı henüz test edilmedi (sunucu ve OAuth istemcisi gerekli).
- Çevrimiçi durumu Nakama'da WebSocket bağlantısıyla belirlenir; Aşama 2'ye kadar diğer oyuncular çevrimdışı görünür.
- Profil fotoğrafları için otomatik uygunsuz içerik denetimi yok (Aşama 7: şikâyet + moderasyon).
- Engelleme listesi arayüzü Aşama 2–5'te.

## Açık kaynak bileşenler
Bkz. [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md).
