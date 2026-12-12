package com.lume.common.dto;

import java.math.BigDecimal;
import java.util.List;

public final class MenuDtos {
    private MenuDtos() {}

    public record CategoryDto(
            Long id,
            String code,
            String name,
            String description,
            String imagePath,
            int displayOrder,
            boolean active,
            long productCount
    ) {}

    public record AllergenDto(Long id, String code, String name, String description) {}

    public record ProductOptionDto(Long id, String optionGroup, String name, BigDecimal additionalPrice, boolean available) {}

    public record ProductExtraDto(Long id, String name, BigDecimal price, Long ingredientId, BigDecimal ingredientQuantity, boolean available) {}

    public record ProductDto(
            Long id,
            Long categoryId,
            String categoryName,
            String sku,
            String name,
            String description,
            String ingredientsSummary,
            BigDecimal price,
            int prepTimeMinutes,
            boolean available,
            boolean featuredChef,
            boolean newItem,
            boolean dailySpecial,
            boolean vegetarian,
            boolean vegan,
            boolean glutenFree,
            String campaignBadge,
            double averageRating,
            int reviewCount,
            int totalSold,
            String primaryImagePath,
            boolean favorite,
            List<AllergenDto> allergens,
            List<ProductOptionDto> options,
            List<ProductExtraDto> extras
    ) {}

    public record ComboMenuItemDto(
            Long id,
            Long productId,
            String productName,
            int quantity,
            String itemNote,
            boolean componentAvailable
    ) {}

    public record ComboMenuDto(
            Long id,
            String code,
            String name,
            String description,
            BigDecimal price,
            BigDecimal originalPrice,
            String imagePath,
            int prepTimeMinutes,
            boolean available,
            boolean studentOnly,
            List<ComboMenuItemDto> items
    ) {}

    public record ProductSaveRequest(
            Long categoryId,
            String sku,
            String name,
            String description,
            String ingredientsSummary,
            BigDecimal price,
            int prepTimeMinutes,
            boolean available,
            boolean featuredChef,
            boolean newItem,
            boolean dailySpecial,
            boolean vegetarian,
            boolean vegan,
            boolean glutenFree,
            String campaignBadge,
            String primaryImagePath,
            List<String> allergenCodes
    ) {}

    public record CategorySaveRequest(
            String code,
            String name,
            String description,
            String imagePath,
            int displayOrder,
            boolean active
    ) {}

    public record ExtraSaveRequest(
            String name,
            BigDecimal price,
            Long ingredientId,
            BigDecimal ingredientQuantity,
            boolean available
    ) {}

    public record OptionSaveRequest(
            String optionGroup,
            String name,
            BigDecimal additionalPrice,
            boolean available
    ) {}

    public record ComboSaveRequest(
            String code,
            String name,
            String description,
            BigDecimal price,
            BigDecimal originalPrice,
            String imagePath,
            int prepTimeMinutes,
            boolean available,
            boolean studentOnly,
            List<ComboComponentInput> items
    ) {}

    public record ComboComponentInput(Long productId, int quantity, String itemNote) {}
}
