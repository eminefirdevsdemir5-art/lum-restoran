# LUMÉ RESTAURANT – DERS SUNUM REHBERİ (SUNUM_REHBERI.md)

## 1. Sunum Öncesi Kontrol Listesi

- [ ] `MySQL84` Windows servisinin çalıştığını doğrulayın (`Get-Service MySQL84`).
- [ ] `LUME_DB_PASSWORD` ortam değişkeninin tanımlı olduğunu kontrol edin.
- [ ] İnternet bağlantısı olmasa bile uygulamanın açıldığını doğrulayın (tüm görseller, fontlar ve sesler yereldir).
- [ ] Projeyi tek tıkla başlatmak için `scripts\start-lume.ps1` veya masaüstü kısayolunu kullanın.
- [ ] Ekran çözünürlüğünüz 1366x768 veya 1920x1080 ise Sunum Modu pencerelerini 2x2 ızgara düzeninde konumlandırın.

---

## 2. Sunum Modu Demo Hesapları (Yalnızca `demo` Profilinde Aktiftir)

| Rol | Kullanıcı Adı | Şifre | Panel |
|-----|---------------|-------|-------|
| Yönetici (ADMIN) | `admin` | `LumeAdmin2026!` | Yönetici Dashboard & Analitik |
| Garson (WAITER) | `garson1` | `LumeWaiter2026!` | Garson Masa & Servis Paneli |
| Mutfak (KITCHEN) | `mutfak1` | `LumeKitchen2026!` | Kitchen Display System (KDS) |
| Müşteri (CUSTOMER) | `musteri1` | `LumeCustomer2026!` | Lüks Müşteri Deneyimi |

> **Güvenlik Notu:** Demo hızlı giriş butonları yalnızca `spring.profiles.active=demo` profili açıkken etkinleşir ve arka planda gerçek JWT + BCrypt kimlik doğrulamasını kullanır.

---

## 3. 20 Adımlı Canlı Sunum Senaryosu

1. **Sunum Modunu Açın:** Giriş ekranındaki **"Sunum Modu (4 Pencere)"** butonuna tıklayarak Yönetici, Garson, Mutfak ve Müşteri pencerelerini aynı anda açın.
2. **Müşteri Girişi:** Müşteri penceresinde `musteri1` ile giriş yapın; karşılama ekranını, sadakat özetini ve salon/bahçe/teras tanıtımlarını gösterin.
3. **Bahçe Masası Seçimi:** Görsel masa planından **Bahçe** sekmesine geçin ve boş bir masayı (ör. `B-03`) seçin.
4. **Lumé Signature Burger:** Dijital menüde arama/filtreleme yapın, **Lumé Signature Burger** ürün kartına tıklayın.
5. **Kişiselleştirme:** **Ekstra cheddar (+35 TL)** ve yan ürün (**Patates kızartması**) seçin, not olarak *"Sos ayrı gelsin"* yazın ve sepete ekleyin.
6. **Siparişi Onaylayın:** Sepette BigDecimal ara toplam / genel toplamı gösterip siparişi onaylayın.
7. **Mutfak KDS'de Anlık Görünüm:** Mutfak penceresinde yeni siparişin sesli & görsel bildirimle **"Yeni Siparişler"** sütununa düştüğünü gösterin.
8. **Hazırlanıyor + Stok Düşümü:** Mutfakta **"Onayla & Hazırla"** butonuna basın; reçetedeki malzemelerin otomatik stoktan düştüğünü vurgulayın.
9. **Canlı Sipariş Takibi:** Müşteri penceresinde 6 aşamalı animasyonlu zaman çizelgesini ve tahmini kalan süreyi gösterin.
10. **Servise Hazır:** Mutfakta siparişi **"Servise Hazır"** aşamasına geçirin.
11. **Garson Bildirimi:** Garson penceresinde hazır yemek bildirimini gösterin.
12. **Teslim Onayı:** Garson yemeği teslim alıp **"Müşteriye Teslim Edildi"** olarak işaretlesin.
13. **Hesap İsteme:** Müşteri ekranından **"Hesap İste"** butonuna tıklayın; garson ekranında çağrı bildirimini gösterin.
14. **Ödeme Kaydı:** Garson hesap bölüştürme/ödeme ekranından ödemeyi kaydedip masayı kapatsın.
15. **Sadakat Puanı:** Müşteri **Lumé Privilege** dijital kartında kazanılan puanları (10 TL = 1 puan) ve ilerleme çubuğunu gösterin.
16. **Yemek Puanlama:** Müşteri teslim edilmiş **Lumé Signature Burger** için 5 yıldız + yorum eklesin; menü kartı puanının güncellendiğini gösterin.
17. **Restoran Deneyimi:** 7 kriterli restoran ve garson değerlendirmesini gönderin.
18. **Yönetici Grafikleri:** Yönetici penceresinde günlük ciro, en çok satılan yemekler ve müşteri memnuniyeti grafiklerinin anlık güncellendiğini gösterin.
19. **Stok & Masa Analizi:** Güncellenen stok hareketlerini ve Salon/Bahçe/Teras masa tercih oranlarını gösterin.
20. **PDF & Excel Rapor:** Raporlar sekmesinden **Aylık Satış Raporu**'nu PDF ve Excel olarak bilgisayara kaydedip açın.

---

## 4. Demo Verilerini Sıfırlama
Sunum provası sonrası demo verilerini temizlemek isterseniz Yönetici Paneli → Ayarlar → **"Demo Verilerini Sıfırla"** seçeneği yalnızca `demo` profilinde ve kullanıcı onayı alınarak çalışır.
