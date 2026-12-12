package com.lume.backend.config;

import com.lume.backend.entity.*;
import com.lume.backend.repository.*;
import com.lume.common.enums.DomainEnums.*;
import com.lume.common.enums.OrderStatus;
import com.lume.common.enums.RoleName;
import com.lume.common.enums.TableStatus;
import com.lume.common.utility.TurkishFormatters;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;

/**
 * Yalnızca 'demo' profili etkinleştirildiğinde çalışan kapsamlı demo veri yükleyici.
 * - 4 ana rol test hesabı + ek personel & müşteriler
 * - 30 masa (Salon 12, Bahçe 10, Teras 8)
 * - 11 kategori, 53 menü ürünü (+ 2 kombinasyon bileşeni), 6 özel menü kombinasyonu
 * - Tedarikçiler, malzemeler, reçeteler ve stoklar
 * - En az 6 aylık tutarlı ilişkisel sipariş, ödeme, oturum, yorum, gider ve sadakat geçmişi
 */
@Component
@Profile("demo")
public class DemoDataSeeder implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final EmployeeRepository employeeRepository;
    private final ShiftRepository shiftRepository;
    private final RestaurantSectionRepository sectionRepository;
    private final RestaurantTableRepository tableRepository;
    private final TableSessionRepository tableSessionRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final AllergenRepository allergenRepository;
    private final ProductOptionRepository optionRepository;
    private final ProductExtraRepository extraRepository;
    private final ComboMenuRepository comboMenuRepository;
    private final ComboMenuItemRepository comboMenuItemRepository;
    private final SupplierRepository supplierRepository;
    private final IngredientRepository ingredientRepository;
    private final InventoryRepository inventoryRepository;
    private final RecipeRepository recipeRepository;
    private final RecipeItemRepository recipeItemRepository;
    private final StockTransactionRepository stockTransactionRepository;
    private final MembershipLevelRepository membershipLevelRepository;
    private final LoyaltyAccountRepository loyaltyAccountRepository;
    private final PointTransactionRepository pointTransactionRepository;
    private final RewardRepository rewardRepository;
    private final RewardRedemptionRepository rewardRedemptionRepository;
    private final CampaignRepository campaignRepository;
    private final CampaignUsageRepository campaignUsageRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;
    private final PaymentRepository paymentRepository;
    private final ProductReviewRepository productReviewRepository;
    private final RestaurantReviewRepository restaurantReviewRepository;
    private final StaffReviewRepository staffReviewRepository;
    private final ReservationRepository reservationRepository;
    private final ExpenseRepository expenseRepository;
    private final OtherIncomeRepository otherIncomeRepository;
    private final NotificationRepository notificationRepository;
    private final FavoriteRepository favoriteRepository;
    private final PasswordEncoder passwordEncoder;

    public DemoDataSeeder(
            RoleRepository roleRepository, UserRepository userRepository, CustomerRepository customerRepository,
            EmployeeRepository employeeRepository, ShiftRepository shiftRepository,
            RestaurantSectionRepository sectionRepository, RestaurantTableRepository tableRepository,
            TableSessionRepository tableSessionRepository, CategoryRepository categoryRepository,
            ProductRepository productRepository, AllergenRepository allergenRepository,
            ProductOptionRepository optionRepository, ProductExtraRepository extraRepository,
            ComboMenuRepository comboMenuRepository, ComboMenuItemRepository comboMenuItemRepository,
            SupplierRepository supplierRepository, IngredientRepository ingredientRepository,
            InventoryRepository inventoryRepository, RecipeRepository recipeRepository,
            RecipeItemRepository recipeItemRepository, StockTransactionRepository stockTransactionRepository,
            MembershipLevelRepository membershipLevelRepository, LoyaltyAccountRepository loyaltyAccountRepository,
            PointTransactionRepository pointTransactionRepository, RewardRepository rewardRepository,
            RewardRedemptionRepository rewardRedemptionRepository, CampaignRepository campaignRepository,
            CampaignUsageRepository campaignUsageRepository, OrderRepository orderRepository,
            OrderItemRepository orderItemRepository, OrderStatusHistoryRepository orderStatusHistoryRepository,
            PaymentRepository paymentRepository, ProductReviewRepository productReviewRepository,
            RestaurantReviewRepository restaurantReviewRepository, StaffReviewRepository staffReviewRepository,
            ReservationRepository reservationRepository, ExpenseRepository expenseRepository,
            OtherIncomeRepository otherIncomeRepository, NotificationRepository notificationRepository,
            FavoriteRepository favoriteRepository, PasswordEncoder passwordEncoder
    ) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.employeeRepository = employeeRepository;
        this.shiftRepository = shiftRepository;
        this.sectionRepository = sectionRepository;
        this.tableRepository = tableRepository;
        this.tableSessionRepository = tableSessionRepository;
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.allergenRepository = allergenRepository;
        this.optionRepository = optionRepository;
        this.extraRepository = extraRepository;
        this.comboMenuRepository = comboMenuRepository;
        this.comboMenuItemRepository = comboMenuItemRepository;
        this.supplierRepository = supplierRepository;
        this.ingredientRepository = ingredientRepository;
        this.inventoryRepository = inventoryRepository;
        this.recipeRepository = recipeRepository;
        this.recipeItemRepository = recipeItemRepository;
        this.stockTransactionRepository = stockTransactionRepository;
        this.membershipLevelRepository = membershipLevelRepository;
        this.loyaltyAccountRepository = loyaltyAccountRepository;
        this.pointTransactionRepository = pointTransactionRepository;
        this.rewardRepository = rewardRepository;
        this.rewardRedemptionRepository = rewardRedemptionRepository;
        this.campaignRepository = campaignRepository;
        this.campaignUsageRepository = campaignUsageRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.orderStatusHistoryRepository = orderStatusHistoryRepository;
        this.paymentRepository = paymentRepository;
        this.productReviewRepository = productReviewRepository;
        this.restaurantReviewRepository = restaurantReviewRepository;
        this.staffReviewRepository = staffReviewRepository;
        this.reservationRepository = reservationRepository;
        this.expenseRepository = expenseRepository;
        this.otherIncomeRepository = otherIncomeRepository;
        this.notificationRepository = notificationRepository;
        this.favoriteRepository = favoriteRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0 && productRepository.count() >= 53) {
            return; // Demo verileri zaten yüklü
        }
        seedAll();
    }

    private void seedAll() {
        Map<String, Allergen> allergens = new HashMap<>();
        allergenRepository.findAll().forEach(a -> allergens.put(a.getCode(), a));

        // 1. Kullanıcılar, Personeller ve Müşteriler
        Employee adminEmp = createStaff("admin", "admin@lumerestaurant.demo", "LumeAdmin2026!",
                "Selin", "Karahan", "+90 532 100 00 01", RoleName.ADMIN, "EMP-001",
                "Restoran Müdürü", "Yönetim", new BigDecimal("78000"), "Salon");
        Employee waiter1 = createStaff("garson1", "garson1@lumerestaurant.demo", "LumeWaiter2026!",
                "Mert", "Yılmaz", "+90 532 100 00 02", RoleName.WAITER, "EMP-002",
                "Kıdemli Garson", "Servis", new BigDecimal("36000"), "Salon");
        Employee waiter2 = createStaff("garson2", "garson2@lumerestaurant.demo", "LumeWaiter2026!",
                "Defne", "Arslan", "+90 532 100 00 03", RoleName.WAITER, "EMP-003",
                "Servis Garsonu", "Servis", new BigDecimal("34000"), "Bahçe");
        Employee waiter3 = createStaff("garson3", "garson3@lumerestaurant.demo", "LumeWaiter2026!",
                "Kerem", "Öztürk", "+90 532 100 00 04", RoleName.WAITER, "EMP-004",
                "Teras Garsonu", "Servis", new BigDecimal("34500"), "Teras");
        Employee chef1 = createStaff("mutfak1", "mutfak1@lumerestaurant.demo", "LumeKitchen2026!",
                "Emre", "Aydın", "+90 532 100 00 05", RoleName.KITCHEN, "EMP-005",
                "Baş Şef", "Mutfak", new BigDecimal("62000"), "Mutfak");
        Employee chef2 = createStaff("mutfak2", "mutfak2@lumerestaurant.demo", "LumeKitchen2026!",
                "Zeynep", "Çelik", "+90 532 100 00 06", RoleName.KITCHEN, "EMP-006",
                "Pastane Şefi", "Mutfak", new BigDecimal("48000"), "Mutfak");

        List<Employee> waiters = List.of(waiter1, waiter2, waiter3);
        List<Employee> allStaff = List.of(adminEmp, waiter1, waiter2, waiter3, chef1, chef2);

        List<Customer> customers = new ArrayList<>();
        customers.add(createCustomer("musteri1", "musteri1@lumerestaurant.demo", "LumeCustomer2026!",
                "Elif", "Demir", "+90 533 200 00 01", LocalDate.of(1998, LocalDate.now().getMonth(), 15), 1150, 680));
        customers.add(createCustomer("musteri2", "musteri2@lumerestaurant.demo", "LumeCustomer2026!",
                "Can", "Kaya", "+90 533 200 00 02", LocalDate.of(1994, 5, 22), 2350, 940));
        customers.add(createCustomer("musteri3", "musteri3@lumerestaurant.demo", "LumeCustomer2026!",
                "Derya", "Şahin", "+90 533 200 00 03", LocalDate.of(1996, 8, 9), 640, 390));
        customers.add(createCustomer("musteri4", "musteri4@lumerestaurant.demo", "LumeCustomer2026!",
                "Burak", "Koç", "+90 533 200 00 04", LocalDate.of(1991, 11, 3), 280, 280));
        customers.add(createCustomer("musteri5", "musteri5@lumerestaurant.demo", "LumeCustomer2026!",
                "Melis", "Yıldız", "+90 533 200 00 05", LocalDate.of(1999, 2, 18), 1420, 520));

        // 2. Vardiyalar (önümüzdeki 7 gün)
        for (int d = 0; d < 7; d++) {
            LocalDate sd = LocalDate.now().plusDays(d);
            for (int i = 0; i < allStaff.size(); i++) {
                Shift sh = new Shift();
                sh.setEmployee(allStaff.get(i));
                sh.setShiftDate(sd);
                sh.setStartTime(i % 2 == 0 ? LocalTime.of(9, 0) : LocalTime.of(14, 0));
                sh.setEndTime(i % 2 == 0 ? LocalTime.of(17, 30) : LocalTime.of(23, 0));
                sh.setSectionName(allStaff.get(i).getAssignedSectionName());
                sh.setStatus(d == 0 ? "AKTİF" : "PLANLANDI");
                shiftRepository.save(sh);
            }
        }

        // 3. 30 Masa (Salon: 12, Bahçe: 10, Teras: 8)
        RestaurantSection salon = sectionRepository.findByCode("SALON").orElseThrow();
        RestaurantSection bahce = sectionRepository.findByCode("BAHCE").orElseThrow();
        RestaurantSection teras = sectionRepository.findByCode("TERAS").orElseThrow();

        List<RestaurantTable> salonTables = new ArrayList<>();
        int[] salonCaps = {2, 2, 4, 4, 4, 4, 6, 6, 4, 2, 8, 6};
        for (int i = 0; i < 12; i++) {
            int col = i % 4;
            int row = i / 4;
            TableShape shape = (i % 3 == 0) ? TableShape.ROUND : (salonCaps[i] >= 6 ? TableShape.RECTANGLE : TableShape.SQUARE);
            salonTables.add(createTable(salon, String.format("S-%02d", i + 1), i + 1, salonCaps[i], shape,
                    70 + col * 205, 65 + row * 165, shape == TableShape.RECTANGLE ? 128 : 96, 92, waiter1));
        }

        List<RestaurantTable> bahceTables = new ArrayList<>();
        int[] bahceCaps = {2, 4, 4, 4, 6, 2, 4, 6, 8, 4};
        for (int i = 0; i < 10; i++) {
            int col = i % 5;
            int row = i / 5;
            TableShape shape = (i % 2 == 0) ? TableShape.ROUND : TableShape.SQUARE;
            bahceTables.add(createTable(bahce, String.format("B-%02d", i + 1), i + 1, bahceCaps[i], shape,
                    60 + col * 172, 95 + row * 215, 96, 96, waiter2));
        }

        List<RestaurantTable> terasTables = new ArrayList<>();
        int[] terasCaps = {2, 2, 4, 4, 6, 4, 8, 4};
        for (int i = 0; i < 8; i++) {
            int col = i % 4;
            int row = i / 4;
            TableShape shape = (terasCaps[i] >= 6) ? TableShape.RECTANGLE : TableShape.ROUND;
            terasTables.add(createTable(teras, String.format("T-%02d", i + 1), i + 1, terasCaps[i], shape,
                    85 + col * 205, 110 + row * 210, shape == TableShape.RECTANGLE ? 132 : 96, 92, waiter3));
        }

        // 4. Tedarikçiler ve Malzemeler + Stoklar
        Supplier supEt = createSupplier("Anadolu Gurme Et & Kasap [DEMO]", "Hakan Usta", "+90 216 555 11 01", "et@tedarik.demo");
        Supplier supSut = createSupplier("Ege Süt & Peynir Çiftliği [DEMO]", "Ayşe Hanım", "+90 216 555 11 02", "sut@tedarik.demo");
        Supplier supSebze = createSupplier("Organik Bahçe Hal [DEMO]", "Kemal Bey", "+90 216 555 11 03", "hal@tedarik.demo");
        Supplier supKahve = createSupplier("Lumé Roastery & İçecek [DEMO]", "Onur Bey", "+90 216 555 11 04", "kahve@tedarik.demo");

        Map<String, Ingredient> ing = new HashMap<>();
        ing.put("BEEF_PATTY", createIngredient("ING-01", "Dana Burger Köftesi", "adet", new BigDecimal("72"), supEt, 85, 15));
        ing.put("BRIOCHE_BUN", createIngredient("ING-02", "Brioche Burger Ekmeği", "adet", new BigDecimal("18"), supSebze, 90, 15));
        ing.put("CHEDDAR", createIngredient("ING-03", "Olgun Cheddar Peyniri", "dilim", new BigDecimal("14"), supSut, 120, 20));
        ing.put("BEEF_STEAK", createIngredient("ING-04", "Dinlendirilmiş Dana Bonfile", "porsiyon", new BigDecimal("260"), supEt, 45, 10));
        ing.put("SALMON", createIngredient("ING-05", "Norveç Somon Fileto", "porsiyon", new BigDecimal("220"), supEt, 8, 10)); // KRİTİK STOK!
        ing.put("CHICKEN", createIngredient("ING-06", "Gezen Tavuk Göğsü", "porsiyon", new BigDecimal("95"), supEt, 75, 15));
        ing.put("PASTA", createIngredient("ING-07", "İtalyan Makarna & Risotto Pirinci", "porsiyon", new BigDecimal("42"), supSebze, 110, 20));
        ing.put("PIZZA_DOUGH", createIngredient("ING-08", "Ekşi Mayalı Pizza Hamuru", "adet", new BigDecimal("28"), supSebze, 80, 15));
        ing.put("POTATO", createIngredient("ING-09", "Trüf & Kızartmalık Patates", "porsiyon", new BigDecimal("24"), supSebze, 140, 25));
        ing.put("CARAMEL_ONION", createIngredient("ING-10", "Karamelize Soğan", "porsiyon", new BigDecimal("9"), supSebze, 60, 12));
        ing.put("LUME_SAUCE", createIngredient("ING-11", "Lumé Özel Şef Sosu", "porsiyon", new BigDecimal("11"), supSebze, 95, 15));
        ing.put("COFFEE_BEAN", createIngredient("ING-12", "Specialty Arabica Kahve Çekirdeği", "shot", new BigDecimal("16"), supKahve, 240, 30));
        ing.put("CREAM_CHEESE", createIngredient("ING-13", "Mascarpone & Labne Krema", "porsiyon", new BigDecimal("48"), supSut, 7, 12)); // KRİTİK STOK!
        ing.put("FRESH_LEMON", createIngredient("ING-14", "Taze Limon & Meyve Püresi", "porsiyon", new BigDecimal("18"), supKahve, 150, 20));
        ing.put("SUSHI_RICE", createIngredient("ING-15", "Sushi Pirinci & Nori", "porsiyon", new BigDecimal("65"), supSebze, 55, 12));
        ing.put("BREAKFAST_SET", createIngredient("ING-16", "Kahvaltılık Gurme Seçki", "porsiyon", new BigDecimal("140"), supSut, 50, 10));

        // 5. 11 Kategori ve TAM 53 Menü Ürünü
        Category cKahvalti = createCategory("KAHVALTI", "Kahvaltılar", "Güne zarif ve taze bir başlangıç", 1);
        Category cBaslangic = createCategory("BASLANGIC", "Başlangıçlar ve atıştırmalıklar", "Paylaşımlık şef tabakları", 2);
        Category cCorbaSalata = createCategory("CORBA_SALATA", "Çorbalar ve salatalar", "Mevsim yeşillikleri ve sıcak çorbalar", 3);
        Category cAnaYemek = createCategory("ANA_YEMEK", "Ana yemekler", "Odun ateşinde ve şef dokunuşuyla ana yemekler", 4);
        Category cMakarna = createCategory("MAKARNA", "Makarnalar ve risottolar", "El yapımı İtalyan lezzetleri", 5);
        Category cPizza = createCategory("PIZZA", "Pizzalar", "Taş fırından ekşi mayalı pizzalar", 6);
        Category cBurger = createCategory("BURGER", "Burgerler ve wrapler", "Brioche ekmekte imza burgerler", 7);
        Category cUzakDogu = createCategory("UZAK_DOGU", "Uzak Doğu mutfağı", "Taze sushi roll, noodle ve ramen", 8);
        Category cTatli = createCategory("TATLI", "Tatlılar", "Lumé pastanesinden günlük tatlılar", 9);
        Category cSicak = createCategory("SICAK_ICECEK", "Kahveler ve sıcak içecekler", "Nitelikli kahve ve sıcak içecekler", 10);
        Category cSoguk = createCategory("SOGUK_ICECEK", "Soğuk içecekler ve alkolsüz özel kokteyller", "Ferahlatıcı imza soğuk içecekler", 11);

        Map<String, Product> pm = new LinkedHashMap<>();

        // 1. Kahvaltılar (4)
        pm.put("SERPME", addProd(cKahvalti, "KAH-01", "Serpme kahvaltı", 950, 18,
                "Ezine peyniri, bal-kaymak, organik reçeller, zeytin çeşitleri, sıcak börek ve sınırsız çay ile iki kişilik gurme kahvaltı.",
                "Peynir çeşitleri, organik bal, kaymak, yumurta, zeytin, domates, salatalık, sıcak hamur işleri",
                true, false, true, true, false, false, "Hafta Sonu Favori",
                List.of("GLUTEN", "DAIRY", "EGG", "NUTS"), allergens, ing.get("BREAKFAST_SET"), 2));
        pm.put("AVOKADO_TOST", addProd(cKahvalti, "KAH-02", "Avokadolu tost", 280, 10,
                "Ekşi mayalı köy ekmeği üzerinde ezilmiş olgun avokado, poşe yumurta ve mikro filizler.",
                "Ekşi maya ekmek, avokado, poşe yumurta, limon, çörek otu, zeytinyağı",
                false, true, false, true, false, false, null,
                List.of("GLUTEN", "EGG", "SESAME"), allergens, ing.get("BREAKFAST_SET"), 1));
        pm.put("MENEMEN", addProd(cKahvalti, "KAH-03", "Menemen", 220, 12,
                "Bakır sahanda tereyağlı, olgun domates ve köy biberli geleneksel menemen.",
                "Köy yumurtası, olgun domates, yeşil biber, tereyağı, baharatlar",
                false, false, false, true, false, true, null,
                List.of("EGG", "DAIRY"), allergens, ing.get("BREAKFAST_SET"), 1));
        pm.put("PANCAKE", addProd(cKahvalti, "KAH-04", "Meyveli pancake", 260, 12,
                "Taze orman meyveleri, akçaağaç şurubu ve vanilyalı mascarpone kremalı puf pancake.",
                "Un, süt, yumurta, yaban mersini, çilek, akçaağaç şurubu, mascarpone",
                false, false, false, true, false, false, null,
                List.of("GLUTEN", "DAIRY", "EGG"), allergens, ing.get("CREAM_CHEESE"), 1));

        // 2. Başlangıçlar (4)
        pm.put("BRUSCHETTA", addProd(cBaslangic, "BAS-01", "Bruschetta", 190, 8,
                "Kızarmış sarımsaklı baget üzerinde fesleğenli cherry domates ve balzamik glaze.",
                "Baget ekmek, cherry domates, taze fesleğen, sarımsak, sızma zeytinyağı, balzamik",
                false, false, false, true, true, false, null,
                List.of("GLUTEN"), allergens, ing.get("BRIOCHE_BUN"), 1));
        pm.put("MOZZARELLA_STICKS", addProd(cBaslangic, "BAS-02", "Mozzarella sticks", 210, 9,
                "Altın rengi çıtır kaplamalı uzayan mozzarella çubukları, marinara sos eşliğinde.",
                "Mozzarella peyniri, galeta unu, baharatlı domates sos",
                false, false, false, true, false, false, null,
                List.of("GLUTEN", "DAIRY", "EGG"), allergens, ing.get("CHEDDAR"), 2));
        pm.put("TRUFLU_PATATES", addProd(cBaslangic, "BAS-03", "Trüflü patates", 195, 8,
                "İnce kesim çıtır patates, beyaz trüf yağı, rendelenmiş parmesan ve taze kekik.",
                "Patates, trüf yağı, parmesan peyniri, deniz tuzu, taze kekik",
                true, false, false, true, false, true, null,
                List.of("DAIRY"), allergens, ing.get("POTATO"), 1));
        pm.put("CITIR_TAVUK", addProd(cBaslangic, "BAS-04", "Çıtır tavuk", 250, 12,
                "Özel baharatlı çıtır tavuk parçaları, ballı hardallı dip sos ile.",
                "Tavuk bonfile, çıtır kaplama, bal, hardal sos",
                false, false, false, false, false, false, null,
                List.of("GLUTEN", "EGG", "MUSTARD"), allergens, ing.get("CHICKEN"), 1));

        // 3. Çorbalar ve salatalar (4)
        pm.put("MERCIMEK", addProd(cCorbaSalata, "COR-01", "Mercimek çorbası", 140, 7,
                "İpeksi kıvamda süzme kırmızı mercimek çorbası, kıtır kruton ve limon ile.",
                "Kırmızı mercimek, soğan, havuç, zeytinyağı, kimyon, kruton",
                false, false, true, true, true, false, null,
                List.of("GLUTEN"), allergens, ing.get("POTATO"), 1));
        pm.put("MANTAR_CORBA", addProd(cCorbaSalata, "COR-02", "Kremalı mantar çorbası", 170, 8,
                "Kestane ve kültür mantarlı, taze kekik ve krema ile zenginleştirilmiş sıcak çorba.",
                "Mantar çeşitleri, süt kreması, tereyağı, taze kekik, karabiber",
                false, false, false, true, false, true, null,
                List.of("DAIRY"), allergens, ing.get("CREAM_CHEESE"), 1));
        pm.put("SEZAR", addProd(cCorbaSalata, "COR-03", "Sezar salata", 290, 10,
                "Izgara tavuk dilimleri, çıtır marul, parmesan yaprakları ve ev yapımı sezar sos.",
                "Izgara tavuk, göbek marul, kruton, parmesan, yumurtalı sezar sos",
                false, false, false, false, false, false, null,
                List.of("GLUTEN", "DAIRY", "EGG", "MUSTARD"), allergens, ing.get("CHICKEN"), 1));
        pm.put("BURRATA", addProd(cCorbaSalata, "COR-04", "Burrata salata", 340, 9,
                "Taze İtalyan burrata peyniri, renkli domatesler, fesleğen pesto ve kavrulmuş çam fıstığı.",
                "Burrata peyniri, cherry domates, roka, fesleğen pesto, çam fıstığı",
                true, true, false, true, false, true, "Şef Seçkisi",
                List.of("DAIRY", "NUTS"), allergens, ing.get("CREAM_CHEESE"), 1));

        // 4. Ana yemekler (6)
        pm.put("BONFILE", addProd(cAnaYemek, "ANA-01", "Izgara bonfile", 780, 22,
                "28 gün dinlendirilmiş 220g dana bonfile, trüflü patates püresi ve demi-glace sos ile.",
                "Dana bonfile, patates püresi, tereyağı, ızgara kuşkonmaz, demi-glace sos",
                true, false, true, false, false, true, "İmza Tabak",
                List.of("DAIRY"), allergens, ing.get("BEEF_STEAK"), 1));
        pm.put("MANTAR_TAVUK", addProd(cAnaYemek, "ANA-02", "Mantar soslu tavuk", 420, 18,
                "Izgara tavuk göğsü, kremalı kestane mantarı sosu ve yasemin pilavı eşliğinde.",
                "Tavuk göğsü, mantar, krema, sarımsak, pilav, taze maydanoz",
                false, false, false, false, false, true, null,
                List.of("DAIRY"), allergens, ing.get("CHICKEN"), 1));
        pm.put("SOMON", addProd(cAnaYemek, "ANA-03", "Izgara somon", 650, 20,
                "Çıtır derili Norveç somonu, limonlu kapari sos ve sotelenmiş mevsim sebzeleri.",
                "Norveç somonu, kapari, tereyağı, limon, brokoli, bebek havuç",
                true, false, false, false, false, true, null,
                List.of("FISH", "DAIRY"), allergens, ing.get("SALMON"), 1));
        pm.put("HUNKAR", addProd(cAnaYemek, "ANA-04", "Hünkar beğendi", 560, 22,
                "Közlenmiş patlıcanlı kaşarlı beğendi yatağında lokum kıvamında dana tas kebabı.",
                "Dana kuşbaşı, köz patlıcan, süt, un, tereyağı, eski kaşar",
                false, false, true, false, false, false, null,
                List.of("GLUTEN", "DAIRY"), allergens, ing.get("BEEF_STEAK"), 1));
        pm.put("KUZU_PIRZOLA", addProd(cAnaYemek, "ANA-05", "Kuzu pirzola", 750, 24,
                "Kekik ve biberiye ile marine edilmiş 4 kalem kuzu pirzola, köz sebzelerle.",
                "Kuzu pirzola, biberiye, kekik, zeytinyağı, köz biber, arpacık soğan",
                true, false, false, false, false, true, null,
                List.of(), allergens, ing.get("BEEF_STEAK"), 1));
        pm.put("TERIYAKI_TAVUK", addProd(cAnaYemek, "ANA-06", "Teriyaki tavuk", 440, 16,
                "Ev yapımı susamlı teriyaki sosla karamelize tavuk, sebzeli buhar pilavı ile.",
                "Tavuk but, soya bazlı teriyaki sos, kavrulmuş susam, taze soğan, pilav",
                false, true, false, false, false, false, null,
                List.of("SOY", "SESAME", "GLUTEN"), allergens, ing.get("CHICKEN"), 1));

        // 5. Makarnalar ve risottolar (4)
        pm.put("ALFREDO", addProd(cMakarna, "MAK-01", "Fettuccine Alfredo", 350, 15,
                "Taze fettuccine makarna, parmesan kreması, ızgara tavuk dilimleri ve taze karabiber.",
                "Fettuccine, süt kreması, parmesan, tereyağı, tavuk dilimleri",
                false, false, false, false, false, false, null,
                List.of("GLUTEN", "DAIRY", "EGG"), allergens, ing.get("PASTA"), 1));
        pm.put("ARRABBIATA", addProd(cMakarna, "MAK-02", "Penne Arrabbiata", 290, 13,
                "Acılı sarımsaklı San Marzano domates sosu ve siyah zeytinli penne makarna.",
                "Penne makarna, domates sos, sarımsak, acı pul biber, zeytinyağı, fesleğen",
                false, false, false, true, true, false, null,
                List.of("GLUTEN"), allergens, ing.get("PASTA"), 1));
        pm.put("BOLOGNESE", addProd(cMakarna, "MAK-03", "Spaghetti Bolognese", 360, 15,
                "Ağır ateşte pişirilmiş dana kıymalı geleneksel İtalyan bolonez soslu spagetti.",
                "Spagetti, dana kıyma, domates, havuç, kereviz sapı, parmesan",
                false, false, false, false, false, false, null,
                List.of("GLUTEN", "DAIRY"), allergens, ing.get("PASTA"), 1));
        pm.put("RISOTTO", addProd(cMakarna, "MAK-04", "Trüflü risotto", 420, 20,
                "Arborio pirinci, porçini mantarı, siyah trüf ezmesi ve 24 aylık parmesan ile.",
                "Arborio pirinci, porçini mantarı, siyah trüf, parmesan, tereyağı",
                true, true, false, true, false, true, "Şefin Önerisi",
                List.of("DAIRY"), allergens, ing.get("PASTA"), 1));

        // 6. Pizzalar (4)
        pm.put("MARGHERITA", addProd(cPizza, "PIZ-01", "Margherita", 290, 14,
                "Taş fırın ekşi mayalı hamur, San Marzano domates sos, suda mozzarella ve taze fesleğen.",
                "Ekşi maya hamur, domates sos, mozzarella, taze fesleğen, zeytinyağı",
                false, false, false, true, false, false, null,
                List.of("GLUTEN", "DAIRY"), allergens, ing.get("PIZZA_DOUGH"), 1));
        pm.put("PEPPERONI", addProd(cPizza, "PIZ-02", "Pepperoni", 350, 15,
                "Çıtır kenarlı hamur üzerinde dana pepperoni, mozzarella ve hafif acılı bal glaze.",
                "Pizza hamuru, dana pepperoni, mozzarella, domates sos, kekik",
                false, false, false, false, false, false, null,
                List.of("GLUTEN", "DAIRY"), allergens, ing.get("PIZZA_DOUGH"), 1));
        pm.put("DORT_PEYNIR", addProd(cPizza, "PIZ-03", "Dört peynirli pizza", 370, 15,
                "Mozzarella, gorgonzola, parmesan ve eski kaşar uyumu, ceviz kırığı ile.",
                "Pizza hamuru, mozzarella, gorgonzola, parmesan, kaşar, ceviz",
                false, false, false, true, false, false, null,
                List.of("GLUTEN", "DAIRY", "NUTS"), allergens, ing.get("PIZZA_DOUGH"), 1));
        pm.put("FUME_PIZZA", addProd(cPizza, "PIZ-04", "Füme etli pizza", 440, 16,
                "İsli dana füme kaburga, karamelize soğan, roka yaprakları ve parmesan.",
                "Pizza hamuru, dana füme et, mozzarella, karamelize soğan, roka, parmesan",
                true, true, false, false, false, false, "Yeni Lezzet",
                List.of("GLUTEN", "DAIRY"), allergens, ing.get("PIZZA_DOUGH"), 1));

        // 7. Burgerler ve wrapler (5)
        pm.put("CLASSIC_BURGER", addProd(cBurger, "BRG-01", "Classic Burger", 350, 15,
                "160g ev yapımı dana köfte, cheddar, marul, domates, turşu ve brioche ekmek.",
                "Dana köfte, brioche ekmek, cheddar, domates, marul, kornişon turşu",
                false, false, false, false, false, false, null,
                List.of("GLUTEN", "DAIRY", "EGG", "SESAME"), allergens, ing.get("BEEF_PATTY"), 1));
        pm.put("DOUBLE_SMASH", addProd(cBurger, "BRG-02", "Double Smash Burger", 440, 16,
                "Çift katlı mühürlenmiş smash dana köfte, çift cheddar ve tütsülü barbekü sos.",
                "2x smash köfte, 2x cheddar, brioche ekmek, turşu, özel burger sos",
                false, true, false, false, false, false, "Popüler",
                List.of("GLUTEN", "DAIRY", "EGG", "MUSTARD"), allergens, ing.get("BEEF_PATTY"), 2));
        pm.put("CRISPY_CHICKEN", addProd(cBurger, "BRG-03", "Crispy Chicken Burger", 320, 14,
                "Çıtır panelenmiş tavuk fileto, coleslaw salata ve sarımsaklı aioli sos.",
                "Çıtır tavuk, brioche ekmek, lahana salatası, aioli sos",
                false, false, false, false, false, false, null,
                List.of("GLUTEN", "EGG", "DAIRY"), allergens, ing.get("CHICKEN"), 1));
        pm.put("TAVUKLU_WRAP", addProd(cBurger, "BRG-04", "Tavuklu wrap", 290, 12,
                "Sotelenmiş baharatlı tavuk, renkli biberler, kaşar ve avokadolu sos ile ılık tortilla.",
                "Tortilla lavaş, tavuk, kapya biber, kaşar peyniri, avokado sos",
                false, false, false, false, false, false, "Öğrenci Favori",
                List.of("GLUTEN", "DAIRY"), allergens, ing.get("CHICKEN"), 1));
        Product lumeBurger = addProd(cBurger, "BRG-05", "Lumé Signature Burger", 390, 16,
                "180g özel dinlendirilmiş dana köfte, olgun cheddar, karamelize soğan, brioche ekmek ve Lumé imza sos.",
                "Dana köfte, brioche ekmek, olgun cheddar, karamelize soğan, roka, Lumé özel sos",
                true, false, true, false, false, false, "İmza Ürün",
                List.of("GLUTEN", "DAIRY", "EGG", "MUSTARD", "SESAME"), allergens, ing.get("BEEF_PATTY"), 1);
        pm.put("LUME_BURGER", lumeBurger);

        // Lumé Signature Burger için tam tarif + istenen ekstra ve yan ürünler (Bölüm 11)
        addRecipeExtraIngredient(lumeBurger, ing.get("BRIOCHE_BUN"), BigDecimal.ONE);
        addRecipeExtraIngredient(lumeBurger, ing.get("CHEDDAR"), BigDecimal.ONE);
        addRecipeExtraIngredient(lumeBurger, ing.get("LUME_SAUCE"), BigDecimal.ONE);

        addExtra(lumeBurger, "Ekstra cheddar", new BigDecimal("35"), ing.get("CHEDDAR"), BigDecimal.ONE);
        addExtra(lumeBurger, "Ekstra köfte", new BigDecimal("110"), ing.get("BEEF_PATTY"), BigDecimal.ONE);
        addExtra(lumeBurger, "Karamelize soğan", new BigDecimal("25"), ing.get("CARAMEL_ONION"), BigDecimal.ONE);
        addExtra(lumeBurger, "Özel sos", new BigDecimal("20"), ing.get("LUME_SAUCE"), BigDecimal.ONE);
        addOption(lumeBurger, "Yan Ürün", "Patates kızartması", BigDecimal.ZERO);
        addOption(lumeBurger, "Yan Ürün", "Mevsim salatası", BigDecimal.ZERO);
        addOption(lumeBurger, "Yan Ürün", "Soğan halkası", new BigDecimal("15"));

        // Diğer burgerler için de kişiselleştirme seçenekleri
        for (Product bp : List.of(pm.get("CLASSIC_BURGER"), pm.get("DOUBLE_SMASH"), pm.get("CRISPY_CHICKEN"))) {
            addExtra(bp, "Ekstra cheddar", new BigDecimal("35"), ing.get("CHEDDAR"), BigDecimal.ONE);
            addExtra(bp, "Karamelize soğan", new BigDecimal("25"), ing.get("CARAMEL_ONION"), BigDecimal.ONE);
            addExtra(bp, "Özel sos", new BigDecimal("20"), ing.get("LUME_SAUCE"), BigDecimal.ONE);
            addOption(bp, "Yan Ürün", "Patates kızartması", BigDecimal.ZERO);
            addOption(bp, "Yan Ürün", "Mevsim salatası", BigDecimal.ZERO);
            addOption(bp, "Yan Ürün", "Soğan halkası", new BigDecimal("15"));
        }

        // 8. Uzak Doğu mutfağı (4)
        pm.put("CALIFORNIA_ROLL", addProd(cUzakDogu, "UZK-01", "California Roll", 380, 14,
                "Yengeç surimi, taze avokado, salatalık ve kavrulmuş susamlı 8 parça sushi roll.",
                "Sushi pirinci, nori, surimi, avokado, salatalık, susam, soya sosu, wasabi",
                false, false, false, false, false, false, null,
                List.of("FISH", "SESAME", "SOY"), allergens, ing.get("SUSHI_RICE"), 1));
        pm.put("SALMON_ROLL", addProd(cUzakDogu, "UZK-02", "Salmon Roll", 420, 14,
                "Taze Norveç somonu, krem peynir ve avokadolu 8 parça özel somon roll.",
                "Sushi pirinci, nori, taze somon, krem peynir, avokado, soya sosu",
                true, true, false, false, false, false, null,
                List.of("FISH", "DAIRY", "SOY"), allergens, ing.get("SALMON"), 1));
        pm.put("NOODLE", addProd(cUzakDogu, "UZK-03", "Tavuklu noodle", 340, 14,
                "Wok tavada çıtır sebzeler, tavuk dilimleri ve susam yağlı yumurtalı noodle.",
                "Yumurtalı noodle, tavuk, havuç, kabak, lahana, soya sosu, susam",
                false, false, false, false, false, false, null,
                List.of("GLUTEN", "EGG", "SOY", "SESAME"), allergens, ing.get("CHICKEN"), 1));
        pm.put("RAMEN", addProd(cUzakDogu, "UZK-04", "Ramen", 390, 18,
                "12 saat kaynatılmış zengin et suyu, taze ramen eriştesi, marine yumurta ve nori.",
                "Ramen eriştesi, kemik suyu, dana dilimleri, marine yumurta, mısır, nori",
                false, true, false, false, false, false, "Yeni",
                List.of("GLUTEN", "EGG", "SOY", "SESAME"), allergens, ing.get("PASTA"), 1));

        // 9. Tatlılar (6)
        pm.put("SAN_SEBASTIAN", addProd(cTatli, "TAT-01", "San Sebastian", 240, 6,
                "İçi akışkan karamelize Bask cheesecake, sıcak Belçika sütlü çikolata sosu eşliğinde.",
                "Krem peynir, krema, yumurta, şeker, Belçika çikolatası",
                true, false, true, true, false, false, "En Çok Satan",
                List.of("DAIRY", "EGG", "GLUTEN"), allergens, ing.get("CREAM_CHEESE"), 1));
        pm.put("SUFLE", addProd(cTatli, "TAT-02", "Çikolatalı sufle", 220, 12,
                "Fırından yeni çıkmış akışkan bitter çikolatalı sufle ve vanilyalı dondurma topu.",
                "Bitter çikolata, tereyağı, yumurta, un, şeker, vanilyalı dondurma",
                false, false, false, true, false, false, null,
                List.of("GLUTEN", "DAIRY", "EGG"), allergens, ing.get("CREAM_CHEESE"), 1));
        pm.put("TIRAMISU", addProd(cTatli, "TAT-03", "Tiramisu", 230, 6,
                "Espresso ile ıslatılmış savoiardi bisküvi, gerçek mascarpone kreması ve kakao.",
                "Mascarpone, espresso, savoiardi bisküvi, yumurta, kakao",
                true, false, false, true, false, false, null,
                List.of("GLUTEN", "DAIRY", "EGG"), allergens, ing.get("CREAM_CHEESE"), 1));
        pm.put("WAFFLE", addProd(cTatli, "TAT-04", "Waffle", 260, 10,
                "Çıtır Belçika waffle üzerinde muz, çilek, fındık kreması ve file badem.",
                "Waffle hamuru, çilek, muz, çikolata kreması, fındık, badem",
                false, false, false, true, false, false, null,
                List.of("GLUTEN", "DAIRY", "EGG", "NUTS"), allergens, ing.get("CREAM_CHEESE"), 1));
        pm.put("CREME_BRULEE", addProd(cTatli, "TAT-05", "Crème brûlée", 240, 8,
                "Madagaskar vanilya çubuklu kadifemsi krema üzerinde çıtır karamelize şeker tabakası.",
                "Süt kreması, yumurta sarısı, Madagaskar vanilyası, esmer şeker",
                false, true, false, true, false, true, null,
                List.of("DAIRY", "EGG"), allergens, ing.get("CREAM_CHEESE"), 1));
        pm.put("BAKLAVA", addProd(cTatli, "TAT-06", "Dondurmalı baklava", 250, 6,
                "Gaziantep boz fıstıklı çıtır katmanlı fıstıklı baklava, Maraş dondurması ile.",
                "Baklava yufkası, Antep fıstığı, sade yağ, şerbet, Maraş dondurması",
                false, false, false, true, false, false, null,
                List.of("GLUTEN", "DAIRY", "NUTS"), allergens, ing.get("CREAM_CHEESE"), 1));

        // 10. Kahveler ve sıcak içecekler (6)
        pm.put("ESPRESSO", addProd(cSicak, "KAHV-01", "Espresso", 95, 3,
                "Orta kavrum %100 Arabica çekirdeklerinden yoğun kremalı tek shot espresso.",
                "Specialty Arabica espresso çekirdeği, filtrelenmiş su",
                false, false, false, true, true, true, null,
                List.of(), allergens, ing.get("COFFEE_BEAN"), 1));
        pm.put("AMERICANO", addProd(cSicak, "KAHV-02", "Americano", 110, 4,
                "Çift shot espresso üzerine sıcak su ile dengeli ve aromatik kahve.",
                "Espresso, sıcak su",
                false, false, false, true, true, true, null,
                List.of(), allergens, ing.get("COFFEE_BEAN"), 2));
        pm.put("LATTE", addProd(cSicak, "KAHV-03", "Latte", 140, 5,
                "Kadifemsi mikroköpüklü süt ve taze çekilmiş espresso uyumu.",
                "Espresso, buharla ısıtılmış tam yağlı süt",
                false, false, false, true, false, true, null,
                List.of("DAIRY"), allergens, ing.get("COFFEE_BEAN"), 1));
        pm.put("CAPPUCCINO", addProd(cSicak, "KAHV-04", "Cappuccino", 140, 5,
                "Yoğun süt köpüğü, sıcak süt ve espresso üçlüsü.",
                "Espresso, süt, süt köpüğü",
                false, false, false, true, false, true, null,
                List.of("DAIRY"), allergens, ing.get("COFFEE_BEAN"), 1));
        pm.put("TURK_KAHVESI", addProd(cSicak, "KAHV-05", "Türk kahvesi", 100, 5,
                "Bakır cezvede ağır ateşte bol köpüklü geleneksel Türk kahvesi, lokum eşliğinde.",
                "İnce çekilmiş Türk kahvesi, su, güllü lokum",
                false, false, false, true, true, true, null,
                List.of(), allergens, ing.get("COFFEE_BEAN"), 1));
        pm.put("MATCHA", addProd(cSicak, "KAHV-06", "Matcha Latte", 175, 5,
                "Japon seremoni sınıfı yeşil matcha tozu ve ipeksi sıcak süt.",
                "Organik matcha yeşil çay tozu, süt, hafif vanilya dokunuşu",
                false, true, false, true, false, true, "Yeni",
                List.of("DAIRY"), allergens, ing.get("COFFEE_BEAN"), 1));

        // 11. Soğuk içecekler ve alkolsüz özel kokteyller (6)
        pm.put("LIMONATA", addProd(cSoguk, "SOG-01", "Ev yapımı limonata", 130, 4,
                "Taze sıkılmış limon, nane yaprakları ve dengeli şeker oranıyla ferahlatıcı limonata.",
                "Taze limon, nane, pancar şekeri, soğuk su, buz",
                false, false, false, true, true, true, null,
                List.of(), allergens, ing.get("FRESH_LEMON"), 1));
        pm.put("CILEKLI_FROZEN", addProd(cSoguk, "SOG-02", "Çilekli frozen", 180, 5,
                "Mevsim çilekleri ve kırılmış buz ile hazırlanmış yoğun meyveli frozen.",
                "Taze çilek, limon suyu, buz, doğal çilek püresi",
                false, false, false, true, true, true, null,
                List.of(), allergens, ing.get("FRESH_LEMON"), 1));
        pm.put("ICED_CARAMEL", addProd(cSoguk, "SOG-03", "Iced Caramel Latte", 165, 5,
                "Soğuk süt, çift shot espresso ve ev yapımı tuzlu karamel sos.",
                "Espresso, soğuk süt, karamel sos, buz",
                false, false, false, true, false, true, null,
                List.of("DAIRY"), allergens, ing.get("COFFEE_BEAN"), 1));
        pm.put("BERRY_SMOOTHIE", addProd(cSoguk, "SOG-04", "Berry Smoothie", 190, 5,
                "Böğürtlen, yaban mersini, ahududu ve yoğurtlu enerji dolu smoothie.",
                "Orman meyveleri, süzme yoğurt, bal, buz",
                false, false, false, true, false, true, null,
                List.of("DAIRY"), allergens, ing.get("FRESH_LEMON"), 1));
        pm.put("LUME_TROPICAL", addProd(cSoguk, "SOG-05", "Lumé Tropical", 220, 6,
                "Mango, passion fruit, ananas ve taze lime ile hazırlanan imza alkolsüz kokteyl.",
                "Mango püresi, çarkıfelek meyvesi, ananas suyu, lime, nane",
                true, true, false, true, true, true, "İmza Kokteyl",
                List.of(), allergens, ing.get("FRESH_LEMON"), 1));
        pm.put("PINK_SUNSET", addProd(cSoguk, "SOG-06", "Pink Sunset", 210, 6,
                "Hibiskus infüzyonu, pembe greyfurt, nar ve maden suyu ile zarif mocktail.",
                "Hibiskus çayı, pembe greyfurt, nar şurubu, maden suyu, biberiye",
                true, true, false, true, true, true, null,
                List.of(), allergens, ing.get("FRESH_LEMON"), 1));

        // Ana yemekler, pizzalar, makarnalar ve kahveler için de ekstra/yan seçenekler
        addOption(pm.get("BONFILE"), "Pişirme Derecesi", "Az Pişmiş (Rare)", BigDecimal.ZERO);
        addOption(pm.get("BONFILE"), "Pişirme Derecesi", "Orta (Medium)", BigDecimal.ZERO);
        addOption(pm.get("BONFILE"), "Pişirme Derecesi", "İyi Pişmiş (Well Done)", BigDecimal.ZERO);
        addExtra(pm.get("BONFILE"), "Ekstra trüf sos", new BigDecimal("55"), ing.get("LUME_SAUCE"), BigDecimal.ONE);
        addExtra(pm.get("MARGHERITA"), "Ekstra mozzarella", new BigDecimal("45"), ing.get("CHEDDAR"), BigDecimal.ONE);
        addOption(pm.get("LATTE"), "Süt Tercihi", "Tam Yağlı Süt", BigDecimal.ZERO);
        addOption(pm.get("LATTE"), "Süt Tercihi", "Yulaf Sütü", new BigDecimal("25"));
        addOption(pm.get("LATTE"), "Süt Tercihi", "Laktozsuz Süt", new BigDecimal("15"));

        // Kombinasyonlara özel ana menü dışı bileşenler (Bölüm 10: Mini Burger, Meyve Suyu)
        Product miniBurger = addComponentProduct(cBurger, "CMP-MINI-BRG", "Mini Burger", 150, 10, ing.get("BEEF_PATTY"));
        Product meyveSuyu = addComponentProduct(cSoguk, "CMP-JUICE", "Taze Meyve Suyu", 70, 3, ing.get("FRESH_LEMON"));

        // 6. 6 Özel Menü Kombinasyonu (Bölüm 10)
        createCombo("CMB-01", "Burger Menü", "Lumé Signature Burger, çıtır trüflü patates ve ev yapımı limonata bir arada.",
                490, 715, "/images/combos/cmb_01.png", 16, false,
                List.of(Map.entry(lumeBurger, 1), Map.entry(pm.get("TRUFLU_PATATES"), 1), Map.entry(pm.get("LIMONATA"), 1)));
        createCombo("CMB-02", "İtalyan Menü", "Fettuccine Alfredo, başlangıç Bruschetta ve el yapımı Tiramisu ile İtalyan şöleni.",
                650, 770, "/images/combos/cmb_02.png", 18, false,
                List.of(Map.entry(pm.get("ALFREDO"), 1), Map.entry(pm.get("BRUSCHETTA"), 1), Map.entry(pm.get("TIRAMISU"), 1)));
        createCombo("CMB-03", "İki Kişilik Akşam Yemeği", "Izgara bonfile, ızgara somon, paylaşımlık burrata salata, San Sebastian ve Tiramisu.",
                1650, 2240, "/images/combos/cmb_03.png", 25, false,
                List.of(Map.entry(pm.get("BONFILE"), 1), Map.entry(pm.get("SOMON"), 1), Map.entry(pm.get("BURRATA"), 1),
                        Map.entry(pm.get("SAN_SEBASTIAN"), 1), Map.entry(pm.get("TIRAMISU"), 1)));
        createCombo("CMB-04", "Kahve Molası", "Taze çekilmiş Latte ve akışkan San Sebastian cheesecake keyfi.",
                320, 380, "/images/combos/cmb_04.png", 8, false,
                List.of(Map.entry(pm.get("LATTE"), 1), Map.entry(pm.get("SAN_SEBASTIAN"), 1)));
        createCombo("CMB-05", "Öğrenci Menüsü", "Tavuklu wrap, çıtır patates ve ev yapımı limonata (öğrenci dostu özel fiyat).",
                350, 615, "/images/combos/cmb_05.png", 14, true,
                List.of(Map.entry(pm.get("TAVUKLU_WRAP"), 1), Map.entry(pm.get("TRUFLU_PATATES"), 1), Map.entry(pm.get("LIMONATA"), 1)));
        createCombo("CMB-06", "Çocuk Menüsü", "Özel mini burger, çıtır patates ve taze sıkılmış meyve suyu.",
                280, 415, "/images/combos/cmb_06.png", 12, false,
                List.of(Map.entry(miniBurger, 1), Map.entry(pm.get("TRUFLU_PATATES"), 1), Map.entry(meyveSuyu, 1)));

        // 7. Kampanyalar (8 tür örneği)
        Campaign cWelcome = createCampaign("LUME15", "Lumé Hoş Geldin %15", "300 TL üzeri siparişlerde %15 indirim",
                CampaignType.COUPON_CODE, 15, 300, 250, null, null, null, 200, 38, false);
        Campaign cFixed = createCampaign("AKSAM100", "Akşam Yemeği 100 TL İndirim", "750 TL üzeri hesaplarda net 100 TL indirim",
                CampaignType.FIXED_AMOUNT, 100, 750, 100, null, null, null, 150, 24, false);
        Campaign cHappy = createCampaign("HAPPY20", "Öğle Arası Happy Hour %20", "14:00 - 17:00 arası %20 indirim",
                CampaignType.HAPPY_HOUR, 20, 200, 180, LocalTime.of(14, 0), LocalTime.of(17, 0), null, 300, 19, true);
        createCampaign("DOGUMGUNU25", "Doğum Günü Ayrıcalığı %25", "Doğum ayınıza özel %25 indirim",
                CampaignType.BIRTHDAY, 25, 250, 300, null, null, null, 100, 11, true);
        createCampaign("GOLDVIP", "Gold & Platinum %18 Ayrıcalık", "Gold ve Platinum sadakat üyelerine özel",
                CampaignType.LOYALTY_EXCLUSIVE, 18, 400, 350, null, null, "GOLD", 100, 16, true);
        createCampaign("GUNUNFIRSATI", "Günün Şef Fırsatı %10", "Seçili günün menüsünde %10 indirim",
                CampaignType.DAILY_DEAL, 10, 150, 120, null, null, null, 500, 29, true);

        // 8. Favoriler (musteri1 için)
        for (Product favP : List.of(lumeBurger, pm.get("SAN_SEBASTIAN"), pm.get("LUME_TROPICAL"), pm.get("BONFILE"))) {
            Favorite f = new Favorite();
            f.setCustomer(customers.get(0));
            f.setProduct(favP);
            favoriteRepository.save(f);
        }

        // 9. 6+ Aylık Tutarlı İlişkisel İşletme Geçmişi (Oturumlar, Siparişler, Ödemeler, Yorumlar, Giderler)
        Random rnd = new Random(202604L);
        List<Product> menuList = new ArrayList<>(pm.values());
        List<Product> popularPool = List.of(
                lumeBurger, pm.get("SAN_SEBASTIAN"), pm.get("BONFILE"), pm.get("TRUFLU_PATATES"),
                pm.get("LATTE"), pm.get("LIMONATA"), pm.get("ALFREDO"), pm.get("SERPME"),
                pm.get("MARGHERITA"), pm.get("SOMON"), pm.get("LUME_TROPICAL"), pm.get("TIRAMISU")
        );

        String[] reviewComments = {
                "Sunum ve lezzet tek kelimeyle kusursuzdu, tekrar geleceğiz.",
                "Lumé atmosferi ve garsonların ilgisi gerçekten çok zarif.",
                "Pişirme derecesi tam istediğim gibiydi, sosu harika.",
                "Tatlılar çok taze ve dengeli, kahve aroması muhteşem.",
                "Bahçe bölümü akşam saatlerinde çok keyifli, kesinlikle tavsiye ederim.",
                "Fiyat-performans ve kalite açısından şehirdeki en iyi deneyimlerden."
        };

        int orderSeq = 1001;
        LocalDate today = LocalDate.now();
        for (int daysAgo = 185; daysAgo >= 0; daysAgo--) {
            LocalDate date = today.minusDays(daysAgo);
            boolean weekend = date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY;
            int dailyOrders = (daysAgo == 0) ? 4 : (weekend ? 3 + rnd.nextInt(3) : 1 + rnd.nextInt(3));

            for (int k = 0; k < dailyOrders; k++) {
                // Salon %45, Bahçe %33, Teras %22 farklı tercih oranları
                int roll = rnd.nextInt(100);
                RestaurantTable table;
                Employee waiter;
                if (roll < 45) {
                    // S-03 ve S-05 biraz daha sık tercih edilsin
                    table = (rnd.nextInt(4) == 0) ? salonTables.get(2) : salonTables.get(rnd.nextInt(salonTables.size()));
                    waiter = waiter1;
                } else if (roll < 78) {
                    table = (rnd.nextInt(4) == 0) ? bahceTables.get(1) : bahceTables.get(rnd.nextInt(bahceTables.size()));
                    waiter = waiter2;
                } else {
                    table = terasTables.get(rnd.nextInt(terasTables.size()));
                    waiter = waiter3;
                }

                Customer cust = customers.get(rnd.nextInt(customers.size()));
                int hour = (rnd.nextInt(10) < 6) ? 18 + rnd.nextInt(4) : 11 + rnd.nextInt(6);
                int minute = rnd.nextInt(55);
                LocalDateTime orderedAt = LocalDateTime.of(date, LocalTime.of(Math.min(22, hour), minute));
                if (orderedAt.isAfter(LocalDateTime.now().minusMinutes(5))) {
                    orderedAt = LocalDateTime.now().minusMinutes(40 + rnd.nextInt(90));
                }

                TableSession ses = new TableSession();
                ses.setTable(table);
                ses.setCustomer(cust);
                ses.setWaiter(waiter);
                ses.setGuestCount(Math.min(table.getCapacity(), 1 + rnd.nextInt(4)));
                ses.setOpenedAt(orderedAt.minusMinutes(5));
                ses.setClosedAt(orderedAt.plusMinutes(55 + rnd.nextInt(55)));
                ses.setStatus("CLOSED");
                ses.setSessionToken("HIST-" + orderSeq + "-" + UUID.randomUUID().toString().substring(0, 6));
                ses = tableSessionRepository.save(ses);

                Order ord = new Order();
                ord.setOrderNumber("LM-" + String.format("%05d", orderSeq++));
                ord.setTable(table);
                ord.setTableSession(ses);
                ord.setCustomer(cust);
                ord.setWaiter(waiter);
                ord.setStatus(OrderStatus.DELIVERED);
                ord.setOrderedAt(orderedAt);
                ord.setConfirmedAt(orderedAt.plusMinutes(2));
                ord.setPreparingAt(orderedAt.plusMinutes(4));
                ord.setReadyAt(orderedAt.plusMinutes(13 + rnd.nextInt(10)));
                ord.setPickedUpAt(ord.getReadyAt().plusMinutes(2));
                ord.setDeliveredAt(ord.getReadyAt().plusMinutes(4));
                ord.setEstimatedPrepMinutes(18);
                ord.setStockDeducted(true);
                ord.setLoyaltyAwarded(true);
                ord = orderRepository.save(ord);

                BigDecimal sub = BigDecimal.ZERO;
                int itemCount = 2 + rnd.nextInt(3);
                List<OrderItem> createdItems = new ArrayList<>();
                for (int m = 0; m < itemCount; m++) {
                    Product p = (rnd.nextInt(10) < 6) ? popularPool.get(rnd.nextInt(popularPool.size()))
                            : menuList.get(rnd.nextInt(menuList.size()));
                    int qty = 1 + (rnd.nextInt(5) == 0 ? 1 : 0);
                    OrderItem oi = new OrderItem();
                    oi.setOrder(ord);
                    oi.setProduct(p);
                    oi.setItemNameSnapshot(p.getName());
                    oi.setUnitPrice(p.getPrice());
                    oi.setQuantity(qty);
                    oi.setLineTotal(TurkishFormatters.scale(p.getPrice().multiply(BigDecimal.valueOf(qty))));
                    oi.setItemStatus(OrderStatus.DELIVERED);
                    oi.setEstimatedMinutes(p.getPrepTimeMinutes());
                    oi = orderItemRepository.save(oi);
                    createdItems.add(oi);

                    p.setTotalSold(p.getTotalSold() + qty);
                    sub = sub.add(oi.getLineTotal());
                }

                BigDecimal disc = BigDecimal.ZERO;
                if (rnd.nextInt(7) == 0) {
                    Campaign c = rnd.nextBoolean() ? cWelcome : cFixed;
                    disc = TurkishFormatters.scale(sub.multiply(new BigDecimal("0.10")));
                    ord.setCampaign(c);
                    ord.setCampaignCodeUsed(c.getCode());
                }
                BigDecimal total = TurkishFormatters.nonNegative(sub.subtract(disc));
                ord.setSubtotal(sub);
                ord.setCampaignDiscount(disc);
                ord.setTotalAmount(total);
                ord.setPaidAmount(total);
                orderRepository.save(ord);

                Payment pay = new Payment();
                pay.setPaymentNumber("ODM-" + ord.getOrderNumber());
                pay.setIdempotencyKey("DEMO-PAY-" + ord.getId());
                pay.setOrder(ord);
                pay.setProcessedByUserId(waiter.getUser().getId());
                pay.setPaymentMethod(rnd.nextInt(10) < 7 ? PaymentMethod.CARD : PaymentMethod.CASH);
                pay.setSplitMode(SplitMode.FULL);
                pay.setSplitParts(1);
                pay.setAmount(total);
                pay.setStatus("COMPLETED");
                pay.setSimulation(true);
                pay.setPaidAt(ord.getDeliveredAt().plusMinutes(25));
                paymentRepository.save(pay);

                // Gerçekçi ürün ve restoran değerlendirmeleri
                if (rnd.nextInt(4) == 0 && !createdItems.isEmpty()) {
                    OrderItem revItem = createdItems.get(0);
                    int star = 4 + (rnd.nextInt(10) < 7 ? 1 : (rnd.nextInt(3) == 0 ? -1 : 0));
                    star = Math.max(3, Math.min(5, star));
                    ProductReview pr = new ProductReview();
                    pr.setProduct(revItem.getProduct());
                    pr.setCustomer(cust);
                    pr.setOrderItem(revItem);
                    pr.setRating(star);
                    pr.setRatingLabel(TurkishFormatters.ratingLabel(star));
                    pr.setComment(reviewComments[rnd.nextInt(reviewComments.length)]);
                    pr.setCreatedAt(ord.getDeliveredAt().plusHours(1));
                    productReviewRepository.save(pr);
                }
                if (rnd.nextInt(6) == 0) {
                    RestaurantReview rr = new RestaurantReview();
                    rr.setCustomer(cust);
                    rr.setOrder(ord);
                    rr.setSection(table.getSection());
                    rr.setFoodTasteRating(4 + rnd.nextInt(2));
                    rr.setPresentationRating(4 + rnd.nextInt(2));
                    rr.setWaiterServiceRating(4 + rnd.nextInt(2));
                    rr.setServiceSpeedRating(3 + rnd.nextInt(3));
                    rr.setCleanlinessRating(5);
                    rr.setAtmosphereRating(4 + rnd.nextInt(2));
                    rr.setValueForMoneyRating(4 + rnd.nextInt(2));
                    rr.computeOverallRating();
                    rr.setComment(reviewComments[rnd.nextInt(reviewComments.length)]);
                    rr.setCreatedAt(ord.getDeliveredAt().plusHours(2));
                    restaurantReviewRepository.save(rr);

                    StaffReview sr = new StaffReview();
                    sr.setEmployee(waiter);
                    sr.setCustomer(cust);
                    sr.setOrder(ord);
                    sr.setRating(4 + rnd.nextInt(2));
                    sr.setComment("Güler yüzlü ve hızlı servis.");
                    sr.setCreatedAt(ord.getDeliveredAt().plusHours(2));
                    staffReviewRepository.save(sr);
                }
            }
        }

        // Gerçek yorumlardan ürün ortalama puanlarını güncelle (sahte puan yok!)
        for (Product p : menuList) {
            List<ProductReview> prs = productReviewRepository.findByProductIdOrderByCreatedAtDesc(p.getId());
            p.setReviewCount(prs.size());
            if (!prs.isEmpty()) {
                double avg = prs.stream().mapToInt(ProductReview::getRating).average().orElse(0.0);
                p.setAverageRating(Math.round(avg * 100.0) / 100.0);
            }
            productRepository.save(p);
        }

        // 10. 6 Aylık Giderler ve Diğer Gelirler
        for (int m = 6; m >= 0; m--) {
            LocalDate md = today.minusMonths(m).withDayOfMonth(5);
            if (md.isAfter(today)) md = today;
            String ymKey = md.getYear() + "-" + md.getMonthValue();
            addExpense("RENT-" + ymKey, ExpenseCategory.RENT, "Restoran Aylık Kira Gideri", new BigDecimal("65000"), md, null, null);
            addExpense("SAL-" + ymKey, ExpenseCategory.SALARY, "Personel Maaş Ödemeleri", new BigDecimal("292500"), md.plusDays(1), null, adminEmp);
            addExpense("ELEC-" + ymKey, ExpenseCategory.ELECTRICITY, "Elektrik Faturası", new BigDecimal("18500"), md.plusDays(2), null, null);
            addExpense("WAT-" + ymKey, ExpenseCategory.WATER, "Su Faturası", new BigDecimal("6200"), md.plusDays(2), null, null);
            addExpense("ING-" + ymKey, ExpenseCategory.INGREDIENTS, "Aylık Gıda & Malzeme Tedariği", new BigDecimal("112000"), md.plusDays(3), supEt, null);
            addExpense("SUP-" + ymKey, ExpenseCategory.SUPPLIER_PAYMENT, "Kahve & İçecek Tedarikçi Ödemesi", new BigDecimal("28000"), md.plusDays(4), supKahve, null);

            OtherIncome oi = new OtherIncome();
            oi.setDedupKey("EVENT-" + ymKey);
            oi.setCategory("Özel Etkinlik");
            oi.setTitle("Özel Kutlama & Kurumsal Organizasyon Geliri");
            oi.setAmount(new BigDecimal("24000"));
            oi.setIncomeDate(md.plusDays(6).isAfter(today) ? today : md.plusDays(6));
            oi.setRecordedBy("admin");
            otherIncomeRepository.save(oi);
        }

        // 11. Örnek Rezervasyonlar (Bugün ve gelecek günler + geçmiş)
        createReservation(customers.get(0), bahce, bahceTables.get(3), today.plusDays(1), LocalTime.of(19, 30), 4, ReservationStatus.CONFIRMED, "Doğum Günü", "Pencere / bahçe kenarı lütfen");
        createReservation(customers.get(1), salon, salonTables.get(4), today, LocalTime.of(20, 0), 4, ReservationStatus.CONFIRMED, "İş Yemeği", "Sessiz köşe masa");
        createReservation(customers.get(2), teras, terasTables.get(2), today.plusDays(2), LocalTime.of(20, 30), 2, ReservationStatus.PENDING, "Yıl Dönümü", "Masa süslemesi rica ederiz");
        createReservation(customers.get(3), salon, salonTables.get(6), today.minusDays(5), LocalTime.of(19, 0), 6, ReservationStatus.COMPLETED, "Aile Yemeği", null);
        createReservation(customers.get(4), bahce, bahceTables.get(5), today.minusDays(3), LocalTime.of(18, 0), 2, ReservationStatus.CANCELLED, "Akşam Yemeği", "Plan değişikliği");

        // 12. Ödül Kullanım Geçmişi & Örnek Bildirimler
        List<Reward> rewards = rewardRepository.findByActiveTrueOrderByPointsRequiredAsc();
        if (!rewards.isEmpty()) {
            LoyaltyAccount acc0 = loyaltyAccountRepository.findByCustomerId(customers.get(0).getId()).orElseThrow();
            RewardRedemption rd = new RewardRedemption();
            rd.setCustomer(customers.get(0));
            rd.setReward(rewards.get(0));
            rd.setLoyaltyAccount(acc0);
            rd.setPointsSpent(rewards.get(0).getPointsRequired());
            rd.setVoucherCode("PRV-DEMO2026");
            rd.setStatus("ACTIVE");
            rewardRedemptionRepository.save(rd);

            PointTransaction pt = new PointTransaction();
            pt.setLoyaltyAccount(acc0);
            pt.setTransactionType("EARN");
            pt.setPointsDelta(150);
            pt.setBalanceAfter(acc0.getAvailablePoints());
            pt.setDescription("Geçmiş Lumé Restaurant ziyaretlerinden kazanılan puanlar");
            pointTransactionRepository.save(pt);
        }

        // Aktif canlı örnek masa durumu (1 dolu masa + 1 rezerve masa + 1 temizleniyor)
        salonTables.get(0).setStatus(TableStatus.OCCUPIED);
        tableRepository.save(salonTables.get(0));
        TableSession liveSes = new TableSession();
        liveSes.setTable(salonTables.get(0));
        liveSes.setCustomer(customers.get(1));
        liveSes.setWaiter(waiter1);
        liveSes.setGuestCount(2);
        liveSes.setOpenedAt(LocalDateTime.now().minusMinutes(28));
        liveSes.setStatus("OPEN");
        liveSes.setSessionToken("LIVE-S01-DEMO");
        tableSessionRepository.save(liveSes);

        salonTables.get(4).setStatus(TableStatus.RESERVED);
        tableRepository.save(salonTables.get(4));
        bahceTables.get(0).setStatus(TableStatus.CLEANING);
        tableRepository.save(bahceTables.get(0));

        // Canlı örnek mutfak siparişi (sunumda mutfak ekranı boş görünmesin)
        Order liveOrder = new Order();
        liveOrder.setOrderNumber("LM-CANLI-01");
        liveOrder.setTable(salonTables.get(0));
        liveOrder.setTableSession(liveSes);
        liveOrder.setCustomer(customers.get(1));
        liveOrder.setWaiter(waiter1);
        liveOrder.setStatus(OrderStatus.PREPARING);
        liveOrder.setSubtotal(new BigDecimal("630.00"));
        liveOrder.setTotalAmount(new BigDecimal("630.00"));
        liveOrder.setEstimatedPrepMinutes(18);
        liveOrder.setStockDeducted(true);
        liveOrder.setCustomerNotes("Orta pişmiş olsun lütfen");
        liveOrder.setOrderedAt(LocalDateTime.now().minusMinutes(10));
        liveOrder.setConfirmedAt(LocalDateTime.now().minusMinutes(8));
        liveOrder.setPreparingAt(LocalDateTime.now().minusMinutes(7));
        liveOrder = orderRepository.save(liveOrder);

        OrderItem liveOi1 = new OrderItem();
        liveOi1.setOrder(liveOrder);
        liveOi1.setProduct(lumeBurger);
        liveOi1.setItemNameSnapshot(lumeBurger.getName());
        liveOi1.setUnitPrice(lumeBurger.getPrice());
        liveOi1.setQuantity(1);
        liveOi1.setLineTotal(lumeBurger.getPrice());
        liveOi1.setItemStatus(OrderStatus.PREPARING);
        liveOi1.setEstimatedMinutes(16);
        liveOi1.setAllergenWarning("Gluten, Süt, Yumurta, Hardal, Susam");
        orderItemRepository.save(liveOi1);

        OrderItem liveOi2 = new OrderItem();
        liveOi2.setOrder(liveOrder);
        liveOi2.setProduct(pm.get("SAN_SEBASTIAN"));
        liveOi2.setItemNameSnapshot("San Sebastian");
        liveOi2.setUnitPrice(new BigDecimal("240.00"));
        liveOi2.setQuantity(1);
        liveOi2.setLineTotal(new BigDecimal("240.00"));
        liveOi2.setItemStatus(OrderStatus.READY);
        liveOi2.setEstimatedMinutes(6);
        orderItemRepository.save(liveOi2);

        OrderStatusHistory h1 = new OrderStatusHistory();
        h1.setOrder(liveOrder);
        h1.setStatus(OrderStatus.RECEIVED);
        h1.setChangedBy("musteri2");
        h1.setNote("Sipariş oluşturuldu");
        h1.setChangedAt(liveOrder.getOrderedAt());
        orderStatusHistoryRepository.save(h1);

        OrderStatusHistory h2 = new OrderStatusHistory();
        h2.setOrder(liveOrder);
        h2.setStatus(OrderStatus.PREPARING);
        h2.setChangedBy("mutfak1");
        h2.setNote("Mutfak hazırlığa başladı");
        h2.setChangedAt(liveOrder.getPreparingAt());
        orderStatusHistoryRepository.save(h2);

        Notification n1 = new Notification();
        n1.setTargetRole("ADMIN");
        n1.setCategory("STOCK_ALERT");
        n1.setTitle("Kritik Stok Uyarısı: Norveç Somon Fileto");
        n1.setMessage("Norveç Somon Fileto kritik seviyenin altında (8 porsiyon / Min: 10).");
        notificationRepository.save(n1);

        Notification n2 = new Notification();
        n2.setTargetRole("ADMIN");
        n2.setCategory("STOCK_ALERT");
        n2.setTitle("Kritik Stok Uyarısı: Mascarpone & Labne Krema");
        n2.setMessage("Mascarpone & Labne Krema kritik seviyenin altında (7 porsiyon / Min: 12).");
        notificationRepository.save(n2);
    }

    // --- YARDIMCI SEED METOTLARI ---
    private Employee createStaff(String username, String email, String rawPw, String fn, String ln, String phone,
                                 RoleName roleName, String code, String title, String dept, BigDecimal salary, String sec) {
        Role role = roleRepository.findByName(roleName).orElseThrow();
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(rawPw));
        u.setFirstName(fn);
        u.setLastName(ln);
        u.setPhone(phone);
        u.setRoles(Set.of(role));
        u = userRepository.save(u);

        Employee e = new Employee();
        e.setUser(u);
        e.setEmployeeCode(code);
        e.setJobTitle(title);
        e.setDepartment(dept);
        e.setMonthlySalary(salary);
        e.setHireDate(LocalDate.now().minusMonths(14));
        e.setAssignedSectionName(sec);
        return employeeRepository.save(e);
    }

    private Customer createCustomer(String username, String email, String rawPw, String fn, String ln, String phone,
                                    LocalDate birthDate, int lifetimePts, int availPts) {
        Role role = roleRepository.findByName(RoleName.CUSTOMER).orElseThrow();
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(rawPw));
        u.setFirstName(fn);
        u.setLastName(ln);
        u.setPhone(phone);
        u.setRoles(Set.of(role));
        u = userRepository.save(u);

        Customer c = new Customer();
        c.setUser(u);
        c.setBirthDate(birthDate);
        c.setDemo(true);
        c = customerRepository.save(c);

        List<MembershipLevel> levels = membershipLevelRepository.findAllByOrderByMinLifetimePointsAsc();
        MembershipLevel tier = levels.get(0);
        for (MembershipLevel ml : levels) {
            if (lifetimePts >= ml.getMinLifetimePoints()) tier = ml;
        }
        LoyaltyAccount acc = new LoyaltyAccount();
        acc.setCustomer(c);
        acc.setMembershipLevel(tier);
        acc.setLifetimePoints(lifetimePts);
        acc.setAvailablePoints(availPts);
        acc.setCardNumber("LUME-" + String.format("%06d", c.getId() + 100000));
        loyaltyAccountRepository.save(acc);
        return c;
    }

    private RestaurantTable createTable(RestaurantSection sec, String code, int num, int cap, TableShape shape,
                                        double x, double y, double w, double h, Employee waiter) {
        RestaurantTable t = new RestaurantTable();
        t.setSection(sec);
        t.setTableCode(code);
        t.setTableNumber(num);
        t.setCapacity(cap);
        t.setShape(shape);
        t.setPosX(x);
        t.setPosY(y);
        t.setWidth(w);
        t.setHeight(h);
        t.setAssignedWaiter(waiter);
        t.setStatus(TableStatus.AVAILABLE);
        t.setQrCodeKey("LUME-QR-" + code);
        return tableRepository.save(t);
    }

    private Supplier createSupplier(String name, String person, String phone, String email) {
        Supplier s = new Supplier();
        s.setName(name);
        s.setContactPerson(person);
        s.setPhone(phone);
        s.setEmail(email);
        s.setAddress("İstanbul [DEMO]");
        return supplierRepository.save(s);
    }

    private Ingredient createIngredient(String code, String name, String unit, BigDecimal cost, Supplier sup, double qty, double min) {
        Ingredient i = new Ingredient();
        i.setCode(code);
        i.setName(name);
        i.setUnit(unit);
        i.setUnitCost(cost);
        i.setSupplier(sup);
        i.setExpiryDate(LocalDate.now().plusDays(45));
        i = ingredientRepository.save(i);

        Inventory inv = new Inventory();
        inv.setIngredient(i);
        inv.setQuantity(BigDecimal.valueOf(qty));
        inv.setMinThreshold(BigDecimal.valueOf(min));
        inv.setLastRestockedAt(LocalDateTime.now().minusDays(2));
        inventoryRepository.save(inv);

        StockTransaction st = new StockTransaction();
        st.setIngredient(i);
        st.setTransactionType(StockTransactionType.PURCHASE_IN);
        st.setQuantityChange(BigDecimal.valueOf(qty));
        st.setBalanceAfter(BigDecimal.valueOf(qty));
        st.setUnitCost(cost);
        st.setReferenceType("DEMO_SEED");
        st.setPerformedBy("admin");
        st.setNotes("Başlangıç tedarik stoğu");
        stockTransactionRepository.save(st);
        return i;
    }

    private Category createCategory(String code, String name, String desc, int order) {
        Category c = new Category();
        c.setCode(code);
        c.setName(name);
        c.setDescription(desc);
        c.setImagePath("/images/categories/" + code.toLowerCase() + ".png");
        c.setDisplayOrder(order);
        return categoryRepository.save(c);
    }

    private Product addProd(Category cat, String sku, String name, int price, int prep, String desc, String ingSum,
                            boolean chef, boolean isNew, boolean daily, boolean veg, boolean vegan, boolean gf,
                            String badge, List<String> algCodes, Map<String, Allergen> allAlg, Ingredient mainIng, int ingQty) {
        Product p = new Product();
        p.setCategory(cat);
        p.setSku(sku);
        p.setName(name);
        p.setDescription(desc);
        p.setIngredientsSummary(ingSum);
        p.setPrice(BigDecimal.valueOf(price).setScale(2));
        p.setPrepTimeMinutes(prep);
        p.setFeaturedChef(chef);
        p.setNewItem(isNew);
        p.setDailySpecial(daily);
        p.setVegetarian(veg);
        p.setVegan(vegan);
        p.setGlutenFree(gf);
        p.setCampaignBadge(badge);
        p.setPrimaryImagePath("/images/menu/" + sku.toLowerCase().replace("-", "_") + ".png");
        Set<Allergen> set = new HashSet<>();
        for (String ac : algCodes) {
            if (allAlg.containsKey(ac)) set.add(allAlg.get(ac));
        }
        p.setAllergens(set);
        p = productRepository.save(p);

        Recipe r = new Recipe();
        r.setProduct(p);
        r.setInstructions(name + " standart Lumé reçetesi");
        r = recipeRepository.save(r);

        if (mainIng != null) {
            RecipeItem ri = new RecipeItem();
            ri.setRecipe(r);
            ri.setIngredient(mainIng);
            ri.setQuantityRequired(BigDecimal.valueOf(ingQty));
            recipeItemRepository.save(ri);
        }
        return p;
    }

    private Product addComponentProduct(Category cat, String sku, String name, int price, int prep, Ingredient mainIng) {
        Product p = addProd(cat, sku, name, price, prep, name + " (Kombinasyon menü bileşeni)", name,
                false, false, false, false, false, false, null, List.of(), Map.of(), mainIng, 1);
        p.setComboComponentOnly(true);
        return productRepository.save(p);
    }

    private void addRecipeExtraIngredient(Product p, Ingredient ing, BigDecimal qty) {
        recipeRepository.findByProductId(p.getId()).ifPresent(r -> {
            RecipeItem ri = new RecipeItem();
            ri.setRecipe(r);
            ri.setIngredient(ing);
            ri.setQuantityRequired(qty);
            recipeItemRepository.save(ri);
        });
    }

    private void addExtra(Product p, String name, BigDecimal price, Ingredient ing, BigDecimal qty) {
        ProductExtra e = new ProductExtra();
        e.setProduct(p);
        e.setName(name);
        e.setPrice(price);
        e.setIngredient(ing);
        e.setIngredientQuantity(qty);
        extraRepository.save(e);
    }

    private void addOption(Product p, String group, String name, BigDecimal addPrice) {
        ProductOption o = new ProductOption();
        o.setProduct(p);
        o.setOptionGroup(group);
        o.setName(name);
        o.setAdditionalPrice(addPrice);
        optionRepository.save(o);
    }

    private void createCombo(String code, String name, String desc, int price, int origPrice, String img, int prep,
                             boolean studentOnly, List<Map.Entry<Product, Integer>> components) {
        ComboMenu cm = new ComboMenu();
        cm.setCode(code);
        cm.setName(name);
        cm.setDescription(desc);
        cm.setPrice(BigDecimal.valueOf(price).setScale(2));
        cm.setOriginalPrice(BigDecimal.valueOf(origPrice).setScale(2));
        cm.setImagePath(img);
        cm.setPrepTimeMinutes(prep);
        cm.setStudentOnly(studentOnly);
        cm = comboMenuRepository.save(cm);
        for (var entry : components) {
            ComboMenuItem cmi = new ComboMenuItem();
            cmi.setComboMenu(cm);
            cmi.setProduct(entry.getKey());
            cmi.setQuantity(entry.getValue());
            comboMenuItemRepository.save(cmi);
        }
    }

    private Campaign createCampaign(String code, String name, String desc, CampaignType type, double val, double minAmt,
                                    double maxDisc, LocalTime hhStart, LocalTime hhEnd, String minTier, int limit, int used, boolean stackable) {
        Campaign c = new Campaign();
        c.setCode(code);
        c.setName(name);
        c.setDescription(desc);
        c.setCampaignType(type);
        c.setDiscountValue(BigDecimal.valueOf(val));
        c.setMinOrderAmount(BigDecimal.valueOf(minAmt));
        c.setMaxDiscountAmount(BigDecimal.valueOf(maxDisc));
        c.setStartDate(LocalDateTime.now().minusMonths(2));
        c.setEndDate(LocalDateTime.now().plusMonths(4));
        c.setHappyHourStart(hhStart);
        c.setHappyHourEnd(hhEnd);
        c.setMinMembershipLevel(minTier);
        c.setUsageLimit(limit);
        c.setUsageCount(used);
        c.setStackable(stackable);
        return campaignRepository.save(c);
    }

    private void addExpense(String key, ExpenseCategory cat, String title, BigDecimal amt, LocalDate date, Supplier sup, Employee emp) {
        Expense e = new Expense();
        e.setDedupKey(key);
        e.setCategory(cat);
        e.setTitle(title);
        e.setAmount(amt);
        e.setExpenseDate(date);
        e.setSupplier(sup);
        e.setEmployee(emp);
        e.setRecordedBy("admin");
        expenseRepository.save(e);
    }

    private void createReservation(Customer c, RestaurantSection sec, RestaurantTable t, LocalDate date, LocalTime start,
                                   int guests, ReservationStatus status, String occasion, String req) {
        Reservation r = new Reservation();
        r.setReservationCode("RZV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        r.setCustomer(c);
        r.setSection(sec);
        r.setTable(t);
        r.setReservationDate(date);
        r.setStartTime(start);
        r.setEndTime(start.plusHours(2));
        r.setGuestCount(guests);
        r.setStatus(status);
        r.setOccasion(occasion);
        r.setSpecialRequests(req);
        reservationRepository.save(r);
    }
}
