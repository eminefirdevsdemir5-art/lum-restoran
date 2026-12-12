package com.lume.desktop.component;

import com.lume.common.dto.OrderDtos.OrderDto;
import com.lume.common.dto.OrderDtos.OrderItemDto;
import com.lume.common.enums.OrderStatus;
import com.lume.common.utility.TurkishFormatters;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.*;
import javafx.util.Duration;

/**
 * 6 Aşamalı Animasyonlu Canlı Sipariş Takip Zaman Çizelgesi.
 */
public class OrderTimelineComponent extends VBox {

    private static final OrderStatus[] STAGES = {
            OrderStatus.RECEIVED, OrderStatus.CONFIRMED, OrderStatus.PREPARING,
            OrderStatus.READY, OrderStatus.PICKED_UP, OrderStatus.DELIVERED
    };
    private static final String[] ICONS = {"📝", "✓", "🔥", "🔔", "🍽", "✨"};

    public OrderTimelineComponent(OrderDto order) {
        super(12);
        getStyleClass().add("lume-card");
        setPadding(new Insets(18));

        // Başlık satırı
        HBox top = new HBox(12);
        top.setAlignment(Pos.CENTER_LEFT);
        Label ordNum = new Label("Sipariş " + order.orderNumber() + " • Masa " + order.tableCode() + " (" + order.sectionName() + ")");
        ordNum.getStyleClass().add("card-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label statusBadge = new Label(order.statusLabel());
        statusBadge.getStyleClass().add(order.status() == OrderStatus.CANCELLED ? "badge-danger" : "badge-gold");
        top.getChildren().addAll(ordNum, spacer, statusBadge);

        // Zaman özeti
        HBox meta = new HBox(20);
        meta.setAlignment(Pos.CENTER_LEFT);
        meta.getChildren().addAll(
                new Label("🕒 Sipariş Saati: " + TurkishFormatters.formatDateTime(order.orderedAt())),
                new Label("⏱ Geçen Süre: " + order.elapsedMinutes() + " dk"),
                new Label(order.remainingEstimatedMinutes() > 0
                        ? "⏳ Tahmini Kalan: ~" + order.remainingEstimatedMinutes() + " dk"
                        : (order.status() == OrderStatus.DELIVERED ? "✅ Teslim Edildi" : "🔔 Servise Hazır"))
        );
        if (order.delayed()) {
            Label warn = new Label("⚠ GECİKME UYARISI");
            warn.getStyleClass().add("badge-danger");
            meta.getChildren().add(warn);
        }

        // Animasyonlu ilerleme çubuğu
        ProgressBar bar = new ProgressBar(0);
        bar.setMaxWidth(Double.MAX_VALUE);
        bar.setPrefHeight(11);
        new Timeline(new KeyFrame(Duration.millis(650),
                new KeyValue(bar.progressProperty(), order.status().getProgressRatio()))).play();

        // 6 Aşama Adımları
        HBox stepsRow = new HBox(8);
        stepsRow.setAlignment(Pos.CENTER);
        int curIdx = order.status().getStageIndex();
        for (int i = 0; i < STAGES.length; i++) {
            OrderStatus st = STAGES[i];
            boolean reached = curIdx >= st.getStageIndex();
            boolean current = curIdx == st.getStageIndex();
            VBox step = new VBox(4);
            step.setAlignment(Pos.CENTER);
            HBox.setHgrow(step, Priority.ALWAYS);

            Label circle = new Label(ICONS[i]);
            circle.setAlignment(Pos.CENTER);
            circle.setPrefSize(34, 34);
            circle.setStyle("-fx-background-radius: 17; -fx-font-size: 14px; -fx-background-color: "
                    + (current ? "#C5A46D" : (reached ? "#34483D" : "#D6CEC0"))
                    + "; -fx-text-fill: " + (current ? "#1E1E1E" : (reached ? "#F5F0E6" : "#666666")) + ";");

            Label lbl = new Label(st.getTurkishLabel());
            lbl.setWrapText(true);
            lbl.setStyle("-fx-font-size: 11px; -fx-text-alignment: center; -fx-font-weight: " + (current ? "bold" : "normal") + ";");
            step.getChildren().addAll(circle, lbl);
            stepsRow.getChildren().add(step);
        }

        // Ürün bazlı canlı durumlar (hazır olanlar / hazırlananlar)
        VBox itemsBox = new VBox(6);
        itemsBox.setPadding(new Insets(6, 0, 0, 0));
        Label itemsTitle = new Label("Sipariş Kalemleri:");
        itemsTitle.setStyle("-fx-font-weight: bold;");
        itemsBox.getChildren().add(itemsTitle);
        for (OrderItemDto oi : order.items()) {
            HBox row = new HBox(10);
            row.setAlignment(Pos.CENTER_LEFT);
            Label name = new Label(oi.quantity() + "x " + oi.itemName()
                    + (oi.selectedOptionName() != null ? " [" + oi.selectedOptionName() + "]" : ""));
            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            Label st = new Label(oi.itemStatus().getTurkishLabel());
            st.getStyleClass().add(oi.itemStatus().getStageIndex() >= OrderStatus.READY.getStageIndex() ? "badge-success" : "badge-emerald");
            Label pr = new Label(TurkishFormatters.formatCurrency(oi.lineTotal()));
            pr.getStyleClass().add("price-text");
            row.getChildren().addAll(name, sp, st, pr);
            itemsBox.getChildren().add(row);
        }

        getChildren().addAll(top, meta, bar, stepsRow, itemsBox);
    }
}
