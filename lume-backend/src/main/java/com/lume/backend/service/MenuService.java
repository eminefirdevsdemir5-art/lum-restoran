package com.lume.backend.service;

import com.lume.backend.entity.*;
import com.lume.backend.exception.LumeBusinessException;
import com.lume.backend.repository.*;
import com.lume.common.dto.MenuDtos.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class MenuService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("png", "jpg", "jpeg", "webp");

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final AllergenRepository allergenRepository;
    private final ProductOptionRepository optionRepository;
    private final ProductExtraRepository extraRepository;
    private final ComboMenuRepository comboMenuRepository;
    private final ComboMenuItemRepository comboMenuItemRepository;
    private final FavoriteRepository favoriteRepository;
    private final CustomerRepository customerRepository;
    private final IngredientRepository ingredientRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final InventoryService inventoryService;
    private final Path uploadRoot;

    public MenuService(
            CategoryRepository categoryRepository,
            ProductRepository productRepository,
            AllergenRepository allergenRepository,
            ProductOptionRepository optionRepository,
            ProductExtraRepository extraRepository,
            ComboMenuRepository comboMenuRepository,
            ComboMenuItemRepository comboMenuItemRepository,
            FavoriteRepository favoriteRepository,
            CustomerRepository customerRepository,
            IngredientRepository ingredientRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            InventoryService inventoryService,
            @Value("${lume.upload-dir:./uploads}") String uploadDir
    ) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.allergenRepository = allergenRepository;
        this.optionRepository = optionRepository;
        this.extraRepository = extraRepository;
        this.comboMenuRepository = comboMenuRepository;
        this.comboMenuItemRepository = comboMenuItemRepository;
        this.favoriteRepository = favoriteRepository;
        this.customerRepository = customerRepository;
        this.ingredientRepository = ingredientRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.inventoryService = inventoryService;
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public List<CategoryDto> listCategories(boolean includeInactive) {
        List<Category> cats = includeInactive ? categoryRepository.findAllByOrderByDisplayOrderAsc()
                : categoryRepository.findByActiveTrueOrderByDisplayOrderAsc();
        return cats.stream().map(c -> new CategoryDto(
                c.getId(), c.getCode(), c.getName(), c.getDescription(), c.getImagePath(),
                c.getDisplayOrder(), c.isActive(),
                productRepository.countByCategoryIdAndComboComponentOnlyFalse(c.getId())
        )).toList();
    }

    public List<AllergenDto> listAllergens() {
        return allergenRepository.findAll().stream()
                .sorted(Comparator.comparing(Allergen::getName))
                .map(a -> new AllergenDto(a.getId(), a.getCode(), a.getName(), a.getDescription()))
                .toList();
    }

    /**
     * 17 farklı arama, filtreleme ve sıralama kriterini destekleyen dijital menü sorgusu.
     */
    public List<ProductDto> searchProducts(
            Long customerId,
            String query,
            Long categoryId,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Boolean chefOnly,
            Boolean newOnly,
            Boolean campaignOnly,
            Boolean vegetarianOnly,
            Boolean veganOnly,
            Boolean glutenFreeOnly,
            Boolean dailySpecialOnly,
            Boolean favoritesOnly,
            String excludeAllergenCode,
            String sortBy
    ) {
        Set<Long> favIds = customerId == null ? Set.of()
                : favoriteRepository.findByCustomerId(customerId).stream()
                .map(f -> f.getProduct().getId()).collect(Collectors.toSet());

        List<Product> all = productRepository.findByComboComponentOnlyFalseOrderByCategoryIdAscIdAsc();
        var stream = all.stream();

        if (query != null && !query.isBlank()) {
            String q = query.trim().toLowerCase(Locale.forLanguageTag("tr"));
            stream = stream.filter(p ->
                    p.getName().toLowerCase(Locale.forLanguageTag("tr")).contains(q)
                            || p.getDescription().toLowerCase(Locale.forLanguageTag("tr")).contains(q)
                            || (p.getIngredientsSummary() != null && p.getIngredientsSummary().toLowerCase(Locale.forLanguageTag("tr")).contains(q)));
        }
        if (categoryId != null) stream = stream.filter(p -> p.getCategory().getId().equals(categoryId));
        if (minPrice != null) stream = stream.filter(p -> p.getPrice().compareTo(minPrice) >= 0);
        if (maxPrice != null) stream = stream.filter(p -> p.getPrice().compareTo(maxPrice) <= 0);
        if (Boolean.TRUE.equals(chefOnly)) stream = stream.filter(Product::isFeaturedChef);
        if (Boolean.TRUE.equals(newOnly)) stream = stream.filter(Product::isNewItem);
        if (Boolean.TRUE.equals(campaignOnly)) stream = stream.filter(p -> p.getCampaignBadge() != null && !p.getCampaignBadge().isBlank());
        if (Boolean.TRUE.equals(vegetarianOnly)) stream = stream.filter(Product::isVegetarian);
        if (Boolean.TRUE.equals(veganOnly)) stream = stream.filter(Product::isVegan);
        if (Boolean.TRUE.equals(glutenFreeOnly)) stream = stream.filter(Product::isGlutenFree);
        if (Boolean.TRUE.equals(dailySpecialOnly)) stream = stream.filter(Product::isDailySpecial);
        if (Boolean.TRUE.equals(favoritesOnly)) stream = stream.filter(p -> favIds.contains(p.getId()));
        if (excludeAllergenCode != null && !excludeAllergenCode.isBlank()) {
            String code = excludeAllergenCode.trim().toUpperCase();
            stream = stream.filter(p -> p.getAllergens().stream().noneMatch(a -> a.getCode().equalsIgnoreCase(code)));
        }

        List<Product> filtered = new ArrayList<>(stream.toList());
        if (sortBy != null) {
            switch (sortBy.toUpperCase()) {
                case "BEST_SELLER" -> filtered.sort(Comparator.comparingInt(Product::getTotalSold).reversed());
                case "TOP_RATED" -> filtered.sort(Comparator.comparingDouble(Product::getAverageRating).reversed()
                        .thenComparing(Comparator.comparingInt(Product::getReviewCount).reversed()));
                case "PRICE_ASC" -> filtered.sort(Comparator.comparing(Product::getPrice));
                case "PRICE_DESC" -> filtered.sort(Comparator.comparing(Product::getPrice).reversed());
                case "PREP_TIME" -> filtered.sort(Comparator.comparingInt(Product::getPrepTimeMinutes));
                default -> {}
            }
        }
        return filtered.stream().map(p -> toProductDto(p, favIds.contains(p.getId()))).toList();
    }

    public ProductDto getProduct(Long id, Long customerId) {
        Product p = productRepository.findById(id)
                .orElseThrow(() -> new LumeBusinessException("Ürün bulunamadı."));
        boolean fav = customerId != null && favoriteRepository.findByCustomerIdAndProductId(customerId, id).isPresent();
        return toProductDto(p, fav);
    }

    public List<ComboMenuDto> listCombos() {
        return comboMenuRepository.findAllByOrderByIdAsc().stream().map(this::toComboDto).toList();
    }

    /**
     * Harici AI gerektirmeyen veritabanı tabanlı kişiselleştirilmiş yemek öneri algoritması.
     */
    public List<ProductDto> getPersonalizedRecommendations(Long customerId) {
        List<Product> catalog = productRepository.findByComboComponentOnlyFalseOrderByCategoryIdAscIdAsc()
                .stream().filter(Product::isAvailable).toList();
        if (customerId == null) {
            return catalog.stream()
                    .sorted(Comparator.comparingDouble(Product::getAverageRating).reversed()
                            .thenComparing(Comparator.comparingInt(Product::getTotalSold).reversed()))
                    .limit(6).map(p -> toProductDto(p, false)).toList();
        }

        Set<Long> favProductIds = favoriteRepository.findByCustomerId(customerId).stream()
                .map(f -> f.getProduct().getId()).collect(Collectors.toSet());
        Map<Long, Integer> categoryAffinity = new HashMap<>();
        Set<Long> orderedProducts = new HashSet<>();

        List<Order> pastOrders = orderRepository.findByCustomerIdOrderByOrderedAtDesc(customerId);
        List<Long> orderIds = pastOrders.stream().map(Order::getId).toList();
        if (!orderIds.isEmpty()) {
            for (OrderItem oi : orderItemRepository.findByOrderIdIn(orderIds)) {
                if (oi.getProduct() != null) {
                    orderedProducts.add(oi.getProduct().getId());
                    categoryAffinity.merge(oi.getProduct().getCategory().getId(), oi.getQuantity() * 3, Integer::sum);
                }
            }
        }
        for (Product p : catalog) {
            if (favProductIds.contains(p.getId())) {
                categoryAffinity.merge(p.getCategory().getId(), 5, Integer::sum);
            }
        }

        return catalog.stream()
                .sorted(Comparator.comparingDouble((Product p) -> {
                    double score = p.getAverageRating() * 12.0 + Math.min(25.0, p.getTotalSold() * 0.4);
                    score += categoryAffinity.getOrDefault(p.getCategory().getId(), 0) * 4.0;
                    if (favProductIds.contains(p.getId())) score += 10.0;
                    if (p.isFeaturedChef()) score += 8.0;
                    if (!orderedProducts.isEmpty() && !orderedProducts.contains(p.getId())) score += 5.0; // Keşif bonusu
                    return score;
                }).reversed())
                .limit(6)
                .map(p -> toProductDto(p, favProductIds.contains(p.getId())))
                .toList();
    }

    @Transactional
    public boolean toggleFavorite(Long customerId, Long productId) {
        var existing = favoriteRepository.findByCustomerIdAndProductId(customerId, productId);
        if (existing.isPresent()) {
            favoriteRepository.delete(existing.get());
            return false;
        }
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new LumeBusinessException("Müşteri bulunamadı."));
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new LumeBusinessException("Ürün bulunamadı."));
        Favorite fav = new Favorite();
        fav.setCustomer(customer);
        fav.setProduct(product);
        favoriteRepository.save(fav);
        return true;
    }

    // --- YÖNETİCİ MENÜ YÖNETİMİ ---
    @Transactional
    public CategoryDto saveCategory(Long id, CategorySaveRequest req) {
        Category c = id != null ? categoryRepository.findById(id).orElse(new Category()) : new Category();
        c.setCode(req.code().trim().toUpperCase());
        c.setName(req.name().trim());
        c.setDescription(req.description());
        c.setImagePath(req.imagePath());
        c.setDisplayOrder(req.displayOrder());
        c.setActive(req.active());
        c = categoryRepository.save(c);
        return new CategoryDto(c.getId(), c.getCode(), c.getName(), c.getDescription(), c.getImagePath(),
                c.getDisplayOrder(), c.isActive(), productRepository.countByCategoryIdAndComboComponentOnlyFalse(c.getId()));
    }

    @Transactional
    public ProductDto saveProduct(Long id, ProductSaveRequest req) {
        Category cat = categoryRepository.findById(req.categoryId())
                .orElseThrow(() -> new LumeBusinessException("Kategori bulunamadı."));
        Product p = id != null ? productRepository.findById(id).orElse(new Product()) : new Product();
        p.setCategory(cat);
        p.setSku(req.sku() != null && !req.sku().isBlank() ? req.sku().trim().toUpperCase()
                : "LUME-" + System.currentTimeMillis());
        p.setName(req.name().trim());
        p.setDescription(req.description().trim());
        p.setIngredientsSummary(req.ingredientsSummary());
        p.setPrice(req.price());
        p.setPrepTimeMinutes(Math.max(1, req.prepTimeMinutes()));
        p.setAvailable(req.available());
        p.setFeaturedChef(req.featuredChef());
        p.setNewItem(req.newItem());
        p.setDailySpecial(req.dailySpecial());
        p.setVegetarian(req.vegetarian());
        p.setVegan(req.vegan());
        p.setGlutenFree(req.glutenFree());
        p.setCampaignBadge(req.campaignBadge());
        if (req.primaryImagePath() != null && !req.primaryImagePath().isBlank()) {
            p.setPrimaryImagePath(req.primaryImagePath());
        }
        if (req.allergenCodes() != null) {
            p.setAllergens(new HashSet<>(allergenRepository.findByCodeIn(req.allergenCodes())));
        }
        p = productRepository.save(p);
        return toProductDto(p, false);
    }

    @Transactional
    public ProductExtraDto addExtra(Long productId, ExtraSaveRequest req) {
        Product p = productRepository.findById(productId)
                .orElseThrow(() -> new LumeBusinessException("Ürün bulunamadı."));
        ProductExtra e = new ProductExtra();
        e.setProduct(p);
        e.setName(req.name().trim());
        e.setPrice(req.price());
        if (req.ingredientId() != null) {
            e.setIngredient(ingredientRepository.findById(req.ingredientId()).orElse(null));
        }
        e.setIngredientQuantity(req.ingredientQuantity() != null ? req.ingredientQuantity() : BigDecimal.ONE);
        e.setAvailable(req.available());
        e = extraRepository.save(e);
        return new ProductExtraDto(e.getId(), e.getName(), e.getPrice(),
                e.getIngredient() != null ? e.getIngredient().getId() : null, e.getIngredientQuantity(), e.isAvailable());
    }

    @Transactional
    public ProductOptionDto addOption(Long productId, OptionSaveRequest req) {
        Product p = productRepository.findById(productId)
                .orElseThrow(() -> new LumeBusinessException("Ürün bulunamadı."));
        ProductOption o = new ProductOption();
        o.setProduct(p);
        o.setOptionGroup(req.optionGroup() != null ? req.optionGroup() : "Yan Ürün");
        o.setName(req.name().trim());
        o.setAdditionalPrice(req.additionalPrice() != null ? req.additionalPrice() : BigDecimal.ZERO);
        o.setAvailable(req.available());
        o = optionRepository.save(o);
        return new ProductOptionDto(o.getId(), o.getOptionGroup(), o.getName(), o.getAdditionalPrice(), o.isAvailable());
    }

    @Transactional
    public ComboMenuDto saveCombo(Long id, ComboSaveRequest req) {
        ComboMenu cm = id != null ? comboMenuRepository.findById(id).orElse(new ComboMenu()) : new ComboMenu();
        cm.setCode(req.code().trim().toUpperCase());
        cm.setName(req.name().trim());
        cm.setDescription(req.description().trim());
        cm.setPrice(req.price());
        cm.setOriginalPrice(req.originalPrice() != null ? req.originalPrice() : req.price());
        cm.setImagePath(req.imagePath());
        cm.setPrepTimeMinutes(Math.max(5, req.prepTimeMinutes()));
        cm.setAvailable(req.available());
        cm.setStudentOnly(req.studentOnly());
        cm = comboMenuRepository.save(cm);

        if (req.items() != null) {
            comboMenuItemRepository.deleteByComboMenuId(cm.getId());
            for (ComboComponentInput inp : req.items()) {
                Product prod = productRepository.findById(inp.productId())
                        .orElseThrow(() -> new LumeBusinessException("Kombinasyon ürünü bulunamadı: " + inp.productId()));
                ComboMenuItem cmi = new ComboMenuItem();
                cmi.setComboMenu(cm);
                cmi.setProduct(prod);
                cmi.setQuantity(Math.max(1, inp.quantity()));
                cmi.setItemNote(inp.itemNote());
                comboMenuItemRepository.save(cmi);
            }
        }
        return toComboDto(cm);
    }

    /**
     * Güvenli dosya yükleme (tür, uzantı, boyut ve yol geçişi koruması).
     */
    public String storeUploadedImage(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw new LumeBusinessException("Yüklenecek görsel seçilmedi.");
        }
        if (file.getSize() > 5L * 1024 * 1024) {
            throw new LumeBusinessException("Görsel boyutu en fazla 5 MB olabilir.");
        }
        String original = file.getOriginalFilename() == null ? "image.png" : file.getOriginalFilename();
        String ext = original.contains(".") ? original.substring(original.lastIndexOf('.') + 1).toLowerCase() : "";
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new LumeBusinessException("Yalnızca PNG, JPG, JPEG veya WEBP görselleri yüklenebilir.");
        }
        String safeFolder = folder.replaceAll("[^a-zA-Z0-9_-]", "");
        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        try {
            Path targetDir = uploadRoot.resolve(safeFolder).normalize();
            if (!targetDir.startsWith(uploadRoot)) {
                throw new LumeBusinessException("Geçersiz dosya yolu.");
            }
            Files.createDirectories(targetDir);
            Path targetFile = targetDir.resolve(fileName).normalize();
            Files.copy(file.getInputStream(), targetFile, StandardCopyOption.REPLACE_EXISTING);
            return "/api/v1/files/" + safeFolder + "/" + fileName;
        } catch (IOException ex) {
            throw new LumeBusinessException("Dosya kaydedilemedi: " + ex.getMessage());
        }
    }

    public Path resolveUploadedFile(String folder, String filename) {
        String safeFolder = folder.replaceAll("[^a-zA-Z0-9_-]", "");
        String safeName = filename.replaceAll("[^a-zA-Z0-9._-]", "");
        Path resolved = uploadRoot.resolve(safeFolder).resolve(safeName).normalize();
        if (!resolved.startsWith(uploadRoot) || !Files.exists(resolved)) {
            throw new LumeBusinessException("Dosya bulunamadı.");
        }
        return resolved;
    }

    public ProductDto toProductDto(Product p, boolean favorite) {
        List<AllergenDto> allergens = p.getAllergens().stream()
                .sorted(Comparator.comparing(Allergen::getName))
                .map(a -> new AllergenDto(a.getId(), a.getCode(), a.getName(), a.getDescription()))
                .toList();
        List<ProductOptionDto> options = optionRepository.findByProductIdOrderByIdAsc(p.getId()).stream()
                .map(o -> new ProductOptionDto(o.getId(), o.getOptionGroup(), o.getName(), o.getAdditionalPrice(), o.isAvailable()))
                .toList();
        List<ProductExtraDto> extras = extraRepository.findByProductIdOrderByIdAsc(p.getId()).stream()
                .map(e -> new ProductExtraDto(e.getId(), e.getName(), e.getPrice(),
                        e.getIngredient() != null ? e.getIngredient().getId() : null, e.getIngredientQuantity(), e.isAvailable()))
                .toList();
        return new ProductDto(
                p.getId(), p.getCategory().getId(), p.getCategory().getName(), p.getSku(), p.getName(),
                p.getDescription(), p.getIngredientsSummary(), p.getPrice(), p.getPrepTimeMinutes(),
                p.isAvailable(), p.isFeaturedChef(), p.isNewItem(), p.isDailySpecial(),
                p.isVegetarian(), p.isVegan(), p.isGlutenFree(), p.getCampaignBadge(),
                p.getAverageRating(), p.getReviewCount(), p.getTotalSold(), p.getPrimaryImagePath(),
                favorite, allergens, options, extras
        );
    }

    private ComboMenuDto toComboDto(ComboMenu cm) {
        List<ComboMenuItemDto> items = comboMenuItemRepository.findByComboMenuIdOrderByIdAsc(cm.getId()).stream()
                .map(i -> new ComboMenuItemDto(i.getId(), i.getProduct().getId(), i.getProduct().getName(),
                        i.getQuantity(), i.getItemNote(),
                        i.getProduct().isAvailable() && inventoryService.hasEnoughStockForProduct(i.getProduct().getId(), i.getQuantity())))
                .toList();
        boolean allStockOk = cm.isAvailable() && items.stream().allMatch(ComboMenuItemDto::componentAvailable);
        return new ComboMenuDto(cm.getId(), cm.getCode(), cm.getName(), cm.getDescription(),
                cm.getPrice(), cm.getOriginalPrice(), cm.getImagePath(), cm.getPrepTimeMinutes(),
                allStockOk, cm.isStudentOnly(), items);
    }
}
