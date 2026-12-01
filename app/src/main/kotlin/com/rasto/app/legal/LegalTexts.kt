package com.rasto.app.legal

/**
 * Taslak metinler. Uygulama mağazada yayınlanmadan önce bir hukukçuya
 * (KVKK / GDPR uyumu açısından) kontrol ettirilmelidir.
 */
internal object LegalTexts {
    const val UPDATED = "1 Aralık 2026"

    val TERMS = """
Son güncelleme: $UPDATED

1. Hizmet
Rasto; mini oyunlar oynayabileceğin, diğer oyuncularla eşleşebileceğin ve yazılı/sesli sohbet edebileceğin bir sosyal oyun platformudur. Bazı özellikler geliştirme aşamasındadır ve uygulamada "Yakında" olarak işaretlenir.

2. Yaş sınırı
Rasto'yu kullanmak için en az 18 yaşında olmalısın. Yanlış doğum tarihi beyan eden hesaplar kapatılabilir.

3. Hesap
Google hesabınla giriş yaparsın. Hesabının güvenliğinden ve hesabınla yapılan işlemlerden sen sorumlusun. Kullanıcı adın benzersiz olmalı ve başkasını taklit etmemeli.

4. Davranış kuralları
Aşağıdakiler yasaktır: taciz, tehdit, nefret söylemi, cinsel içerik, başkalarının kişisel bilgilerini paylaşma, spam, dolandırıcılık, hile ve oyun açıklarını kötüye kullanma, bot veya sahte hesap kullanımı.

5. Moderasyon
Kurallara aykırı davranışlar şikâyet edilebilir. Rasto; kuralları ihlal eden hesapları uyarabilir, sohbetten kısıtlayabilir, geçici veya kalıcı olarak askıya alabilir.

6. Oyun sonuçları
Oyun hamleleri ve skorlar sunucuda doğrulanır. Hileli olduğu tespit edilen sonuçlar geçersiz sayılabilir.

7. Ücretler
Rasto şu an ücretsizdir; gerçek para ile satın alma veya kumar içermez.

8. Hesabı silme
Hesabını istediğin zaman Profil → Hesabı sil adımlarıyla kalıcı olarak silebilirsin.

9. Değişiklikler
Bu koşullar güncellenebilir. Önemli değişikliklerde uygulama içinde bilgilendirilirsin.
""".trimIndent()

    val PRIVACY = """
Son güncelleme: $UPDATED

Topladığımız bilgiler
• Google ile giriş: Google'ın doğruladığı hesap kimliğin. Google hesap parolan Rasto'ya hiçbir zaman iletilmez ve saklanmaz.
• Profil: kullanıcı adı, cinsiyet, doğum tarihi, ülke ve isteğe bağlı profil fotoğrafı.
• Oyun verileri: oynanan oyunlar, galibiyet/mağlubiyet istatistikleri, rozetler.
• Ayarlar: gizlilik tercihlerin.
• Teknik veriler: bağlantı ve güvenlik için gerekli sunucu kayıtları (ör. IP adresi, hata kayıtları).

Nasıl kullanıyoruz
• Hesabını oluşturmak ve seni diğer oyunculara göstermek.
• Yaş sınırını uygulamak (doğum tarihin diğer oyunculara gösterilmez).
• Oyuncu eşleştirme (aynı oyunu seçenler ve tercihlere göre).
• Güvenlik: engelleme, şikâyet, spam ve hile önleme.

Ne görünür
Kullanıcı adın, oyuncu numaran ve profil fotoğrafın diğer oyunculara görünür. Cinsiyet, ülke, çevrimiçi durumu ve istatistiklerin görünürlüğünü Gizlilik ayarlarından değiştirebilirsin.

Sesli sohbet
Sesli sohbet yalnızca sen mikrofonunu açtığında kurulur. Görüşmeler Rasto tarafından kaydedilmez.

Paylaşım
Verilerin satılmaz ve reklam amacıyla paylaşılmaz. Hizmeti çalıştırmak için kullanılan sunucu sağlayıcısında barındırılır.

Saklama ve silme
Hesabını Profil → Hesabı sil adımıyla sildiğinde profilin, fotoğrafın, istatistiklerin ve ayarların silinir. Güvenlik amacıyla tutulan sınırlı kayıtlar yasal süreler boyunca saklanabilir.

Haklarınız
Verilerine erişme, düzeltme ve silme talebinde bulunabilirsin. İletişim için uygulamanın mağaza sayfasındaki geliştirici iletişim adresini kullanabilirsin.
""".trimIndent()
}
