# LUMÉ RESTAURANT – VERİTABANI ŞEMASI (DATABASE SCHEMA)

- **Veritabanı Adı:** `lume_restaurant`
- **Karakter Seti / Karşılaştırma:** `utf8mb4` / `utf8mb4_turkish_ci` (tam Türkçe karakter desteği)
- **Motor:** `InnoDB` (ACID transaction + foreign key bütünlüğü)
- **Migration Aracı:** Flyway (`lume-backend/src/main/resources/db/migration/V1__init_schema.sql`)
- **MySQL Workbench Dosyaları:** `sql/01_create_database_and_schema.sql` ve `sql/02_seed_reference_data.sql` (`CREATE TABLE IF NOT EXISTS` ve idempotent `INSERT IGNORE` ile Flyway çakışması engellenir)

---

## 1. ER Diyagramı

```mermaid
erDiagram
    USERS ||--o{ USER_ROLES : has
    ROLES ||--o{ USER_ROLES : assigned
    USERS ||--o| CUSTOMERS : profile
    USERS ||--o| EMPLOYEES : profile
    USERS ||--o{ NOTIFICATIONS : receives
    USERS ||--o{ AUDIT_LOGS : triggers
    USERS ||--o{ PASSWORD_RESET_TOKENS : requests

    RESTAURANT_SECTIONS ||--o{ RESTAURANT_TABLES : contains
    RESTAURANT_TABLES ||--o{ TABLE_SESSIONS : hosts
    RESTAURANT_TABLES ||--o{ RESERVATIONS : booked_for
    RESTAURANT_TABLES ||--o{ ORDERS : receives
    RESTAURANT_TABLES ||--o{ WAITER_CALLS : triggers
    EMPLOYEES ||--o{ SHIFTS : scheduled
    EMPLOYEES ||--o{ TABLE_SESSIONS : serves

    CATEGORIES ||--o{ PRODUCTS : groups
    PRODUCTS ||--o{ PRODUCT_IMAGES : has
    PRODUCTS ||--o{ PRODUCT_ALLERGENS : contains
    ALLERGENS ||--o{ PRODUCT_ALLERGENS : listed_in
    PRODUCTS ||--o{ PRODUCT_OPTIONS : offers
    PRODUCTS ||--o{ PRODUCT_EXTRAS : customizes
    PRODUCTS ||--o| RECIPES : defined_by
    RECIPES ||--o{ RECIPE_ITEMS : requires
    INGREDIENTS ||--o{ RECIPE_ITEMS : used_in
    INGREDIENTS ||--o| INVENTORY : tracked_by
    INGREDIENTS ||--o{ STOCK_TRANSACTIONS : logs
    SUPPLIERS ||--o{ INGREDIENTS : supplies

    COMBO_MENUS ||--o{ COMBO_MENU_ITEMS : consists_of
    PRODUCTS ||--o{ COMBO_MENU_ITEMS : included_in

    ORDERS ||--o{ ORDER_ITEMS : contains
    ORDER_ITEMS ||--o{ ORDER_ITEM_EXTRAS : includes
    ORDERS ||--o{ ORDER_STATUS_HISTORY : tracks
    ORDERS ||--o{ PAYMENTS : paid_by
    PAYMENTS ||--o{ PAYMENT_ALLOCATIONS : splits

    CUSTOMERS ||--o| LOYALTY_ACCOUNTS : owns
    MEMBERSHIP_LEVELS ||--o{ LOYALTY_ACCOUNTS : tier
    LOYALTY_ACCOUNTS ||--o{ POINT_TRANSACTIONS : records
    REWARDS ||--o{ REWARD_REDEMPTIONS : claimed_as
    CUSTOMERS ||--o{ REWARD_REDEMPTIONS : claims
    CUSTOMERS ||--o{ FAVORITES : saves
    CUSTOMERS ||--o{ PRODUCT_REVIEWS : writes
    CUSTOMERS ||--o{ RESTAURANT_REVIEWS : submits
    CUSTOMERS ||--o{ STAFF_REVIEWS : rates
    PRODUCT_REVIEWS ||--o{ REVIEW_IMAGES : attaches

    CAMPAIGNS ||--o{ CAMPAIGN_USAGES : tracks
```

---

## 2. Tablo Listesi (51 Tablo)

### Kimlik, Roller ve Güvenlik
1. `users` – Kullanıcı hesapları (BCrypt şifre hash, aktiflik, kilit durumu)
2. `roles` – Roller (`ADMIN`, `WAITER`, `KITCHEN`, `CUSTOMER`)
3. `user_roles` – Kullanıcı-Rol ilişkisi
4. `customers` – Müşteri profilleri (doğum tarihi, telefon, adres, notlar)
5. `employees` – Personel profilleri (unvan, maaş [yalnızca ADMIN], işe giriş)
6. `shifts` – Personel vardiya takvimi
7. `password_reset_tokens` – Süreli şifre sıfırlama tokenları
8. `audit_logs` – Güvenlik ve kritik işlem denetim kayıtları

### Restoran Yerleşimi, Masa ve Rezervasyon
9. `restaurant_sections` – Salon, Bahçe, Teras
10. `restaurant_tables` – 30 masa (kapasite, durum, X/Y koordinatları, şekil, QR kodu)
11. `table_sessions` – Masa oturum geçmişi (açılış/kapanış, müşteri sayısı, garson, birleşik masa)
12. `reservations` – Tarih/saat/kişi/bölüm/masa/özel istek rezervasyonları
13. `waiter_calls` – Garson çağırma ve hesap isteme çağrıları

