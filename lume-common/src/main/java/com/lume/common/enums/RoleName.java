package com.lume.common.enums;

/**
 * Sistemdeki 4 temel kullanıcı rolü.
 */
public enum RoleName {
    ADMIN("Yönetici"),
    WAITER("Garson"),
    KITCHEN("Mutfak"),
    CUSTOMER("Müşteri");

    private final String turkishLabel;

    RoleName(String turkishLabel) {
        this.turkishLabel = turkishLabel;
    }

    public String getTurkishLabel() {
        return turkishLabel;
    }
}
