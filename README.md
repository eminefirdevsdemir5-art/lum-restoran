# LUMÉ RESTAURANT – Profesyonel Masaüstü Restoran Otomasyonu

> *A Taste of Elegance*  
> Java 21, JavaFX 21, Spring Boot 3.4 ve MySQL 8.4 (veya gömülü taşınabilir veritabanı) ile geliştirilen profesyonel **Windows, macOS (Apple Silicon & Intel) ve Linux** uyumlu masaüstü restoran otomasyon uygulaması.

> LUMÉ Restaurant, restoranların günlük operasyonlarını dijital ortamda yönetebilmesi amacıyla geliştirilmiş profesyonel bir masaüstü restoran otomasyon sistemidir.

Uygulama; masa yönetimi, dijital menü, sipariş takibi, rezervasyon, ödeme işlemleri, mutfak yönetimi ve personel işlemleri gibi restoran faaliyetlerini tek bir platformda birleştirir.

Sistem, farklı kullanıcı rollerine (Yönetici, Garson, Mutfak ve Müşteri) göre yetkilendirilmiş bir yapı sunarak her kullanıcının kendi görev ve sorumluluklarına uygun işlemleri gerçekleştirmesini sağlar.

LUMÉ Restaurant'ın temel amacı, restoran yönetim süreçlerini kolaylaştırmak, operasyonel verimliliği artırmak ve kullanıcılar için düzenli, güvenli ve modern bir yönetim deneyimi sunmaktır.

Uygulama, Java ve JavaFX teknolojileri kullanılarak masaüstü ortamında geliştirilmiş olup MySQL veritabanı ile veri yönetimi sağlamaktadır.

---

## 1. Özellik Özeti

- **Gerçek Windows Masaüstü Uygulaması:** JavaFX 21 + Scene Builder uyumlu FXML + Açık/Koyu lüks CSS teması (tarayıcı gerektirmez).
- **4 Rol & Tam Güvenlik:** `ADMIN`, `WAITER`, `KITCHEN`, `CUSTOMER` (JWT + BCrypt + RBAC + giriş denemesi sınırlaması + denetim kayıtları).
- **30 Masalık Görsel Kat Planı:** Salon (12), Bahçe (10), Teras (8) – etkileşimli Canvas/Pane yerleşim, sürükle-bırak düzenleme.
- **Zengin Dijital Menü:** 11 kategori, 53 ürün, 6 özel menü kombinasyonu, her ürüne özel yerel fotoğraf, ekstra malzemeler, alerjenler, 17 arama/filtreleme seçeneği.
- **Gerçek Zamanlı Senkronizasyon:** WebSocket üzerinden 6 aşamalı Canlı Sipariş Takibi, 4 sütunlu Mutfak KDS (sesli uyarı), Garson çağrı & servis bildirimleri.
- **Rezervasyon, QR & Ödeme:** Çakışma engelli rezervasyon, ZXing masa QR kodları + yardımcı mobil QR menü, hesap bölüştürme, nakit/kart simülasyonu.
- **Puanlama & Lumé Privilege:** 1–5 yıldız yemek/restoran/garson puanlama, dijital üyelik kartları, 10 TL = 1 puan, ödüller, 8 kampanya türü ve kişiselleştirilmiş öneriler.
- **İşletme Yönetimi & 28 Analiz:** Reçete tabanlı otomatik stok düşümü, tedarikçi, personel, vardiya, gelir-gider, 28 JavaFX Chart analizi, 15 Türkçe PDF & Excel raporu.
- **Derse Özel Sunum Modu:** Aynı bilgisayarda 4 ayrı senkronize pencere (Yönetici, Garson, Mutfak, Müşteri).

---

## 2. Kurulum Gereksinimleri (Windows & macOS)

### A) Windows (Tüm Bilgisayarlar – Sıfır Kurulum & Şifresiz)
- Paketlenmiş `dist/LumeRestaurant` klasörü gömülü Java 21 içerir ve varsayılan olarak **gömülü kalıcı veritabanıyla (`portable` mod) hiç şifre sormadan** açılır.
- Başlatmak için **`LumeRestaurant.bat`** dosyasına çift tıklamanız yeterlidir.
- Kendi bilgisayarınızda özellikle yerel **MySQL 8.4** ile çalıştırmak isterseniz **`LumeRestaurant-MySQL.bat`** dosyasını kullanabilirsiniz.

