package com.lume.desktop.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.lume.common.dto.ApiResponse;
import com.lume.common.dto.ManagementDtos.*;
import com.lume.common.dto.MenuDtos.*;
import com.lume.common.dto.OperationsDtos.*;
import com.lume.common.dto.OrderDtos.OrderDto;
import com.lume.common.dto.TableDtos.*;
import com.lume.common.enums.DomainEnums.*;
import com.lume.common.enums.RoleName;
import com.lume.common.utility.TurkishFormatters;
import com.lume.desktop.component.AdminAnalyticsView;
import com.lume.desktop.component.InteractiveFloorPlanPane;
import com.lume.desktop.ui.ThemeManager;
import com.lume.desktop.ui.UiHelper;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

/**
 * Kapsamlı 20 Sekmeli Lumé Restaurant Yönetici Paneli (Admin Dashboard).
 */
public class AdminController extends AbstractPanelController {

    private String adminSection = "SALON";
    private List<TableDto> cachedTables = List.of();
    private TableDto selectedTable;

    @Override
    protected void setupNavigation() {
        addNavItem("overview", "🏛 Genel Bakış", this::showOverview);
        addNavItem("tables", "🗺 Masalar & QR Kodları", this::showTablesAndQr);
        addNavItem("orders", "🧾 Siparişler", this::showOrders);
        addNavItem("reservations", "📅 Rezervasyonlar", this::showReservations);
        addNavItem("menu", "🍽 Menü Yönetimi", this::showMenuManagement);
        addNavItem("categories", "📂 Kategoriler", this::showCategories);
        addNavItem("inventory", "📦 Stok Yönetimi", this::showInventory);
        addNavItem("suppliers", "🚚 Tedarikçiler", this::showSuppliers);
        addNavItem("employees", "👔 Personeller", this::showEmployees);
        addNavItem("shifts", "🕒 Vardiyalar", this::showShifts);
        addNavItem("customers", "👥 Müşteriler", this::showCustomers);
        addNavItem("reviews", "★ Değerlendirmeler", this::showReviews);
        addNavItem("loyalty", "✦ Sadakat Sistemi", this::showLoyaltyAdmin);
        addNavItem("campaigns", "🎁 Kampanyalar", this::showCampaigns);
        addNavItem("finance", "💰 Gelir ve Giderler", this::showFinance);
        addNavItem("analytics", "📊 İstatistikler (28 Analiz)", () -> showAnalytics(LocalDate.now().minusMonths(6), LocalDate.now()));
        addNavItem("reports", "📄 PDF & Excel Raporlar", this::showReports);
        addNavItem("notifications", "🔔 Bildirimler", this::openNotificationCenter);
        addNavItem("settings", "⚙ Ayarlar", this::showSettings);
    }

    @Override
    protected void onPanelReady() {
        selectNav("overview");
    }

    @Override
    protected void onRealtimeUpdate(RealtimeEventDto event) {
        String key = getActiveNavKey();
        if ("overview".equals(key)) showOverview();
        else if ("orders".equals(key)) showOrders();
        else if ("inventory".equals(key) && "STOCK_ALERT".equals(event.eventType())) showInventory();
    }

    // ==================== 1. GENEL BAKIŞ ====================
    private void showOverview() {
        showLoading();
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/admin/analytics",
                        new TypeReference<ApiResponse<AnalyticsBundleDto>>() {}),
                bundle -> {
                    DashboardKpiDto k = bundle.kpis();
                    VBox page = new VBox(18);
                    page.setPadding(new Insets(18));

                    HBox top = new HBox(12);
                    top.setAlignment(Pos.CENTER_LEFT);
                    Label title = new Label("🏛 Yönetici Genel Bakış Paneli");
                    title.getStyleClass().add("section-title");
                    Region sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);
                    Button ref = new Button("↻ Canlı Verileri Yenile"); ref.getStyleClass().add("btn-gold");
                    ref.setOnAction(e -> showOverview());
                    top.getChildren().addAll(title, sp, ref);

                    FlowPane kpis = new FlowPane(12, 12);
                    kpis.getChildren().addAll(
                            kpiCard("Günlük Ciro", TurkishFormatters.formatCurrency(k.dailyRevenue()), k.dailyRevenueChangePct()),
                            kpiCard("Aylık Ciro", TurkishFormatters.formatCurrency(k.monthlyRevenue()), k.monthlyRevenueChangePct()),
                            kpiCard("Aylık Net Kâr*", TurkishFormatters.formatCurrency(k.monthlyNetProfit()), k.monthlyNetProfitChangePct()),
                            kpiCard("Toplam Müşteri", String.valueOf(k.totalCustomers()), null),
                            kpiCard("Aktif Siparişler", String.valueOf(k.activeOrders()), null),
                            kpiCard("Dolu / Boş Masa", k.occupiedTables() + " Dolu / " + k.availableTables() + " Boş", null),
                            kpiCard("Bekleyen Rezervasyon", String.valueOf(k.pendingReservations()), null),
                            kpiCard("Ort. Müşteri Puanı", "★ " + String.format("%.2f", k.averageCustomerRating()) + " / 5.0", null),
                            kpiCard("Kritik Stok Sayısı", k.criticalStockCount() + " malzeme", null)
                    );

                    Label note = new Label("* " + k.netProfitNote());
                    note.getStyleClass().add("subtitle-text");

                    // Hızlı Özet Grafikleri
                    HBox quickCharts = new HBox(16);
                    LineChart<String, Number> revChart = new LineChart<>(new CategoryAxis(), new NumberAxis());
                    revChart.setTitle("Aylık Gelir Trendi (TL)");
                    revChart.setLegendVisible(false); revChart.setAnimated(false);
                    XYChart.Series<String, Number> rs = new XYChart.Series<>();
                    bundle.monthlyRevenueSeries().forEach(d -> rs.getData().add(new XYChart.Data<>(d.label(), d.value())));
                    revChart.getData().add(rs);
                    VBox c1 = new VBox(revChart); c1.getStyleClass().add("lume-card"); c1.setPadding(new Insets(10)); HBox.setHgrow(c1, Priority.ALWAYS);

                    BarChart<String, Number> secChart = new BarChart<>(new CategoryAxis(), new NumberAxis());
                    secChart.setTitle("Bölümlere Göre Gelir (Salon / Bahçe / Teras)");
                    secChart.setLegendVisible(false); secChart.setAnimated(false);
                    XYChart.Series<String, Number> ss = new XYChart.Series<>();
                    bundle.revenueBySection().forEach(d -> ss.getData().add(new XYChart.Data<>(d.label(), d.value())));
                    secChart.getData().add(ss);
                    VBox c2 = new VBox(secChart); c2.getStyleClass().add("lume-card"); c2.setPadding(new Insets(10)); HBox.setHgrow(c2, Priority.ALWAYS);
                    quickCharts.getChildren().addAll(c1, c2);

                    // Ay sonu 8 soruya hızlı özet
                    VBox qa = new VBox(6);
                    qa.getStyleClass().add("lume-card");
                    qa.setPadding(new Insets(16));
                    Label qt = new Label("✦ Ay Sonu Yönetici Özeti");
                    qt.getStyleClass().add("card-title");
                    qa.getChildren().add(qt);
                    bundle.monthEndExecutiveAnswers().forEach((q, ans) -> {
                        HBox row = new HBox(8, new Label("• " + q), new Label(ans));
                        ((Label) row.getChildren().get(1)).getStyleClass().add("gold-text");
                        qa.getChildren().add(row);
                    });

