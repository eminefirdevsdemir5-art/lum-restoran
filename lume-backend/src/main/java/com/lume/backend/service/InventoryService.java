package com.lume.backend.service;

import com.lume.backend.entity.*;
import com.lume.backend.exception.LumeBusinessException;
import com.lume.backend.repository.*;
import com.lume.common.dto.ManagementDtos.*;
import com.lume.common.enums.DomainEnums.StockTransactionType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Reçete tabanlı stok yönetimi, otomatik stok düşümü, iptal iadesi ve kritik stok uyarı servisi.
 */
@Service
public class InventoryService {

    private final IngredientRepository ingredientRepository;
    private final InventoryRepository inventoryRepository;
    private final SupplierRepository supplierRepository;
    private final RecipeRepository recipeRepository;
    private final RecipeItemRepository recipeItemRepository;
    private final StockTransactionRepository stockTransactionRepository;
    private final ProductRepository productRepository;
    private final ComboMenuItemRepository comboMenuItemRepository;
    private final AuditAndNotificationService notificationService;

    public InventoryService(
            IngredientRepository ingredientRepository,
            InventoryRepository inventoryRepository,
            SupplierRepository supplierRepository,
            RecipeRepository recipeRepository,
            RecipeItemRepository recipeItemRepository,
            StockTransactionRepository stockTransactionRepository,
            ProductRepository productRepository,
            ComboMenuItemRepository comboMenuItemRepository,
            AuditAndNotificationService notificationService
    ) {
        this.ingredientRepository = ingredientRepository;
        this.inventoryRepository = inventoryRepository;
        this.supplierRepository = supplierRepository;
        this.recipeRepository = recipeRepository;
        this.recipeItemRepository = recipeItemRepository;
        this.stockTransactionRepository = stockTransactionRepository;
        this.productRepository = productRepository;
        this.comboMenuItemRepository = comboMenuItemRepository;
        this.notificationService = notificationService;
    }

    public List<InventoryItemDto> listInventory() {
        return inventoryRepository.findAll().stream()
                .sorted(Comparator.comparing(inv -> inv.getIngredient().getName()))
                .map(this::toDto)
                .toList();
    }

    public List<StockTransactionDto> listTransactions() {
        return stockTransactionRepository.findTop200ByOrderByCreatedAtDesc().stream()
                .map(tx -> new StockTransactionDto(
                        tx.getId(), tx.getIngredient().getId(), tx.getIngredient().getName(),
                        tx.getIngredient().getUnit(), tx.getTransactionType(), tx.getQuantityChange(),
                        tx.getBalanceAfter(), tx.getUnitCost(), tx.getReferenceType(), tx.getReferenceId(),
                        tx.getPerformedBy(), tx.getNotes(), tx.getCreatedAt()
                )).toList();
    }

    @Transactional
    public InventoryItemDto createIngredient(IngredientSaveRequest req, String performedBy) {
        Supplier supplier = req.supplierId() != null ? supplierRepository.findById(req.supplierId()).orElse(null) : null;
        Ingredient ing = new Ingredient();
        ing.setCode(req.code().trim().toUpperCase());
        ing.setName(req.name().trim());
        ing.setUnit(req.unit().trim());
        ing.setUnitCost(req.unitCost() != null ? req.unitCost() : BigDecimal.ZERO);
        ing.setSupplier(supplier);
        ing.setExpiryDate(req.expiryDate());
        ing = ingredientRepository.save(ing);

        Inventory inv = new Inventory();
        inv.setIngredient(ing);
        inv.setQuantity(req.initialQuantity() != null ? req.initialQuantity().max(BigDecimal.ZERO) : BigDecimal.ZERO);
        inv.setMinThreshold(req.minThreshold() != null ? req.minThreshold() : BigDecimal.TEN);
        inv.setLastRestockedAt(LocalDateTime.now());
        inv = inventoryRepository.save(inv);

        if (inv.getQuantity().compareTo(BigDecimal.ZERO) > 0) {
            recordTx(ing, StockTransactionType.PURCHASE_IN, inv.getQuantity(), inv.getQuantity(),
                    ing.getUnitCost(), "MANUAL", null, performedBy, "Başlangıç stok kaydı");
        }
        return toDto(inv);
    }

