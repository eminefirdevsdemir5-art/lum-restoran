# LUMÉ RESTAURANT – UYGULAMA GELİŞTİRME PLANI (IMPLEMENTATION PLAN)

> **Proje Adı:** Lumé Restaurant – Profesyonel Masaüstü Restoran Otomasyonu  
> **Slogan:** *A Taste of Elegance*  
> **Hedef Platform:** Windows Masaüstü Uygulaması (Java 21 + JavaFX 21 + Spring Boot 3.4 + MySQL 8.4)

---

## 1. Windows Ortam İnceleme Özeti

Geliştirme başlangıcında Windows ortamı doğrulanmıştır:

| Bileşen | Durum | Detay |
|---------|-------|-------|
| Proje Klasörü | Hazır | `C:\Users\emine\OneDrive\Desktop\lumérestoran` (temiz klasör) |
| Java 21 JDK | Kurulu | Eclipse Adoptium Temurin `21.0.12.1 LTS` (`JAVA_HOME` tanımlı) |
| `jlink` / `jpackage` | Kurulu | JDK 21 ile birlikte hazır (`21.0.12.1`) |
| MySQL Server | Kurulu & Çalışıyor | `MySQL Server 8.4` (`MySQL84` servisi aktif, port `3306`) |
| Maven | Sistemde yok | Yönetici yetkisi gerektirmeyen **Maven Wrapper (`mvnw.cmd`)** eklendi |
| MySQL Workbench | Sistemde yok | İsteğe bağlı kurulum için kullanıcıya bilgi verilecek; `sql/` dosyaları Workbench uyumlu hazırlandı |
| WiX Toolset | Sistemde yok | Taşınabilir `.exe` paketi (`jpackage --type app-image`) harici araç olmadan üretilir |

---

## 2. Mimari Özet

Ana uygulama **tarayıcı gerektirmeyen gerçek bir Windows JavaFX masaüstü uygulamasıdır**.

- **`lume-common`**: Paylaşılan DTO'lar, enum'lar, doğrulama kuralları, Türk lirası ve tarih biçimlendiricileri, soyut temel sınıflar.
- **`lume-backend`**: Spring Boot 3.4, Spring Security (JWT + BCrypt + RBAC + giriş sınırlaması), Spring Data JPA, Flyway, MySQL 8.4, WebSocket (STOMP), ZXing QR, OpenPDF, Apache POI, yardımcı mobil QR menü modülü ve 6+ aylık tutarlı demo veri yükleyici (`demo` profili).
- **`lume-desktop`**: JavaFX 21, Scene Builder uyumlu FXML ekranları, lüks Açık/Koyu CSS temaları (`#F5F0E6`, `#C5A46D`, `#232323`, `#34483D`, `#FFFFFF`), yerel görseller/fontlar/sesler, JavaFX Canvas/Pane etkileşimli 30 masalık yerleşim planı, JavaFX Charts tabanlı 28 istatistik, çoklu pencere **Sunum Modu** (4 rol aynı anda senkronize).

---

## 3. Geliştirme Aşamaları

### Aşama 1 – Altyapı ve Veritabanı
- Çok modüllü Maven + `mvnw.cmd` kurulumu
- Ortam değişkeni tabanlı yapılandırma (`.env.example`, `.gitignore`)
- `lume_restaurant` veritabanı için 50+ tabloluk normalize Flyway migration (`V1__init_schema.sql`) ve `sql/` Workbench dosyaları

### Aşama 2 – Marka Kimliği, Güvenlik ve Kimlik Doğrulama
- Lumé Restaurant logosu, özel pencere ikonu, renk paleti, Açık/Koyu CSS teması
- Splash Screen (arka planda backend/DB sağlık kontrolü)
- Split-screen Giriş ve Kayıt ekranları, BCrypt, JWT, RBAC, şifre sıfırlama token mekanizması, giriş denemesi sınırlaması

