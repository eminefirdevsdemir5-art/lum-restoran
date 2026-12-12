package com.lume.common.enums;

/**
 * Canlı sipariş takibindeki 6 aşama + iptal durumu.
 */
public enum OrderStatus {
    RECEIVED("Sipariş alındı", 1),
    CONFIRMED("Mutfak onayladı", 2),
    PREPARING("Hazırlanıyor", 3),
    READY("Servise hazır", 4),
    PICKED_UP("Garson teslim aldı", 5),
    DELIVERED("Müşteriye teslim edildi", 6),
    CANCELLED("İptal edildi", 0);

    private final String turkishLabel;
    private final int stageIndex;

    OrderStatus(String turkishLabel, int stageIndex) {
        this.turkishLabel = turkishLabel;
        this.stageIndex = stageIndex;
    }

    public String getTurkishLabel() {
        return turkishLabel;
    }

    public int getStageIndex() {
        return stageIndex;
    }

    public double getProgressRatio() {
        if (this == CANCELLED) {
            return 0.0;
        }
        return stageIndex / 6.0;
    }
}