    @Transactional
    public InventoryItemDto adjustStock(StockAdjustRequest req, String performedBy) {
        Inventory inv = inventoryRepository.findByIngredientId(req.ingredientId())
                .orElseThrow(() -> new LumeBusinessException("Malzeme stok kaydı bulunamadı."));
        BigDecimal delta = req.quantityChange();
        if (delta == null || delta.compareTo(BigDecimal.ZERO) == 0) {
            throw new LumeBusinessException("Miktar sıfır olamaz.");
        }

        if (req.transactionType() == StockTransactionType.PURCHASE_IN || req.transactionType() == StockTransactionType.CANCEL_RESTORE) {
            inv.addStock(delta.abs());
        } else if (req.transactionType() == StockTransactionType.WASTE || req.transactionType() == StockTransactionType.ORDER_DEDUCTION) {
            try {
                inv.deductStock(delta.abs());
            } catch (IllegalStateException e) {
                throw new LumeBusinessException(e.getMessage());
            }
            delta = delta.abs().negate();
        } else {
            BigDecimal next = inv.getQuantity().add(delta);
            if (next.compareTo(BigDecimal.ZERO) < 0) {
                throw new LumeBusinessException("Stok miktarı sıfırın altına düşemez.");
            }
            inv.setQuantity(next);
        }

        if (req.unitCost() != null && req.unitCost().compareTo(BigDecimal.ZERO) > 0) {
            inv.getIngredient().setUnitCost(req.unitCost());
            ingredientRepository.save(inv.getIngredient());
        }
        inventoryRepository.save(inv);
        recordTx(inv.getIngredient(), req.transactionType(), delta, inv.getQuantity(),
                inv.getIngredient().getUnitCost(), "MANUAL", null, performedBy, req.notes());

        syncAffectedProductsAvailability(inv.getIngredient().getId());
        checkAndAlertCritical(inv);
        return toDto(inv);
    }

    /**
     * Mutfak siparişi onayladığında tüm kalemler (normal ürün, ekstra malzeme, kombinasyon) için stok düşümü yapar.
     */
    @Transactional
    public void deductForOrder(Order order, List<OrderItem> items, Map<Long, List<OrderItemExtra>> extrasByItem, String performedBy) {
        if (order.isStockDeducted()) {
            return;
        }
        Map<Long, BigDecimal> requiredByIngredient = calculateRequirements(items, extrasByItem);
        // Önce tamamını doğrula (atomik kontrol)
        for (var entry : requiredByIngredient.entrySet()) {
            Inventory inv = inventoryRepository.findByIngredientId(entry.getKey()).orElse(null);
            if (inv != null && inv.getQuantity().compareTo(entry.getValue()) < 0) {
                throw new LumeBusinessException("Yetersiz malzeme stoğu: " + inv.getIngredient().getName()
                        + " (Gereken: " + entry.getValue() + " " + inv.getIngredient().getUnit()
                        + ", Mevcut: " + inv.getQuantity() + ")");
            }
        }
        // Düşüm yap
        for (var entry : requiredByIngredient.entrySet()) {
            Inventory inv = inventoryRepository.findByIngredientId(entry.getKey()).orElse(null);
            if (inv == null) continue;
            inv.deductStock(entry.getValue());
            inventoryRepository.save(inv);
            recordTx(inv.getIngredient(), StockTransactionType.ORDER_DEDUCTION, entry.getValue().negate(),
                    inv.getQuantity(), inv.getIngredient().getUnitCost(), "ORDER", order.getId(),
                    performedBy, "Sipariş " + order.getOrderNumber() + " stok düşümü");
            syncAffectedProductsAvailability(inv.getIngredient().getId());
            checkAndAlertCritical(inv);
        }
    }

