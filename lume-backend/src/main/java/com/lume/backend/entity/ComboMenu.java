package com.lume.backend.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "combo_menus")
public class ComboMenu extends BaseEntity {

    @Column(nullable = false, unique = true, length = 48)
    private String code;

    @Column(nullable = false, unique = true, length = 140)
    private String name;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(name = "original_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal originalPrice;

    @Column(name = "image_path", length = 255)
    private String imagePath;

    @Column(name = "prep_time_minutes", nullable = false)
    private int prepTimeMinutes = 18;

    @Column(nullable = false)
    private boolean available = true;

    @Column(name = "student_only", nullable = false)
    private boolean studentOnly = false;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public BigDecimal getOriginalPrice() { return originalPrice; }
    public void setOriginalPrice(BigDecimal originalPrice) { this.originalPrice = originalPrice; }
    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }
    public int getPrepTimeMinutes() { return prepTimeMinutes; }
    public void setPrepTimeMinutes(int prepTimeMinutes) { this.prepTimeMinutes = prepTimeMinutes; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
    public boolean isStudentOnly() { return studentOnly; }
    public void setStudentOnly(boolean studentOnly) { this.studentOnly = studentOnly; }
}
