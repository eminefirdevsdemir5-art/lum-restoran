-- ============================================================================
-- LUMÉ RESTAURANT – MYSQL WORKBENCH BAŞLANGIÇ VERİLERİ (İdempotent)
-- Flyway V2 ile çakışmaması için INSERT IGNORE kullanılmıştır.
-- ============================================================================
USE lume_restaurant;

INSERT IGNORE INTO roles (name, description) VALUES
('ADMIN', 'Sistem ve Restoran Yöneticisi'),
('WAITER', 'Salon, Bahçe ve Teras Servis Garsonu'),
('KITCHEN', 'Mutfak Şefi ve Hazırlık Personeli'),
('CUSTOMER', 'Lumé Restaurant Misafiri');

INSERT IGNORE INTO restaurant_sections (code, name, description, display_order, active) VALUES
('SALON', 'Salon', 'Altın detaylı zarif iç mekân atmosferi, yuvarlak ve kare özel masalar', 1, TRUE),
('BAHCE', 'Bahçe', 'Botanik bitkiler, şemsiyeler ve ferah açık hava peyzajı', 2, TRUE),
('TERAS', 'Teras', 'Panoramik manzara ve modern açık hava tasarım deneyimi', 3, TRUE);

INSERT IGNORE INTO allergens (code, name, description) VALUES
('GLUTEN', 'Gluten', 'Buğday, arpa, çavdar ve gluten içeren tahıllar'),
('DAIRY', 'Süt ve Süt Ürünleri', 'Süt, krema, tereyağı, peynir'),
('EGG', 'Yumurta', 'Yumurta ve yumurta içeren soslar'),
('NUTS', 'Kuruyemiş', 'Ceviz, fıstık, badem, fındık, Antep fıstığı'),
('FISH', 'Balık ve Deniz Ürünleri', 'Somon, yengeç, deniz ürünleri'),
('SOY', 'Soya', 'Soya sosu ve soya türevleri'),
('SESAME', 'Susam', 'Susam tohumu ve tahin'),
('MUSTARD', 'Hardal', 'Hardal ve hardal bazlı soslar');

INSERT IGNORE INTO membership_levels (code, name, min_lifetime_points, max_lifetime_points, card_color_hex, accent_color_hex, perks_summary, display_order) VALUES
('BRONZE', 'Bronze', 0, 499, '#6E4B3A', '#D7B59C', 'Her 10 TL harcamaya 1 Lumé Puanı', 1),
('SILVER', 'Silver', 500, 999, '#5F6B74', '#E3E8EC', 'Öncelikli rezervasyon ve doğum günü sürprizi', 2),
('GOLD', 'Gold', 1000, 1999, '#8E6F3E', '#F3D89B', 'Ücretsiz karşılama ikramı ve özel kampanyalar', 3),
('PLATINUM', 'Platinum', 2000, NULL, '#1F2925', '#C5A46D', 'VIP teras önceliği, özel şef ikramı ve yüksek ayrıcalıklar', 4);

INSERT IGNORE INTO rewards (code, name, description, points_required, reward_type, reward_value, active) VALUES
('FREE_COFFEE', 'Ücretsiz Kahve', 'Seçtiğiniz bir sıcak kahve ikramımızdır', 250, 'FREE_ITEM', 140.00, TRUE),
('FREE_DESSERT', 'Ücretsiz Tatlı', 'Tatlı menüsünden dilediğiniz bir tatlı hediye', 500, 'FREE_ITEM', 250.00, TRUE),
('DISCOUNT_10', '%10 Hesap İndirimi', 'Toplam sipariş tutarınızda %10 indirim sağlar', 1000, 'PERCENT_DISCOUNT', 10.00, TRUE);

INSERT IGNORE INTO restaurant_settings (setting_key, setting_value, description) VALUES
('restaurant.name', 'Lumé Restaurant', 'Restoran marka adı'),
('restaurant.slogan', 'A Taste of Elegance', 'Restoran sloganı'),
('restaurant.address', 'Bağdat Caddesi No: 248, Kadıköy / İstanbul [DEMO ADRES]', 'Restoran adresi (Demo)'),
('restaurant.phone', '+90 (216) 555 01 99 [DEMO TELEFON]', 'İletişim telefonu (Demo)'),
('restaurant.email', 'merhaba@lumerestaurant.demo [DEMO E-POSTA]', 'İletişim e-postası (Demo)'),
('restaurant.hours.weekday', '09:00 - 23:30', 'Hafta içi çalışma saatleri'),
('restaurant.hours.weekend', '09:00 - 00:30', 'Hafta sonu çalışma saatleri'),
('reservation.open_time', '09:00', 'Rezervasyon başlangıç saati'),
('reservation.close_time', '23:00', 'Rezervasyon bitiş saati'),
('reservation.duration_minutes', '120', 'Varsayılan rezervasyon süresi (dakika)'),
('loyalty.tl_per_point', '10', 'Kaç TL harcamaya 1 puan kazanılacağı'),
('loyalty.point_tl_value', '1.00', '1 sadakat puanının indirim karşılığı (TL)'),
('email.service.mode', 'DEMO', 'E-posta servisi durumu (DEMO)');
