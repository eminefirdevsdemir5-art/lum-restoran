package com.lume.desktop.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.lume.common.dto.ApiResponse;
import com.lume.common.dto.ManagementDtos.InventoryItemDto;
import com.lume.common.dto.ManagementDtos.KitchenStatsDto;
import com.lume.common.dto.OperationsDtos.RealtimeEventDto;
import com.lume.common.dto.OrderDtos.*;
import com.lume.common.enums.OrderStatus;
import com.lume.common.utility.TurkishFormatters;
import com.lume.desktop.service.SoundManager;
import com.lume.desktop.ui.UiHelper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.List;

/**
 * Profesyonel 4 Sütunlu Kitchen Display System (Mutfak Paneli).
 * Yeni Siparişler | Hazırlanıyor | Servise Hazır | Tamamlananlar
 * Sesli/görsel bildirim, gecikme uyarısı, alerjen uyarısı, tahmini süre güncelleme ve günlük mutfak metrikleri.
 */
public class KitchenController extends AbstractPanelController {

    private final VBox colNew = new VBox(10);
    private final VBox colPrep = new VBox(10);
    private final VBox colReady = new VBox(10);
    private final VBox colDone = new VBox(10);
    private final Label statsLabel = new Label("Mutfak verileri yükleniyor...");

    @Override
    protected void setupNavigation() {
        addNavItem("kds", "🔥 Mutfak KDS Ekranı", this::showKdsBoard);
        addNavItem("stock", "📦 Mutfak Stok Durumu", this::showKitchenInventory);
        addNavItem("notifs", "🔔 Bildirimler", this::openNotificationCenter);
    }

    @Override
    protected void onPanelReady() {
        selectNav("kds");
    }

    @Override
    protected void onRealtimeUpdate(RealtimeEventDto event) {
        if ("kds".equals(getActiveNavKey())) {
            refreshKds();
        }
    }

    private void showKdsBoard() {
        VBox root = new VBox(14);
        root.setPadding(new Insets(16));

        // Üst istatistik ve ses kontrol barı
        HBox header = new HBox(14);
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("🔥 Kitchen Display System (KDS)");
        title.getStyleClass().add("section-title");

        statsLabel.getStyleClass().add("badge-emerald");

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        ToggleButton soundToggle = new ToggleButton(SoundManager.isMuted() ? "🔇 Ses Kapalı" : "🔊 Sesli Uyarı Açık");
        soundToggle.setSelected(!SoundManager.isMuted());
        soundToggle.getStyleClass().add("btn-outline");
        soundToggle.setOnAction(e -> {
            SoundManager.setMuted(!soundToggle.isSelected());
            soundToggle.setText(soundToggle.isSelected() ? "🔊 Sesli Uyarı Açık" : "🔇 Ses Kapalı");
        });

        Button refreshBtn = new Button("↻ Yenile");
        refreshBtn.getStyleClass().add("btn-gold");
        refreshBtn.setOnAction(e -> refreshKds());

        header.getChildren().addAll(title, statsLabel, sp, soundToggle, refreshBtn);

        // 4 Sütunlu KDS Izgarası
        GridPane board = new GridPane();
        board.setHgap(14);
        VBox.setVgrow(board, Priority.ALWAYS);
        for (int i = 0; i < 4; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(25);
            cc.setHgrow(Priority.ALWAYS);
            board.getColumnConstraints().add(cc);
        }

        board.add(buildColumn("🆕 Yeni Siparişler", "#C62828", colNew), 0, 0);
        board.add(buildColumn("🔥 Hazırlanıyor", "#D49B2A", colPrep), 1, 0);
        board.add(buildColumn("🔔 Servise Hazır", "#2E7D32", colReady), 2, 0);
        board.add(buildColumn("✓ Tamamlananlar", "#34483D", colDone), 3, 0);
        GridPane.setVgrow(board.getChildren().get(0), Priority.ALWAYS);

        root.getChildren().addAll(header, board);
        setContent(root);
        refreshKds();
    }

    private VBox buildColumn(String title, String accentHex, VBox listContainer) {
        VBox col = new VBox(10);
        col.setPadding(new Insets(10));
        col.setStyle("-fx-background-color: rgba(52,72,61,0.08); -fx-background-radius: 14; -fx-border-color: " + accentHex + "; -fx-border-width: 2 0 0 0; -fx-border-radius: 14;");

        Label hdr = new Label(title);
        hdr.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: " + accentHex + ";");

        ScrollPane sp = new ScrollPane(listContainer);
        sp.setFitToWidth(true);
        VBox.setVgrow(sp, Priority.ALWAYS);
        VBox.setVgrow(col, Priority.ALWAYS);

        col.getChildren().addAll(hdr, sp);
        return col;
    }

