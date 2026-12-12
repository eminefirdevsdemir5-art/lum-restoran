package com.lume.backend.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "review_images")
public class ReviewImage extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_review_id", nullable = false)
    private ProductReview productReview;

    @Column(name = "image_path", nullable = false, length = 255)
    private String imagePath;

    public ProductReview getProductReview() { return productReview; }
    public void setProductReview(ProductReview productReview) { this.productReview = productReview; }
    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }
}
