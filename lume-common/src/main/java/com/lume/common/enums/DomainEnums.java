package com.lume.common.enums;

public enum DomainEnums {
    ;

    public enum TableShape {
        ROUND("Yuvarlak"),
        SQUARE("Kare"),
        RECTANGLE("Dikdörtgen");

        private final String label;
        TableShape(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum ReservationStatus {
        PENDING("Beklemede"),
        CONFIRMED("Onaylandı"),
        CANCELLED("İptal Edildi"),
        COMPLETED("Tamamlandı");

        private final String label;
        ReservationStatus(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum PaymentMethod {
        CASH("Nakit"),
        CARD("Kredi / Banka Kartı (Simülasyon)");

        private final String label;
        PaymentMethod(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum SplitMode {
        FULL("Tam Ödeme"),
        BY_PERSON("Kişi Sayısına Göre"),
        BY_ITEM("Ürün Bazında"),
        PARTIAL("Kısmi Ödeme");

        private final String label;
        SplitMode(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum CampaignType {
        PERCENTAGE("Yüzdelik İndirim"),
        FIXED_AMOUNT("Sabit Tutarlı İndirim"),
        COUPON_CODE("Kampanya Kodu"),
        DAILY_DEAL("Günün Fırsatı"),
        BIRTHDAY("Doğum Günü Kampanyası"),
        STUDENT_MENU("Öğrenci Menüsü"),
        HAPPY_HOUR("Belirli Saatlere Özel"),
        LOYALTY_EXCLUSIVE("Sadakat Üyelerine Özel");

        private final String label;
        CampaignType(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum ExpenseCategory {
        RENT("Kira Gideri"),
        SALARY("Personel Maaşı"),
        ELECTRICITY("Elektrik Gideri"),
        WATER("Su Gideri"),
        INGREDIENTS("Malzeme Gideri"),
        SUPPLIER_PAYMENT("Tedarikçi Ödemesi"),
        OTHER("Diğer Gider");

        private final String label;
        ExpenseCategory(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum WaiterCallType {
        WAITER("Garson Çağırma"),
        BILL("Hesap İsteme");

        private final String label;
        WaiterCallType(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum WaiterCallStatus {
        PENDING("Bekliyor"),
        ACCEPTED("Garson Yolda"),
        RESOLVED("Tamamlandı");

        private final String label;
        WaiterCallStatus(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum StockTransactionType {
        PURCHASE_IN("Stok Girişi"),
        ORDER_DEDUCTION("Sipariş Çıkışı"),
        CANCEL_RESTORE("İptal İadesi"),
        MANUAL_ADJUSTMENT("Manuel Düzeltme"),
        WASTE("Fire / Zayi");

        private final String label;
        StockTransactionType(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum ReportType {
        DAILY_SALES("Günlük Satış Raporu"),
        WEEKLY_SALES("Haftalık Satış Raporu"),
        MONTHLY_SALES("Aylık Satış Raporu"),
        YEARLY_SALES("Yıllık Satış Raporu"),
        INCOME_EXPENSE("Gelir-Gider Raporu"),
        NET_PROFIT("Net Kâr Raporu"),
        TABLE_PREFERENCE("Masa Tercih Raporu"),
        SECTION_COMPARISON("Restoran Bölümü Karşılaştırma Raporu"),
        PRODUCT_SALES("Ürün Satış Raporu"),
        INVENTORY_STOCK("Stok Raporu"),
        STAFF_PERFORMANCE("Personel Performans Raporu"),
        CUSTOMER_SATISFACTION("Müşteri Memnuniyet Raporu"),
        RESERVATIONS("Rezervasyon Raporu"),
        LOYALTY_POINTS("Sadakat Puanı Raporu"),
        CAMPAIGN_PERFORMANCE("Kampanya Performans Raporu");

        private final String turkishTitle;
        ReportType(String turkishTitle) { this.turkishTitle = turkishTitle; }
        public String getTurkishTitle() { return turkishTitle; }
    }
}
