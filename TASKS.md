# LUMÉ RESTAURANT – GÖREV LİSTESİ (TASKS)

> Son Güncelleme: Tamamlanan ve doğrulanan maddeler işaretlenmiştir. Canlı MySQL şifresiyle kullanıcı bilgisayarında görsel onay bekleyen manuel adımlar açıkça belirtilmiştir.

## Aşama 1 – Altyapı ve Veritabanı
- [x] Windows ortam kontrolü (Java 21, `JAVA_HOME`, MySQL 8.4 `MySQL84` servisi, `jpackage`/`jlink`, portlar)
- [x] Proje planı ve dokümantasyon dosyalarının oluşturulması (`IMPLEMENTATION_PLAN.md`, `ARCHITECTURE.md`, `DATABASE_SCHEMA.md`, `TASKS.md`, `TEST_PLAN.md`, `SUNUM_REHBERI.md`, `README.md`)
- [x] Çok modüllü Maven proje yapısı (`lume-common`, `lume-backend`, `lume-desktop`) ve Windows `mvnw.cmd`
- [x] Ortam değişkenli yapılandırma (`.env.example`, `.gitignore`, gizli bilgi koruması)
- [x] `lume_restaurant` MySQL veritabanı şeması (Flyway `V1__init_schema.sql`, `V2__seed_reference_data.sql` + MySQL Workbench `sql/` dosyaları; 51 tablo, Hibernate `ddl-auto: validate` doğrulandı)

## Aşama 2 – Marka Kimliği, Güvenlik ve Kimlik Doğrulama
- [x] Lumé Restaurant logosu, pencere ikonu (`.png`/`.ico`), renk paleti (`#F5F0E6`, `#C5A46D`, `#232323`, `#34483D`, `#FFFFFF`)
- [x] Yerel restoran fotoğrafları, 53 yemek + 6 kombinasyon + 11 kategori görseli, 3 WAV bildirim sesi (tamamı yerel, internetsiz çalışır)
- [x] Açık ve koyu JavaFX CSS temaları, ortak bileşenler, Toast ve Skeleton loading
- [x] Splash Screen (arka planda backend + DB sağlık kontrolü ve anlaşılır Türkçe hata mesajı)
- [x] 4 rol (ADMIN, WAITER, KITCHEN, CUSTOMER), BCrypt, JWT, RBAC, giriş denemesi sınırlaması
- [x] Split-screen Giriş, Müşteri Kayıt, Şifremi Unuttum (süreli token + demo uyarısı), Güvenli hesap değiştirme

## Aşama 3 – Zengin Dijital Menü ve Kombinasyonlar
- [x] 11 ana kategori ve 53 menü ürünü (tam fiyat, açıklama, içindekiler, alerjen, hazırlama süresi, ekstra, yan ürün)
- [x] 6 özel menü kombinasyonu ve ayrı bileşen stok takibi (`Mini Burger`, `Taze Meyve Suyu` dahil)
- [x] Menü ekranı (kategori sekmeleri, responsive kartlar, 17 arama/filtre/sıralama, favoriler)
- [x] Modern Ürün Detay penceresi (dinamik ekstra fiyat hesabı, yan ürün, sipariş notu, yorumlar)

## Aşama 4 – Görsel Masa Planı, Sipariş, Canlı Takip, Mutfak ve Garson
- [x] 30 masalık etkileşimli görsel masa planı (Salon 12, Bahçe 10, Teras 8 – dekorasyonlu Canvas/Pane)
- [x] Masa durumları (Boş/Dolu/Rezerve/Temizleniyor), detay kartı, aç/kapa/taşı/birleştir/garson ata
- [x] Yönetici yeni masa ekleme, kapasite güncelleme ve sürükle-bırak konum kaydetme
- [x] Sepet ve BigDecimal backend fiyat doğrulamalı sipariş sistemi
- [x] 6 aşamalı Canlı Sipariş Takibi (animasyonlu ilerleme çubuğu, kalem bazlı durum, kalan süre)
- [x] Mutfak KDS paneli (4 sütun, sesli/görsel bildirim, gecikme uyarısı, tahmini süre güncelleme, günlük istatistik)
- [x] Garson paneli (sorumlu masalar, hazır yemek & garson çağırma bildirimleri, servis onayı, büyük butonlar)
- [x] WebSocket gerçek zamanlı senkronizasyon + otomatik yeniden bağlanma + rol bazlı bildirim merkezi