    /**
     * Henüz teslim edilmeden iptal edilen siparişlerde düşülen malzemeyi stoğa iade eder.
     */
    @Transactional
    public void restoreForCancelledOrder(Order order, List<OrderItem> items, Map<Long, List<OrderItemExtra>> extrasByItem, String performedBy) {
        if (!order.isStockDeducted()) return;
        Map<Long, BigDecimal> requiredByIngredient = calculateRequirements(items, extrasByItem);
        for (var entry : requiredByIngredient.entrySet()) {
            Inventory inv = inventoryRepository.findByIngredientId(entry.getKey()).orElse(null);
            if (inv == null) continue;
            inv.addStock(entry.getValue());
            inventoryRepository.save(inv);
            recordTx(inv.getIngredient(), StockTransactionType.CANCEL_RESTORE, entry.getValue(),
                    inv.getQuantity(), inv.getIngredient().getUnitCost(), "ORDER_CANCEL", order.getId(),
                    performedBy, "İptal edilen sipariş " + order.getOrderNumber() + " stok iadesi");
            syncAffectedProductsAvailability(inv.getIngredient().getId());
        }
    }

    public boolean hasEnoughStockForProduct(Long productId, int quantity) {
        Recipe recipe = recipeRepository.findByProductId(productId).orElse(null);
        if (recipe == null) return true;
        for (RecipeItem ri : recipeItemRepository.findByRecipeId(recipe.getId())) {
            Inventory inv = inventoryRepository.findByIngredientId(ri.getIngredient().getId()).orElse(null);
            if (inv != null) {
                BigDecimal needed = ri.getQuantityRequired().multiply(BigDecimal.valueOf(quantity));
                if (inv.getQuantity().compareTo(needed) < 0) {
                    return false;
                }
            }
        }
        return true;
    }

    public boolean hasEnoughStockForCombo(Long comboId, int quantity) {
        for (ComboMenuItem cmi : comboMenuItemRepository.findByComboMenuIdOrderByIdAsc(comboId)) {
            if (!hasEnoughStockForProduct(cmi.getProduct().getId(), cmi.getQuantity() * quantity)) {
                return false;
            }
        }
        return true;
    }

    private Map<Long, BigDecimal> calculateRequirements(List<OrderItem> items, Map<Long, List<OrderItemExtra>> extrasByItem) {
        Map<Long, BigDecimal> req = new LinkedHashMap<>();
        for (OrderItem item : items) {
            if (item.getProduct() != null) {
                addProductRecipe(req, item.getProduct().getId(), item.getQuantity());
            } else if (item.getComboMenu() != null) {
                for (ComboMenuItem cmi : comboMenuItemRepository.findByComboMenuIdOrderByIdAsc(item.getComboMenu().getId())) {
                    addProductRecipe(req, cmi.getProduct().getId(), cmi.getQuantity() * item.getQuantity());
                }
            }
            List<OrderItemExtra> extras = extrasByItem.getOrDefault(item.getId(), List.of());
            for (OrderItemExtra oie : extras) {
                if (oie.getProductExtra() != null && oie.getProductExtra().getIngredient() != null) {
                    Long ingId = oie.getProductExtra().getIngredient().getId();
                    BigDecimal qty = oie.getProductExtra().getIngredientQuantity().multiply(BigDecimal.valueOf(item.getQuantity()));
                    req.merge(ingId, qty, BigDecimal::add);
                }
            }
        }
        return req;
    }

    private void addProductRecipe(Map<Long, BigDecimal> req, Long productId, int qty) {
        recipeRepository.findByProductId(productId).ifPresent(recipe -> {
            for (RecipeItem ri : recipeItemRepository.findByRecipeId(recipe.getId())) {
                req.merge(ri.getIngredient().getId(), ri.getQuantityRequired().multiply(BigDecimal.valueOf(qty)), BigDecimal::add);
            }
        });
    }

