package com.lume.backend.entity;

import com.lume.common.enums.OrderStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "order_items")
public class OrderItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "product_id")
    private Product product;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "combo_menu_id")
    private ComboMenu comboMenu;

    @Column(name = "item_name_snapshot", nullable = false, length = 160)
    private String itemNameSnapshot;

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false)
    private int quantity = 1;

    @Column(name = "selected_option_name", length = 120)
    private String selectedOptionName;

    @Column(name = "selected_option_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal selectedOptionPrice = BigDecimal.ZERO;

    @Column(name = "extras_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal extrasTotal = BigDecimal.ZERO;

    @Column(name = "line_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal lineTotal;

    @Enumerated(EnumType.STRING)
    @Column(name = "item_status", nullable = false, length = 32)
    private OrderStatus itemStatus = OrderStatus.RECEIVED;

    @Column(name = "estimated_minutes", nullable = false)
    private int estimatedMinutes = 15;

    @Column(name = "item_note", length = 255)
    private String itemNote;

    @Column(name = "allergen_warning", length = 255)
    private String allergenWarning;

    public Order getOrder() { return order; }
    public void setOrder(Order order) { this.order = order; }
    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
    public ComboMenu getComboMenu() { return comboMenu; }
    public void setComboMenu(ComboMenu comboMenu) { this.comboMenu = comboMenu; }
    public String getItemNameSnapshot() { return itemNameSnapshot; }
    public void setItemNameSnapshot(String itemNameSnapshot) { this.itemNameSnapshot = itemNameSnapshot; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public String getSelectedOptionName() { return selectedOptionName; }
    public void setSelectedOptionName(String selectedOptionName) { this.selectedOptionName = selectedOptionName; }
    public BigDecimal getSelectedOptionPrice() { return selectedOptionPrice; }
    public void setSelectedOptionPrice(BigDecimal selectedOptionPrice) { this.selectedOptionPrice = selectedOptionPrice; }
    public BigDecimal getExtrasTotal() { return extrasTotal; }
    public void setExtrasTotal(BigDecimal extrasTotal) { this.extrasTotal = extrasTotal; }
    public BigDecimal getLineTotal() { return lineTotal; }
    public void setLineTotal(BigDecimal lineTotal) { this.lineTotal = lineTotal; }
    public OrderStatus getItemStatus() { return itemStatus; }
    public void setItemStatus(OrderStatus itemStatus) { this.itemStatus = itemStatus; }
    public int getEstimatedMinutes() { return estimatedMinutes; }
    public void setEstimatedMinutes(int estimatedMinutes) { this.estimatedMinutes = estimatedMinutes; }
    public String getItemNote() { return itemNote; }
    public void setItemNote(String itemNote) { this.itemNote = itemNote; }
    public String getAllergenWarning() { return allergenWarning; }
    public void setAllergenWarning(String allergenWarning) { this.allergenWarning = allergenWarning; }
}
