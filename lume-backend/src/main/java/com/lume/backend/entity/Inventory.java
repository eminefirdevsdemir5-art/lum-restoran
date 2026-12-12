package com.lume.backend.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "inventory")
public class Inventory extends BaseEntity {

    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "ingredient_id", nullable = false, unique = true)
    private Ingredient ingredient;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal quantity = BigDecimal.ZERO;

    @Column(name = "min_threshold", nullable = false, precision = 12, scale = 3)
    private BigDecimal minThreshold = BigDecimal.TEN;

    @Column(name = "last_restocked_at")
    private LocalDateTime lastRestockedAt;

    /**
     * Kapsüllenmiş stok düşüm kuralı: stok asla eksiye düşemez.
     */
    public void deductStock(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        if (this.quantity.compareTo(amount) < 0) {
            throw new IllegalStateException("Yetersiz stok: " + ingredient.getName());
        }
        this.quantity = this.quantity.subtract(amount);
    }

    public void addStock(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        this.quantity = this.quantity.add(amount);
        this.lastRestockedAt = LocalDateTime.now();
    }

    public boolean isCritical() {
        return this.quantity.compareTo(this.minThreshold) <= 0;
    }

    public Ingredient getIngredient() { return ingredient; }
    public void setIngredient(Ingredient ingredient) { this.ingredient = ingredient; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public BigDecimal getMinThreshold() { return minThreshold; }
    public void setMinThreshold(BigDecimal minThreshold) { this.minThreshold = minThreshold; }
    public LocalDateTime getLastRestockedAt() { return lastRestockedAt; }
    public void setLastRestockedAt(LocalDateTime lastRestockedAt) { this.lastRestockedAt = lastRestockedAt; }
}
