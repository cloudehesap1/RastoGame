# Rasto — Oracle Cloud ile sunucu (alternatif: hiç uyumayan, sesli sohbet dahil)

Bilgisayar gerekmez. Toplam ~20 dakika. Sonunda bana **2 şey** göndereceksin: sunucunun **IP adresi** ve Google **Web Client ID**.

## A) Oracle Cloud — ücretsiz sunucu (5–10 oyuncu için fazlasıyla yeterli)

1. **cloud.oracle.com** → *Start for free / Ücretsiz başla*.
   Ülke: Türkiye. Ev bölgesi (Home Region) olarak **Germany Central (Frankfurt)** seç (sonradan değişmez).
   Kart bilgisi kimlik doğrulaması içindir; "Always Free" kaynaklarda ücret kesilmez.
2. Giriş yaptıktan sonra: ☰ menü → **Compute → Instances → Create instance**.
3. **Name:** `rasto`
4. **Image and shape → Edit:**
   - Image: **Canonical Ubuntu 24.04**
   - Shape: **Ampere → VM.Standard.A1.Flex**, 2 OCPU, 12 GB bellek ("Always Free-eligible" yazar).
   - "Out of capacity" hatası alırsan: **AMD → VM.Standard.E2.1.Micro** seç (o da ücretsiz).
5. **Networking:** varsayılan yeni ağ kalsın, **Assign a public IPv4 address** işaretli olsun.
6. **Add SSH keys:** *No SSH keys* (sunucuya bağlanmamız gerekmeyecek).
7. **Show advanced options → Management → Initialization script → Paste cloud-init script** ve şu iki satırı yapıştır:
   ```
   #!/bin/bash
   curl -fsSL https://raw.githubusercontent.com/cloudehesap1/RastoGame/main/backend/kurulum.sh | bash
   ```
8. **Create**. Makine birkaç dakikada açılır, kurulum kendiliğinden ~5–10 dakika sürer.
9. **Portları aç:** Instance sayfasında **Primary VNIC → Subnet** bağlantısına tıkla → **Security → Default Security List → Add Ingress Rules**. Her biri için *Source CIDR* `0.0.0.0/0`:
   | IP Protocol | Destination Port Range |
   |---|---|
   | TCP | `80` |
   | TCP | `443` |
   | TCP | `7881` |
   | UDP | `50000-50100` |
10. Instance sayfasındaki **Public IP address** değerini kopyala → **bana gönder**.

## B) Google Cloud — "Google ile giriş" (ücretsiz, kart istemez)

1. **console.cloud.google.com** → üstten proje seçici → **New project** → ad: `Rasto` → Create.
2. ☰ → **Google Auth Platform** (veya *APIs & Services → OAuth consent screen*) → **Get started**:
   App name `Rasto`, destek e-postası senin e-postan, Audience **External**, iletişim e-postası → Create.
3. **Audience → Publish app** (herkes giriş yapabilsin diye; temel izinler için Google incelemesi gerekmez).
4. **Clients → Create client → Web application**, ad `Rasto Web` → Create → çıkan **Client ID**'yi kopyala → **bana gönder**.
5. **Clients → Create client → Android**:
   - Package name: `com.rasto.app`
   - SHA-1: `18:97:65:C2:AD:C4:6C:27:9F:BF:58:FB:73:31:03:7A:BE:0D:90:A4`
   - Create.

## Sonra ne olacak?
IP ve Client ID'yi gönderince ben ayarları depoya yazarım; GitHub sunucunun çalıştığını kontrol eder ve yeni APK'yı şu sabit bağlantıya koyar:

**https://github.com/cloudehesap1/RastoGame/releases/download/son-surum/Rasto.apk**

Sunucu, depoya yaptığım güncellemeleri her 10 dakikada bir kendiliğinden alır; senin bir şey yapmana gerek kalmaz.
