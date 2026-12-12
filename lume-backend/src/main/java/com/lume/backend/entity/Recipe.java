package com.lume.backend.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "recipes")
public class Recipe extends BaseEntity {

    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "product_id", nullable = false, unique = true)
    private Product product;

    @Column(columnDefinition = "TEXT")
    private String instructions;

    @Column(name = "yield_portions", nullable = false)
    private int yieldPortions = 1;

    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
    public String getInstructions() { return instructions; }
    public void setInstructions(String instructions) { this.instructions = instructions; }
    public int getYieldPortions() { return yieldPortions; }
    public void setYieldPortions(int yieldPortions) { this.yieldPortions = yieldPortions; }
}
