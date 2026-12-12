package com.lume.desktop.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.lume.common.dto.ApiResponse;
import com.lume.common.dto.AuthDtos.*;
import com.lume.common.dto.ManagementDtos.RestaurantHomeDto;
import com.lume.common.dto.MenuDtos.*;
import com.lume.common.dto.OperationsDtos.*;
import com.lume.common.dto.OrderDtos.*;
import com.lume.common.dto.TableDtos.SectionDto;
import com.lume.common.dto.TableDtos.TableDto;
import com.lume.common.enums.DomainEnums.*;
import com.lume.common.enums.OrderStatus;
import com.lume.common.enums.TableStatus;
import com.lume.common.utility.TurkishFormatters;
import com.lume.desktop.component.*;
import com.lume.desktop.service.ApiClient;
import com.lume.desktop.service.ImageCache;
import com.lume.desktop.service.SessionContext;
import com.lume.desktop.ui.ThemeManager;
import com.lume.desktop.ui.UiHelper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

/**
 * Kapsamlı Lüks Müşteri Paneli (Tüm 21 Müşteri Sayfası).
 */
public class CustomerController extends AbstractPanelController {

    private String tableSectionCode = "SALON";
    private List<TableDto> cachedTables = List.of();
    private List<CategoryDto> cachedCategories = List.of();

    @Override
    protected void setupNavigation() {
        addNavItem("home", "🏛 Ana Sayfa", this::showHome);
        addNavItem("menu", "🍽 Dijital Menü & Kombinasyonlar", this::showDigitalMenu);
        addNavItem("favorites", "❤ Favori Yemeklerim", this::showFavorites);
        addNavItem("tables", "🗺 Masa Seç & Garson / Hesap", this::showTableSelectionAndService);
        addNavItem("cart", "🛒 Sepetim", this::showCart);
        addNavItem("tracking", "⏱ Canlı Sipariş Takibi", this::showLiveTracking);
        addNavItem("history", "📜 Geçmiş Siparişler & Puanla", this::showOrderHistory);
        addNavItem("reservations", "📅 Rezervasyonlarım", this::showReservations);
        addNavItem("loyalty", "✦ Lumé Privilege & Ödüllerim", this::showLoyaltyAndRewards);
        addNavItem("campaigns", "🎁 Kampanyalar", this::showCampaigns);
        addNavItem("reviews", "★ Restoran Deneyimi & Yorumlarım", this::showReviews);
        addNavItem("recommendations", "✨ Bana Özel Öneriler", this::showRecommendations);
        addNavItem("notifications", "🔔 Bildirimlerim", this::openNotificationCenter);
        addNavItem("profile", "👤 Profil & Şifre", this::showProfile);
    }

    @Override
    protected void onPanelReady() {
        selectNav("home");
    }

    @Override
    protected void onRealtimeUpdate(RealtimeEventDto event) {
        if ("tracking".equals(getActiveNavKey())) {
            showLiveTracking();
        } else if ("loyalty".equals(getActiveNavKey()) && "LOYALTY_EARNED".equals(event.eventType())) {
            showLoyaltyAndRewards();
        }
    }