### B) macOS (Apple Silicon M1/M2/M3/M4 & Intel) ve Linux
- Yalnızca **Java 21 (JDK 21)** kurulu olmalıdır (`brew install --cask temurin@21` veya [Adoptium JDK 21](https://adoptium.net/temurin/releases/?version=21)).
- **Maven ve MySQL gerekmez:** Varsayılan olarak hiç şifre sormadan gömülü kalıcı veritabanıyla (`data/lume_restaurant.mv.db`) açılır. Yerel MySQL ile açmak için `LumeRestaurant-MySQL.command` veya `LUME_DB_MODE=mysql bash scripts/start-lume.sh` kullanabilirsiniz.
- **Başlatma (Terminal veya Finder):**
  ```bash
  # İlk kez çalıştırmadan önce (Windows'tan kopyalandıysa bir kerelik):
  chmod +x LumeRestaurant.command LumeRestaurant-MySQL.command mvnw scripts/*.sh

  # Başlatma (veya Finder'da LumeRestaurant.command dosyasına çift tıklayın):
  ./scripts/start-lume.sh
  ```
  > `chmod +x` yapmadan doğrudan çalıştırmak isterseniz: `bash scripts/start-lume.sh`

| Gereksinim | Önerilen Sürüm | Not |
|-----------|----------------|-----|
| Java JDK | Java 21 LTS (Temurin) | Windows'ta gömülü gelir; macOS/Linux'ta JDK 21 kurulmalıdır |
| MySQL Server | MySQL 8.4 (İsteğe bağlı) | Kurulu değilse otomatik gömülü `portable` veritabanı kullanılır |
| Maven | Gerekmez (`mvnw.cmd` / `mvnw` dahildir) | İlk derlemede otomatik indirilir |
| MySQL Workbench | İsteğe bağlı (SQL inceleme için) | — |

---

## 3. Ortam Değişkenleri ve MySQL Yapılandırması

MySQL şifresi güvenlik gereği kaynak koda yazılmaz. Başlatmadan önce PowerShell'de ortam değişkenlerini ayarlayın (`.env.example` dosyasını inceleyin):

```powershell
$env:LUME_DB_URL = "jdbc:mysql://localhost:3306/lume_restaurant?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Europe/Istanbul&createDatabaseIfNotExist=true&allowPublicKeyRetrieval=true&useSSL=false"
$env:LUME_DB_USERNAME = "root"
$env:LUME_DB_PASSWORD = "BURAYA_MYSQL_SIFRENIZI_YAZIN"
$env:LUME_JWT_SECRET = "LumeRestaurant2026SuperGuvenliJwtAnahtariEnAz64KarakterUzunlukta!"
$env:SPRING_PROFILES_ACTIVE = "demo"
```

### Veritabanı Oluşturma (İsteğe Bağlı Manuel / Workbench)
Flyway uygulama açılışında tabloları otomatik oluşturur. MySQL Workbench veya CLI üzerinden incelemek isterseniz:
```powershell
& "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe" -u root -p < sql\01_create_database_and_schema.sql
```

---

## 4. Projeyi Çalıştırma (Windows PowerShell)

### Yöntem A – Tek Tıkla Otomatik Başlatma (Önerilen)
```powershell
.\scripts\start-lume.ps1
```
Bu betik önce `lume-backend` servisini başlatır, sağlık kontrolünü bekler ve ardından `lume-desktop` JavaFX uygulamasını açar. Uygulama kapandığında yalnızca kendi başlattığı backend sürecini güvenli şekilde kapatır.

### Yöntem B – Ayrı Terminallerde Manuel Başlatma
1. **Derleme:**
   ```powershell
   .\mvnw.cmd clean install -DskipTests
   ```
2. **Backend Başlatma (1. PowerShell penceresi):**
   ```powershell
   .\mvnw.cmd -pl lume-backend spring-boot:run "-Dspring-boot.run.profiles=demo"
   ```
3. **JavaFX Masaüstü Uygulamasını Başlatma (2. PowerShell penceresi):**
   ```powershell
   .\mvnw.cmd -pl lume-desktop javafx:run
   ```

---

## 5. Testleri Çalıştırma

Otomatik testler gerçek veritabanını değiştirmez (izole test ortamı kullanır):
```powershell
.\mvnw.cmd test
```

---

## 6. Masaüstü Uygulaması Olarak Paketleme (Windows & macOS)

Taşınabilir Windows uygulama paketi (`jpackage` + `jlink`) ve masaüstü kısayolu oluşturmak için:
```powershell
.\scripts\package-windows.ps1
```

Taşınabilir macOS `.app` uygulama paketi (`dist/LumeRestaurant.app`) oluşturmak için (Mac üzerinde):
```bash
bash scripts/package-macos.sh
```
> **Başka Bilgisayara Taşıma Notu:** Paketlenen uygulama gömülü Java 21 çalışma ortamı içerir. Hedef bilgisayarda **MySQL Server** kurulu ise otomatik tespit edilip kullanılabilir; kurulu değilse **gömülü kalıcı veritabanı (`portable` profili)** ile sıfır kurulumla çalışır.

---

## 7. Telefonla QR Menü Yerel Ağ Erişimi

1. Bilgisayarınızın yerel IP adresini öğrenin (`ipconfig` → IPv4 adresi, örn. `192.168.1.42`).
2. `LUME_PUBLIC_BASE_URL="http://192.168.1.42:8085"` ortam değişkenini tanımlayın.
3. Windows Güvenlik Duvarı'nda TCP `8085` portuna yerel ağ izni verin.
4. Telefonu aynı Wi-Fi ağına bağlayıp masa QR kodunu okutun.
5. Telefon gerekmeden test etmek için Yönetici Paneli → **QR Kodları** → **"QR Önizleme / Test"** penceresini kullanabilirsiniz.

---

## 8. Demo Hesapları (`demo` Profili)

| Rol | Kullanıcı Adı | Şifre |
|-----|---------------|-------|
| Yönetici | `admin` | `LumeAdmin2026!` |
| Garson | `garson1` | `LumeWaiter2026!` |
| Mutfak | `mutfak1` | `LumeKitchen2026!` |
| Müşteri | `musteri1` | `LumeCustomer2026!` |

---

## 9. Olası Hatalar ve Çözümleri

- **`Access denied for user 'root'`:** `$env:LUME_DB_PASSWORD` değişkeninin MySQL şifrenizle eşleştiğinden emin olun.
- **`Port 8085 already in use`:** Başka bir uygulama portu kullanıyorsa `$env:LUME_BACKEND_PORT="8086"` ve `$env:LUME_API_BASE_URL="http://localhost:8086"` ile farklı port seçin.
- **`MySQL84` servisi kapalı:** PowerShell'i yönetici olarak açıp `Start-Service MySQL84` komutunu çalıştırın.
- **Türkçe karakter bozukluğu:** Veritabanının `utf8mb4_turkish_ci` ile oluşturulduğunu doğrulayın.
