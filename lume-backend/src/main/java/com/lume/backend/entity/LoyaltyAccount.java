package com.lume.backend.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "loyalty_accounts")
public class LoyaltyAccount extends BaseEntity {

    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "customer_id", nullable = false, unique = true)
    private Customer customer;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "membership_level_id", nullable = false)
    private MembershipLevel membershipLevel;

    @Column(name = "lifetime_points", nullable = false)
    private int lifetimePoints = 0;

    @Column(name = "available_points", nullable = false)
    private int availablePoints = 0;

    @Column(name = "card_number", nullable = false, unique = true, length = 32)
    private String cardNumber;

    /**
     * Kapsüllenmiş puan harcama kuralı: bakiye asla eksiye düşemez.
     */
    public void redeemPoints(int points) {
        if (points <= 0) {
            throw new IllegalArgumentException("Harcanacak puan pozitif olmalıdır.");
        }
        if (this.availablePoints < points) {
            throw new IllegalStateException("Yetersiz sadakat puanı. Mevcut bakiye: " + this.availablePoints);
        }
        this.availablePoints -= points;
    }

    public void awardPoints(int points) {
        if (points <= 0) return;
        this.lifetimePoints += points;
        this.availablePoints += points;
    }

    public void reverseEarnedPoints(int points) {
        if (points <= 0) return;
        this.lifetimePoints = Math.max(0, this.lifetimePoints - points);
        this.availablePoints = Math.max(0, this.availablePoints - points);
    }

    public Customer getCustomer() { return customer; }
    public void setCustomer(Customer customer) { this.customer = customer; }
    public MembershipLevel getMembershipLevel() { return membershipLevel; }
    public void setMembershipLevel(MembershipLevel membershipLevel) { this.membershipLevel = membershipLevel; }
    public int getLifetimePoints() { return lifetimePoints; }
    public void setLifetimePoints(int lifetimePoints) { this.lifetimePoints = lifetimePoints; }
    public int getAvailablePoints() { return availablePoints; }
    public void setAvailablePoints(int availablePoints) { this.availablePoints = availablePoints; }
    public String getCardNumber() { return cardNumber; }
    public void setCardNumber(String cardNumber) { this.cardNumber = cardNumber; }
}
