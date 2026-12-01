# Rasto — Telefondan ücretsiz sunucu kurulumu (Render + Neon)

Bilgisayar ve kredi kartı gerekmez. Toplam ~15 dakika. Sonunda bana **2 şey** göndereceksin:
1. Render'daki sunucu adresi (`https://....onrender.com`)
2. Google **Web Client ID** (`....apps.googleusercontent.com`)

---

## 1) Neon — veritabanı (~3 dk)

1. **https://neon.com** → **Sign up** → **Continue with GitHub**.
2. Proje oluştur:
   - Project name: `rasto`
   - Region: **AWS Europe Central 1 (Frankfurt)**
   - Diğerleri varsayılan kalsın → **Create project**.
3. Proje sayfasında **Connect** butonuna dokun.
4. Görünen ve `postgresql://` ile başlayan bağlantı adresini **Copy** ile kopyala.
   (İçinde şifre var; sadece bir sonraki adımda Render'a yapıştır, başka yerde paylaşma.)

## 2) Render — oyun sunucusu (~5 dk + kurulum beklemesi)

1. Şu bağlantıyı aç:
   **https://render.com/deploy?repo=https://github.com/cloudehesap1/RastoGame**
2. **GitHub ile giriş yap** (Sign in with GitHub).
3. Açılan kurulum sayfasında:
   - Blueprint Name: `rasto`
   - **DATABASE_URL** kutusuna Neon'dan kopyaladığın adresi yapıştır.
   - **Deploy Blueprint** (veya **Apply**) butonuna dokun.
4. 5–10 dakika bekle. **rasto-sunucu** servisinde durum **Live** olunca, sayfanın üstündeki
   `https://rasto-sunucu....onrender.com` adresini kopyala → **bana gönder**.

## 3) Google Cloud — "Google ile giriş" (~5 dk, kart istemez)

1. **https://console.cloud.google.com** → üstten proje seçici → **New project** → ad: `Rasto` → Create.
2. ☰ → **Google Auth Platform** (veya *APIs & Services → OAuth consent screen*) → **Get started**:
   App name `Rasto`, destek e-postası senin e-postan, Audience **External**, iletişim e-postası → Create.
3. **Audience → Publish app** (herkes giriş yapabilsin; temel izinler için Google incelemesi gerekmez).
4. **Clients → Create client → Web application**, ad `Rasto Web` → Create → **Client ID**'yi kopyala → **bana gönder**.
5. **Clients → Create client → Android**:
   - Package name: `com.rasto.app`
   - SHA-1: `18:97:65:C2:AD:C4:6C:27:9F:BF:58:FB:73:31:03:7A:BE:0D:90:A4`
   - Create.

---

## Sonra
İki bilgiyi gönderince ayarları depoya yazarım; GitHub sunucuyu kontrol eder ve yeni APK aynı bağlantıya gelir:
**https://github.com/cloudehesap1/RastoGame/releases/download/son-surum/Rasto.apk**

Sunucu, depoya yaptığım güncellemeleri kendiliğinden alır (Render otomatik yeniden kurar).

### Bilmen gerekenler
- Ücretsiz sunucu 15 dakika kimse kullanmazsa uyur; uygulamayı açan ilk kişi ~1 dakika "Sunucu uyanıyor…" görür.
- Rahat kapasite: aynı anda ~10–20 oyuncu. Daha fazlası için kiralık sunucuya geçilir (mevcut dosyalar hazır).
- Sesli sohbet (Aşama 4) için ileride ayrıca ücretsiz bir ses servisi (LiveKit Cloud) bağlanacak.
