package com.lume.backend.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "products")
public class Product extends BaseEntity {

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(nullable = false, unique = true, length = 48)
    private String sku;

    @Column(nullable = false, length = 140)
    private String name;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "ingredients_summary", columnDefinition = "TEXT")
    private String ingredientsSummary;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(name = "prep_time_minutes", nullable = false)
    private int prepTimeMinutes = 15;

    @Column(nullable = false)
    private boolean available = true;

    @Column(name = "featured_chef", nullable = false)
    private boolean featuredChef = false;

    @Column(name = "is_new_item", nullable = false)
    private boolean newItem = false;

    @Column(name = "is_daily_special", nullable = false)
    private boolean dailySpecial = false;

    @Column(name = "is_vegetarian", nullable = false)
    private boolean vegetarian = false;

    @Column(name = "is_vegan", nullable = false)
    private boolean vegan = false;

    @Column(name = "is_gluten_free", nullable = false)
    private boolean glutenFree = false;

    @Column(name = "is_combo_component_only", nullable = false)
    private boolean comboComponentOnly = false;

    @Column(name = "campaign_badge", length = 64)
    private String campaignBadge;

    @Column(name = "average_rating", nullable = false)
    private double averageRating = 0.0;

    @Column(name = "review_count", nullable = false)
    private int reviewCount = 0;

    @Column(name = "total_sold", nullable = false)
    private int totalSold = 0;

    @Column(name = "primary_image_path", length = 255)
    private String primaryImagePath;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "product_allergens",
            joinColumns = @JoinColumn(name = "product_id"),
            inverseJoinColumns = @JoinColumn(name = "allergen_id")
    )
    private Set<Allergen> allergens = new HashSet<>();

    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }
    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getIngredientsSummary() { return ingredientsSummary; }
    public void setIngredientsSummary(String ingredientsSummary) { this.ingredientsSummary = ingredientsSummary; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public int getPrepTimeMinutes() { return prepTimeMinutes; }
    public void setPrepTimeMinutes(int prepTimeMinutes) { this.prepTimeMinutes = prepTimeMinutes; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
    public boolean isFeaturedChef() { return featuredChef; }
    public void setFeaturedChef(boolean featuredChef) { this.featuredChef = featuredChef; }
    public boolean isNewItem() { return newItem; }
    public void setNewItem(boolean newItem) { this.newItem = newItem; }
    public boolean isDailySpecial() { return dailySpecial; }
    public void setDailySpecial(boolean dailySpecial) { this.dailySpecial = dailySpecial; }
    public boolean isVegetarian() { return vegetarian; }
    public void setVegetarian(boolean vegetarian) { this.vegetarian = vegetarian; }
    public boolean isVegan() { return vegan; }
    public void setVegan(boolean vegan) { this.vegan = vegan; }
    public boolean isGlutenFree() { return glutenFree; }
    public void setGlutenFree(boolean glutenFree) { this.glutenFree = glutenFree; }
    public boolean isComboComponentOnly() { return comboComponentOnly; }
    public void setComboComponentOnly(boolean comboComponentOnly) { this.comboComponentOnly = comboComponentOnly; }
    public String getCampaignBadge() { return campaignBadge; }
    public void setCampaignBadge(String campaignBadge) { this.campaignBadge = campaignBadge; }
    public double getAverageRating() { return averageRating; }
    public void setAverageRating(double averageRating) { this.averageRating = averageRating; }
    public int getReviewCount() { return reviewCount; }
    public void setReviewCount(int reviewCount) { this.reviewCount = reviewCount; }
    public int getTotalSold() { return totalSold; }
    public void setTotalSold(int totalSold) { this.totalSold = totalSold; }
    public String getPrimaryImagePath() { return primaryImagePath; }
    public void setPrimaryImagePath(String primaryImagePath) { this.primaryImagePath = primaryImagePath; }
    public Set<Allergen> getAllergens() { return allergens; }
    public void setAllergens(Set<Allergen> allergens) { this.allergens = allergens; }
}
