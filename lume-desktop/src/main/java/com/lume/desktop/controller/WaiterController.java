package com.lume.desktop.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.lume.common.dto.ApiResponse;
import com.lume.common.dto.MenuDtos.ProductDto;
import com.lume.common.dto.OperationsDtos.RealtimeEventDto;
import com.lume.common.dto.OrderDtos.*;
import com.lume.common.dto.TableDtos.*;
import com.lume.common.enums.DomainEnums.*;
import com.lume.common.enums.OrderStatus;
import com.lume.common.enums.TableStatus;
import com.lume.common.utility.TurkishFormatters;
import com.lume.desktop.component.InteractiveFloorPlanPane;
import com.lume.desktop.ui.ThemeManager;
import com.lume.desktop.ui.UiHelper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Garson Paneli: 30 masalık Salon/Bahçe/Teras görsel yerleşimi, garson çağırma & hesap isteme,
 * hazır yemek servis onayı, sipariş alma, masa taşıma/birleştirme ve hesap bölüştürme/ödeme kaydı.
 */
public class WaiterController extends AbstractPanelController {

    private String currentSection = "SALON";
    private TableDto selectedTable;
    private List<TableDto> allTables = List.of();
    private final InteractiveFloorPlanPane floorPlan = new InteractiveFloorPlanPane();
    private final VBox tableDetailBox = new VBox(10);

    @Override
    protected void setupNavigation() {
        addNavItem("tables", "🗺 Masa Planı (30 Masa)", this::showFloorPlanView);
        addNavItem("calls", "🔔 Garson & Hesap Çağrıları", this::showWaiterCallsView);
        addNavItem("ready", "🍽 Servise Hazır & Siparişler", this::showOrdersView);
        addNavItem("notifs", "📨 Bildirim Merkezi", this::openNotificationCenter);
    }

    @Override
    protected void onPanelReady() {
        selectNav("tables");
    }

    @Override
    protected void onRealtimeUpdate(RealtimeEventDto event) {
        String active = getActiveNavKey();
        if ("tables".equals(active)) loadTables();
        else if ("calls".equals(active)) showWaiterCallsView();
        else if ("ready".equals(active)) showOrdersView();
    }

    private void showFloorPlanView() {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(14));