    private void syncAffectedProductsAvailability(Long ingredientId) {
        for (RecipeItem ri : recipeItemRepository.findByIngredientId(ingredientId)) {
            Product product = ri.getRecipe().getProduct();
            boolean enough = hasEnoughStockForProduct(product.getId(), 1);
            if (!enough && product.isAvailable()) {
                product.setAvailable(false);
                productRepository.save(product);
                notificationService.notifyRole("ADMIN", "STOCK_ALERT",
                        "Ürün Otomatik Satışa Kapatıldı",
                        product.getName() + " ürünü yetersiz stok nedeniyle satışa kapatıldı.",
                        "PRODUCT", product.getId());
            }
        }
    }

    private void checkAndAlertCritical(Inventory inv) {
        if (inv.isCritical()) {
            notificationService.notifyRole("ADMIN", "STOCK_ALERT",
                    "Kritik Stok Uyarısı: " + inv.getIngredient().getName(),
                    inv.getIngredient().getName() + " kritik seviyeye düştü ("
                            + inv.getQuantity() + " " + inv.getIngredient().getUnit()
                            + " / Min: " + inv.getMinThreshold() + ").",
                    "INGREDIENT", inv.getIngredient().getId());
        }
    }

    private void recordTx(Ingredient ing, StockTransactionType type, BigDecimal change, BigDecimal balance,
                          BigDecimal cost, String refType, Long refId, String by, String notes) {
        StockTransaction tx = new StockTransaction();
        tx.setIngredient(ing);
        tx.setTransactionType(type);
        tx.setQuantityChange(change);
        tx.setBalanceAfter(balance);
        tx.setUnitCost(cost);
        tx.setReferenceType(refType);
        tx.setReferenceId(refId);
        tx.setPerformedBy(by);
        tx.setNotes(notes);
        stockTransactionRepository.save(tx);
    }

    public List<SupplierDto> listSuppliers() {
        return supplierRepository.findAllByOrderByNameAsc().stream()
                .map(s -> new SupplierDto(s.getId(), s.getName(), s.getContactPerson(), s.getPhone(),
                        s.getEmail(), s.getAddress(), s.getTaxNumber(), s.isActive(), s.getNotes()))
                .toList();
    }

    @Transactional
    public SupplierDto saveSupplier(SupplierDto dto) {
        Supplier s = dto.id() != null ? supplierRepository.findById(dto.id()).orElse(new Supplier()) : new Supplier();
        s.setName(dto.name().trim());
        s.setContactPerson(dto.contactPerson());
        s.setPhone(dto.phone());
        s.setEmail(dto.email());
        s.setAddress(dto.address());
        s.setTaxNumber(dto.taxNumber());
        s.setActive(dto.active());
        s.setNotes(dto.notes());
        s = supplierRepository.save(s);
        return new SupplierDto(s.getId(), s.getName(), s.getContactPerson(), s.getPhone(),
                s.getEmail(), s.getAddress(), s.getTaxNumber(), s.isActive(), s.getNotes());
    }

    public long countCriticalStock() {
        return inventoryRepository.findAll().stream().filter(Inventory::isCritical).count();
    }

    private InventoryItemDto toDto(Inventory inv) {
        Ingredient i = inv.getIngredient();
        return new InventoryItemDto(
                i.getId(), i.getCode(), i.getName(), i.getUnit(), i.getUnitCost(),
                i.getSupplier() != null ? i.getSupplier().getId() : null,
                i.getSupplier() != null ? i.getSupplier().getName() : "-",
                i.getExpiryDate(), inv.getQuantity(), inv.getMinThreshold(),
                inv.isCritical(), inv.getLastRestockedAt()
        );
    }
}