    // ==================== 1. ANA SAYFA ====================
    private void showHome() {
        showLoading();
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/home",
                        new TypeReference<ApiResponse<RestaurantHomeDto>>() {}),
                home -> {
                    VBox page = new VBox(22);
                    page.setPadding(new Insets(20));

                    // Hero Banner
                    StackPane hero = new StackPane();
                    hero.setPrefHeight(290);
                    hero.setStyle("-fx-background-radius: 18; -fx-border-color: #C5A46D; -fx-border-width: 1.5; -fx-border-radius: 18;");
                    ImageView heroImg = new ImageView(ImageCache.loadResource("/images/brand/restaurant_hero.png", 1100, 320));
                    heroImg.setFitHeight(290);
                    heroImg.setPreserveRatio(false);
                    heroImg.fitWidthProperty().bind(page.widthProperty().subtract(44));

                    VBox overlay = new VBox(10);
                    overlay.setAlignment(Pos.BOTTOM_LEFT);
                    overlay.setPadding(new Insets(26));
                    overlay.setStyle("-fx-background-color: linear-gradient(to right, rgba(22,28,25,0.92), rgba(22,28,25,0.28)); -fx-background-radius: 16;");

                    Label welcome = new Label("Hoş Geldiniz, " + session.getAuth().fullName());
                    welcome.setStyle("-fx-text-fill: #C5A46D; -fx-font-size: 14px; -fx-font-weight: bold;");
                    Label brand = new Label(home.name() + "  •  " + home.slogan());
                    brand.setStyle("-fx-font-family: 'Playfair Display', Georgia, serif; -fx-font-size: 30px; -fx-font-weight: bold; -fx-text-fill: #FFFFFF;");
                    Label score = new Label("★ " + String.format("%.2f", home.averageRestaurantRating()) + " / 5.0  (" + home.totalReviews() + " doğrulanmış değerlendirme)");
                    score.setStyle("-fx-text-fill: #F5F0E6; -fx-font-size: 13.5px;");

                    HBox cta = new HBox(12);
                    Button bMenu = new Button("🍽 Menüye Göz At");
                    bMenu.getStyleClass().addAll("btn-gold", "btn-large-touch");
                    bMenu.setOnAction(e -> selectNav("menu"));
                    Button bRes = new Button("📅 Rezervasyon Yap");
                    bRes.getStyleClass().addAll("btn-emerald", "btn-large-touch");
                    bRes.setOnAction(e -> selectNav("reservations"));
                    Button bTable = new Button("🗺 Masa Seç");
                    bTable.getStyleClass().addAll("btn-outline", "btn-large-touch");
                    bTable.setStyle("-fx-text-fill: #F5F0E6; -fx-border-color: #C5A46D;");
                    bTable.setOnAction(e -> selectNav("tables"));
                    cta.getChildren().addAll(bMenu, bRes, bTable);

                    overlay.getChildren().addAll(welcome, brand, score, cta);
                    hero.getChildren().addAll(heroImg, overlay);
                    page.getChildren().add(hero);

                    // Sadakat Özeti & Çalışma Saatleri / Demo İletişim
                    HBox infoStrip = new HBox(16);
                    if (home.loyaltySummary() != null) {
                        LoyaltyCardComponent miniCard = new LoyaltyCardComponent(home.loyaltySummary());
                        HBox.setHgrow(miniCard, Priority.ALWAYS);
                        infoStrip.getChildren().add(miniCard);
                    }
                    VBox contactCard = new VBox(8);
                    contactCard.getStyleClass().add("lume-card");
                    contactCard.setPadding(new Insets(18));
                    HBox.setHgrow(contactCard, Priority.ALWAYS);
                    Label ct = new Label("🕒 Çalışma Saatleri & İletişim");
                    ct.getStyleClass().add("card-title");
                    contactCard.getChildren().addAll(ct,
                            new Label("Hafta İçi: " + home.weekdayHours()),
                            new Label("Hafta Sonu: " + home.weekendHours()),
                            new Label("📍 " + home.address()),
                            new Label("📞 " + home.phone()),
                            new Label("✉ " + home.email()),
                            new Label("Not: İletişim bilgileri demo amaçlıdır ve yönetici panelinden düzenlenebilir."));
                    ((Label) contactCard.getChildren().get(6)).getStyleClass().add("subtitle-text");
                    infoStrip.getChildren().add(contactCard);
                    page.getChildren().add(infoStrip);

                    // Salon, Bahçe ve Teras Tanıtım Galerisi
                    Label galTitle = new Label("Restoran Bölümlerimiz ve Fotoğraf Galerisi");
                    galTitle.getStyleClass().add("section-title");
                    HBox gallery = new HBox(14);
                    String[][] galItems = {
                            {"Salon (12 Masa)", "/images/brand/section_salon.png", "Altın detaylı şık iç mekân atmosferi"},
                            {"Bahçe (10 Masa)", "/images/brand/section_bahce.png", "Botanik bitkiler ve şemsiyeli açık hava keyfi"},
                            {"Teras (8 Masa)", "/images/brand/section_teras.png", "Panoramik gün batımı manzaralı modern teras"}
                    };
                    for (String[] g : galItems) {
                        VBox gc = new VBox(8);
                        gc.getStyleClass().add("lume-card");
                        gc.setPadding(new Insets(10));
                        HBox.setHgrow(gc, Priority.ALWAYS);
                        ImageView iv = new ImageView(ImageCache.loadResource(g[1], 360, 200));
                        iv.setFitWidth(310);
                        iv.setFitHeight(175);
                        iv.setPreserveRatio(false);
                        Label gt = new Label(g[0]);
                        gt.getStyleClass().add("card-title");
                        Label gd = new Label(g[2]);
                        gd.setWrapText(true);
                        gd.getStyleClass().add("subtitle-text");
                        gc.getChildren().addAll(iv, gt, gd);
                        gallery.getChildren().add(gc);
                    }
                    page.getChildren().addAll(galTitle, gallery);

                    // Şefin Önerileri
                    page.getChildren().add(buildHorizontalProductSection("👨‍🍳 Şefin Önerileri", home.chefRecommendations()));
                    // Popüler Yemekler
                    page.getChildren().add(buildHorizontalProductSection("🔥 Popüler Yemekler", home.popularProducts()));

                    // Günün Kampanyaları
                    if (!home.activeCampaigns().isEmpty()) {
                        Label cTitle = new Label("🎁 Günün Kampanyaları");
                        cTitle.getStyleClass().add("section-title");
                        FlowPane cPane = new FlowPane(12, 12);
                        for (CampaignDto c : home.activeCampaigns().stream().limit(4).toList()) {
                            VBox cc = new VBox(6);
                            cc.getStyleClass().add("lume-card");
                            cc.setPadding(new Insets(14));
                            cc.setPrefWidth(270);
                            Label cn = new Label(c.name());
                            cn.getStyleClass().add("card-title");
                            Label cd = new Label(c.description());
                            cd.setWrapText(true);
                            cd.getStyleClass().add("subtitle-text");
                            Label code = new Label("Kod: " + (c.code() != null ? c.code() : "Otomatik"));
                            code.getStyleClass().add("badge-gold");
                            cc.getChildren().addAll(cn, cd, code);
                            cPane.getChildren().add(cc);
                        }
                        page.getChildren().addAll(cTitle, cPane);
                    }

                    // Son Müşteri Yorumları
                    if (!home.recentReviews().isEmpty()) {
                        Label rTitle = new Label("★ Misafir Yorumları");
                        rTitle.getStyleClass().add("section-title");
                        FlowPane rPane = new FlowPane(12, 12);
                        for (RestaurantReviewDto rr : home.recentReviews()) {
                            VBox rc = new VBox(6);
                            rc.getStyleClass().add("lume-card");
                            rc.setPadding(new Insets(14));
                            rc.setPrefWidth(320);
                            Label rh = new Label("★ " + String.format("%.1f", rr.overallRating()) + " • " + rr.customerDisplayName() + " (" + rr.sectionName() + ")");
                            rh.getStyleClass().add("gold-text");
                            Label rcm = new Label(rr.comment() != null ? rr.comment() : "");
                            rcm.setWrapText(true);
                            rc.getChildren().addAll(rh, rcm);
                            rPane.getChildren().add(rc);
                        }
                        page.getChildren().addAll(rTitle, rPane);
                    }

                    ScrollPane sc = new ScrollPane(page);
                    sc.setFitToWidth(true);
                    setContent(sc);
                },
                err -> toastError("Ana Sayfa Yüklenemedi", err)
        );
    }

    private VBox buildHorizontalProductSection(String title, List<ProductDto> list) {
        VBox sec = new VBox(10);
        Label lbl = new Label(title);
        lbl.getStyleClass().add("section-title");
        FlowPane fp = new FlowPane(14, 14);
        for (ProductDto p : list) {
            fp.getChildren().add(buildProductCard(p, null));
        }
        sec.getChildren().addAll(lbl, fp);
        return sec;
    }

    // ==================== 2. DİJİTAL MENÜ & 17 FİLTRE & 6 KOMBİNASYON ====================
    private void showDigitalMenu() {
        VBox root = new VBox(14);
        root.setPadding(new Insets(16));

        // Arama & Filtre Çubuğu
        TextField searchField = new TextField();
        searchField.setPromptText("🔍 Yemek, içindekiler veya lezzet ara...");
        searchField.setPrefWidth(260);

        ComboBox<String> sortBox = new ComboBox<>();
        sortBox.getItems().setAll("Varsayılan", "En Çok Satanlar", "En Yüksek Puanlılar",
                "Fiyat (Artan)", "Fiyat (Azalan)", "Hazırlanma Süresi");
        sortBox.setValue("Varsayılan");

        ComboBox<String> allergenBox = new ComboBox<>();
        allergenBox.getItems().setAll("Alerjen Filtresi Yok", "GLUTEN Hariç", "DAIRY Hariç",
                "EGG Hariç", "NUTS Hariç", "FISH Hariç", "SOY Hariç", "SESAME Hariç");
        allergenBox.setValue("Alerjen Filtresi Yok");

        TextField minPrice = new TextField(); minPrice.setPromptText("Min TL"); minPrice.setPrefWidth(72);
        TextField maxPrice = new TextField(); maxPrice.setPromptText("Max TL"); maxPrice.setPrefWidth(72);

        CheckBox cbChef = new CheckBox("Şefin Önerisi");
        CheckBox cbNew = new CheckBox("Yeni");
        CheckBox cbCamp = new CheckBox("Kampanyalı");
        CheckBox cbDaily = new CheckBox("Günün Menüsü");
        CheckBox cbVeg = new CheckBox("Vejetaryen");
        CheckBox cbVegan = new CheckBox("Vegan");
        CheckBox cbGf = new CheckBox("Glutensiz");
        CheckBox cbFav = new CheckBox("Favoriler");

        Button applyBtn = new Button("Filtrele");
        applyBtn.getStyleClass().add("btn-gold");

        HBox row1 = new HBox(10, searchField, sortBox, allergenBox, minPrice, maxPrice, applyBtn);
        row1.setAlignment(Pos.CENTER_LEFT);
        FlowPane row2 = new FlowPane(12, 6, cbChef, cbNew, cbCamp, cbDaily, cbVeg, cbVegan, cbGf, cbFav);

        // Görselli Kategori Sekmeleri
        HBox catBar = new HBox(8);
        catBar.setPadding(new Insets(4));
        ScrollPane catScroll = new ScrollPane(catBar);
        catScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        catScroll.setFitToHeight(true);
        catScroll.setMinHeight(54);

        FlowPane productsGrid = new FlowPane(14, 14);
        productsGrid.setPadding(new Insets(6));
        FlowPane combosGrid = new FlowPane(14, 14);
        combosGrid.setPadding(new Insets(6));

        final Long[] selectedCategoryId = {null};

        Runnable loadMenu = () -> {
            StringBuilder q = new StringBuilder("/api/v1/menu/products?");
            if (!searchField.getText().isBlank()) q.append("q=").append(ApiClient.encode(searchField.getText().trim())).append("&");
            if (selectedCategoryId[0] != null) q.append("categoryId=").append(selectedCategoryId[0]).append("&");
            if (!minPrice.getText().isBlank()) q.append("minPrice=").append(minPrice.getText().trim()).append("&");
            if (!maxPrice.getText().isBlank()) q.append("maxPrice=").append(maxPrice.getText().trim()).append("&");
            if (cbChef.isSelected()) q.append("chefOnly=true&");
            if (cbNew.isSelected()) q.append("newOnly=true&");
            if (cbCamp.isSelected()) q.append("campaignOnly=true&");
            if (cbDaily.isSelected()) q.append("dailySpecialOnly=true&");
            if (cbVeg.isSelected()) q.append("vegetarianOnly=true&");
            if (cbVegan.isSelected()) q.append("veganOnly=true&");
            if (cbGf.isSelected()) q.append("glutenFreeOnly=true&");
            if (cbFav.isSelected()) q.append("favoritesOnly=true&");
            if (allergenBox.getValue() != null && allergenBox.getValue().contains("Hariç")) {
                q.append("excludeAllergen=").append(allergenBox.getValue().split(" ")[0]).append("&");
            }
            String sortCode = switch (sortBox.getValue()) {
                case "En Çok Satanlar" -> "BEST_SELLER";
                case "En Yüksek Puanlılar" -> "TOP_RATED";
                case "Fiyat (Artan)" -> "PRICE_ASC";
                case "Fiyat (Azalan)" -> "PRICE_DESC";
                case "Hazırlanma Süresi" -> "PREP_TIME";
                default -> "";
            };
            if (!sortCode.isEmpty()) q.append("sortBy=").append(sortCode);

            UiHelper.runAsync(
                    () -> session.getApiClient().get(q.toString(),
                            new TypeReference<ApiResponse<List<ProductDto>>>() {}),
                    prods -> {
                        productsGrid.getChildren().clear();
                        if (prods.isEmpty()) {
                            productsGrid.getChildren().add(new Label("Seçilen filtrelere uygun ürün bulunamadı."));
                        }
                        for (ProductDto p : prods) {
                            productsGrid.getChildren().add(buildProductCard(p, null));
                        }
                    },
                    err -> toastError("Menü Yüklenemedi", err)
            );
        };

        applyBtn.setOnAction(e -> loadMenu.run());
        searchField.setOnAction(e -> loadMenu.run());
        sortBox.setOnAction(e -> loadMenu.run());
        allergenBox.setOnAction(e -> loadMenu.run());
        for (CheckBox cb : List.of(cbChef, cbNew, cbCamp, cbDaily, cbVeg, cbVegan, cbGf, cbFav)) {
            cb.setOnAction(e -> loadMenu.run());
        }

        // Kategorileri ve 6 Özel Menü Kombinasyonunu yükle
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/menu/categories",
                        new TypeReference<ApiResponse<List<CategoryDto>>>() {}),
                cats -> {
                    this.cachedCategories = cats;
                    catBar.getChildren().clear();
                    Button allBtn = new Button("✦ Tümü (53)");
                    allBtn.getStyleClass().add("btn-gold");
                    allBtn.setOnAction(e -> { selectedCategoryId[0] = null; loadMenu.run(); });
                    catBar.getChildren().add(allBtn);
                    for (CategoryDto c : cats) {
                        Button b = new Button(c.name() + " (" + c.productCount() + ")");
                        b.getStyleClass().add("btn-outline");
                        b.setOnAction(e -> { selectedCategoryId[0] = c.id(); loadMenu.run(); });
                        catBar.getChildren().add(b);
                    }
                },
                err -> {}
        );

        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/menu/combos",
                        new TypeReference<ApiResponse<List<ComboMenuDto>>>() {}),
                combos -> {
                    combosGrid.getChildren().clear();
                    for (ComboMenuDto cm : combos) {
                        combosGrid.getChildren().add(buildComboCard(cm));
                    }
                },
                err -> {}
        );

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        ScrollPane pScroll = new ScrollPane(productsGrid); pScroll.setFitToWidth(true);
        ScrollPane cScroll = new ScrollPane(combosGrid); cScroll.setFitToWidth(true);
        tabs.getTabs().addAll(new Tab("🍽 Tüm Yemekler (53 Ürün)", pScroll), new Tab("⭐ Özel Menü Kombinasyonları (6 Menü)", cScroll));
        VBox.setVgrow(tabs, Priority.ALWAYS);

        root.getChildren().addAll(row1, row2, catScroll, tabs);
        setContent(root);
        loadMenu.run();
    }

    private VBox buildProductCard(ProductDto p, Runnable onFavChanged) {
        VBox card = new VBox(8);
        card.getStyleClass().add("lume-card");
        card.setPadding(new Insets(10));
        card.setPrefWidth(272);

        StackPane imgWrap = new StackPane();
        ImageView iv = new ImageView(ImageCache.load(p.primaryImagePath(), session.getApiClient().getBaseUrl(), 260, 165));
        iv.setFitWidth(250);
        iv.setFitHeight(156);
        iv.setPreserveRatio(false);

        HBox badges = new HBox(4);
        badges.setPadding(new Insets(6));
        badges.setAlignment(Pos.TOP_LEFT);
        if (p.featuredChef()) { Label l = new Label("Şefin Önerisi"); l.getStyleClass().add("badge-gold"); badges.getChildren().add(l); }
        if (p.newItem()) { Label l = new Label("Yeni"); l.getStyleClass().add("badge-info"); badges.getChildren().add(l); }
        if (p.campaignBadge() != null && !p.campaignBadge().isBlank()) {
            Label l = new Label(p.campaignBadge()); l.getStyleClass().add("badge-emerald"); badges.getChildren().add(l);
        }
        if (!p.available()) { Label l = new Label("Tükendi"); l.getStyleClass().add("badge-danger"); badges.getChildren().add(l); }

        imgWrap.getChildren().addAll(iv, badges);
        imgWrap.setStyle("-fx-cursor: hand;");
        imgWrap.setOnMouseClicked(e -> ProductDetailDialog.show(stage, session, p, this::updateCartBadge));

        HBox titleRow = new HBox(6);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        Label name = new Label(p.name());
        name.getStyleClass().add("card-title");
        name.setWrapText(true);
        Region sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);
        Button favBtn = new Button(p.favorite() ? "❤" : "♡");
        favBtn.setStyle("-fx-background-color: transparent; -fx-font-size: 16px; -fx-cursor: hand; -fx-text-fill: "
                + (p.favorite() ? "#C62828" : "#8E8A80") + ";");
        favBtn.setOnAction(e -> UiHelper.runAsync(
                () -> session.getApiClient().post("/api/v1/menu/favorites/" + p.id(), null,
                        new TypeReference<ApiResponse<Map<String, Boolean>>>() {}),
                res -> {
                    boolean nowFav = Boolean.TRUE.equals(res.get("favorite"));
                    favBtn.setText(nowFav ? "❤" : "♡");
                    favBtn.setStyle("-fx-background-color: transparent; -fx-font-size: 16px; -fx-cursor: hand; -fx-text-fill: "
                            + (nowFav ? "#C62828" : "#8E8A80") + ";");
                    toastSuccess(nowFav ? "Favorilere Eklendi" : "Favorilerden Çıkarıldı", p.name());
                    if (onFavChanged != null) onFavChanged.run();
                },
                err -> toastError("Hata", err)
        ));
        titleRow.getChildren().addAll(name, sp, favBtn);

        Label meta = new Label((p.reviewCount() > 0 ? "★ " + String.format("%.1f", p.averageRating()) + " (" + p.reviewCount() + ")" : "☆ Yeni")
                + "  •  ⏱ " + p.prepTimeMinutes() + " dk");
        meta.getStyleClass().add("subtitle-text");

        Label desc = new Label(p.description());
        desc.setWrapText(true);
        desc.setMaxHeight(36);
        desc.getStyleClass().add("subtitle-text");

        HBox bottom = new HBox(8);
        bottom.setAlignment(Pos.CENTER_LEFT);
        Label price = new Label(TurkishFormatters.formatCurrencyCompact(p.price()));
        price.getStyleClass().add("price-text");
        Region sp2 = new Region(); HBox.setHgrow(sp2, Priority.ALWAYS);

        Button detailBtn = new Button("Detay");
        detailBtn.getStyleClass().add("btn-outline");
        detailBtn.setOnAction(e -> ProductDetailDialog.show(stage, session, p, this::updateCartBadge));

        Button addBtn = new Button("+ Sepet");
        addBtn.getStyleClass().add("btn-gold");
        addBtn.setDisable(!p.available());
        addBtn.setOnAction(e -> {
            session.getCart().add(new SessionContext.CartLine(p, null, 1, null, List.of(), ""));
            updateCartBadge();
            toastSuccess("Sepete Eklendi", p.name());
        });
        bottom.getChildren().addAll(price, sp2, detailBtn, addBtn);

        card.getChildren().addAll(imgWrap, titleRow, meta, desc, bottom);
        return card;
    }

    private VBox buildComboCard(ComboMenuDto cm) {
        VBox card = new VBox(8);
        card.getStyleClass().add("lume-card");
        card.setPadding(new Insets(12));
        card.setPrefWidth(320);

        ImageView iv = new ImageView(ImageCache.load(cm.imagePath(), session.getApiClient().getBaseUrl(), 300, 175));
        iv.setFitWidth(296);
        iv.setFitHeight(168);
        iv.setPreserveRatio(false);

        Label name = new Label(cm.name());
        name.getStyleClass().add("card-title");
        Label desc = new Label(cm.description());
        desc.setWrapText(true);
        desc.getStyleClass().add("subtitle-text");

        StringBuilder comps = new StringBuilder("İçerik: ");
        for (ComboMenuItemDto i : cm.items()) {
            comps.append(i.quantity()).append("x ").append(i.productName()).append("  ");
        }
        Label compLbl = new Label(comps.toString());
        compLbl.setWrapText(true);
        compLbl.setStyle("-fx-font-size: 11.5px; -fx-font-weight: bold;");

        HBox foot = new HBox(10);
        foot.setAlignment(Pos.CENTER_LEFT);
        Label pr = new Label(TurkishFormatters.formatCurrencyCompact(cm.price()));
        pr.getStyleClass().add("price-text");
        Label orig = new Label(TurkishFormatters.formatCurrencyCompact(cm.originalPrice()));
        orig.setStyle("-fx-strikethrough: true; -fx-text-fill: #8E8A80;");
        Region sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);
        Button add = new Button("+ Sepete Ekle");
        add.getStyleClass().add("btn-gold");
        add.setDisable(!cm.available());
        add.setOnAction(e -> {
            session.getCart().add(new SessionContext.CartLine(null, cm, 1, null, List.of(), ""));
            updateCartBadge();
            toastSuccess("Özel Menü Eklendi", cm.name());
        });
        foot.getChildren().addAll(pr, orig, sp, add);

        card.getChildren().addAll(iv, name, desc, compLbl, foot);
        return card;
    }

    private void updateCartBadge() {
        // Sepet güncellendiğinde anlık bildirim
    }

    // ==================== 3. FAVORİLER ====================
    private void showFavorites() {
        showLoading();
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/menu/products?favoritesOnly=true",
                        new TypeReference<ApiResponse<List<ProductDto>>>() {}),
                prods -> {
                    VBox root = new VBox(14);
                    root.setPadding(new Insets(18));
                    Label t = new Label("❤ Favori Yemeklerim");
                    t.getStyleClass().add("section-title");
                    FlowPane fp = new FlowPane(14, 14);
                    if (prods.isEmpty()) fp.getChildren().add(new Label("Henüz favori eklemediniz."));
                    for (ProductDto p : prods) fp.getChildren().add(buildProductCard(p, this::showFavorites));
                    root.getChildren().addAll(t, fp);
                    ScrollPane sc = new ScrollPane(root); sc.setFitToWidth(true);
                    setContent(sc);
                },
                err -> toastError("Favoriler Yüklenemedi", err)
        );
    }

    // ==================== 4. GÖRSEL MASA PLANI + GARSON ÇAĞIR / HESAP İSTE ====================
    private void showTableSelectionAndService() {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(16));

        HBox top = new HBox(10);
        top.setAlignment(Pos.CENTER_LEFT);
        top.setPadding(new Insets(0, 0, 12, 0));

        Button sBtn = new Button("🏛 Salon (12)"); sBtn.getStyleClass().add("btn-outline");
        Button bBtn = new Button("🌿 Bahçe (10)"); bBtn.getStyleClass().add("btn-outline");
        Button tBtn = new Button("🌅 Teras (8)"); tBtn.getStyleClass().add("btn-outline");
        Label selLbl = new Label(session.getSelectedTable() != null
                ? "Seçili Masa: " + session.getSelectedTable().tableCode() + " (" + session.getSelectedTable().sectionName() + ")"
                : "Henüz masa seçilmedi");
        selLbl.getStyleClass().add("badge-gold");

        Button callWaiterBtn = new Button("🔔 Garson Çağır");
        callWaiterBtn.getStyleClass().add("btn-emerald");
        Button reqBillBtn = new Button("💳 Hesap İste");
        reqBillBtn.getStyleClass().add("btn-gold");

        InteractiveFloorPlanPane plan = new InteractiveFloorPlanPane();
        Runnable redraw = () -> {
            List<TableDto> secList = cachedTables.stream()
                    .filter(t -> tableSectionCode.equalsIgnoreCase(t.sectionCode())).toList();
            plan.render(tableSectionCode, secList, session.getSelectedTable() != null ? session.getSelectedTable().id() : null);
        };

        sBtn.setOnAction(e -> { tableSectionCode = "SALON"; redraw.run(); });
        bBtn.setOnAction(e -> { tableSectionCode = "BAHCE"; redraw.run(); });
        tBtn.setOnAction(e -> { tableSectionCode = "TERAS"; redraw.run(); });

        plan.setOnTableSelected(t -> {
            session.setSelectedTable(t);
            selLbl.setText("Seçili Masa: " + t.tableCode() + " (" + t.sectionName() + " • " + t.capacity() + " kişilik)");
            redraw.run();
            toastSuccess("Masa Seçildi", t.sectionName() + " / Masa " + t.tableCode() + " siparişiniz için seçildi.");
        });

        callWaiterBtn.setOnAction(e -> sendWaiterCall(WaiterCallType.WAITER));
        reqBillBtn.setOnAction(e -> sendWaiterCall(WaiterCallType.BILL));

        Region sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);
        top.getChildren().addAll(sBtn, bBtn, tBtn, sp, selLbl, callWaiterBtn, reqBillBtn);
        root.setTop(top);

        ScrollPane spPlan = new ScrollPane(plan);
        spPlan.setPannable(true);
        root.setCenter(spPlan);
        setContent(root);

        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/tables",
                        new TypeReference<ApiResponse<List<TableDto>>>() {}),
                tables -> { cachedTables = tables; redraw.run(); },
                err -> toastError("Masa Planı Yüklenemedi", err)
        );
    }

    private void sendWaiterCall(WaiterCallType type) {
        if (session.getSelectedTable() == null) {
            toastErrorMsg("Masa Seçin", "Önce haritadan oturduğunuz masayı seçin.");
            return;
        }
        UiHelper.runAsync(
                () -> session.getApiClient().post("/api/v1/waiter-calls",
                        new WaiterCallRequest(session.getSelectedTable().id(), type,
                                type == WaiterCallType.BILL ? "Müşteri hesap istedi" : "Müşteri masaya garson çağırdı"),
                        new TypeReference<ApiResponse<WaiterCallDto>>() {}),
                res -> toastSuccess(type == WaiterCallType.BILL ? "Hesap İstendi" : "Garson Çağrıldı",
                        res.sectionName() + " / Masa " + res.tableCode() + " garson ekibine iletildi."),
                err -> toastError("Çağrı Gönderilemedi", err)
        );
    }

    // ==================== 5. SEPET & SİPARİŞ ONAY ====================
    private void showCart() {
        VBox root = new VBox(14);
        root.setPadding(new Insets(18));

        Label title = new Label("🛒 Sepetim ve Sipariş Onayı");
        title.getStyleClass().add("section-title");
        root.getChildren().add(title);

        if (session.getCart().isEmpty()) {
            Label empty = new Label("Sepetiniz şu anda boş. Dijital menüden lezzetlerimizi keşfedin!");
            Button goMenu = new Button("🍽 Menüye Git");
            goMenu.getStyleClass().add("btn-gold");
            goMenu.setOnAction(e -> selectNav("menu"));
            root.getChildren().addAll(empty, goMenu);
            setContent(root);
            return;
        }

        VBox linesBox = new VBox(10);
        for (int i = 0; i < session.getCart().size(); i++) {
            SessionContext.CartLine line = session.getCart().get(i);
            HBox row = new HBox(12);
            row.getStyleClass().add("lume-card");
            row.setPadding(new Insets(12));
            row.setAlignment(Pos.CENTER_LEFT);

            ImageView iv = new ImageView(ImageCache.load(line.getImagePath(), session.getApiClient().getBaseUrl(), 84, 62));
            iv.setFitWidth(78); iv.setFitHeight(56);

            StringBuilder det = new StringBuilder();
            if (line.getSelectedOption() != null) det.append("Yan Ürün: ").append(line.getSelectedOption().name()).append("  ");
            if (!line.getSelectedExtras().isEmpty()) {
                det.append("Ekstralar: ").append(String.join(", ", line.getSelectedExtras().stream().map(ProductExtraDto::name).toList())).append("  ");
            }
            if (line.getNote() != null && !line.getNote().isBlank()) det.append("Not: ").append(line.getNote());

            VBox info = new VBox(3, new Label(line.getDisplayName()), new Label(det.toString()));
            ((Label) info.getChildren().get(0)).getStyleClass().add("card-title");
            ((Label) info.getChildren().get(1)).getStyleClass().add("subtitle-text");
            HBox.setHgrow(info, Priority.ALWAYS);

            Button minus = new Button("-"); minus.getStyleClass().add("btn-outline");
            Label qLbl = new Label(String.valueOf(line.getQuantity()));
            qLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");
            Button plus = new Button("+"); plus.getStyleClass().add("btn-outline");
            Button del = new Button("🗑"); del.getStyleClass().add("btn-danger");

            minus.setOnAction(e -> { if (line.getQuantity() > 1) { line.setQuantity(line.getQuantity() - 1); showCart(); } });
            plus.setOnAction(e -> { line.setQuantity(line.getQuantity() + 1); showCart(); });
            del.setOnAction(e -> { session.getCart().remove(line); showCart(); });

            Label lineTot = new Label(TurkishFormatters.formatCurrency(line.getLineTotal()));
            lineTot.getStyleClass().add("price-text");

            row.getChildren().addAll(iv, info, minus, qLbl, plus, lineTot, del);
            linesBox.getChildren().add(row);
        }

        // Masa seçici, kampanya kodu, sadakat puanı, genel not
        VBox checkoutCard = new VBox(12);
        checkoutCard.getStyleClass().add("lume-card");
        checkoutCard.setPadding(new Insets(18));

        ComboBox<TableDto> tableCombo = new ComboBox<>();
        tableCombo.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(TableDto t, boolean empty) {
                super.updateItem(t, empty);
                setText(empty || t == null ? "" : t.sectionName() + " • Masa " + t.tableCode() + " (" + t.capacity() + " kişilik – " + t.status().getTurkishLabel() + ")");
            }
        });
        tableCombo.setButtonCell(tableCombo.getCellFactory().call(null));
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/tables", new TypeReference<ApiResponse<List<TableDto>>>() {}),
                tables -> {
                    cachedTables = tables;
                    tableCombo.getItems().setAll(tables);
                    if (session.getSelectedTable() != null) {
                        tables.stream().filter(t -> t.id().equals(session.getSelectedTable().id())).findFirst()
                                .ifPresent(tableCombo::setValue);
                    } else if (!tables.isEmpty()) {
                        tableCombo.setValue(tables.get(0));
                    }
                },
                err -> {}
        );

        TextField campField = new TextField(); campField.setPromptText("Kampanya kodu (ör. LUME15, AKSAM100)");
        TextField ptsField = new TextField("0"); ptsField.setPromptText("Kullanılacak sadakat puanı");
        TextField notesField = new TextField(); notesField.setPromptText("Genel sipariş notunuz...");

        Label subLbl = new Label("Ara Toplam: " + TurkishFormatters.formatCurrency(session.getCartSubtotal()));
        subLbl.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #34483D;");

        Button confirmBtn = new Button("✓ Siparişi Onayla ve Mutfağa Gönder");
        confirmBtn.getStyleClass().addAll("btn-gold", "btn-large-touch");
        confirmBtn.setOnAction(e -> {
            TableDto chosenTable = tableCombo.getValue();
            if (chosenTable == null) { toastErrorMsg("Masa Gerekli", "Lütfen bir masa seçin."); return; }
            session.setSelectedTable(chosenTable);
            int pts = 0;
            try { pts = Math.max(0, Integer.parseInt(ptsField.getText().trim())); } catch (Exception ignored) {}

            List<CreateOrderItemRequest> itemReqs = session.getCart().stream().map(cl -> new CreateOrderItemRequest(
                    cl.getProduct() != null ? cl.getProduct().id() : null,
                    cl.getCombo() != null ? cl.getCombo().id() : null,
                    cl.getQuantity(),
                    cl.getSelectedOption() != null ? cl.getSelectedOption().id() : null,
                    cl.getSelectedExtras().stream().map(ProductExtraDto::id).toList(),
                    cl.getNote()
            )).toList();

            CreateOrderRequest req = new CreateOrderRequest(chosenTable.id(),
                    campField.getText().isBlank() ? null : campField.getText().trim(),
                    pts, notesField.getText(), itemReqs);
            confirmBtn.setDisable(true);
            UiHelper.runAsync(
                    () -> session.getApiClient().post("/api/v1/orders", req,
                            new TypeReference<ApiResponse<OrderDto>>() {}),
                    created -> {
                        confirmBtn.setDisable(false);
                        session.getCart().clear();
                        toastSuccess("Sipariş Alındı!", created.orderNumber() + " mutfak ve garson panellerine anlık iletildi.");
                        selectNav("tracking");
                    },
                    err -> {
                        confirmBtn.setDisable(false);
                        toastError("Sipariş Oluşturulamadı", err);
                    }
            );
        });

        checkoutCard.getChildren().addAll(
                new Label("Masa Seçimi:"), tableCombo,
                new HBox(10, new VBox(4, new Label("Kampanya Kodu:"), campField),
                        new VBox(4, new Label("Sadakat Puanı (1 Puan = 1 TL):"), ptsField)),
                new Label("Sipariş Notu:"), notesField,
                subLbl, confirmBtn
        );

        root.getChildren().addAll(linesBox, checkoutCard);
        ScrollPane sc = new ScrollPane(root); sc.setFitToWidth(true);
        setContent(sc);
    }

    // ==================== 6. CANLI SİPARİŞ TAKİBİ ====================
    private void showLiveTracking() {
        showLoading();
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/orders/my",
                        new TypeReference<ApiResponse<List<OrderDto>>>() {}),
                orders -> {
                    VBox root = new VBox(14);
                    root.setPadding(new Insets(18));

                    HBox hdr = new HBox(12);
                    hdr.setAlignment(Pos.CENTER_LEFT);
                    Label t = new Label("⏱ Canlı Sipariş Takibi");
                    t.getStyleClass().add("section-title");
                    Region sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);
                    Button ref = new Button("↻ Yenile"); ref.getStyleClass().add("btn-gold");
                    ref.setOnAction(e -> showLiveTracking());
                    Button billBtn = new Button("💳 Hesap İste"); billBtn.getStyleClass().add("btn-emerald");
                    billBtn.setOnAction(e -> sendWaiterCall(WaiterCallType.BILL));
                    hdr.getChildren().addAll(t, sp, billBtn, ref);
                    root.getChildren().add(hdr);

                    List<OrderDto> active = orders.stream()
                            .filter(o -> o.status() != OrderStatus.CANCELLED)
                            .limit(5).toList();
                    if (active.isEmpty()) {
                        root.getChildren().add(new Label("Henüz aktif bir siparişiniz bulunmuyor."));
                    }
                    for (OrderDto o : active) {
                        root.getChildren().add(new OrderTimelineComponent(o));
                    }

                    ScrollPane sc = new ScrollPane(root); sc.setFitToWidth(true);
                    setContent(sc);
                },
                err -> toastError("Sipariş Takibi Yüklenemedi", err)
        );
    }

    // ==================== 7. GEÇMİŞ SİPARİŞLER, TEKRAR SİPARİŞ & YEMEK PUANLAMA ====================
    private void showOrderHistory() {
        showLoading();
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/orders/my",
                        new TypeReference<ApiResponse<List<OrderDto>>>() {}),
                orders -> {
                    VBox root = new VBox(14);
                    root.setPadding(new Insets(18));
                    Label t = new Label("📜 Geçmiş Siparişlerim, Tekrar Sipariş & Yemek Puanlama");
                    t.getStyleClass().add("section-title");
                    root.getChildren().add(t);

                    for (OrderDto o : orders) {
                        VBox card = new VBox(8);
                        card.getStyleClass().add("lume-card");
                        card.setPadding(new Insets(14));

                        HBox top = new HBox(10);
                        top.setAlignment(Pos.CENTER_LEFT);
                        Label h = new Label(o.orderNumber() + " • " + TurkishFormatters.formatDateTime(o.orderedAt())
                                + " • Masa " + o.tableCode() + " • " + TurkishFormatters.formatCurrency(o.totalAmount()));
                        h.getStyleClass().add("card-title");
                        Region sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);
                        Label st = new Label(o.statusLabel());
                        st.getStyleClass().add("badge-emerald");
                        top.getChildren().addAll(h, sp, st);
                        card.getChildren().add(top);

                        for (OrderItemDto oi : o.items()) {
                            HBox ir = new HBox(10);
                            ir.setAlignment(Pos.CENTER_LEFT);
                            ir.getChildren().add(new Label(oi.quantity() + "x " + oi.itemName() + " (" + TurkishFormatters.formatCurrency(oi.lineTotal()) + ")"));
                            Region r2 = new Region(); HBox.setHgrow(r2, Priority.ALWAYS);
                            ir.getChildren().add(r2);

                            if (o.status() == OrderStatus.DELIVERED && oi.productId() != null) {
                                if (oi.alreadyReviewed()) {
                                    Label done = new Label("★ Puanlandı");
                                    done.getStyleClass().add("badge-gold");
                                    ir.getChildren().add(done);
                                } else {
                                    Button rateBtn = new Button("★ Yemeği Puanla");
                                    rateBtn.getStyleClass().add("btn-gold");
                                    rateBtn.setOnAction(e -> openProductRateDialog(oi));
                                    ir.getChildren().add(rateBtn);
                                }
                            }
                            card.getChildren().add(ir);
                        }

                        // Tekrar Sipariş Ver butonu
                        Button reorderBtn = new Button("↻ Aynı Siparişi Tekrarla");
                        reorderBtn.getStyleClass().add("btn-outline");
                        reorderBtn.setOnAction(e -> {
                            CreateOrderRequest reReq = new CreateOrderRequest(o.tableId(), null, 0, "Tekrar sipariş",
                                    o.items().stream().map(oi -> new CreateOrderItemRequest(
                                            oi.productId(), oi.comboMenuId(), oi.quantity(), null, List.of(), oi.itemNote())).toList());
                            UiHelper.runAsync(
                                    () -> session.getApiClient().post("/api/v1/orders", reReq,
                                            new TypeReference<ApiResponse<OrderDto>>() {}),
                                    created -> { toastSuccess("Tekrar Sipariş Verildi", created.orderNumber()); selectNav("tracking"); },
                                    err -> toastError("Hata", err)
                            );
                        });
                        card.getChildren().add(reorderBtn);
                        root.getChildren().add(card);
                    }
                    ScrollPane sc = new ScrollPane(root); sc.setFitToWidth(true);
                    setContent(sc);
                },
                err -> toastError("Geçmiş Siparişler Yüklenemedi", err)
        );
    }

    private void openProductRateDialog(OrderItemDto item) {
        Stage dlg = new Stage();
        dlg.initOwner(stage);
        dlg.initModality(Modality.APPLICATION_MODAL);
        dlg.setTitle("Yemek Değerlendirme – " + item.itemName());
        UiHelper.applyAppIcon(dlg);

        StarRatingControl stars = new StarRatingControl(5);
        TextArea commentArea = new TextArea();
        commentArea.setPromptText("Lezzet, sunum ve porsiyon hakkında yorumunuz...");
        commentArea.setPrefRowCount(4);

        final List<String> uploadedPhotos = new ArrayList<>();
        Label photoLbl = new Label("Fotoğraf eklenmedi (isteğe bağlı)");
        Button uploadBtn = new Button("📷 Fotoğraf Yükle");
        uploadBtn.getStyleClass().add("btn-outline");
        uploadBtn.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Görseller", "*.png", "*.jpg", "*.jpeg", "*.webp"));
            File f = fc.showOpenDialog(dlg);
            if (f != null) {
                UiHelper.runAsync(
                        () -> session.getApiClient().uploadFile("/api/v1/menu/upload-image", f, "reviews"),
                        path -> { uploadedPhotos.add(path); photoLbl.setText("✓ Yüklendi: " + f.getName()); },
                        err -> toastError("Fotoğraf Yüklenemedi", err)
                );
            }
        });

        Button submit = new Button("✓ Değerlendirmeyi Gönder");
        submit.getStyleClass().addAll("btn-gold", "btn-large-touch");
        submit.setOnAction(e -> UiHelper.runAsync(
                () -> session.getApiClient().post("/api/v1/reviews/products",
                        new ProductReviewCreateRequest(item.id(), stars.getRating(), commentArea.getText(), uploadedPhotos),
                        new TypeReference<ApiResponse<ProductReviewDto>>() {}),
                res -> {
                    toastSuccess("Teşekkürler!", item.itemName() + " puanınız kaydedildi ve menü ortalaması güncellendi.");
                    dlg.close();
                    showOrderHistory();
                },
                err -> toastError("Puanlama Hatası", err)
        ));

        VBox box = new VBox(12, new Label("Değerlendirilen Yemek: " + item.itemName()),
                stars, new Label("Yorumunuz:"), commentArea, new HBox(10, uploadBtn, photoLbl), submit);
        box.setPadding(new Insets(20));
        Scene sc = new Scene(box, 480, 390);
        ThemeManager.applyTheme(sc, session.isDarkTheme());
        dlg.setScene(sc);
        dlg.show();
    }

    // ==================== 8. REZERVASYONLARIM ====================
    private void showReservations() {
        VBox root = new VBox(16);
        root.setPadding(new Insets(18));

        Label title = new Label("📅 Masa Rezervasyonu");
        title.getStyleClass().add("section-title");

        VBox form = new VBox(10);
        form.getStyleClass().add("lume-card");
        form.setPadding(new Insets(16));

        DatePicker datePicker = new DatePicker(LocalDate.now().plusDays(1));
        ComboBox<String> timeBox = new ComboBox<>();
        timeBox.getItems().setAll("10:00", "12:00", "13:30", "15:00", "17:00", "18:30", "19:30", "20:30", "21:30");
        timeBox.setValue("19:30");

        Spinner<Integer> guestSpin = new Spinner<>(1, 8, 2);
        ComboBox<String> secBox = new ComboBox<>();
        secBox.getItems().setAll("Tümü", "Salon", "Bahçe", "Teras");
        secBox.setValue("Bahçe");

        ComboBox<String> occBox = new ComboBox<>();
        occBox.getItems().setAll("Akşam Yemeği", "Doğum Günü", "Yıl Dönümü", "İş Yemeği", "Kutlama");
        occBox.setValue("Akşam Yemeği");

        TextField reqField = new TextField();
        reqField.setPromptText("Özel istekler, doğum günü veya kutlama notları...");

        ComboBox<TableDto> availTablesBox = new ComboBox<>();
        availTablesBox.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(TableDto t, boolean empty) {
                super.updateItem(t, empty);
                setText(empty || t == null ? "" : t.sectionName() + " • Masa " + t.tableCode() + " (" + t.capacity() + " kişilik)");
            }
        });
        availTablesBox.setButtonCell(availTablesBox.getCellFactory().call(null));

        Button checkBtn = new Button("🔍 Uygun Masaları Göster");
        checkBtn.getStyleClass().add("btn-outline");
        Runnable checkAvail = () -> {
            LocalDate d = datePicker.getValue();
            if (d == null) return;
            String url = "/api/v1/reservations/available-tables?date=" + d + "&time=" + timeBox.getValue() + "&guestCount=" + guestSpin.getValue();
            UiHelper.runAsync(
                    () -> session.getApiClient().get(url, new TypeReference<ApiResponse<List<TableDto>>>() {}),
                    list -> {
                        String secFilter = secBox.getValue();
                        List<TableDto> filtered = "Tümü".equals(secFilter) ? list
                                : list.stream().filter(t -> t.sectionName().equalsIgnoreCase(secFilter)).toList();
                        availTablesBox.getItems().setAll(filtered);
                        if (!filtered.isEmpty()) availTablesBox.setValue(filtered.get(0));
                        toastInfo("Uygun Masalar", filtered.size() + " uygun masa bulundu.");
                    },
                    err -> toastError("Hata", err)
            );
        };
        checkBtn.setOnAction(e -> checkAvail.run());

        Button bookBtn = new Button("✓ Rezervasyon Oluştur");
        bookBtn.getStyleClass().addAll("btn-gold", "btn-large-touch");

        VBox myListBox = new VBox(8);
        Runnable loadMyRes = () -> UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/reservations/my",
                        new TypeReference<ApiResponse<List<ReservationDto>>>() {}),
                list -> {
                    myListBox.getChildren().clear();
                    Label lh = new Label("Rezervasyon Geçmişim");
                    lh.getStyleClass().add("card-title");
                    myListBox.getChildren().add(lh);
                    for (ReservationDto r : list) {
                        HBox row = new HBox(12);
                        row.getStyleClass().add("lume-card");
                        row.setPadding(new Insets(12));
                        row.setAlignment(Pos.CENTER_LEFT);
                        VBox inf = new VBox(3,
                                new Label(r.reservationCode() + " • " + TurkishFormatters.formatDate(r.reservationDate())
                                        + " " + TurkishFormatters.formatTime(r.startTime()) + " • " + r.sectionName() + " / " + r.tableCode()),
                                new Label(r.guestCount() + " kişi • " + (r.occasion() != null ? r.occasion() : "") + " • Durum: " + r.status().getLabel())
                        );
                        Region sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);
                        row.getChildren().addAll(inf, sp);
                        if (r.status() == ReservationStatus.PENDING || r.status() == ReservationStatus.CONFIRMED) {
                            Button cancel = new Button("İptal Et");
                            cancel.getStyleClass().add("btn-danger");
                            cancel.setOnAction(e -> UiHelper.runAsync(
                                    () -> session.getApiClient().put("/api/v1/reservations/" + r.id() + "/status?status=CANCELLED",
                                            null, new TypeReference<ApiResponse<ReservationDto>>() {}),
                                    res -> { toastSuccess("İptal Edildi", r.reservationCode()); showReservations(); },
                                    err -> toastError("Hata", err)
                            ));
                            row.getChildren().add(cancel);
                        }
                        myListBox.getChildren().add(row);
                    }
                },
                err -> {}
        );

        bookBtn.setOnAction(e -> {
            TableDto t = availTablesBox.getValue();
            if (t == null) { toastErrorMsg("Masa Seçin", "Önce uygun masaları sorgulayıp bir masa seçin."); return; }
            ReservationCreateRequest req = new ReservationCreateRequest(
                    t.sectionId(), t.id(), datePicker.getValue(), LocalTime.parse(timeBox.getValue()),
                    guestSpin.getValue(), occBox.getValue(), reqField.getText()
            );
            UiHelper.runAsync(
                    () -> session.getApiClient().post("/api/v1/reservations", req,
                            new TypeReference<ApiResponse<ReservationDto>>() {}),
                    res -> { toastSuccess("Rezervasyon Oluşturuldu", res.reservationCode() + " kaydedildi."); loadMyRes.run(); },
                    err -> toastError("Rezervasyon Hatası", err)
            );
        });

        form.getChildren().addAll(
                new HBox(10, new VBox(4, new Label("Tarih:"), datePicker),
                        new VBox(4, new Label("Saat:"), timeBox),
                        new VBox(4, new Label("Kişi:"), guestSpin),
                        new VBox(4, new Label("Bölüm:"), secBox)),
                new HBox(10, checkBtn, availTablesBox),
                new HBox(10, new VBox(4, new Label("Etkinlik:"), occBox),
                        new VBox(4, new Label("Özel İstek:"), reqField)),
                bookBtn
        );

        root.getChildren().addAll(title, form, myListBox);
        ScrollPane sc = new ScrollPane(root); sc.setFitToWidth(true);
        setContent(sc);
        checkAvail.run();
        loadMyRes.run();
    }

    // ==================== 9. LUMÉ PRIVILEGE SADAKAT & ÖDÜLLER ====================
    private void showLoyaltyAndRewards() {
        showLoading();
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/loyalty/my",
                        new TypeReference<ApiResponse<LoyaltyAccountDto>>() {}),
                acc -> {
                    VBox root = new VBox(18);
                    root.setPadding(new Insets(18));

                    Label title = new Label("✦ Lumé Privilege – Sadakat & Ödül Sistemi");
                    title.getStyleClass().add("section-title");

                    LoyaltyCardComponent card = new LoyaltyCardComponent(acc);

                    Label rewTitle = new Label("🎁 Kullanılabilir Ödüller");
                    rewTitle.getStyleClass().add("card-title");
                    FlowPane rewPane = new FlowPane(12, 12);
                    for (RewardDto r : acc.availableRewards()) {
                        VBox rc = new VBox(8);
                        rc.getStyleClass().add("lume-card");
                        rc.setPadding(new Insets(14));
                        rc.setPrefWidth(260);
                        Label rn = new Label(r.name()); rn.getStyleClass().add("card-title");
                        Label rd = new Label(r.description()); rd.setWrapText(true); rd.getStyleClass().add("subtitle-text");
                        Label rp = new Label(r.pointsRequired() + " Puan"); rp.getStyleClass().add("badge-gold");
                        Button claim = new Button("Ödülü Kullan");
                        claim.getStyleClass().add("btn-emerald");
                        claim.setDisable(acc.availablePoints() < r.pointsRequired());
                        claim.setOnAction(e -> UiHelper.runAsync(
                                () -> session.getApiClient().post("/api/v1/loyalty/redeem/" + r.id(), null,
                                        new TypeReference<ApiResponse<RewardRedemptionDto>>() {}),
                                red -> {
                                    toastSuccess("Ödül Kullanıldı!", red.rewardName() + " Kuponu: " + red.voucherCode());
                                    showLoyaltyAndRewards();
                                },
                                err -> toastError("Ödül Kullanılamadı", err)
                        ));
                        rc.getChildren().addAll(rn, rd, rp, claim);
                        rewPane.getChildren().add(rc);
                    }

                    // Kullanılmış Ödüller & Puan Hareketleri
                    VBox redBox = new VBox(6);
                    Label redTitle = new Label("🎟 Aktif Ödül Kuponlarım");
                    redTitle.getStyleClass().add("card-title");
                    redBox.getChildren().add(redTitle);
                    for (RewardRedemptionDto rd : acc.redemptions()) {
                        redBox.getChildren().add(new Label("• " + rd.rewardName() + " — Kupon: " + rd.voucherCode()
                                + " (" + rd.pointsSpent() + " puan • " + TurkishFormatters.formatDateTime(rd.redeemedAt()) + ")"));
                    }

                    VBox txBox = new VBox(6);
                    Label txTitle = new Label("📊 Puan Kazanma ve Harcama Geçmişi");
                    txTitle.getStyleClass().add("card-title");
                    txBox.getChildren().add(txTitle);
                    for (PointTransactionDto tx : acc.recentTransactions()) {
                        txBox.getChildren().add(new Label((tx.pointsDelta() >= 0 ? "+" : "") + tx.pointsDelta()
                                + " puan | Bakiye: " + tx.balanceAfter() + " | " + tx.description()
                                + " (" + TurkishFormatters.formatDateTime(tx.createdAt()) + ")"));
                    }

                    root.getChildren().addAll(title, card, rewTitle, rewPane, redBox, txBox);
                    ScrollPane sc = new ScrollPane(root); sc.setFitToWidth(true);
                    setContent(sc);
                },
                err -> toastError("Sadakat Bilgileri Yüklenemedi", err)
        );
    }

    // ==================== 10. KAMPANYALAR ====================
    private void showCampaigns() {
        showLoading();
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/campaigns/active",
                        new TypeReference<ApiResponse<List<CampaignDto>>>() {}),
                list -> {
                    VBox root = new VBox(14);
                    root.setPadding(new Insets(18));
                    Label t = new Label("🎁 Güncel Lumé Kampanyaları");
                    t.getStyleClass().add("section-title");
                    FlowPane fp = new FlowPane(14, 14);
                    for (CampaignDto c : list) {
                        VBox card = new VBox(8);
                        card.getStyleClass().add("lume-card");
                        card.setPadding(new Insets(16));
                        card.setPrefWidth(320);
                        Label cn = new Label(c.name()); cn.getStyleClass().add("card-title");
                        Label cd = new Label(c.description()); cd.setWrapText(true);
                        Label ct = new Label("Tür: " + c.campaignType().getLabel()
                                + " • Min: " + TurkishFormatters.formatCurrencyCompact(c.minOrderAmount()));
                        ct.getStyleClass().add("subtitle-text");
                        Label code = new Label("Kampanya Kodu: " + (c.code() != null ? c.code() : "Otomatik"));
                        code.getStyleClass().add("badge-gold");
                        card.getChildren().addAll(cn, cd, ct, code);
                        fp.getChildren().add(card);
                    }
                    root.getChildren().addAll(t, fp);
                    ScrollPane sc = new ScrollPane(root); sc.setFitToWidth(true);
                    setContent(sc);
                },
                err -> toastError("Kampanyalar Yüklenemedi", err)
        );
    }

    // ==================== 11. RESTORAN DENEYİMİ (7 KRİTER) & YORUMLARIM ====================
    private void showReviews() {
        VBox root = new VBox(16);
        root.setPadding(new Insets(18));
        Label t = new Label("★ Restoran Deneyimi Puanlama (7 Kriter) & Yorumlarım");
        t.getStyleClass().add("section-title");

        VBox form = new VBox(10);
        form.getStyleClass().add("lume-card");
        form.setPadding(new Insets(18));

        StarRatingControl sTaste = new StarRatingControl(5);
        StarRatingControl sPres = new StarRatingControl(5);
        StarRatingControl sWaiter = new StarRatingControl(5);
        StarRatingControl sSpeed = new StarRatingControl(5);
        StarRatingControl sClean = new StarRatingControl(5);
        StarRatingControl sAtmo = new StarRatingControl(5);
        StarRatingControl sVal = new StarRatingControl(5);

        GridPane grid = new GridPane();
        grid.setHgap(18); grid.setVgap(8);
        grid.addRow(0, new Label("Yemek Lezzeti:"), sTaste);
        grid.addRow(1, new Label("Sunum Kalitesi:"), sPres);
        grid.addRow(2, new Label("Garson Hizmeti:"), sWaiter);
        grid.addRow(3, new Label("Servis Hızı:"), sSpeed);
        grid.addRow(4, new Label("Temizlik:"), sClean);
        grid.addRow(5, new Label("Restoran Atmosferi:"), sAtmo);
        grid.addRow(6, new Label("Fiyat-Performans:"), sVal);

        ComboBox<SectionDto> secBox = new ComboBox<>();
        secBox.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(SectionDto s, boolean e) { super.updateItem(s, e); setText(e || s == null ? "" : s.name()); }
        });
        secBox.setButtonCell(secBox.getCellFactory().call(null));
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/sections", new TypeReference<ApiResponse<List<SectionDto>>>() {}),
                secs -> { secBox.getItems().setAll(secs); if (!secs.isEmpty()) secBox.setValue(secs.get(0)); },
                err -> {}
        );

        TextArea comm = new TextArea(); comm.setPromptText("Deneyiminiz hakkında yorumunuz..."); comm.setPrefRowCount(3);
        TextArea sugg = new TextArea(); sugg.setPromptText("Öneri veya şikâyetiniz (isteğe bağlı)..."); sugg.setPrefRowCount(2);

        Button send = new Button("✓ Restoran Değerlendirmesini Gönder");
        send.getStyleClass().addAll("btn-gold", "btn-large-touch");
        send.setOnAction(e -> {
            RestaurantReviewCreateRequest req = new RestaurantReviewCreateRequest(
                    null, secBox.getValue() != null ? secBox.getValue().id() : null,
                    null, sWaiter.getRating(), comm.getText(),
                    sTaste.getRating(), sPres.getRating(), sWaiter.getRating(), sSpeed.getRating(),
                    sClean.getRating(), sAtmo.getRating(), sVal.getRating(), comm.getText(), sugg.getText()
            );
            UiHelper.runAsync(
                    () -> session.getApiClient().post("/api/v1/reviews/restaurant", req,
                            new TypeReference<ApiResponse<RestaurantReviewDto>>() {}),
                    res -> {
                        toastSuccess("Değerlendirmeniz Alındı!", "Genel Memnuniyet: " + res.overallRating() + "/5");
                        comm.clear(); sugg.clear();
                    },
                    err -> toastError("Gönderilemedi", err)
            );
        });

        form.getChildren().addAll(new Label("Oturduğunuz Bölüm:"), secBox, grid,
                new Label("Yorumunuz:"), comm, new Label("Öneri / Şikâyet:"), sugg, send);

        VBox myProdRevs = new VBox(8);
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/reviews/products/my",
                        new TypeReference<ApiResponse<List<ProductReviewDto>>>() {}),
                list -> {
                    Label mh = new Label("Yaptığım Yemek Değerlendirmeleri (" + list.size() + ")");
                    mh.getStyleClass().add("card-title");
                    myProdRevs.getChildren().add(mh);
                    for (ProductReviewDto r : list) {
                        VBox c = new VBox(4); c.getStyleClass().add("lume-card"); c.setPadding(new Insets(10));
                        c.getChildren().addAll(
                                new Label(r.productName() + " • " + "★".repeat(r.rating()) + " (" + r.ratingLabel() + ")"),
                                new Label(r.comment() != null ? r.comment() : "")
                        );
                        myProdRevs.getChildren().add(c);
                    }
                },
                err -> {}
        );

        root.getChildren().addAll(t, form, myProdRevs);
        ScrollPane sc = new ScrollPane(root); sc.setFitToWidth(true);
        setContent(sc);
    }

    // ==================== 12. KİŞİSELLEŞTİRİLMİŞ ÖNERİLER ====================
    private void showRecommendations() {
        showLoading();
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/menu/recommendations",
                        new TypeReference<ApiResponse<List<ProductDto>>>() {}),
                list -> {
                    VBox root = new VBox(14);
                    root.setPadding(new Insets(18));
                    Label t = new Label("✨ Sizin İçin Seçtiğimiz Lezzetler");
                    t.getStyleClass().add("section-title");
                    Label sub = new Label("Geçmiş siparişleriniz, favorileriniz ve en yüksek puanlı yemeklerden veritabanı algoritmasıyla hesaplanır.");
                    sub.getStyleClass().add("subtitle-text");
                    FlowPane fp = new FlowPane(14, 14);
                    for (ProductDto p : list) fp.getChildren().add(buildProductCard(p, null));
                    root.getChildren().addAll(t, sub, fp);
                    ScrollPane sc = new ScrollPane(root); sc.setFitToWidth(true);
                    setContent(sc);
                },
                err -> toastError("Öneriler Yüklenemedi", err)
        );
    }

    // ==================== 13. PROFİL & ŞİFRE DEĞİŞTİRME ====================
    private void showProfile() {
        showLoading();
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/profile",
                        new TypeReference<ApiResponse<UserProfileDto>>() {}),
                prof -> {
                    VBox root = new VBox(16);
                    root.setPadding(new Insets(18));
                    Label t = new Label("👤 Profil Bilgilerim ve Şifre Değiştirme");
                    t.getStyleClass().add("section-title");

                    VBox pCard = new VBox(10); pCard.getStyleClass().add("lume-card"); pCard.setPadding(new Insets(18)); pCard.setMaxWidth(560);
                    TextField fn = new TextField(prof.firstName());
                    TextField ln = new TextField(prof.lastName());
                    TextField em = new TextField(prof.email());
                    TextField ph = new TextField(prof.phone() != null ? prof.phone() : "");
                    DatePicker bd = new DatePicker(prof.birthDate());
                    TextField diet = new TextField(prof.dietaryPreferences() != null ? prof.dietaryPreferences() : "");
                    Button saveP = new Button("✓ Profili Güncelle"); saveP.getStyleClass().add("btn-gold");
                    saveP.setOnAction(e -> UiHelper.runAsync(
                            () -> session.getApiClient().put("/api/v1/profile",
                                    new UpdateProfileRequest(fn.getText(), ln.getText(), em.getText(), ph.getText(), bd.getValue(), diet.getText()),
                                    new TypeReference<ApiResponse<UserProfileDto>>() {}),
                            updated -> toastSuccess("Profil Güncellendi", updated.firstName() + " " + updated.lastName()),
                            err -> toastError("Güncellenemedi", err)
                    ));
                    pCard.getChildren().addAll(new Label("Ad:"), fn, new Label("Soyad:"), ln, new Label("E-posta:"), em,
                            new Label("Telefon:"), ph, new Label("Doğum Tarihi:"), bd, new Label("Beslenme Tercihi:"), diet, saveP);

                    VBox pwCard = new VBox(10); pwCard.getStyleClass().add("lume-card"); pwCard.setPadding(new Insets(18)); pwCard.setMaxWidth(560);
                    PasswordField cur = new PasswordField(); cur.setPromptText("Mevcut şifreniz");
                    PasswordField nw = new PasswordField(); nw.setPromptText("Yeni şifre");
                    PasswordField cf = new PasswordField(); cf.setPromptText("Yeni şifre tekrarı");
                    Button savePw = new Button("🔒 Şifreyi Değiştir"); savePw.getStyleClass().add("btn-emerald");
                    savePw.setOnAction(e -> UiHelper.runAsyncVoid(
                            () -> session.getApiClient().post("/api/v1/profile/change-password",
                                    new ChangePasswordRequest(cur.getText(), nw.getText(), cf.getText()),
                                    new TypeReference<ApiResponse<Void>>() {}),
                            () -> { toastSuccess("Şifre Değiştirildi", "Yeni şifreniz kaydedildi."); cur.clear(); nw.clear(); cf.clear(); },
                            err -> toastError("Şifre Hatası", err)
                    ));
                    pwCard.getChildren().addAll(new Label("Şifre Değiştir"), cur, nw, cf, savePw);

                    root.getChildren().addAll(t, pCard, pwCard);
                    ScrollPane sc = new ScrollPane(root); sc.setFitToWidth(true);
                    setContent(sc);
                },
                err -> toastError("Profil Yüklenemedi", err)
        );
    }
}