        // Bölüm seçici & Durum göstergesi
        HBox topBar = new HBox(10);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(0, 0, 12, 0));

        Button bSalon = new Button("🏛 Salon (12)");
        Button bBahce = new Button("🌿 Bahçe (10)");
        Button bTeras = new Button("🌅 Teras (8)");
        for (Button b : List.of(bSalon, bBahce, bTeras)) b.getStyleClass().addAll("btn-outline", "btn-large-touch");

        bSalon.setOnAction(e -> { currentSection = "SALON"; renderCurrentSection(); });
        bBahce.setOnAction(e -> { currentSection = "BAHCE"; renderCurrentSection(); });
        bTeras.setOnAction(e -> { currentSection = "TERAS"; renderCurrentSection(); });

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        Label legend = new Label("● Yeşil: Boş   ● Kırmızı: Dolu   ● Sarı: Rezerve   ● Mavi: Temizleniyor");
        legend.getStyleClass().add("subtitle-text");

        Button refresh = new Button("↻ Yenile");
        refresh.getStyleClass().add("btn-gold");
        refresh.setOnAction(e -> loadTables());

        topBar.getChildren().addAll(bSalon, bBahce, bTeras, sp, legend, refresh);
        root.setTop(topBar);

        floorPlan.setDragEnabled(false);
        floorPlan.setOnTableSelected(t -> {
            selectedTable = t;
            renderCurrentSection();
            renderTableDetails(t);
        });

        ScrollPane planScroll = new ScrollPane(floorPlan);
        planScroll.setPannable(true);
        root.setCenter(planScroll);

        tableDetailBox.setPrefWidth(340);
        tableDetailBox.setPadding(new Insets(14));
        tableDetailBox.getStyleClass().add("lume-card");
        ScrollPane detScroll = new ScrollPane(tableDetailBox);
        detScroll.setFitToWidth(true);
        detScroll.setPrefWidth(356);
        BorderPane.setMargin(detScroll, new Insets(0, 0, 0, 12));
        root.setRight(detScroll);

        setContent(root);
        loadTables();
    }

    private void loadTables() {
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/tables",
                        new TypeReference<ApiResponse<List<TableDto>>>() {}),
                tables -> {
                    this.allTables = tables;
                    if (selectedTable != null) {
                        selectedTable = tables.stream().filter(t -> t.id().equals(selectedTable.id())).findFirst().orElse(null);
                    }
                    renderCurrentSection();
                    if (selectedTable != null) {
                        renderTableDetails(selectedTable);
                    } else {
                        tableDetailBox.getChildren().setAll(new Label("İşlem yapmak için haritadan bir masaya tıklayın."));
                    }
                },
                err -> toastError("Masalar Yüklenemedi", err)
        );
    }

    private void renderCurrentSection() {
        List<TableDto> filtered = allTables.stream()
                .filter(t -> currentSection.equalsIgnoreCase(t.sectionCode())).toList();
        floorPlan.render(currentSection, filtered, selectedTable != null ? selectedTable.id() : null);
    }

    private void renderTableDetails(TableDto t) {
        tableDetailBox.getChildren().clear();
        Label hdr = new Label("Masa " + t.tableCode() + " • " + t.sectionName());
        hdr.getStyleClass().add("section-title");

        Label statusBadge = new Label(t.status().getTurkishLabel());
        statusBadge.setStyle("-fx-background-color: " + t.status().getColorHex()
                + "; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 4 12 4 12; -fx-background-radius: 16;");

        VBox info = new VBox(5,
                new Label("Kapasite: " + t.capacity() + " kişilik"),
                new Label("Müşteri Sayısı: " + (t.currentGuestCount() != null ? t.currentGuestCount() : "-")),
                new Label("Açılış Saati: " + (t.openedAt() != null ? TurkishFormatters.formatTime(t.openedAt().toLocalTime()) : "-")),
                new Label("Doluluk Süresi: " + (t.occupiedMinutes() != null ? t.occupiedMinutes() + " dk" : "-")),
                new Label("Aktif Sipariş: " + t.activeOrderCount()),
                new Label("Kalan Hesap: " + TurkishFormatters.formatCurrency(t.currentBillTotal())),
                new Label("Sorumlu Garson: " + t.assignedWaiterName()),
                new Label("Rezervasyon: " + (t.activeReservationInfo() != null ? t.activeReservationInfo() : "Yok"))
        );

        // Büyük, kolay kullanılabilir garson aksiyon butonları
        Button openBtn = new Button("✓ Masa Aç");
        openBtn.getStyleClass().addAll("btn-emerald", "btn-large-touch");
        openBtn.setMaxWidth(Double.MAX_VALUE);
        openBtn.setOnAction(e -> UiHelper.runAsync(
                () -> session.getApiClient().post("/api/v1/tables/" + t.id() + "/open",
                        new TableOpenRequest(Math.min(2, t.capacity()), null, session.getAuth().employeeId(), "Garson açtı"),
                        new TypeReference<ApiResponse<TableDto>>() {}),
                res -> { toastSuccess("Masa Açıldı", t.tableCode()); loadTables(); },
                err -> toastError("Hata", err)
        ));

        Button addOrderBtn = new Button("🍽 Sipariş Ekle");
        addOrderBtn.getStyleClass().addAll("btn-gold", "btn-large-touch");
        addOrderBtn.setMaxWidth(Double.MAX_VALUE);
        addOrderBtn.setOnAction(e -> openQuickOrderDialog(t));

        Button billBtn = new Button("💳 Hesap & Ödeme / Bölüştür");
        billBtn.getStyleClass().addAll("btn-emerald", "btn-large-touch");
        billBtn.setMaxWidth(Double.MAX_VALUE);
        billBtn.setOnAction(e -> openBillingModal(t));

        Button cleanBtn = new Button("✦ Temiz / Boş Yap");
        cleanBtn.getStyleClass().add("btn-outline");
        cleanBtn.setMaxWidth(Double.MAX_VALUE);
        cleanBtn.setOnAction(e -> UiHelper.runAsync(
                () -> session.getApiClient().put("/api/v1/tables/" + t.id() + "/status?status="
                                + (t.status() == TableStatus.CLEANING ? "AVAILABLE" : "CLEANING"),
                        null, new TypeReference<ApiResponse<TableDto>>() {}),
                res -> { toastSuccess("Güncellendi", t.tableCode() + " -> " + res.status().getTurkishLabel()); loadTables(); },
                err -> toastError("Hata", err)
        ));

        Button transferBtn = new Button("⇄ Masa Değiştir");
        transferBtn.getStyleClass().add("btn-outline");
        transferBtn.setMaxWidth(Double.MAX_VALUE);
        transferBtn.setOnAction(e -> openTransferDialog(t));

        Button mergeBtn = new Button("⊞ Masa Birleştir");
        mergeBtn.getStyleClass().add("btn-outline");
        mergeBtn.setMaxWidth(Double.MAX_VALUE);
        mergeBtn.setOnAction(e -> openMergeDialog(t));

        Button closeBtn = new Button("✕ Masayı Kapat");
        closeBtn.getStyleClass().add("btn-danger");
        closeBtn.setMaxWidth(Double.MAX_VALUE);
        closeBtn.setOnAction(e -> UiHelper.runAsync(
                () -> session.getApiClient().post("/api/v1/tables/" + t.id() + "/close", null,
                        new TypeReference<ApiResponse<TableDto>>() {}),
                res -> { toastSuccess("Masa Kapatıldı", t.tableCode() + " temizlik modunda."); loadTables(); },
                err -> toastError("Masa Kapatılamadı", err)
        ));

        tableDetailBox.getChildren().addAll(hdr, statusBadge, new Separator(), info, new Separator(),
                openBtn, addOrderBtn, billBtn, transferBtn, mergeBtn, cleanBtn, closeBtn);
    }

    private void openQuickOrderDialog(TableDto table) {
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/menu/products",
                        new TypeReference<ApiResponse<List<ProductDto>>>() {}),
                products -> {
                    Stage dlg = new Stage();
                    dlg.initOwner(stage);
                    dlg.initModality(Modality.APPLICATION_MODAL);
                    dlg.setTitle("Hızlı Sipariş Ekle – Masa " + table.tableCode());
                    UiHelper.applyAppIcon(dlg);

                    ComboBox<ProductDto> prodBox = new ComboBox<>();
                    prodBox.getItems().setAll(products.stream().filter(ProductDto::available).toList());
                    prodBox.setCellFactory(lv -> new ListCell<>() {
                        @Override protected void updateItem(ProductDto p, boolean empty) {
                            super.updateItem(p, empty);
                            setText(empty || p == null ? "" : p.name() + " (" + TurkishFormatters.formatCurrencyCompact(p.price()) + ")");
                        }
                    });
                    prodBox.setButtonCell(prodBox.getCellFactory().call(null));
                    if (!prodBox.getItems().isEmpty()) prodBox.getSelectionModel().selectFirst();

                    Spinner<Integer> qtySpin = new Spinner<>(1, 15, 1);
                    TextField noteField = new TextField();
                    noteField.setPromptText("Mutfak notu...");

                    Button sendBtn = new Button("✓ Siparişi Mutfağa Gönder");
                    sendBtn.getStyleClass().addAll("btn-gold", "btn-large-touch");
                    sendBtn.setOnAction(e -> {
                        ProductDto p = prodBox.getValue();
                        if (p == null) return;
                        CreateOrderRequest req = new CreateOrderRequest(table.id(), null, 0, noteField.getText(),
                                List.of(new CreateOrderItemRequest(p.id(), null, qtySpin.getValue(), null, List.of(), noteField.getText())));
                        UiHelper.runAsync(
                                () -> session.getApiClient().post("/api/v1/orders", req,
                                        new TypeReference<ApiResponse<OrderDto>>() {}),
                                ord -> {
                                    toastSuccess("Sipariş Alındı", ord.orderNumber() + " mutfağa iletildi.");
                                    dlg.close();
                                    loadTables();
                                },
                                err -> toastError("Sipariş Hatası", err)
                        );
                    });

                    VBox box = new VBox(12, new Label("Masa: " + table.tableCode() + " (" + table.sectionName() + ")"),
                            new Label("Ürün Seçin:"), prodBox, new Label("Adet:"), qtySpin,
                            new Label("Not:"), noteField, sendBtn);
                    box.setPadding(new Insets(20));
                    Scene sc = new Scene(box, 420, 340);
                    ThemeManager.applyTheme(sc, session.isDarkTheme());
                    dlg.setScene(sc);
                    dlg.show();
                },
                err -> toastError("Menü Yüklenemedi", err)
        );
    }

    private void openBillingModal(TableDto table) {
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/tables/" + table.id() + "/orders",
                        new TypeReference<ApiResponse<List<OrderDto>>>() {}),
                orders -> {
                    List<OrderDto> unpaid = orders.stream()
                            .filter(o -> o.remainingAmount().compareTo(BigDecimal.ZERO) > 0).toList();
                    if (unpaid.isEmpty()) {
                        toastInfo("Hesap Kapalı", table.tableCode() + " masasında ödenmemiş sipariş bulunmuyor.");
                        return;
                    }
                    OrderDto target = unpaid.get(0);

                    Stage dlg = new Stage();
                    dlg.initOwner(stage);
                    dlg.initModality(Modality.APPLICATION_MODAL);
                    dlg.setTitle("Hesap & Ödeme – Masa " + table.tableCode() + " (" + target.orderNumber() + ")");
                    UiHelper.applyAppIcon(dlg);

                    VBox box = new VBox(12);
                    box.setPadding(new Insets(20));

                    Label head = new Label("Sipariş " + target.orderNumber()
                            + " • Toplam: " + TurkishFormatters.formatCurrency(target.totalAmount())
                            + " • Ödenen: " + TurkishFormatters.formatCurrency(target.paidAmount())
                            + " • Kalan: " + TurkishFormatters.formatCurrency(target.remainingAmount()));
                    head.setWrapText(true);
                    head.getStyleClass().add("card-title");

                    // Ürün listesi (Ürün bazlı bölüştürme checkboxları)
                    VBox itemChecksBox = new VBox(5);
                    List<CheckBox> itemChecks = new ArrayList<>();
                    for (OrderItemDto oi : target.items()) {
                        CheckBox cb = new CheckBox(oi.quantity() + "x " + oi.itemName() + " – " + TurkishFormatters.formatCurrency(oi.lineTotal()));
                        cb.setUserData(oi);
                        itemChecks.add(cb);
                        itemChecksBox.getChildren().add(cb);
                    }

                    ComboBox<PaymentMethod> methodBox = new ComboBox<>();
                    methodBox.getItems().setAll(PaymentMethod.CASH, PaymentMethod.CARD);
                    methodBox.setValue(PaymentMethod.CARD);

                    ComboBox<SplitMode> splitBox = new ComboBox<>();
                    splitBox.getItems().setAll(SplitMode.FULL, SplitMode.BY_PERSON, SplitMode.BY_ITEM, SplitMode.PARTIAL);
                    splitBox.setValue(SplitMode.FULL);

                    Spinner<Integer> personSpin = new Spinner<>(1, 12, 2);
                    TextField amountField = new TextField(target.remainingAmount().toPlainString());
                    TextField discountField = new TextField("0");
                    TextField payerField = new TextField("Misafir 1");

                    Runnable syncAmount = () -> {
                        SplitMode sm = splitBox.getValue();
                        if (sm == SplitMode.FULL) {
                            amountField.setText(target.remainingAmount().toPlainString());
                        } else if (sm == SplitMode.BY_PERSON) {
                            BigDecimal part = target.remainingAmount()
                                    .divide(BigDecimal.valueOf(personSpin.getValue()), 2, RoundingMode.HALF_UP);
                            amountField.setText(part.toPlainString());
                        } else if (sm == SplitMode.BY_ITEM) {
                            BigDecimal sum = itemChecks.stream().filter(CheckBox::isSelected)
                                    .map(cb -> ((OrderItemDto) cb.getUserData()).lineTotal())
                                    .reduce(BigDecimal.ZERO, BigDecimal::add);
                            amountField.setText(sum.toPlainString());
                        }
                    };
                    splitBox.setOnAction(e -> syncAmount.run());
                    personSpin.valueProperty().addListener((o, ov, nv) -> syncAmount.run());
                    itemChecks.forEach(cb -> cb.setOnAction(e -> {
                        if (splitBox.getValue() == SplitMode.BY_ITEM) syncAmount.run();
                    }));

                    Label simNote = new Label("ℹ Kart ödemesi güvenli simülasyon kaydıdır; gerçek kart verisi toplanmaz.");
                    simNote.getStyleClass().add("subtitle-text");

                    Button payBtn = new Button("✓ Ödemeyi Kaydet");
                    payBtn.getStyleClass().addAll("btn-gold", "btn-large-touch");
                    payBtn.setOnAction(e -> {
                        try {
                            BigDecimal amt = new BigDecimal(amountField.getText().replace(",", ".").trim());
                            BigDecimal disc = new BigDecimal(discountField.getText().replace(",", ".").trim());
                            List<Long> selIds = itemChecks.stream().filter(CheckBox::isSelected)
                                    .map(cb -> ((OrderItemDto) cb.getUserData()).id()).toList();
                            PaymentRequest pr = new PaymentRequest(
                                    target.id(), "UI-" + target.id() + "-" + UUID.randomUUID().toString().substring(0, 8),
                                    methodBox.getValue(), splitBox.getValue(),
                                    splitBox.getValue() == SplitMode.BY_PERSON ? personSpin.getValue() : 1,
                                    amt, disc, 0, selIds.isEmpty() ? null : selIds,
                                    payerField.getText(), "Garson tahsilatı"
                            );
                            UiHelper.runAsync(
                                    () -> session.getApiClient().post("/api/v1/payments", pr,
                                            new TypeReference<ApiResponse<PaymentDto>>() {}),
                                    pay -> {
                                        toastSuccess("Ödeme Kaydedildi", pay.paymentNumber() + " • " + TurkishFormatters.formatCurrency(pay.amount()));
                                        dlg.close();
                                        loadTables();
                                    },
                                    err -> toastError("Ödeme Hatası", err)
                            );
                        } catch (Exception ex) {
                            toastErrorMsg("Geçersiz Tutar", "Lütfen geçerli bir sayı giriniz.");
                        }
                    });

                    box.getChildren().addAll(head, new Label("Sipariş Kalemleri (Ürün bazlı bölme için seçin):"),
                            itemChecksBox, new Separator(),
                            new HBox(10, new Label("Ödeme Yöntemi:"), methodBox, new Label("Bölüştürme:"), splitBox),
                            new HBox(10, new Label("Kişi Sayısı:"), personSpin, new Label("Ödeyen:"), payerField),
                            new HBox(10, new Label("Tutar (TL):"), amountField, new Label("Ek İndirim (TL):"), discountField),
                            simNote, payBtn);

                    ScrollPane sp = new ScrollPane(box);
                    sp.setFitToWidth(true);
                    Scene sc = new Scene(sp, 620, 560);
                    ThemeManager.applyTheme(sc, session.isDarkTheme());
                    dlg.setScene(sc);
                    dlg.show();
                },
                err -> toastError("Hesap Yüklenemedi", err)
        );
    }

    private void openTransferDialog(TableDto source) {
        List<TableDto> free = allTables.stream()
                .filter(t -> t.status() == TableStatus.AVAILABLE && !t.id().equals(source.id())).toList();
        if (free.isEmpty()) { toastInfo("Boş Masa Yok", "Taşınabilecek boş masa bulunmuyor."); return; }
        ChoiceDialog<TableDto> cd = new ChoiceDialog<>(free.get(0), free);
        cd.setTitle("Masa Değiştir");
        cd.setHeaderText(source.tableCode() + " masasını taşımak istediğiniz boş masayı seçin:");
        cd.showAndWait().ifPresent(target -> UiHelper.runAsync(
                () -> session.getApiClient().post("/api/v1/tables/" + source.id() + "/transfer",
                        new TableTransferRequest(target.id()), new TypeReference<ApiResponse<TableDto>>() {}),
                res -> { toastSuccess("Masa Taşındı", source.tableCode() + " -> " + target.tableCode()); loadTables(); },
                err -> toastError("Taşıma Hatası", err)
        ));
    }

    private void openMergeDialog(TableDto parent) {
        List<TableDto> candidates = allTables.stream()
                .filter(t -> t.sectionCode().equals(parent.sectionCode()) && !t.id().equals(parent.id())).toList();
        if (candidates.isEmpty()) return;
        ChoiceDialog<TableDto> cd = new ChoiceDialog<>(candidates.get(0), candidates);
        cd.setTitle("Masa Birleştir");
        cd.setHeaderText(parent.tableCode() + " ile birleştirilecek masayı seçin:");
        cd.showAndWait().ifPresent(child -> UiHelper.runAsync(
                () -> session.getApiClient().post("/api/v1/tables/" + parent.id() + "/merge",
                        new TableMergeRequest(List.of(child.id())), new TypeReference<ApiResponse<TableDto>>() {}),
                res -> { toastSuccess("Birleştirildi", parent.tableCode() + " + " + child.tableCode()); loadTables(); },
                err -> toastError("Birleştirme Hatası", err)
        ));
    }

    private void showWaiterCallsView() {
        showLoading();
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/waiter-calls/active",
                        new TypeReference<ApiResponse<List<WaiterCallDto>>>() {}),
                calls -> {
                    VBox root = new VBox(12);
                    root.setPadding(new Insets(18));
                    HBox hdr = new HBox(12, new Label("🔔 Aktif Garson & Hesap Çağrıları"));
                    ((Label) hdr.getChildren().get(0)).getStyleClass().add("section-title");
                    Button ref = new Button("↻ Yenile");
                    ref.getStyleClass().add("btn-gold");
                    ref.setOnAction(e -> showWaiterCallsView());
                    hdr.getChildren().addAll(new Region(), ref);
                    HBox.setHgrow(hdr.getChildren().get(1), Priority.ALWAYS);
                    root.getChildren().add(hdr);

                    if (calls.isEmpty()) {
                        root.getChildren().add(new Label("Şu anda bekleyen garson veya hesap çağrısı yok."));
                    }
                    for (WaiterCallDto c : calls) {
                        HBox card = new HBox(14);
                        card.getStyleClass().add("lume-card");
                        card.setPadding(new Insets(14));
                        card.setAlignment(Pos.CENTER_LEFT);

                        VBox info = new VBox(4,
                                new Label((c.callType() == WaiterCallType.BILL ? "💳 HESAP İSTEĞİ" : "🔔 GARSON ÇAĞRISI")
                                        + " • " + c.sectionName() + " / Masa " + c.tableCode()),
                                new Label(c.message() + " (" + c.customerName() + ") • " + TurkishFormatters.formatTime(c.createdAt().toLocalTime()))
                        );
                        ((Label) info.getChildren().get(0)).getStyleClass().add("card-title");
                        Region sp = new Region();
                        HBox.setHgrow(sp, Priority.ALWAYS);

                        Button acceptBtn = new Button("✓ Kabul Et");
                        acceptBtn.getStyleClass().addAll("btn-gold", "btn-large-touch");
                        acceptBtn.setDisable(c.status() == WaiterCallStatus.ACCEPTED);
                        acceptBtn.setOnAction(e -> UiHelper.runAsync(
                                () -> session.getApiClient().put("/api/v1/waiter-calls/" + c.id() + "/accept", null,
                                        new TypeReference<ApiResponse<WaiterCallDto>>() {}),
                                r -> { toastSuccess("Çağrı Kabul Edildi", "Müşteriye bilgi gönderildi."); showWaiterCallsView(); },
                                err -> toastError("Hata", err)
                        ));

                        Button doneBtn = new Button("✓ Tamamlandı");
                        doneBtn.getStyleClass().addAll("btn-emerald", "btn-large-touch");
                        doneBtn.setOnAction(e -> UiHelper.runAsync(
                                () -> session.getApiClient().put("/api/v1/waiter-calls/" + c.id() + "/resolve", null,
                                        new TypeReference<ApiResponse<WaiterCallDto>>() {}),
                                r -> { toastSuccess("Tamamlandı", c.tableCode()); showWaiterCallsView(); },
                                err -> toastError("Hata", err)
                        ));

                        card.getChildren().addAll(info, sp, acceptBtn, doneBtn);
                        root.getChildren().add(card);
                    }
                    ScrollPane sc = new ScrollPane(root);
                    sc.setFitToWidth(true);
                    setContent(sc);
                },
                err -> toastError("Çağrılar Yüklenemedi", err)
        );
    }

    private void showOrdersView() {
        showLoading();
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/orders",
                        new TypeReference<ApiResponse<List<OrderDto>>>() {}),
                orders -> {
                    VBox root = new VBox(12);
                    root.setPadding(new Insets(18));
                    Label title = new Label("🍽 Aktif & Servise Hazır Siparişler");
                    title.getStyleClass().add("section-title");
                    root.getChildren().add(title);

                    for (OrderDto o : orders.stream().limit(35).toList()) {
                        HBox card = new HBox(14);
                        card.getStyleClass().add("lume-card");
                        card.setPadding(new Insets(14));
                        card.setAlignment(Pos.CENTER_LEFT);

                        VBox info = new VBox(4,
                                new Label(o.orderNumber() + " • " + o.sectionName() + " / Masa " + o.tableCode()
                                        + " • " + TurkishFormatters.formatCurrency(o.totalAmount())),
                                new Label("Durum: " + o.statusLabel() + " • Kalan: " + TurkishFormatters.formatCurrency(o.remainingAmount()))
                        );
                        ((Label) info.getChildren().get(0)).getStyleClass().add("card-title");
                        Region sp = new Region();
                        HBox.setHgrow(sp, Priority.ALWAYS);

                        HBox btns = new HBox(8);
                        if (o.status() == OrderStatus.READY) {
                            Button pickup = new Button("🍽 Teslim Aldım");
                            pickup.getStyleClass().addAll("btn-gold", "btn-large-touch");
                            pickup.setOnAction(e -> updateOrderStatus(o.id(), OrderStatus.PICKED_UP, "Garson teslim aldı"));
                            btns.getChildren().add(pickup);
                        }
                        if (o.status() == OrderStatus.READY || o.status() == OrderStatus.PICKED_UP) {
                            Button deliver = new Button("✓ Müşteriye Teslim Et");
                            deliver.getStyleClass().addAll("btn-emerald", "btn-large-touch");
                            deliver.setOnAction(e -> updateOrderStatus(o.id(), OrderStatus.DELIVERED, "Müşteriye teslim edildi"));
                            btns.getChildren().add(deliver);
                        }
                        if (o.remainingAmount().compareTo(BigDecimal.ZERO) > 0 && o.status() != OrderStatus.CANCELLED) {
                            Button pay = new Button("💳 Ödeme Al");
                            pay.getStyleClass().add("btn-outline");
                            pay.setOnAction(e -> {
                                TableDto match = allTables.stream().filter(t -> t.id().equals(o.tableId())).findFirst().orElse(null);
                                if (match != null) openBillingModal(match);
                                else loadTables();
                            });
                            btns.getChildren().add(pay);
                        }
                        card.getChildren().addAll(info, sp, btns);
                        root.getChildren().add(card);
                    }
                    ScrollPane sc = new ScrollPane(root);
                    sc.setFitToWidth(true);
                    setContent(sc);
                },
                err -> toastError("Siparişler Yüklenemedi", err)
        );
    }

    private void updateOrderStatus(Long orderId, OrderStatus status, String note) {
        UiHelper.runAsync(
                () -> session.getApiClient().put("/api/v1/orders/" + orderId + "/status",
                        new UpdateOrderStatusRequest(status, null, note),
                        new TypeReference<ApiResponse<OrderDto>>() {}),
                res -> { toastSuccess("Servis Onaylandı", res.orderNumber() + " -> " + res.statusLabel()); showOrdersView(); },
                err -> toastError("Hata", err)
        );
    }
}
