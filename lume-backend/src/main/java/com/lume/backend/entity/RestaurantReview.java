package com.lume.backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "restaurant_reviews")
public class RestaurantReview extends BaseEntity {

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private Order order;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "section_id")
    private RestaurantSection section;

    @Column(name = "food_taste_rating", nullable = false)
    private int foodTasteRating;

    @Column(name = "presentation_rating", nullable = false)
    private int presentationRating;

    @Column(name = "waiter_service_rating", nullable = false)
    private int waiterServiceRating;

    @Column(name = "service_speed_rating", nullable = false)
    private int serviceSpeedRating;

    @Column(name = "cleanliness_rating", nullable = false)
    private int cleanlinessRating;

    @Column(name = "atmosphere_rating", nullable = false)
    private int atmosphereRating;

    @Column(name = "value_for_money_rating", nullable = false)
    private int valueForMoneyRating;

    @Column(name = "overall_rating", nullable = false)
    private double overallRating;

    @Column(columnDefinition = "TEXT")
    private String comment;

    @Column(name = "suggestion_or_complaint", columnDefinition = "TEXT")
    private String suggestionOrComplaint;

    @Column(name = "admin_reply", columnDefinition = "TEXT")
    private String adminReply;

    @Column(name = "admin_replied_at")
    private LocalDateTime adminRepliedAt;

    public void computeOverallRating() {
        double sum = foodTasteRating + presentationRating + waiterServiceRating
                + serviceSpeedRating + cleanlinessRating + atmosphereRating + valueForMoneyRating;
        this.overallRating = Math.round((sum / 7.0) * 100.0) / 100.0;
    }

    public Customer getCustomer() { return customer; }
    public void setCustomer(Customer customer) { this.customer = customer; }
    public Order getOrder() { return order; }
    public void setOrder(Order order) { this.order = order; }
    public RestaurantSection getSection() { return section; }
    public void setSection(RestaurantSection section) { this.section = section; }
    public int getFoodTasteRating() { return foodTasteRating; }
    public void setFoodTasteRating(int foodTasteRating) { this.foodTasteRating = foodTasteRating; }
    public int getPresentationRating() { return presentationRating; }
    public void setPresentationRating(int presentationRating) { this.presentationRating = presentationRating; }
    public int getWaiterServiceRating() { return waiterServiceRating; }
    public void setWaiterServiceRating(int waiterServiceRating) { this.waiterServiceRating = waiterServiceRating; }
    public int getServiceSpeedRating() { return serviceSpeedRating; }
    public void setServiceSpeedRating(int serviceSpeedRating) { this.serviceSpeedRating = serviceSpeedRating; }
    public int getCleanlinessRating() { return cleanlinessRating; }
    public void setCleanlinessRating(int cleanlinessRating) { this.cleanlinessRating = cleanlinessRating; }
    public int getAtmosphereRating() { return atmosphereRating; }
    public void setAtmosphereRating(int atmosphereRating) { this.atmosphereRating = atmosphereRating; }
    public int getValueForMoneyRating() { return valueForMoneyRating; }
    public void setValueForMoneyRating(int valueForMoneyRating) { this.valueForMoneyRating = valueForMoneyRating; }
    public double getOverallRating() { return overallRating; }
    public void setOverallRating(double overallRating) { this.overallRating = overallRating; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
    public String getSuggestionOrComplaint() { return suggestionOrComplaint; }
    public void setSuggestionOrComplaint(String suggestionOrComplaint) { this.suggestionOrComplaint = suggestionOrComplaint; }
    public String getAdminReply() { return adminReply; }
    public void setAdminReply(String adminReply) { this.adminReply = adminReply; }
    public LocalDateTime getAdminRepliedAt() { return adminRepliedAt; }
    public void setAdminRepliedAt(LocalDateTime adminRepliedAt) { this.adminRepliedAt = adminRepliedAt; }
}
