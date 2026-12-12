package com.lume.backend.controller;

import com.lume.backend.repository.CustomerRepository;
import com.lume.backend.security.SecurityUtils;
import com.lume.backend.service.MenuService;
import com.lume.common.dto.ApiResponse;
import com.lume.common.dto.MenuDtos.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/menu")
public class MenuController {

    private final MenuService menuService;
    private final CustomerRepository customerRepository;

    public MenuController(MenuService menuService, CustomerRepository customerRepository) {
        this.menuService = menuService;
        this.customerRepository = customerRepository;
    }

    private Long currentCustomerId() {
        var u = SecurityUtils.currentUserOrNull();
        if (u == null) return null;
        return customerRepository.findByUserId(u.getUserId()).map(c -> c.getId()).orElse(null);
    }

    @GetMapping("/categories")
    public ApiResponse<List<CategoryDto>> categories(@RequestParam(defaultValue = "false") boolean includeInactive) {
        return ApiResponse.ok(menuService.listCategories(includeInactive));
    }

    @GetMapping("/allergens")
    public ApiResponse<List<AllergenDto>> allergens() {
        return ApiResponse.ok(menuService.listAllergens());
    }

    @GetMapping("/products")
    public ApiResponse<List<ProductDto>> products(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Boolean chefOnly,
            @RequestParam(required = false) Boolean newOnly,
            @RequestParam(required = false) Boolean campaignOnly,
            @RequestParam(required = false) Boolean vegetarianOnly,
            @RequestParam(required = false) Boolean veganOnly,
            @RequestParam(required = false) Boolean glutenFreeOnly,
            @RequestParam(required = false) Boolean dailySpecialOnly,
            @RequestParam(required = false) Boolean favoritesOnly,
            @RequestParam(required = false) String excludeAllergen,
            @RequestParam(required = false) String sortBy
    ) {
        return ApiResponse.ok(menuService.searchProducts(
                currentCustomerId(), q, categoryId, minPrice, maxPrice,
                chefOnly, newOnly, campaignOnly, vegetarianOnly, veganOnly,
                glutenFreeOnly, dailySpecialOnly, favoritesOnly, excludeAllergen, sortBy
        ));
    }

    @GetMapping("/products/{id}")
    public ApiResponse<ProductDto> productDetail(@PathVariable Long id) {
        return ApiResponse.ok(menuService.getProduct(id, currentCustomerId()));
    }

    @GetMapping("/combos")
    public ApiResponse<List<ComboMenuDto>> combos() {
        return ApiResponse.ok(menuService.listCombos());
    }

    @GetMapping("/recommendations")
    public ApiResponse<List<ProductDto>> recommendations() {
        return ApiResponse.ok(menuService.getPersonalizedRecommendations(currentCustomerId()));
    }

    @PostMapping("/favorites/{productId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ApiResponse<Map<String, Boolean>> toggleFavorite(@PathVariable Long productId) {
        boolean fav = menuService.toggleFavorite(currentCustomerId(), productId);
        return ApiResponse.ok(fav ? "Favorilere eklendi" : "Favorilerden çıkarıldı", Map.of("favorite", fav));
    }

    // --- ADMIN MENÜ YÖNETİMİ ---
    @PostMapping("/categories")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<CategoryDto> createCategory(@RequestBody CategorySaveRequest req) {
        return ApiResponse.ok("Kategori oluşturuldu", menuService.saveCategory(null, req));
    }

    @PutMapping("/categories/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<CategoryDto> updateCategory(@PathVariable Long id, @RequestBody CategorySaveRequest req) {
        return ApiResponse.ok("Kategori güncellendi", menuService.saveCategory(id, req));
    }

    @PostMapping("/products")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<ProductDto> createProduct(@RequestBody ProductSaveRequest req) {
        return ApiResponse.ok("Ürün eklendi", menuService.saveProduct(null, req));
    }

    @PutMapping("/products/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<ProductDto> updateProduct(@PathVariable Long id, @RequestBody ProductSaveRequest req) {
        return ApiResponse.ok("Ürün güncellendi", menuService.saveProduct(id, req));
    }

    @PostMapping("/products/{id}/extras")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<ProductExtraDto> addExtra(@PathVariable Long id, @RequestBody ExtraSaveRequest req) {
        return ApiResponse.ok("Ekstra malzeme eklendi", menuService.addExtra(id, req));
    }

    @PostMapping("/products/{id}/options")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<ProductOptionDto> addOption(@PathVariable Long id, @RequestBody OptionSaveRequest req) {
        return ApiResponse.ok("Yan ürün seçeneği eklendi", menuService.addOption(id, req));
    }

    @PostMapping("/combos")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<ComboMenuDto> createCombo(@RequestBody ComboSaveRequest req) {
        return ApiResponse.ok("Özel menü oluşturuldu", menuService.saveCombo(null, req));
    }

    @PutMapping("/combos/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<ComboMenuDto> updateCombo(@PathVariable Long id, @RequestBody ComboSaveRequest req) {
        return ApiResponse.ok("Özel menü güncellendi", menuService.saveCombo(id, req));
    }

    @PostMapping("/upload-image")
    @PreAuthorize("hasAnyRole('ADMIN', 'CUSTOMER')")
    public ApiResponse<Map<String, String>> uploadImage(
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "products") String folder
    ) {
        String path = menuService.storeUploadedImage(file, folder);
        return ApiResponse.ok("Görsel yüklendi", Map.of("path", path));
    }
}
