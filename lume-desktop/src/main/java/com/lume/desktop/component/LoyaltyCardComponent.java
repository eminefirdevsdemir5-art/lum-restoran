package com.lume.desktop.component;

import com.lume.common.dto.OperationsDtos.LoyaltyAccountDto;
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
 * Lüks Lumé Privilege Dijital Üyelik Kartı (Bronze / Silver / Gold / Platinum).
 */
public class LoyaltyCardComponent extends VBox {

    public LoyaltyCardComponent(LoyaltyAccountDto account) {
        super(12);
        String baseColor = account.currentLevel().cardColorHex();
        String accent = account.currentLevel().accentColorHex();

        setPadding(new Insets(22));
        setMaxWidth(480);
        setStyle("-fx-background-color: linear-gradient(to bottom right, " + baseColor + ", #1C1E1D);"
                + "-fx-background-radius: 18; -fx-border-color: " + accent + "; -fx-border-width: 1.8; -fx-border-radius: 18;"
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.32), 20, 0.2, 0, 8);");

        HBox top = new HBox(10);
        top.setAlignment(Pos.CENTER_LEFT);
        Label brand = new Label("LUMÉ PRIVILEGE");
        brand.setStyle("-fx-font-family: 'Playfair Display', Georgia, serif; -fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: " + accent + ";");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Label tier = new Label("✦ " + account.currentLevel().name().toUpperCase());
        tier.setStyle("-fx-background-color: " + accent + "; -fx-text-fill: #1A1A1A; -fx-font-weight: bold; -fx-padding: 4 12 4 12; -fx-background-radius: 20;");
        top.getChildren().addAll(brand, sp, tier);

        Label holder = new Label(account.customerName());
        holder.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #FFFFFF;");

        Label cardNo = new Label("Kart No: " + account.cardNumber());
        cardNo.setStyle("-fx-font-size: 12px; -fx-text-fill: #E6DFD3; -fx-letter-spacing: 1px;");

        HBox ptsRow = new HBox(26);
        VBox availBox = new VBox(2,
                styledSmall("Kullanılabilir Puan", "#D8D0C4"),
                styledBig(account.availablePoints() + " Puan", accent));
        VBox lifeBox = new VBox(2,
                styledSmall("Toplam Kazanılan", "#D8D0C4"),
                styledBig(account.lifetimePoints() + " Puan", "#FFFFFF"));
        ptsRow.getChildren().addAll(availBox, lifeBox);

        ProgressBar pb = new ProgressBar(0);
        pb.setMaxWidth(Double.MAX_VALUE);
        pb.setPrefHeight(9);
        new Timeline(new KeyFrame(Duration.millis(750),
                new KeyValue(pb.progressProperty(), account.progressToNextLevel()))).play();

        Label nextLbl = new Label(account.pointsToNextLevel() > 0
                ? account.nextLevelName() + " seviyesine kalan: " + account.pointsToNextLevel() + " puan"
                : "En yüksek ayrıcalık seviyesindesiniz (Platinum)");
        nextLbl.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #F5F0E6;");

        getChildren().addAll(top, holder, cardNo, ptsRow, pb, nextLbl);
    }

    private Label styledSmall(String t, String hex) {
        Label l = new Label(t);
        l.setStyle("-fx-font-size: 11px; -fx-text-fill: " + hex + ";");
        return l;
    }

    private Label styledBig(String t, String hex) {
        Label l = new Label(t);
        l.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: " + hex + ";");
        return l;
    }
}
