# LUMÉ RESTAURANT – SİSTEM MİMARİSİ (ARCHITECTURE)

## 1. Genel Mimari Diyagram

```mermaid
flowchart LR
    subgraph Desktop["Windows Masaüstü Uygulaması (JavaFX 21)"]
        Splash["Splash Screen"]
        Auth["Giriş / Kayıt"]
        Pres["Sunum Modu (4 Pencere)"]
        Cust["Müşteri Paneli"]
        Waiter["Garson Paneli"]
        Kitchen["Mutfak KDS Paneli"]
        Admin["Yönetici Paneli"]
        ApiClient["ApiClient (HTTP/JSON + JWT)"]
        WsClient["RealtimeClient (WebSocket/STOMP)"]
    end

    subgraph Backend["Spring Boot 3.4 Backend (Localhost:8085)"]
        Sec["Spring Security (JWT + BCrypt + RBAC + RateLimit)"]
        Rest["REST Controllers (/api/v1/**)"]
        WsSrv["WebSocket Broker (/topic/**, /queue/**)"]
        QrWeb["Yardımcı Mobil QR Modülü (/qr/**)"]
        Svc["Service Katmanı (Transaction + Business Rules)"]
        Rep["PDF (OpenPDF) & Excel (Apache POI) & QR (ZXing)"]
        Jpa["Spring Data JPA Repositories"]
    end

    subgraph DB["MySQL 8.4 (lume_restaurant)"]
        Flyway["Flyway Migrations"]
        Tables["50+ İlişkisel Tablo (utf8mb4)"]
    end

    Desktop --> ApiClient
    Desktop --> WsClient
    ApiClient -->|HTTPS/HTTP REST + Bearer JWT| Sec
    WsClient -->|WebSocket + JWT| WsSrv
    Sec --> Rest --> Svc
    Svc --> Rep
    Svc --> Jpa --> Tables
    QrWeb --> Svc
    Flyway --> Tables
```

---

## 2. Çok Modüllü Maven Yapısı

```text
lumérestoran/
├── pom.xml                        # Ana Maven POM (Java 21, Spring Boot 3.4, JavaFX 21)
├── mvnw.cmd / .mvn/               # Windows Maven Wrapper
├── sql/                           # MySQL Workbench uyumlu şema & seed SQL dosyaları
├── scripts/                       # Windows tek tık başlatıcı, paketleme ve kısayol betikleri
├── lume-common/                   # Ortak DTO, Enum, Validation, Utility, OOP temelleri
│   └── src/main/java/com/lume/common/
│       ├── dto/
│       ├── enums/
│       ├── utility/
│       └── validation/
├── lume-backend/                  # Spring Boot REST + WebSocket + JPA + Güvenlik + Raporlama
│   └── src/main/java/com/lume/backend/
│       ├── config/                # Security, WebSocket, Jackson, CORS, Async
│       ├── controller/            # REST & yardımcı QR web kontrolcüleri
│       ├── entity/                # JPA varlık sınıfları (BaseEntity kalıtımı)
│       ├── exception/             # GlobalExceptionHandler & özel iş istisnaları
│       ├── mapper/                # Entity <-> DTO dönüştürücüler
│       ├── repository/            # Spring Data JPA sorguları ve analitik projeksiyonlar
│       ├── security/              # JWT, BCrypt, RBAC, LoginAttemptService
│       ├── service/               # İş mantığı (Order, Stock, Loyalty, Analytics, Report...)
│       └── websocket/             # Gerçek zamanlı olay yayıncısı
└── lume-desktop/                  # JavaFX 21 Masaüstü Uygulaması (Ana Arayüz)
    └── src/main/java/com/lume/desktop/
    │   ├── component/             # Tekrar kullanılabilir lüks JavaFX bileşenleri
    │   ├── controller/            # FXML Controller sınıfları
    │   ├── service/               # HTTP ApiClient, SessionManager, WebSocketClient, SoundManager
    │   ├── ui/                    # StageManager, ThemeManager, ToastManager, PresentationLauncher
    │   └── viewmodel/             # Gözlemlenebilir ekran modelleri
    └── src/main/resources/
        ├── fxml/                  # Scene Builder uyumlu FXML dosyaları
        ├── css/                   # light-theme.css, dark-theme.css, base.css
        ├── images/                # Logo, restoran galerisi, 53 yemek + 6 kombinasyon görseli
        ├── icons/                 # Uygulama pencere ikonu (.png/.ico) ve vektör ikonlar
        ├── fonts/                 # Playfair Display & Poppins (veya açık lisanslı eşdeğeri)
        └── sounds/                # Mutfak yeni sipariş & bildirim WAV sesleri
```

---

## 3. Nesne Yönelimli Programlama (OOP) İlkeleri

| İlke | Projede Gerçek Kullanımı |
|------|--------------------------|
| **Abstraction** | `BaseEntity` (ortak ID, `createdAt`, `updatedAt`), `AbstractReportExporter` (PDF/Excel ortak akışı), `AbstractPanelController` (JavaFX ortak panel yaşam döngüsü) |
| **Inheritance** | Tüm JPA varlıkları `BaseEntity`'den; `PdfReportExporter` ve `ExcelReportExporter` `AbstractReportExporter`'dan; `AdminController`, `WaiterController`, `KitchenController`, `CustomerController` `AbstractPanelController`'dan türer |
| **Polymorphism** | `DiscountStrategy` arayüzünün `PercentageDiscountStrategy`, `FixedAmountDiscountStrategy`, `TimeWindowDiscountStrategy` implementasyonları; `ReportExporter` arayüzü üzerinden farklı çıktı formatlarının tek arayüzle üretimi |
| **Encapsulation** | Tüm entity/DTO alanları `private`, parasal hesaplamalar `BigDecimal` koruma metotlarıyla, stok ve sadakat bakiyesi eksiye düşmeyi önleyen domain metotlarıyla kapsüllenmiştir (`deductStock`, `redeemPoints`) |
| **Interface** | `ReportExporter`, `DiscountStrategy`, `RealtimeListener`, `RefreshableView`, Spring Data JPA repository arayüzleri |
| **Exception Handling** | `LumeBusinessException`, `InsufficientStockException`, `ReservationConflictException`, `DuplicatePaymentException`, `UnauthorizedRoleException` ve `GlobalExceptionHandler` ile Türkçe kullanıcı dostu yanıtlar |

---

## 4. Çoklu Threading ve JavaFX Donmama Garantisi

- Tüm ağ çağrıları (REST), rapor üretimi, görsel yükleme ve açılış sağlık kontrolleri `javafx.concurrent.Task` / `ExecutorService` üzerinde arka planda yürütülür.
- Tüm arayüz güncellemeleri ve WebSocket geri çağrıları kesinlikle `Platform.runLater(...)` ile JavaFX Application Thread'e aktarılır.
- Sunum modunda açılan her pencere kendi izole `SessionContext` ve `RealtimeClient` örneğini taşır; böylece aynı anda 4 farklı rol bağımsız JWT token ile çalışır ve anlık WebSocket olaylarıyla birbirini günceller.
