package com.lume.backend.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "order_item_extras")
public class OrderItemExtra extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_item_id", nullable = false)
    private OrderItem orderItem;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "product_extra_id")
    private ProductExtra productExtra;

    @Column(name = "extra_name_snapshot", nullable = false, length = 100)
    private String extraNameSnapshot;

    @Column(name = "extra_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal extraPrice;

    public OrderItem getOrderItem() { return orderItem; }
    public void setOrderItem(OrderItem orderItem) { this.orderItem = orderItem; }
    public ProductExtra getProductExtra() { return productExtra; }
    public void setProductExtra(ProductExtra productExtra) { this.productExtra = productExtra; }
    public String getExtraNameSnapshot() { return extraNameSnapshot; }
    public void setExtraNameSnapshot(String extraNameSnapshot) { this.extraNameSnapshot = extraNameSnapshot; }
    public BigDecimal getExtraPrice() { return extraPrice; }
    public void setExtraPrice(BigDecimal extraPrice) { this.extraPrice = extraPrice; }
}