### Menü, Kombinasyon ve Alerjenler
14. `categories` – 11 ana menü kategorisi
15. `products` – 53 menü ürünü (+ kombinasyon yan kalemleri)
16. `product_images` – Ürün görselleri (yerel kaynak yolu & özel yükleme yolu)
17. `allergens` – Alerjen tanımları (Gluten, Süt, Yumurta, Kuruyemiş, Deniz Ürünleri, Soya, Susam, Hardal)
18. `product_allergens` – Ürün-Alerjen eşleşmesi
19. `product_options` – Yan ürün seçenekleri (Patates, Mevsim salatası, Soğan halkası vb.)
20. `product_extras` – Ekstra malzemeler (Cheddar 35 TL, Köfte 110 TL vb.)
21. `combo_menus` – 6 özel menü kombinasyonu
22. `combo_menu_items` – Kombinasyon bileşenleri ve adetleri
23. `favorites` – Müşteri favori yemekleri

### Stok, Tarif ve Tedarikçiler
24. `suppliers` – Tedarikçiler
25. `ingredients` – Malzemeler (birim, alış fiyatı, tedarikçi, son kullanma tarihi)
26. `inventory` – Güncel stok miktarı ve minimum kritik seviye (`CHECK (quantity >= 0)`)
27. `recipes` – Ürün tarifleri
28. `recipe_items` – Tarif malzeme miktarları (ekstra ve kombinasyon malzeme eşleşmeleri dahil)
29. `stock_transactions` – Stok giriş, satış çıkış, iptal iade, fire hareketleri

### Sipariş, Canlı Takip ve Ödeme
30. `orders` – Sipariş başlıkları (ara toplam, indirim, sadakat indirimi, genel toplam, durum, tahmini süre)
31. `order_items` – Sipariş kalemleri (anlık birim fiyat sabitlemesi, kalem bazlı mutfak durumu, not)
32. `order_item_extras` – Kaleme eklenen ekstra malzemeler ve anlık fiyatları
33. `order_status_history` – 6 aşamalı durum geçiş zaman çizelgesi
34. `payments` – Ödemeler (idempotency key ile çift ödeme engeli, nakit/kart, kısmi ödeme)
35. `payment_allocations` – Ürün veya kişi bazlı hesap bölüştürme kayıtları

### Puanlama ve Müşteri Deneyimi
36. `product_reviews` – 1–5 yıldız yemek değerlendirmeleri (`UNIQUE(order_item_id)` ile çift puanlama engeli)
37. `review_images` – Değerlendirmeye yüklenen fotoğraflar
38. `restaurant_reviews` – 7 kriterli restoran deneyimi ve öneri/şikayetler
39. `staff_reviews` – Garson hizmet değerlendirmeleri

### Lumé Privilege Sadakat ve Kampanyalar
40. `membership_levels` – Bronze, Silver, Gold, Platinum eşikleri ve avantajları
41. `loyalty_accounts` – Toplam kazanılan puan (seviye hesabı) ve harcanabilir bakiye (`CHECK >= 0`)
42. `point_transactions` – Kazanım, harcama ve iade düzeltmeleri (`UNIQUE(order_id, transaction_type)`)
43. `rewards` – Ödüller (250 Ücretsiz Kahve, 500 Ücretsiz Tatlı, 1000 %10 İndirim)
44. `reward_redemptions` – Kullanılan ödüller ve kupon kodları
45. `campaigns` – 8 tür kampanya, tarih aralığı, kullanım limiti, birleştirme kuralı
46. `campaign_usages` – Müşteri/sipariş bazlı kampanya kullanım kayıtları

### Finans, Bildirim ve Sistem Ayarları
47. `expenses` – Kira, maaş, elektrik, su, malzeme, tedarikçi ve diğer giderler (`reference_key` ile çift kayıt engeli)
48. `other_income` – Yemek dışı gelirler
49. `notifications` – 4 rol için okundu/okunmadı durumlu bildirim geçmişi
50. `restaurant_settings` – Çalışma saatleri, demo iletişim bilgileri, rezervasyon süresi, sadakat puan kuralı
51. `qr_table_tokens` – Aktif masa oturumu doğrulamalı QR erişim anahtarları

---

## 3. Veri Bütünlüğü Kuralları
- **Fiyat Sabitleme:** `order_items.unit_price` sipariş anında kopyalanır; menü fiyatı sonradan değişse bile geçmiş sipariş tutarı değişmez.
- **Negatif Bakiye Engeli:** `inventory.quantity >= 0` ve `loyalty_accounts.available_points >= 0` hem veritabanı hem servis katmanında korunur.
- **Çift İşlem Engeli:** `payments.idempotency_key` (UNIQUE), `point_transactions(order_id, transaction_type)` (UNIQUE), `product_reviews.order_item_id` (UNIQUE), `expenses.dedup_key` (UNIQUE).
- **Rezervasyon Çakışma Engeli:** Aynı masa için aktif rezervasyonların `[start_time, end_time]` aralığı veritabanı transaction kilidiyle kontrol edilir.