## Aşama 5 – Rezervasyon, QR Kod ve Ödeme Sistemi
- [x] Takvimli & masa seçicili Rezervasyon sistemi (çakışma, kapasite ve geçmiş tarih engeli testle doğrulandı)
- [x] Masa özel ZXing QR kod üretimi, indirme, önizleme/test ekranı ve güvenli yardımcı mobil QR web modülü
- [x] Ödeme sistemi (nakit/kart simülasyonu, kişi/ürün bazlı hesap bölüştürme, kısmi ödeme, çift ödeme engeli)

## Aşama 6 – Puanlama, Sadakat ve Kampanyalar
- [x] Yemek puanlama (1–5 yıldız, yorum, fotoğraf yükleme, yönetici yanıtı, yalnızca teslim edilmiş kalemler, çift puan engeli)
- [x] 7 kriterli Restoran Deneyimi puanlama + garson değerlendirmesi + bölüm bazlı memnuniyet
- [x] Lumé Privilege sadakat sistemi (10 TL = 1 puan, 4 seviye dijital kart, ödüller, iade düzeltmesi)
- [x] 8 tür kampanya, kullanım limiti, birleştirme kontrolü ve veritabanı tabanlı kişiselleştirilmiş öneriler

## Aşama 7 – İşletme Yönetimi
- [x] Reçete tabanlı stok yönetimi, mutfak onayında otomatik stok düşümü, iptal iadesi, kritik stok bildirimi
- [x] Tedarikçi yönetimi, stok hareket geçmişi
- [x] Personel ve vardiya yönetimi (takvim, performans grafikleri, maaş yalnız ADMIN erişimli)
- [x] Gelir ve gider yönetimi (çift gider engeli, tarih filtresi, net kâr işletme göstergesi)

## Aşama 8 – Yönetici Dashboard ve 28 Analiz
- [x] Açılır kapanır Yönetici Paneli ve karşılaştırmalı KPI kartları
- [x] 28 gerçek veritabanı tabanlı JavaFX Chart istatistiği ve ay sonu 8 yönetici sorusu
- [x] Kodsuz Menü, Kategori, Ekstra, Yan Ürün ve FileChooser fotoğraf yönetimi
- [x] Müşteri karşılama ekranı (şefin önerileri, popülerler, galeri, bölüm tanıtımları, yönetici düzenlemeli demo bilgiler)

## Aşama 9 – PDF ve Excel Raporlama
- [x] 15 farklı rapor için Türkçe karakter destekli OpenPDF ve Apache POI Excel üretici (otomatik testle doğrulandı)
- [x] JavaFX FileChooser ile kaydetme ve varsayılan uygulamayla açma

## Aşama 10 – Sunum Modu, Demo Verileri, Testler ve Windows Paketleme
- [x] 6+ aylık tutarlı demo verileri (`demo` profili)
- [x] Derse özel Sunum Modu (4 ayrı senkronize JavaFX penceresi + demo hızlı giriş)
- [x] JUnit 5 & Spring Boot Test otomatik test süiti (izole test veritabanı – 6/6 test geçti)
- [x] Windows taşınabilir masaüstü paketi (`jpackage` app-image), tek tıkla güvenli başlatıcı (`LumeRestaurant.bat` / `scripts\start-lume.ps1`) ve Masaüstü/Başlat Menüsü kısayolu
- [ ] Canlı MySQL şifresi girilerek kullanıcının ekranında görsel son kontrol (MySQL şifresi kullanıcı tarafından girilecektir)