### Aşama 3 – Zengin Dijital Menü ve Kombinasyonlar
- 11 kategori, 53 menü ürünü, 6 özel menü kombinasyonu
- Her ürüne özel yerel yüksek kaliteli görsel (internetsiz sunuma uygun)
- Ürün detay penceresi (ekstra malzemeler, yan ürünler, alerjenler, sipariş notları, yorumlar)
- 17 farklı arama/filtre/sıralama seçeneği ve favoriler

### Aşama 4 – Görsel Masa Yönetimi, Sipariş, Mutfak, Garson ve Canlı Takip
- 30 masa: Salon (12), Bahçe (10), Teras (8) – Canvas/Pane/Shape etkileşimli kat planı + sürükle-bırak düzenleme
- BigDecimal tabanlı sepet ve backend fiyat doğrulaması
- 6 aşamalı animasyonlu Canlı Sipariş Takibi + WebSocket senkronizasyonu
- 4 sütunlu Mutfak KDS paneli (sesli/görsel bildirim, gecikme uyarısı, tahmini süre güncelleme)
- Garson paneli (sorumlu masalar, garson çağrıları, servis onayı, masa taşıma/birleştirme)
- Rol bazlı bildirim merkezi ve JavaFX toast bildirimleri

### Aşama 5 – Rezervasyon, QR Kod ve Ödeme Sistemi
- Takvimli & görsel masa seçicili rezervasyon (çakışma, kapasite ve geçmiş tarih engeli)
- Masa özel ZXing QR kod üretimi, indirme/yazdırma, önizleme/test ekranı ve güvenli yardımcı mobil QR menü
- Nakit/Kart simülasyon ödemesi, kişi bazlı & ürün bazlı hesap bölüştürme, kısmi ödeme, fiş/PDF hesap özeti, çift ödeme engeli

### Aşama 6 – Puanlama, Değerlendirme, Sadakat ve Kampanyalar
- 1–5 yıldızlı yemek puanlama, fotoğraflı yorum, yönetici yanıtı (yalnızca teslim edilmiş kalemler, çift puanlama engeli)
- 7 kriterli restoran deneyimi ve garson değerlendirmesi
- Lumé Privilege (10 TL = 1 puan, Bronze/Silver/Gold/Platinum kartları, ödüller, puan düzeltme/iade kuralları)
- 8 kampanya türü, kullanım limiti, çakışma/birleştirme kontrolü ve veritabanı tabanlı kişiselleştirilmiş öneri algoritması

### Aşama 7 – Stok, Tedarikçi, Personel, Vardiya ve Finans
- Reçete tabanlı otomatik stok düşümü (mutfak onayında), iptal iadesi, eksi stok engeli, kritik stok uyarısı
- Tedarikçi, personel, vardiya takvimi, maaş (sadece ADMIN erişimi), gelir/gider yönetimi ve net kâr hesabı

### Aşama 8 – Yönetici Dashboard, 28 İstatistik ve Menü Yönetimi
- Açılır kapanır 20 maddelik yan menü, karşılaştırmalı KPI kartları
- 28 gerçek veritabanı tabanlı JavaFX Chart analizi (Line, Bar, Pie, Area, Yatay Bar, Halka) ve ay sonu özet sorguları
- Kodsuz Menü/Kategori/Kombinasyon/Görsel (FileChooser) yönetimi

### Aşama 9 – PDF ve Excel Raporlama
- 15 farklı rapor için Türkçe karakter destekli OpenPDF ve Apache POI Excel üretici
- JavaFX FileChooser ile kaydetme ve varsayılan uygulamayla açma

### Aşama 10 – Derse Özel Sunum Modu, Testler ve Windows Paketleme
- Aynı bilgisayarda 4 ayrı senkronize JavaFX penceresi (Yönetici, Garson, Mutfak, Müşteri) + demo hızlı giriş
- 6+ aylık tutarlı demo veri seti (`demo` profili)
- JUnit 5 & Spring Boot Test süiti
- `jpackage` + `jlink` taşınabilir Windows paketi, tek tıkla başlatıcı (`LumeRestaurant.bat` / `.ps1`) ve masaüstü kısayolu
