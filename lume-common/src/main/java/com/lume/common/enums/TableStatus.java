package com.lume.common.enums;

/**
 * Görsel masa planında kullanılan 4 masa durumu.
 */
public enum TableStatus {
    AVAILABLE("Boş", "#2E7D32"),
    OCCUPIED("Dolu", "#C62828"),
    RESERVED("Rezerve", "#D49B2A"),
    CLEANING("Temizleniyor", "#1976D2");

    private final String turkishLabel;
    private final String colorHex;

    TableStatus(String turkishLabel, String colorHex) {
        this.turkishLabel = turkishLabel;
        this.colorHex = colorHex;
    }

    public String getTurkishLabel() {
        return turkishLabel;
    }

    public String getColorHex() {
        return colorHex;
    }
}
