package com.lume.backend.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "membership_levels")
public class MembershipLevel extends BaseEntity {

    @Column(nullable = false, unique = true, length = 32)
    private String code;

    @Column(nullable = false, unique = true, length = 64)
    private String name;

    @Column(name = "min_lifetime_points", nullable = false)
    private int minLifetimePoints;

    @Column(name = "max_lifetime_points")
    private Integer maxLifetimePoints;

    @Column(name = "card_color_hex", nullable = false, length = 16)
    private String cardColorHex;

    @Column(name = "accent_color_hex", nullable = false, length = 16)
    private String accentColorHex;

    @Column(name = "perks_summary", length = 255)
    private String perksSummary;

    @Column(name = "display_order", nullable = false)
    private int displayOrder = 1;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getMinLifetimePoints() { return minLifetimePoints; }
    public void setMinLifetimePoints(int minLifetimePoints) { this.minLifetimePoints = minLifetimePoints; }
    public Integer getMaxLifetimePoints() { return maxLifetimePoints; }
    public void setMaxLifetimePoints(Integer maxLifetimePoints) { this.maxLifetimePoints = maxLifetimePoints; }
    public String getCardColorHex() { return cardColorHex; }
    public void setCardColorHex(String cardColorHex) { this.cardColorHex = cardColorHex; }
    public String getAccentColorHex() { return accentColorHex; }
    public void setAccentColorHex(String accentColorHex) { this.accentColorHex = accentColorHex; }
    public String getPerksSummary() { return perksSummary; }
    public void setPerksSummary(String perksSummary) { this.perksSummary = perksSummary; }
    public int getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
}
