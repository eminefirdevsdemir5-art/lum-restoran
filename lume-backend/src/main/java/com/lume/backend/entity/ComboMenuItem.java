package com.lume.backend.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "combo_menu_items")
public class ComboMenuItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "combo_menu_id", nullable = false)
    private ComboMenu comboMenu;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private int quantity = 1;

    @Column(name = "item_note", length = 120)
    private String itemNote;

    public ComboMenu getComboMenu() { return comboMenu; }
    public void setComboMenu(ComboMenu comboMenu) { this.comboMenu = comboMenu; }
    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public String getItemNote() { return itemNote; }
    public void setItemNote(String itemNote) { this.itemNote = itemNote; }
}