    private void refreshKds() {
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/kitchen/stats",
                        new TypeReference<ApiResponse<KitchenStatsDto>>() {}),
                st -> statsLabel.setText("Bugün Tamamlanan: " + st.completedToday()
                        + "  •  Ort. Hazırlama: " + st.averagePrepMinutesToday() + " dk"
                        + "  •  Geciken: " + st.delayedCount()),
                err -> {}
        );

        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/kitchen/orders",
                        new TypeReference<ApiResponse<List<OrderDto>>>() {}),
                orders -> {
                    colNew.getChildren().clear();
                    colPrep.getChildren().clear();
                    colReady.getChildren().clear();
                    colDone.getChildren().clear();

                    for (OrderDto o : orders) {
                        VBox card = buildOrderCard(o);
                        switch (o.status()) {
                            case RECEIVED, CONFIRMED -> colNew.getChildren().add(card);
                            case PREPARING -> colPrep.getChildren().add(card);
                            case READY -> colReady.getChildren().add(card);
                            default -> colDone.getChildren().add(card);
                        }
                    }
                    if (colNew.getChildren().isEmpty()) colNew.getChildren().add(new Label("Bekleyen yeni sipariş yok."));
                    if (colPrep.getChildren().isEmpty()) colPrep.getChildren().add(new Label("Hazırlanan sipariş yok."));
                    if (colReady.getChildren().isEmpty()) colReady.getChildren().add(new Label("Servise hazır sipariş yok."));
                },
                err -> toastError("Mutfak Siparişleri Yüklenemedi", err)
        );
    }

    private VBox buildOrderCard(OrderDto o) {
        VBox card = new VBox(8);
        card.getStyleClass().add("lume-card");
        card.setPadding(new Insets(12));
        if (o.delayed()) {
            card.setStyle("-fx-border-color: #C62828; -fx-border-width: 2.5;");
        }

        HBox top = new HBox(8);
        top.setAlignment(Pos.CENTER_LEFT);
        Label num = new Label(o.orderNumber() + " • " + o.tableCode());
        num.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Label sec = new Label(o.sectionName());
        sec.getStyleClass().add("badge-emerald");
        top.getChildren().addAll(num, sp, sec);

        Label timeInfo = new Label("🕒 " + TurkishFormatters.formatTime(o.orderedAt().toLocalTime())
                + " • Geçen: " + o.elapsedMinutes() + " dk • Tahmini: " + o.estimatedPrepMinutes() + " dk");
        timeInfo.getStyleClass().add("subtitle-text");

        card.getChildren().addAll(top, timeInfo);

        if (o.delayed()) {
            Label warn = new Label("⚠ GECİKEN SİPARİŞ (" + o.elapsedMinutes() + " dk)");
            warn.getStyleClass().add("badge-danger");
            card.getChildren().add(warn);
        }

        // Kalemler, ekstralar, notlar ve alerjen uyarıları
        VBox items = new VBox(5);
        for (OrderItemDto oi : o.items()) {
            StringBuilder sb = new StringBuilder();
            sb.append("• ").append(oi.quantity()).append("x ").append(oi.itemName());
            if (oi.selectedOptionName() != null) sb.append(" [").append(oi.selectedOptionName()).append("]");
            if (!oi.extras().isEmpty()) {
                sb.append(" (+").append(String.join(", ", oi.extras().stream().map(OrderItemExtraDto::extraName).toList())).append(")");
            }
            Label il = new Label(sb.toString());
            il.setWrapText(true);
            il.setStyle("-fx-font-weight: bold;");
            items.getChildren().add(il);

            if (oi.itemNote() != null && !oi.itemNote().isBlank()) {
                Label note = new Label("   📝 Not: " + oi.itemNote());
                note.setWrapText(true);
                note.setStyle("-fx-text-fill: #D49B2A; -fx-font-size: 11.5px;");
                items.getChildren().add(note);
            }
            if (oi.allergenWarning() != null && !oi.allergenWarning().isBlank()) {
                Label alg = new Label("   ⚠ Alerjen: " + oi.allergenWarning());
                alg.setWrapText(true);
                alg.setStyle("-fx-text-fill: #C62828; -fx-font-size: 11px;");
                items.getChildren().add(alg);
            }
        }
        card.getChildren().add(items);

        if (o.customerNotes() != null && !o.customerNotes().isBlank()) {
            Label cn = new Label("Genel Not: " + o.customerNotes());
            cn.setWrapText(true);
            cn.setStyle("-fx-font-style: italic; -fx-text-fill: #D49B2A;");
            card.getChildren().add(cn);
        }

        // Tahmini süre güncelleme + durum butonları
        if (o.status() == OrderStatus.RECEIVED || o.status() == OrderStatus.CONFIRMED || o.status() == OrderStatus.PREPARING) {
            Spinner<Integer> etaSpin = new Spinner<>(5, 90, Math.max(5, o.estimatedPrepMinutes()));
            etaSpin.setPrefWidth(78);
            HBox etaRow = new HBox(6, new Label("Süre (dk):"), etaSpin);
            etaRow.setAlignment(Pos.CENTER_LEFT);
            card.getChildren().add(etaRow);

            HBox btns = new HBox(8);
            if (o.status() == OrderStatus.RECEIVED) {
                Button confirmBtn = new Button("✓ Onayla & Hazırla");
                confirmBtn.getStyleClass().add("btn-gold");
                confirmBtn.setOnAction(e -> changeStatus(o.id(), OrderStatus.PREPARING, etaSpin.getValue(), "Mutfak onayladı ve hazırlıyor (stok düşüldü)"));
                Button cancelBtn = new Button("İptal");
                cancelBtn.getStyleClass().add("btn-danger");
                cancelBtn.setOnAction(e -> changeStatus(o.id(), OrderStatus.CANCELLED, null, "Mutfak tarafından iptal edildi"));
                btns.getChildren().addAll(confirmBtn, cancelBtn);
            } else if (o.status() == OrderStatus.CONFIRMED || o.status() == OrderStatus.PREPARING) {
                Button readyBtn = new Button("🔔 Servise Hazır");
                readyBtn.getStyleClass().add("btn-emerald");
                readyBtn.setOnAction(e -> changeStatus(o.id(), OrderStatus.READY, etaSpin.getValue(), "Yemek servise hazır"));
                Button etaBtn = new Button("Süre Kaydet");
                etaBtn.getStyleClass().add("btn-outline");
                etaBtn.setOnAction(e -> changeStatus(o.id(), OrderStatus.PREPARING, etaSpin.getValue(), "Tahmini süre güncellendi"));
                btns.getChildren().addAll(readyBtn, etaBtn);
            }
            card.getChildren().add(btns);
        }

        return card;
    }

    private void changeStatus(Long orderId, OrderStatus status, Integer eta, String note) {
        UiHelper.runAsync(
                () -> session.getApiClient().put("/api/v1/orders/" + orderId + "/status",
                        new UpdateOrderStatusRequest(status, eta, note),
                        new TypeReference<ApiResponse<OrderDto>>() {}),
                updated -> {
                    toastSuccess("Sipariş Güncellendi", updated.orderNumber() + " -> " + updated.statusLabel());
                    refreshKds();
                },
                err -> toastError("Durum Güncellenemedi", err)
        );
    }

    private void showKitchenInventory() {
        showLoading();
        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/admin/inventory",
                        new TypeReference<ApiResponse<List<InventoryItemDto>>>() {}),
                items -> {
                    VBox root = new VBox(12);
                    root.setPadding(new Insets(18));
                    Label t = new Label("📦 Mutfak Malzeme Stok Durumu");
                    t.getStyleClass().add("section-title");

                    TableView<InventoryItemDto> tv = new TableView<>();
                    tv.getItems().setAll(items);
                    TableColumn<InventoryItemDto, String> c1 = new TableColumn<>("Malzeme");
                    c1.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().name()));
                    TableColumn<InventoryItemDto, String> c2 = new TableColumn<>("Mevcut Stok");
                    c2.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().quantity() + " " + d.getValue().unit()));
                    TableColumn<InventoryItemDto, String> c3 = new TableColumn<>("Min. Seviye");
                    c3.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().minThreshold() + " " + d.getValue().unit()));
                    TableColumn<InventoryItemDto, String> c4 = new TableColumn<>("Durum");
                    c4.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue().critical() ? "⚠ KRİTİK" : "✓ Yeterli"));
                    tv.getColumns().addAll(List.of(c1, c2, c3, c4));
                    tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
                    VBox.setVgrow(tv, Priority.ALWAYS);

                    root.getChildren().addAll(t, tv);
                    setContent(root);
                },
                err -> toastError("Stok Yüklenemedi", err)
        );
    }
}