                    page.getChildren().addAll(top, kpis, note, quickCharts, qa);
                    ScrollPane sc = new ScrollPane(page); sc.setFitToWidth(true);
                    setContent(sc);
                },
                err -> toastError("Dashboard Yüklenemedi", err)
        );
    }

    private VBox kpiCard(String title, String val, Double deltaPct) {
        VBox box = new VBox(5);
        box.getStyleClass().add("lume-kpi-card");
        box.setPrefWidth(225);
        Label t = new Label(title); t.getStyleClass().add("subtitle-text");
        Label v = new Label(val); v.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
        box.getChildren().addAll(t, v);
        if (deltaPct != null) {
            Label d = new Label((deltaPct >= 0 ? "▲ +" : "▼ ") + String.format("%.1f%% önceki döneme göre", deltaPct));
            d.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: " + (deltaPct >= 0 ? "#2E7D32;" : "#C62828;"));
            box.getChildren().add(d);
        }
        return box;
    }

    // ==================== 2. MASALAR (SÜRÜKLE-BIRAK) & QR KOD ====================
    private void showTablesAndQr() {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(16));

        HBox top = new HBox(10);
        top.setAlignment(Pos.CENTER_LEFT);
        top.setPadding(new Insets(0, 0, 12, 0));

        Button bSal = new Button("🏛 Salon"); bSal.getStyleClass().add("btn-outline");
        Button bBah = new Button("🌿 Bahçe"); bBah.getStyleClass().add("btn-outline");
        Button bTer = new Button("🌅 Teras"); bTer.getStyleClass().add("btn-outline");
        Button addTableBtn = new Button("+ Yeni Masa Ekle"); addTableBtn.getStyleClass().add("btn-gold");
        Label hint = new Label("✦ Masaları sürükleyip bırakarak yerleşimi MySQL'e kaydedebilirsiniz.");
        hint.getStyleClass().add("subtitle-text");

        InteractiveFloorPlanPane plan = new InteractiveFloorPlanPane();
        plan.setDragEnabled(true);

        VBox rightCard = new VBox(10);
        rightCard.getStyleClass().add("lume-card");
        rightCard.setPadding(new Insets(14));
        rightCard.setPrefWidth(330);

        Runnable redraw = () -> {
            List<TableDto> sec = cachedTables.stream().filter(t -> adminSection.equalsIgnoreCase(t.sectionCode())).toList();
            plan.render(adminSection, sec, selectedTable != null ? selectedTable.id() : null);
        };

        Runnable loadAll = () -> UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/tables", new TypeReference<ApiResponse<List<TableDto>>>() {}),
                tables -> { cachedTables = tables; redraw.run(); },
                err -> toastError("Masalar Yüklenemedi", err)
        );

        bSal.setOnAction(e -> { adminSection = "SALON"; redraw.run(); });
        bBah.setOnAction(e -> { adminSection = "BAHCE"; redraw.run(); });
        bTer.setOnAction(e -> { adminSection = "TERAS"; redraw.run(); });

        plan.setOnTableMoved((t, xy) -> UiHelper.runAsync(
                () -> session.getApiClient().put("/api/v1/tables/" + t.id() + "/layout",
                        new TableLayoutUpdateRequest(xy[0], xy[1], t.width(), t.height(), t.capacity(), t.shape()),
                        new TypeReference<ApiResponse<TableDto>>() {}),
                updated -> { toastSuccess("Konum Kaydedildi", t.tableCode() + " yeni konumu MySQL'e yazıldı."); loadAll.run(); },
                err -> toastError("Konum Kaydedilemedi", err)
        ));

        plan.setOnTableSelected(t -> {
            selectedTable = t;
            redraw.run();
            rightCard.getChildren().clear();
            Label h = new Label("Masa " + t.tableCode() + " (" + t.sectionName() + ")");
            h.getStyleClass().add("card-title");

            Spinner<Integer> capSpin = new Spinner<>(2, 16, t.capacity());
            Button saveCap = new Button("Kapasiteyi Kaydet"); saveCap.getStyleClass().add("btn-emerald");
            saveCap.setOnAction(ev -> UiHelper.runAsync(
                    () -> session.getApiClient().put("/api/v1/tables/" + t.id() + "/layout",
                            new TableLayoutUpdateRequest(t.posX(), t.posY(), t.width(), t.height(), capSpin.getValue(), t.shape()),
                            new TypeReference<ApiResponse<TableDto>>() {}),
                    u -> { toastSuccess("Kapasite Güncellendi", t.tableCode() + " -> " + capSpin.getValue() + " kişilik"); loadAll.run(); },
                    err -> toastError("Hata", err)
            ));

            Button qrBtn = new Button("📱 QR Kod Önizle / İndir / Test Et");
            qrBtn.getStyleClass().add("btn-gold");
            qrBtn.setMaxWidth(Double.MAX_VALUE);
            qrBtn.setOnAction(ev -> openQrPreviewDialog(t));

            rightCard.getChildren().addAll(h,
                    new Label("Durum: " + t.status().getTurkishLabel()),
                    new Label("Garson: " + t.assignedWaiterName()),
                    new Label("Kapasite Düzenle:"), capSpin, saveCap, new Separator(), qrBtn);
        });

        addTableBtn.setOnAction(e -> openNewTableDialog(loadAll));

        top.getChildren().addAll(bSal, bBah, bTer, addTableBtn, hint);
        root.setTop(top);
        ScrollPane sp = new ScrollPane(plan); sp.setPannable(true);
        root.setCenter(sp);
        BorderPane.setMargin(rightCard, new Insets(0, 0, 0, 12));
        root.setRight(rightCard);

        setContent(root);
        loadAll.run();
    }

    private void openNewTableDialog(Runnable onSaved) {
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/sections", new TypeReference<ApiResponse<List<SectionDto>>>() {}),
                secs -> {
                    Stage dlg = new Stage();
                    dlg.initOwner(stage); dlg.initModality(Modality.APPLICATION_MODAL);
                    dlg.setTitle("Yeni Masa Ekle"); UiHelper.applyAppIcon(dlg);
                    ComboBox<SectionDto> secBox = new ComboBox<>();
                    secBox.getItems().setAll(secs); secBox.setValue(secs.get(0));
                    TextField code = new TextField("S-13");
                    Spinner<Integer> num = new Spinner<>(1, 99, 13);
                    Spinner<Integer> cap = new Spinner<>(2, 16, 4);
                    ComboBox<TableShape> shp = new ComboBox<>();
                    shp.getItems().setAll(TableShape.values()); shp.setValue(TableShape.ROUND);
                    Button save = new Button("✓ Masa Oluştur"); save.getStyleClass().add("btn-gold");
                    save.setOnAction(e -> UiHelper.runAsync(
                            () -> session.getApiClient().post("/api/v1/tables",
                                    new TableCreateRequest(secBox.getValue().id(), code.getText(), num.getValue(), cap.getValue(), shp.getValue(), 120, 120, 96, 92),
                                    new TypeReference<ApiResponse<TableDto>>() {}),
                            res -> { toastSuccess("Masa Eklendi", res.tableCode()); dlg.close(); onSaved.run(); },
                            err -> toastError("Hata", err)
                    ));
                    VBox box = new VBox(10, new Label("Bölüm:"), secBox, new Label("Masa Kodu:"), code,
                            new Label("Masa No:"), num, new Label("Kapasite:"), cap, new Label("Şekil:"), shp, save);
                    box.setPadding(new Insets(18));
                    Scene sc = new Scene(box, 380, 420); ThemeManager.applyTheme(sc, session.isDarkTheme());
                    dlg.setScene(sc); dlg.show();
                },
                err -> toastError("Hata", err)
        );
    }

    private void openQrPreviewDialog(TableDto table) {
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/tables/" + table.id() + "/qr",
                        new TypeReference<ApiResponse<QrInfoDto>>() {}),
                qr -> {
                    Stage dlg = new Stage();
                    dlg.initOwner(stage); dlg.initModality(Modality.APPLICATION_MODAL);
                    dlg.setTitle("Lumé QR Kod – Masa " + table.tableCode()); UiHelper.applyAppIcon(dlg);

                    byte[] pngBytes = Base64.getDecoder().decode(qr.qrPngBase64());
                    ImageView iv = new ImageView(new Image(new ByteArrayInputStream(pngBytes)));
                    iv.setFitWidth(320); iv.setPreserveRatio(true);

                    TextField urlField = new TextField(qr.mobileMenuUrl());
                    urlField.setEditable(false);

                    Button downloadBtn = new Button("💾 PNG Olarak Kaydet"); downloadBtn.getStyleClass().add("btn-gold");
                    downloadBtn.setOnAction(e -> {
                        FileChooser fc = new FileChooser();
                        fc.setInitialFileName("Lume_QR_" + table.tableCode() + ".png");
                        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PNG Görseli", "*.png"));
                        File f = fc.showSaveDialog(dlg);
                        if (f != null) {
                            try {
                                Files.write(f.toPath(), pngBytes);
                                toastSuccess("QR Kaydedildi", f.getAbsolutePath());
                            } catch (Exception ex) { toastError("Kaydedilemedi", ex); }
                        }
                    });

                    Button testBtn = new Button("🔍 QR Mobil Menüyü Test Et (Sunum Önizleme)");
                    testBtn.getStyleClass().add("btn-emerald");
                    testBtn.setOnAction(e -> UiHelper.openUrlExternally(qr.mobileMenuUrl()));

                    VBox box = new VBox(12, iv, new Label("Aktif Oturum Doğrulama Kodu: " + qr.activeSessionToken()),
                            urlField, new HBox(10, downloadBtn, testBtn));
                    box.setAlignment(Pos.CENTER);
                    box.setPadding(new Insets(18));
                    Scene sc = new Scene(box, 520, 620); ThemeManager.applyTheme(sc, session.isDarkTheme());
                    dlg.setScene(sc); dlg.show();
                },
                err -> toastError("QR Üretilemedi", err)
        );
    }

    // ==================== 3. SİPARİŞLER ====================
    private void showOrders() {
        showLoading();
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/orders", new TypeReference<ApiResponse<List<OrderDto>>>() {}),
                orders -> {
                    VBox root = new VBox(12); root.setPadding(new Insets(18));
                    Label t = new Label("🧾 Tüm Siparişler (" + orders.size() + ")"); t.getStyleClass().add("section-title");
                    TableView<OrderDto> tv = new TableView<>();
                    tv.getItems().setAll(orders);
                    tv.getColumns().addAll(List.of(
                            col("Sipariş No", OrderDto::orderNumber),
                            col("Tarih", o -> TurkishFormatters.formatDateTime(o.orderedAt())),
                            col("Masa", o -> o.sectionName() + " / " + o.tableCode()),
                            col("Müşteri", OrderDto::customerName),
                            col("Durum", OrderDto::statusLabel),
                            col("Toplam", o -> TurkishFormatters.formatCurrency(o.totalAmount())),
                            col("Ödenen", o -> TurkishFormatters.formatCurrency(o.paidAmount()))
                    ));
                    tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
                    VBox.setVgrow(tv, Priority.ALWAYS);
                    root.getChildren().addAll(t, tv);
                    setContent(root);
                },
                err -> toastError("Siparişler Yüklenemedi", err)
        );
    }

    // ==================== 4. REZERVASYONLAR ====================
    private void showReservations() {
        showLoading();
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/reservations", new TypeReference<ApiResponse<List<ReservationDto>>>() {}),
                list -> {
                    VBox root = new VBox(12); root.setPadding(new Insets(18));
                    Label t = new Label("📅 Rezervasyon Yönetimi"); t.getStyleClass().add("section-title");
                    TableView<ReservationDto> tv = new TableView<>();
                    tv.getItems().setAll(list);
                    tv.getColumns().addAll(List.of(
                            col("Kod", ReservationDto::reservationCode),
                            col("Müşteri", ReservationDto::customerName),
                            col("Tarih", r -> TurkishFormatters.formatDate(r.reservationDate())),
                            col("Saat", r -> TurkishFormatters.formatTime(r.startTime())),
                            col("Masa", r -> r.sectionName() + " / " + r.tableCode()),
                            col("Kişi", r -> String.valueOf(r.guestCount())),
                            col("Durum", r -> r.status().getLabel()),
                            col("Not", r -> r.specialRequests() != null ? r.specialRequests() : "-")
                    ));
                    tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
                    VBox.setVgrow(tv, Priority.ALWAYS);

                    Button confirm = new Button("✓ Onayla"); confirm.getStyleClass().add("btn-emerald");
                    Button cancel = new Button("✕ İptal Et"); cancel.getStyleClass().add("btn-danger");
                    confirm.setOnAction(e -> {
                        var sel = tv.getSelectionModel().getSelectedItem();
                        if (sel == null) return;
                        UiHelper.runAsync(
                                () -> session.getApiClient().put("/api/v1/reservations/" + sel.id() + "/status?status=CONFIRMED",
                                        null, new TypeReference<ApiResponse<ReservationDto>>() {}),
                                r -> { toastSuccess("Onaylandı", r.reservationCode()); showReservations(); },
                                err -> toastError("Hata", err)
                        );
                    });
                    cancel.setOnAction(e -> {
                        var sel = tv.getSelectionModel().getSelectedItem();
                        if (sel == null) return;
                        UiHelper.runAsync(
                                () -> session.getApiClient().put("/api/v1/reservations/" + sel.id() + "/status?status=CANCELLED",
                                        null, new TypeReference<ApiResponse<ReservationDto>>() {}),
                                r -> { toastSuccess("İptal Edildi", r.reservationCode()); showReservations(); },
                                err -> toastError("Hata", err)
                        );
                    });

                    root.getChildren().addAll(t, new HBox(10, confirm, cancel), tv);
                    setContent(root);
                },
                err -> toastError("Rezervasyonlar Yüklenemedi", err)
        );
    }

    // ==================== 5. MENÜ YÖNETİMİ (KODSUZ + FILECHOOSER FOTOĞRAF) ====================
    private void showMenuManagement() {
        showLoading();
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/menu/products", new TypeReference<ApiResponse<List<ProductDto>>>() {}),
                products -> {
                    VBox root = new VBox(12); root.setPadding(new Insets(18));
                    HBox hdr = new HBox(10); hdr.setAlignment(Pos.CENTER_LEFT);
                    Label t = new Label("🍽 Menü Yönetimi (" + products.size() + " Ürün)"); t.getStyleClass().add("section-title");
                    Region sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);
                    Button addBtn = new Button("+ Yeni Yemek Ekle"); addBtn.getStyleClass().add("btn-gold");
                    Button editBtn = new Button("✎ Seçileni Düzenle"); editBtn.getStyleClass().add("btn-emerald");
                    hdr.getChildren().addAll(t, sp, addBtn, editBtn);

                    TableView<ProductDto> tv = new TableView<>();
                    tv.getItems().setAll(products);
                    tv.getColumns().addAll(List.of(
                            col("SKU", ProductDto::sku),
                            col("Ürün Adı", ProductDto::name),
                            col("Kategori", ProductDto::categoryName),
                            col("Fiyat", p -> TurkishFormatters.formatCurrency(p.price())),
                            col("Süre", p -> p.prepTimeMinutes() + " dk"),
                            col("Puan", p -> p.reviewCount() > 0 ? String.format("%.1f★ (%d)", p.averageRating(), p.reviewCount()) : "-"),
                            col("Satış", p -> p.available() ? "✓ Aktif" : "✕ Kapalı")
                    ));
                    tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
                    VBox.setVgrow(tv, Priority.ALWAYS);

                    addBtn.setOnAction(e -> openProductEditor(null));
                    editBtn.setOnAction(e -> {
                        ProductDto sel = tv.getSelectionModel().getSelectedItem();
                        if (sel != null) openProductEditor(sel);
                    });

                    root.getChildren().addAll(hdr, tv);
                    setContent(root);
                },
                err -> toastError("Menü Yüklenemedi", err)
        );
    }

    private void openProductEditor(ProductDto existing) {
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/menu/categories?includeInactive=true",
                        new TypeReference<ApiResponse<List<CategoryDto>>>() {}),
                cats -> {
                    Stage dlg = new Stage();
                    dlg.initOwner(stage); dlg.initModality(Modality.APPLICATION_MODAL);
                    dlg.setTitle(existing == null ? "Yeni Yemek Ekle" : "Yemek Düzenle: " + existing.name());
                    UiHelper.applyAppIcon(dlg);

                    ComboBox<CategoryDto> catBox = new ComboBox<>();
                    catBox.getItems().setAll(cats);
                    catBox.setCellFactory(lv -> new ListCell<>() {
                        @Override protected void updateItem(CategoryDto c, boolean e) { super.updateItem(c, e); setText(e || c == null ? "" : c.name()); }
                    });
                    catBox.setButtonCell(catBox.getCellFactory().call(null));
                    if (existing != null) cats.stream().filter(c -> c.id().equals(existing.categoryId())).findFirst().ifPresent(catBox::setValue);
                    else if (!cats.isEmpty()) catBox.setValue(cats.get(0));

                    TextField name = new TextField(existing != null ? existing.name() : "");
                    TextField sku = new TextField(existing != null ? existing.sku() : "LUME-" + (System.currentTimeMillis() % 10000));
                    TextField price = new TextField(existing != null ? existing.price().toPlainString() : "320.00");
                    Spinner<Integer> prep = new Spinner<>(1, 90, existing != null ? existing.prepTimeMinutes() : 15);
                    TextArea desc = new TextArea(existing != null ? existing.description() : ""); desc.setPrefRowCount(2);
                    TextField ing = new TextField(existing != null && existing.ingredientsSummary() != null ? existing.ingredientsSummary() : "");
                    TextField imgPath = new TextField(existing != null && existing.primaryImagePath() != null ? existing.primaryImagePath() : "");

                    CheckBox cbAvail = new CheckBox("Satışa Açık"); cbAvail.setSelected(existing == null || existing.available());
                    CheckBox cbChef = new CheckBox("Şefin Önerisi"); cbChef.setSelected(existing != null && existing.featuredChef());
                    CheckBox cbNew = new CheckBox("Yeni Ürün"); cbNew.setSelected(existing == null || existing.newItem());
                    CheckBox cbVeg = new CheckBox("Vejetaryen"); cbVeg.setSelected(existing != null && existing.vegetarian());
                    CheckBox cbVegan = new CheckBox("Vegan"); cbVegan.setSelected(existing != null && existing.vegan());
                    CheckBox cbGf = new CheckBox("Glutensiz"); cbGf.setSelected(existing != null && existing.glutenFree());

                    Button choosePhoto = new Button("📷 Bilgisayardan Fotoğraf Yükle");
                    choosePhoto.getStyleClass().add("btn-outline");
                    choosePhoto.setOnAction(e -> {
                        FileChooser fc = new FileChooser();
                        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Görseller", "*.png", "*.jpg", "*.jpeg", "*.webp"));
                        File f = fc.showOpenDialog(dlg);
                        if (f != null) {
                            UiHelper.runAsync(
                                    () -> session.getApiClient().uploadFile("/api/v1/menu/upload-image", f, "products"),
                                    path -> { imgPath.setText(path); toastSuccess("Fotoğraf Yüklendi", path); },
                                    err -> toastError("Yükleme Hatası", err)
                            );
                        }
                    });

                    Button save = new Button("✓ Kaydet"); save.getStyleClass().addAll("btn-gold", "btn-large-touch");
                    save.setOnAction(e -> {
                        try {
                            ProductSaveRequest req = new ProductSaveRequest(
                                    catBox.getValue().id(), sku.getText(), name.getText(), desc.getText(), ing.getText(),
                                    new BigDecimal(price.getText().replace(",", ".").trim()), prep.getValue(),
                                    cbAvail.isSelected(), cbChef.isSelected(), cbNew.isSelected(), false,
                                    cbVeg.isSelected(), cbVegan.isSelected(), cbGf.isSelected(), null, imgPath.getText(), null
                            );
                            UiHelper.runAsync(
                                    () -> existing == null
                                            ? session.getApiClient().post("/api/v1/menu/products", req, new TypeReference<ApiResponse<ProductDto>>() {})
                                            : session.getApiClient().put("/api/v1/menu/products/" + existing.id(), req, new TypeReference<ApiResponse<ProductDto>>() {}),
                                    res -> { toastSuccess("Ürün Kaydedildi", res.name() + " müşteri menüsüne yansıdı."); dlg.close(); showMenuManagement(); },
                                    err -> toastError("Kaydetme Hatası", err)
                            );
                        } catch (Exception ex) { toastErrorMsg("Hata", "Lütfen geçerli bir fiyat girin."); }
                    });

                    VBox box = new VBox(8, new Label("Kategori:"), catBox, new Label("Ürün Adı:"), name,
                            new HBox(10, new VBox(4, new Label("SKU:"), sku), new VBox(4, new Label("Fiyat (TL):"), price), new VBox(4, new Label("Süre (dk):"), prep)),
                            new Label("Açıklama:"), desc, new Label("İçindekiler:"), ing,
                            new HBox(8, imgPath, choosePhoto),
                            new FlowPane(10, 6, cbAvail, cbChef, cbNew, cbVeg, cbVegan, cbGf),
                            save);
                    box.setPadding(new Insets(18));
                    ScrollPane sp = new ScrollPane(box); sp.setFitToWidth(true);
                    Scene sc = new Scene(sp, 560, 620); ThemeManager.applyTheme(sc, session.isDarkTheme());
                    dlg.setScene(sc); dlg.show();
                },
                err -> toastError("Hata", err)
        );
    }

    // ==================== 6. KATEGORİLER ====================
    private void showCategories() {
        showLoading();
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/menu/categories?includeInactive=true",
                        new TypeReference<ApiResponse<List<CategoryDto>>>() {}),
                cats -> {
                    VBox root = new VBox(12); root.setPadding(new Insets(18));
                    Label t = new Label("📂 Kategori Yönetimi"); t.getStyleClass().add("section-title");
                    TextField code = new TextField(); code.setPromptText("KOD (ör. OZEL)");
                    TextField name = new TextField(); name.setPromptText("Kategori adı");
                    TextField desc = new TextField(); desc.setPromptText("Açıklama");
                    Button add = new Button("+ Kategori Ekle"); add.getStyleClass().add("btn-gold");
                    add.setOnAction(e -> UiHelper.runAsync(
                            () -> session.getApiClient().post("/api/v1/menu/categories",
                                    new CategorySaveRequest(code.getText(), name.getText(), desc.getText(), null, cats.size() + 1, true),
                                    new TypeReference<ApiResponse<CategoryDto>>() {}),
                            r -> { toastSuccess("Kategori Eklendi", r.name()); showCategories(); },
                            err -> toastError("Hata", err)
                    ));
                    TableView<CategoryDto> tv = new TableView<>();
                    tv.getItems().setAll(cats);
                    tv.getColumns().addAll(List.of(col("Kod", CategoryDto::code), col("Ad", CategoryDto::name),
                            col("Açıklama", CategoryDto::description), col("Ürün Sayısı", c -> String.valueOf(c.productCount()))));
                    tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
                    VBox.setVgrow(tv, Priority.ALWAYS);
                    root.getChildren().addAll(t, new HBox(10, code, name, desc, add), tv);
                    setContent(root);
                },
                err -> toastError("Kategoriler Yüklenemedi", err)
        );
    }

    // ==================== 7. STOK YÖNETİMİ ====================
    private void showInventory() {
        showLoading();
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/admin/inventory",
                        new TypeReference<ApiResponse<List<InventoryItemDto>>>() {}),
                items -> {
                    VBox root = new VBox(12); root.setPadding(new Insets(18));
                    Label t = new Label("📦 Stok ve Malzeme Yönetimi"); t.getStyleClass().add("section-title");

                    TableView<InventoryItemDto> tv = new TableView<>();
                    tv.getItems().setAll(items);
                    tv.getColumns().addAll(List.of(
                            col("Kod", InventoryItemDto::code),
                            col("Malzeme", InventoryItemDto::name),
                            col("Stok", i -> i.quantity() + " " + i.unit()),
                            col("Min. Seviye", i -> i.minThreshold() + " " + i.unit()),
                            col("Alış Fiyatı", i -> TurkishFormatters.formatCurrency(i.unitCost())),
                            col("Tedarikçi", InventoryItemDto::supplierName),
                            col("Durum", i -> i.critical() ? "⚠ KRİTİK STOK" : "✓ Normal")
                    ));
                    tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
                    VBox.setVgrow(tv, Priority.ALWAYS);

                    TextField qtyField = new TextField("25"); qtyField.setPrefWidth(90);
                    TextField noteField = new TextField("Stok girişi");
                    Button addStock = new Button("+ Stok Girişi Yap"); addStock.getStyleClass().add("btn-emerald");
                    Button wasteBtn = new Button("- Fire / Çıkış"); wasteBtn.getStyleClass().add("btn-danger");

                    addStock.setOnAction(e -> adjustSelectedStock(tv, StockTransactionType.PURCHASE_IN, qtyField.getText(), noteField.getText()));
                    wasteBtn.setOnAction(e -> adjustSelectedStock(tv, StockTransactionType.WASTE, qtyField.getText(), noteField.getText()));

                    root.getChildren().addAll(t, new HBox(10, new Label("Miktar:"), qtyField, noteField, addStock, wasteBtn), tv);
                    setContent(root);
                },
                err -> toastError("Stok Yüklenemedi", err)
        );
    }

    private void adjustSelectedStock(TableView<InventoryItemDto> tv, StockTransactionType type, String qtyText, String note) {
        var sel = tv.getSelectionModel().getSelectedItem();
        if (sel == null) { toastErrorMsg("Seçim Gerekli", "Lütfen tablodan bir malzeme seçin."); return; }
        try {
            BigDecimal q = new BigDecimal(qtyText.replace(",", ".").trim());
            UiHelper.runAsync(
                    () -> session.getApiClient().post("/api/v1/admin/inventory/adjust",
                            new StockAdjustRequest(sel.ingredientId(), type, q, null, note),
                            new TypeReference<ApiResponse<InventoryItemDto>>() {}),
                    res -> { toastSuccess("Stok Güncellendi", res.name() + " yeni stok: " + res.quantity() + " " + res.unit()); showInventory(); },
                    err -> toastError("Stok Hatası", err)
            );
        } catch (Exception ex) { toastErrorMsg("Geçersiz Miktar", "Lütfen sayısal bir miktar girin."); }
    }

    // ==================== 8. TEDARİKÇİLER ====================
    private void showSuppliers() {
        showLoading();
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/admin/suppliers", new TypeReference<ApiResponse<List<SupplierDto>>>() {}),
                list -> {
                    VBox root = new VBox(12); root.setPadding(new Insets(18));
                    Label t = new Label("🚚 Tedarikçiler"); t.getStyleClass().add("section-title");
                    TextField name = new TextField(); name.setPromptText("Firma Adı");
                    TextField person = new TextField(); person.setPromptText("Yetkili");
                    TextField phone = new TextField(); phone.setPromptText("Telefon");
                    Button add = new Button("+ Tedarikçi Ekle"); add.getStyleClass().add("btn-gold");
                    add.setOnAction(e -> UiHelper.runAsync(
                            () -> session.getApiClient().post("/api/v1/admin/suppliers",
                                    new SupplierDto(null, name.getText(), person.getText(), phone.getText(), "", "İstanbul", "", true, ""),
                                    new TypeReference<ApiResponse<SupplierDto>>() {}),
                            r -> { toastSuccess("Tedarikçi Eklendi", r.name()); showSuppliers(); },
                            err -> toastError("Hata", err)
                    ));
                    TableView<SupplierDto> tv = new TableView<>(); tv.getItems().setAll(list);
                    tv.getColumns().addAll(List.of(col("Firma", SupplierDto::name), col("Yetkili", SupplierDto::contactPerson),
                            col("Telefon", SupplierDto::phone), col("E-posta", SupplierDto::email)));
                    tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
                    VBox.setVgrow(tv, Priority.ALWAYS);
                    root.getChildren().addAll(t, new HBox(10, name, person, phone, add), tv);
                    setContent(root);
                },
                err -> toastError("Tedarikçiler Yüklenemedi", err)
        );
    }

    // ==================== 9. PERSONELLER (Yalnız ADMIN Maaş Görür + Performans Grafiği) ====================
    private void showEmployees() {
        showLoading();
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/admin/employees", new TypeReference<ApiResponse<List<EmployeeDto>>>() {}),
                list -> {
                    VBox root = new VBox(14); root.setPadding(new Insets(18));
                    HBox hdr = new HBox(10); hdr.setAlignment(Pos.CENTER_LEFT);
                    Label t = new Label("👔 Personel Yönetimi & Performans (Maaş Yalnızca Yöneticiye Açık)"); t.getStyleClass().add("section-title");
                    Region sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);
                    Button addBtn = new Button("+ Yeni Personel Hesabı"); addBtn.getStyleClass().add("btn-gold");
                    addBtn.setOnAction(e -> openNewEmployeeDialog());
                    hdr.getChildren().addAll(t, sp, addBtn);

                    TableView<EmployeeDto> tv = new TableView<>(); tv.getItems().setAll(list);
                    tv.getColumns().addAll(List.of(
                            col("Kod", EmployeeDto::employeeCode),
                            col("Ad Soyad", e -> e.firstName() + " " + e.lastName()),
                            col("Rol", e -> e.role().getTurkishLabel()),
                            col("Görev", EmployeeDto::jobTitle),
                            col("Bölüm", EmployeeDto::assignedSectionName),
                            col("Maaş", e -> e.monthlySalary() != null ? TurkishFormatters.formatCurrency(e.monthlySalary()) : "Gizli"),
                            col("Sipariş", e -> String.valueOf(e.completedOrders())),
                            col("Puan", e -> String.format("%.2f★", e.averageCustomerRating()))
                    ));
                    tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
                    tv.setPrefHeight(260);

                    BarChart<String, Number> perfChart = new BarChart<>(new CategoryAxis(), new NumberAxis());
                    perfChart.setTitle("Personel Tamamlanan Sipariş Performansı");
                    perfChart.setLegendVisible(false); perfChart.setAnimated(false); perfChart.setPrefHeight(240);
                    XYChart.Series<String, Number> s = new XYChart.Series<>();
                    for (EmployeeDto e : list) s.getData().add(new XYChart.Data<>(e.firstName() + " " + e.lastName(), e.completedOrders()));
                    perfChart.getData().add(s);

                    root.getChildren().addAll(hdr, tv, perfChart);
                    ScrollPane sc = new ScrollPane(root); sc.setFitToWidth(true);
                    setContent(sc);
                },
                err -> toastError("Personel Yüklenemedi", err)
        );
    }

    private void openNewEmployeeDialog() {
        Stage dlg = new Stage(); dlg.initOwner(stage); dlg.initModality(Modality.APPLICATION_MODAL);
        dlg.setTitle("Yeni Personel Hesabı Oluştur"); UiHelper.applyAppIcon(dlg);
        TextField u = new TextField(); u.setPromptText("Kullanıcı adı");
        PasswordField pw = new PasswordField(); pw.setPromptText("Şifre");
        TextField fn = new TextField(); fn.setPromptText("Ad");
        TextField ln = new TextField(); ln.setPromptText("Soyad");
        TextField em = new TextField(); em.setPromptText("E-posta");
        TextField ph = new TextField(); ph.setPromptText("Telefon");
        ComboBox<RoleName> roleBox = new ComboBox<>();
        roleBox.getItems().setAll(RoleName.WAITER, RoleName.KITCHEN, RoleName.ADMIN); roleBox.setValue(RoleName.WAITER);
        TextField title = new TextField("Servis Garsonu");
        TextField sal = new TextField("35000");
        Button save = new Button("✓ Personel Oluştur"); save.getStyleClass().add("btn-gold");
        save.setOnAction(e -> UiHelper.runAsync(
                () -> session.getApiClient().post("/api/v1/admin/employees",
                        new EmployeeCreateRequest(u.getText(), pw.getText(), fn.getText(), ln.getText(), em.getText(), ph.getText(),
                                roleBox.getValue(), null, title.getText(), roleBox.getValue() == RoleName.KITCHEN ? "Mutfak" : "Servis",
                                new BigDecimal(sal.getText()), LocalDate.now(), "Salon"),
                        new TypeReference<ApiResponse<EmployeeDto>>() {}),
                res -> { toastSuccess("Personel Oluşturuldu", res.username()); dlg.close(); showEmployees(); },
                err -> toastError("Hata", err)
        ));
        VBox box = new VBox(8, u, pw, fn, ln, em, ph, roleBox, title, sal, save);
        box.setPadding(new Insets(18));
        Scene sc = new Scene(box, 400, 480); ThemeManager.applyTheme(sc, session.isDarkTheme());
        dlg.setScene(sc); dlg.show();
    }

    // ==================== 10. VARDİYALAR ====================
    private void showShifts() {
        showLoading();
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/admin/shifts", new TypeReference<ApiResponse<List<ShiftDto>>>() {}),
                list -> {
                    VBox root = new VBox(12); root.setPadding(new Insets(18));
                    Label t = new Label("🕒 Personel Vardiya Takvimi"); t.getStyleClass().add("section-title");
                    TableView<ShiftDto> tv = new TableView<>(); tv.getItems().setAll(list);
                    tv.getColumns().addAll(List.of(
                            col("Tarih", s -> TurkishFormatters.formatDate(s.shiftDate())),
                            col("Personel", ShiftDto::employeeName),
                            col("Departman", ShiftDto::department),
                            col("Bölüm", ShiftDto::sectionName),
                            col("Saat", s -> TurkishFormatters.formatTime(s.startTime()) + " - " + TurkishFormatters.formatTime(s.endTime())),
                            col("Durum", ShiftDto::status)
                    ));
                    tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
                    VBox.setVgrow(tv, Priority.ALWAYS);
                    root.getChildren().addAll(t, tv);
                    setContent(root);
                },
                err -> toastError("Vardiyalar Yüklenemedi", err)
        );
    }

    // ==================== 11. MÜŞTERİLER ====================
    private void showCustomers() {
        showLoading();
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/admin/customers", new TypeReference<ApiResponse<List<CustomerSummaryDto>>>() {}),
                list -> {
                    VBox root = new VBox(12); root.setPadding(new Insets(18));
                    Label t = new Label("👥 Müşteri Listesi (" + list.size() + ")"); t.getStyleClass().add("section-title");
                    TableView<CustomerSummaryDto> tv = new TableView<>(); tv.getItems().setAll(list);
                    tv.getColumns().addAll(List.of(
                            col("Ad Soyad", CustomerSummaryDto::fullName),
                            col("Kullanıcı", CustomerSummaryDto::username),
                            col("Üyelik", CustomerSummaryDto::membershipLevel),
                            col("Puan", c -> c.availablePoints() + " / " + c.lifetimePoints()),
                            col("Sipariş", c -> String.valueOf(c.orderCount())),
                            col("Harcama", c -> TurkishFormatters.formatCurrency(c.totalSpent())),
                            col("Tür", c -> c.demo() ? "Demo Müşteri" : "Kayıtlı")
                    ));
                    tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
                    VBox.setVgrow(tv, Priority.ALWAYS);
                    root.getChildren().addAll(t, tv);
                    setContent(root);
                },
                err -> toastError("Müşteriler Yüklenemedi", err)
        );
    }

    // ==================== 12. DEĞERLENDİRMELER & YÖNETİCİ YANITI ====================
    private void showReviews() {
        showLoading();
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/reviews/restaurant", new TypeReference<ApiResponse<List<RestaurantReviewDto>>>() {}),
                restRevs -> {
                    VBox root = new VBox(14); root.setPadding(new Insets(18));
                    Label t = new Label("★ Müşteri Değerlendirmeleri & Yönetici Yanıtı"); t.getStyleClass().add("section-title");
                    root.getChildren().add(t);
                    for (RestaurantReviewDto r : restRevs.stream().limit(20).toList()) {
                        VBox card = new VBox(6); card.getStyleClass().add("lume-card"); card.setPadding(new Insets(12));
                        Label h = new Label("★ " + r.overallRating() + "/5 • " + r.customerDisplayName() + " • " + r.sectionName()
                                + " • " + TurkishFormatters.formatDateTime(r.createdAt()));
                        h.getStyleClass().add("gold-text");
                        Label cm = new Label(r.comment() != null ? r.comment() : ""); cm.setWrapText(true);
                        card.getChildren().addAll(h, cm);
                        if (r.adminReply() != null && !r.adminReply().isBlank()) {
                            Label rep = new Label("✓ Yanıtınız: " + r.adminReply()); rep.setStyle("-fx-font-style: italic;");
                            card.getChildren().add(rep);
                        } else {
                            TextField rf = new TextField(); rf.setPromptText("Müşteriye yönetici yanıtı yazın...");
                            Button rb = new Button("Yanıtla"); rb.getStyleClass().add("btn-gold");
                            rb.setOnAction(e -> UiHelper.runAsync(
                                    () -> session.getApiClient().post("/api/v1/reviews/restaurant/" + r.id() + "/reply",
                                            new AdminReplyRequest(rf.getText()), new TypeReference<ApiResponse<RestaurantReviewDto>>() {}),
                                    res -> { toastSuccess("Yanıt Gönderildi", ""); showReviews(); },
                                    err -> toastError("Hata", err)
                            ));
                            card.getChildren().add(new HBox(8, rf, rb));
                        }
                        root.getChildren().add(card);
                    }
                    ScrollPane sc = new ScrollPane(root); sc.setFitToWidth(true);
                    setContent(sc);
                },
                err -> toastError("Yorumlar Yüklenemedi", err)
        );
    }

    // ==================== 13. SADAKAT SİSTEMİ ====================
    private void showLoyaltyAdmin() {
        showLoading();
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/loyalty/rewards", new TypeReference<ApiResponse<List<RewardDto>>>() {}),
                rewards -> {
                    VBox root = new VBox(14); root.setPadding(new Insets(18));
                    Label t = new Label("✦ Lumé Privilege – Ödül ve Eşikler Yönetimi"); t.getStyleClass().add("section-title");
                    TableView<RewardDto> tv = new TableView<>(); tv.getItems().setAll(rewards);
                    tv.getColumns().addAll(List.of(col("Kod", RewardDto::code), col("Ödül", RewardDto::name),
                            col("Gerekli Puan", r -> String.valueOf(r.pointsRequired())), col("Tür", RewardDto::rewardType),
                            col("Durum", r -> r.active() ? "Aktif" : "Pasif")));
                    tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
                    root.getChildren().addAll(t, new Label("Puan kazanma kuralı (varsayılan 10 TL = 1 puan) Ayarlar sekmesinden değiştirilebilir."), tv);
                    setContent(root);
                },
                err -> toastError("Hata", err)
        );
    }

    // ==================== 14. KAMPANYALAR ====================
    private void showCampaigns() {
        showLoading();
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/campaigns", new TypeReference<ApiResponse<List<CampaignDto>>>() {}),
                list -> {
                    VBox root = new VBox(12); root.setPadding(new Insets(18));
                    Label t = new Label("🎁 Kampanya Yönetimi"); t.getStyleClass().add("section-title");
                    TextField code = new TextField(); code.setPromptText("KOD (ör. YAZ20)");
                    TextField name = new TextField(); name.setPromptText("Kampanya Adı");
                    ComboBox<CampaignType> type = new ComboBox<>(); type.getItems().setAll(CampaignType.values()); type.setValue(CampaignType.PERCENTAGE);
                    TextField val = new TextField("15"); val.setPrefWidth(70);
                    Button add = new Button("+ Kampanya Oluştur"); add.getStyleClass().add("btn-gold");
                    add.setOnAction(e -> UiHelper.runAsync(
                            () -> session.getApiClient().post("/api/v1/campaigns",
                                    new CampaignDto(null, code.getText(), name.getText(), name.getText(), type.getValue(),
                                            new BigDecimal(val.getText()), BigDecimal.valueOf(200), BigDecimal.valueOf(250),
                                            LocalDateTime.now(), LocalDateTime.now().plusMonths(2), null, null, null, 200, 0, false, true),
                                    new TypeReference<ApiResponse<CampaignDto>>() {}),
                            r -> { toastSuccess("Kampanya Oluşturuldu", r.name()); showCampaigns(); },
                            err -> toastError("Hata", err)
                    ));
                    TableView<CampaignDto> tv = new TableView<>(); tv.getItems().setAll(list);
                    tv.getColumns().addAll(List.of(col("Kod", CampaignDto::code), col("Ad", CampaignDto::name),
                            col("Tür", c -> c.campaignType().getLabel()), col("Değer", c -> c.discountValue().toPlainString()),
                            col("Kullanım", c -> c.usageCount() + "/" + (c.usageLimit() != null ? c.usageLimit() : "∞")),
                            col("Durum", c -> c.active() ? "Aktif" : "Pasif")));
                    tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
                    VBox.setVgrow(tv, Priority.ALWAYS);
                    root.getChildren().addAll(t, new HBox(8, code, name, type, val, add), tv);
                    setContent(root);
                },
                err -> toastError("Kampanyalar Yüklenemedi", err)
        );
    }

    // ==================== 15. GELİR VE GİDERLER ====================
    private void showFinance() {
        showLoading();
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/admin/finance/summary", new TypeReference<ApiResponse<FinanceSummaryDto>>() {}),
                fin -> UiHelper.runAsync(
                        () -> session.getApiClient().get("/api/v1/admin/finance/expenses", new TypeReference<ApiResponse<List<ExpenseDto>>>() {}),
                        expenses -> {
                            VBox root = new VBox(14); root.setPadding(new Insets(18));
                            Label t = new Label("💰 Gelir ve Gider Yönetimi (Bu Ay)"); t.getStyleClass().add("section-title");
                            FlowPane cards = new FlowPane(12, 12,
                                    kpiCard("Satış Geliri", TurkishFormatters.formatCurrency(fin.salesRevenue()), null),
                                    kpiCard("Diğer Gelirler", TurkishFormatters.formatCurrency(fin.otherIncomeTotal()), null),
                                    kpiCard("Toplam Gider", TurkishFormatters.formatCurrency(fin.totalExpenses()), null),
                                    kpiCard("Net Kâr*", TurkishFormatters.formatCurrency(fin.netProfit()), null));
                            Label disc = new Label("* " + fin.profitDisclaimer()); disc.getStyleClass().add("subtitle-text");

                            ComboBox<ExpenseCategory> cat = new ComboBox<>(); cat.getItems().setAll(ExpenseCategory.values()); cat.setValue(ExpenseCategory.OTHER);
                            TextField titleF = new TextField(); titleF.setPromptText("Gider açıklaması");
                            TextField amtF = new TextField(); amtF.setPromptText("Tutar (TL)"); amtF.setPrefWidth(100);
                            Button addExp = new Button("+ Gider Ekle"); addExp.getStyleClass().add("btn-danger");
                            addExp.setOnAction(e -> UiHelper.runAsync(
                                    () -> session.getApiClient().post("/api/v1/admin/finance/expenses",
                                            new ExpenseSaveRequest(null, cat.getValue(), titleF.getText(), new BigDecimal(amtF.getText()), LocalDate.now(), null, null, ""),
                                            new TypeReference<ApiResponse<ExpenseDto>>() {}),
                                    r -> { toastSuccess("Gider Eklendi", r.title()); showFinance(); },
                                    err -> toastError("Hata", err)
                            ));

                            TableView<ExpenseDto> tv = new TableView<>(); tv.getItems().setAll(expenses);
                            tv.getColumns().addAll(List.of(col("Tarih", e -> TurkishFormatters.formatDate(e.expenseDate())),
                                    col("Kategori", ExpenseDto::categoryLabel), col("Açıklama", ExpenseDto::title),
                                    col("Tutar", e -> TurkishFormatters.formatCurrency(e.amount())), col("Kaydeden", ExpenseDto::recordedBy)));
                            tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
                            VBox.setVgrow(tv, Priority.ALWAYS);

                            root.getChildren().addAll(t, cards, disc, new HBox(10, cat, titleF, amtF, addExp), tv);
                            setContent(root);
                        },
                        err -> toastError("Giderler Yüklenemedi", err)
                ),
                err -> toastError("Finans Özeti Yüklenemedi", err)
        );
    }

    // ==================== 16. 28 İSTATİSTİK VE GRAFİKLER ====================
    private void showAnalytics(LocalDate from, LocalDate to) {
        showLoading();
        String url = "/api/v1/admin/analytics?from=" + from + "&to=" + to;
        UiHelper.runAsync(
                () -> session.getApiClient().get(url, new TypeReference<ApiResponse<AnalyticsBundleDto>>() {}),
                bundle -> {
                    VBox view = AdminAnalyticsView.build(bundle, from, to, this::showAnalytics);
                    ScrollPane sc = new ScrollPane(view); sc.setFitToWidth(true);
                    setContent(sc);
                },
                err -> toastError("İstatistikler Yüklenemedi", err)
        );
    }

    // ==================== 17. 15 PDF & EXCEL RAPOR (FILECHOOSER + AÇ) ====================
    private void showReports() {
        VBox root = new VBox(16); root.setPadding(new Insets(18));
        Label t = new Label("📄 Profesyonel PDF ve Excel Raporlama Merkezi (15 Rapor)");
        t.getStyleClass().add("section-title");

        DatePicker dpFrom = new DatePicker(LocalDate.now().minusMonths(6));
        DatePicker dpTo = new DatePicker(LocalDate.now());
        HBox range = new HBox(10, new Label("Başlangıç:"), dpFrom, new Label("Bitiş:"), dpTo);
        range.setAlignment(Pos.CENTER_LEFT);

        FlowPane grid = new FlowPane(12, 12);
        for (ReportType rt : ReportType.values()) {
            VBox card = new VBox(10); card.getStyleClass().add("lume-card"); card.setPadding(new Insets(14)); card.setPrefWidth(295);
            Label name = new Label(rt.getTurkishTitle()); name.getStyleClass().add("card-title"); name.setWrapText(true);
            Button pdfBtn = new Button("📕 PDF Kaydet"); pdfBtn.getStyleClass().add("btn-gold");
            Button xlsBtn = new Button("📗 Excel Kaydet"); xlsBtn.getStyleClass().add("btn-emerald");

            pdfBtn.setOnAction(e -> downloadReport(rt, "pdf", dpFrom.getValue(), dpTo.getValue()));
            xlsBtn.setOnAction(e -> downloadReport(rt, "excel", dpFrom.getValue(), dpTo.getValue()));

            card.getChildren().addAll(name, new HBox(10, pdfBtn, xlsBtn));
            grid.getChildren().add(card);
        }

        root.getChildren().addAll(t, range, grid);
        ScrollPane sc = new ScrollPane(root); sc.setFitToWidth(true);
        setContent(sc);
    }

    private void downloadReport(ReportType rt, String fmt, LocalDate from, LocalDate to) {
        String ext = "pdf".equals(fmt) ? "pdf" : "xlsx";
        FileChooser fc = new FileChooser();
        fc.setTitle(rt.getTurkishTitle() + " Kaydet");
        fc.setInitialFileName("Lume_" + rt.name().toLowerCase() + "." + ext);
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(ext.toUpperCase() + " Dosyası", "*." + ext));
        File dest = fc.showSaveDialog(stage);
        if (dest == null) return;

        String url = "/api/v1/reports/" + rt.name() + "/" + fmt + "?from=" + from + "&to=" + to;
        UiHelper.runAsync(
                () -> session.getApiClient().getBytes(url),
                bytes -> {
                    try {
                        Files.write(dest.toPath(), bytes);
                        toastSuccess("Rapor Oluşturuldu", dest.getName() + " kaydedildi.");
                        Alert ask = new Alert(Alert.AlertType.CONFIRMATION,
                                "Rapor kaydedildi:\n" + dest.getAbsolutePath() + "\n\nVarsayılan uygulamayla şimdi açılsın mı?",
                                ButtonType.YES, ButtonType.NO);
                        ask.setTitle("Rapor Hazır");
                        ask.showAndWait().ifPresent(bt -> {
                            if (bt == ButtonType.YES) {
                                UiHelper.openFileExternally(dest);
                            }
                        });
                    } catch (Exception ex) { toastError("Dosya Yazılamadı", ex); }
                },
                err -> toastError("Rapor Hatası", err)
        );
    }

    // ==================== 18. AYARLAR ====================
    private void showSettings() {
        showLoading();
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/admin/settings", new TypeReference<ApiResponse<Map<String, String>>>() {}),
                settings -> {
                    VBox root = new VBox(12); root.setPadding(new Insets(18));
                    Label t = new Label("⚙ Restoran Ayarları (Çalışma Saatleri, Demo İletişim, Sadakat Kuralları)");
                    t.getStyleClass().add("section-title");

                    Map<String, TextField> fields = new LinkedHashMap<>();
                    GridPane gp = new GridPane(); gp.setHgap(14); gp.setVgap(10);
                    int r = 0;
                    for (var entry : settings.entrySet()) {
                        TextField tf = new TextField(entry.getValue());
                        tf.setPrefWidth(420);
                        fields.put(entry.getKey(), tf);
                        gp.addRow(r++, new Label(entry.getKey()), tf);
                    }
                    Button save = new Button("✓ Ayarları Kaydet"); save.getStyleClass().addAll("btn-gold", "btn-large-touch");
                    save.setOnAction(e -> {
                        Map<String, String> payload = new LinkedHashMap<>();
                        fields.forEach((k, tf) -> payload.put(k, tf.getText()));
                        UiHelper.runAsync(
                                () -> session.getApiClient().put("/api/v1/admin/settings", payload,
                                        new TypeReference<ApiResponse<Map<String, String>>>() {}),
                                res -> toastSuccess("Ayarlar Kaydedildi", "Tüm ekranlar yeni ayarlarla güncellendi."),
                                err -> toastError("Hata", err)
                        );
                    });

                    VBox card = new VBox(14, gp, save);
                    card.getStyleClass().add("lume-card"); card.setPadding(new Insets(18));
                    root.getChildren().addAll(t, card);
                    ScrollPane sc = new ScrollPane(root); sc.setFitToWidth(true);
                    setContent(sc);
                },
                err -> toastError("Ayarlar Yüklenemedi", err)
        );
    }

    private <T> TableColumn<T, String> col(String title, java.util.function.Function<T, String> fn) {
        TableColumn<T, String> c = new TableColumn<>(title);
        c.setCellValueFactory(d -> new SimpleStringProperty(fn.apply(d.getValue())));
        return c;
    }
}
