package com.lume.desktop.component;

import com.fasterxml.jackson.core.type.TypeReference;
import com.lume.common.dto.MenuDtos.*;
import com.lume.common.dto.OperationsDtos.ProductReviewDto;
import com.lume.common.dto.OperationsDtos.ProductReviewSummaryDto;
import com.lume.common.utility.TurkishFormatters;
import com.lume.desktop.service.ImageCache;
import com.lume.desktop.service.SessionContext;
import com.lume.desktop.ui.ThemeManager;
import com.lume.desktop.ui.ToastManager;
import com.lume.desktop.ui.UiHelper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Modern JavaFX Ürün Detay Penceresi (Ekstra malzeme dinamik fiyat, yan ürün, alerjen, not, yorumlar).
 */
public class ProductDetailDialog {

    public static void show(Stage owner, SessionContext session, ProductDto product, Runnable onCartUpdated) {
        Stage dialog = new Stage();
        dialog.initOwner(owner);
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Lumé Restaurant – " + product.name());
        UiHelper.applyAppIcon(dialog);

        VBox content = new VBox(14);
        content.setPadding(new Insets(20));

        // Üst Görsel + Bilgi
        HBox hero = new HBox(18);
        ImageView img = new ImageView(ImageCache.load(product.primaryImagePath(), session.getApiClient().getBaseUrl(), 320, 220));
        img.setFitWidth(300);
        img.setFitHeight(205);
        img.setPreserveRatio(false);

        VBox info = new VBox(8);
        Label title = new Label(product.name());
        title.getStyleClass().add("section-title");
        Label cat = new Label(product.categoryName() + " • ⏱ " + product.prepTimeMinutes() + " dk");
        cat.getStyleClass().add("subtitle-text");
        Label ratingLbl = new Label(product.reviewCount() > 0
                ? "★ " + String.format("%.1f", product.averageRating()) + " (" + product.reviewCount() + " değerlendirme)"
                : "Henüz değerlendirilmedi");
        ratingLbl.getStyleClass().add("gold-text");

        Label desc = new Label(product.description());
        desc.setWrapText(true);

        Label ingLbl = new Label("İçindekiler: " + (product.ingredientsSummary() != null ? product.ingredientsSummary() : "-"));
        ingLbl.setWrapText(true);
        ingLbl.getStyleClass().add("subtitle-text");

        String algText = product.allergens().isEmpty() ? "Bilinen ana alerjen içermez (mutfak çapraz bulaşma uyarısı saklıdır)"
                : product.allergens().stream().map(AllergenDto::name).collect(Collectors.joining(", "));
        Label algLbl = new Label("⚠ Alerjenler: " + algText);
        algLbl.setWrapText(true);
        algLbl.setStyle("-fx-text-fill: #B71C1C; -fx-font-weight: bold; -fx-font-size: 12px;");

        info.getChildren().addAll(title, cat, ratingLbl, desc, ingLbl, algLbl);
        HBox.setHgrow(info, Priority.ALWAYS);
        hero.getChildren().addAll(img, info);
        content.getChildren().add(hero);

        // Dinamik fiyat hesaplayıcı
        Label totalPriceLbl = new Label();
        totalPriceLbl.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #34483D;");
        Spinner<Integer> qtySpinner = new Spinner<>(1, 20, 1);
        qtySpinner.setPrefWidth(88);

        ToggleGroup optionGroup = new ToggleGroup();
        List<CheckBox> extraChecks = new ArrayList<>();

        Runnable recalc = () -> {
            BigDecimal unit = product.price();
            Toggle sel = optionGroup.getSelectedToggle();
            if (sel != null && sel.getUserData() instanceof ProductOptionDto opt && opt.additionalPrice() != null) {
                unit = unit.add(opt.additionalPrice());
            }
            for (CheckBox cb : extraChecks) {
                if (cb.isSelected() && cb.getUserData() instanceof ProductExtraDto ex) {
                    unit = unit.add(ex.price());
                }
            }
            BigDecimal total = unit.multiply(BigDecimal.valueOf(qtySpinner.getValue()));
            totalPriceLbl.setText("Toplam: " + TurkishFormatters.formatCurrency(total));
        };

        // Yan Ürün Seçenekleri
        if (product.options() != null && !product.options().isEmpty()) {
            Label optTitle = new Label("Yan Ürün / Tercih Seçimi");
            optTitle.getStyleClass().add("card-title");
            FlowPane optPane = new FlowPane(12, 8);
            boolean first = true;
            for (ProductOptionDto opt : product.options()) {
                if (!opt.available()) continue;
                String txt = opt.name() + (opt.additionalPrice().compareTo(BigDecimal.ZERO) > 0
                        ? " (+" + TurkishFormatters.formatCurrencyCompact(opt.additionalPrice()) + ")" : " (Dahil)");
                RadioButton rb = new RadioButton(txt);
                rb.setUserData(opt);
                rb.setToggleGroup(optionGroup);
                if (first) { rb.setSelected(true); first = false; }
                rb.setOnAction(e -> recalc.run());
                optPane.getChildren().add(rb);
            }
            content.getChildren().addAll(optTitle, optPane);
        }

        // Ekstra Malzemeler
        if (product.extras() != null && !product.extras().isEmpty()) {
            Label extTitle = new Label("Ekstra Malzemeler");
            extTitle.getStyleClass().add("card-title");
            FlowPane extPane = new FlowPane(14, 8);
            for (ProductExtraDto ex : product.extras()) {
                if (!ex.available()) continue;
                CheckBox cb = new CheckBox(ex.name() + " (+" + TurkishFormatters.formatCurrencyCompact(ex.price()) + ")");
                cb.setUserData(ex);
                cb.setOnAction(e -> recalc.run());
                extraChecks.add(cb);
                extPane.getChildren().add(cb);
            }
            content.getChildren().addAll(extTitle, extPane);
        }

        // Sipariş Notu
        TextField noteField = new TextField();
        noteField.setPromptText("Sipariş notu (ör. Soğan olmasın, sos ayrı gelsin...)");
        content.getChildren().addAll(new Label("Sipariş Notu:"), noteField);

        // Adet, Toplam ve Sepete Ekle
        qtySpinner.valueProperty().addListener((obs, o, n) -> recalc.run());
        recalc.run();

        Button addBtn = new Button("🛒 Sepete Ekle");
        addBtn.getStyleClass().addAll("btn-gold", "btn-large-touch");
        addBtn.setDisable(!product.available());
        addBtn.setOnAction(e -> {
            ProductOptionDto chosenOpt = optionGroup.getSelectedToggle() != null
                    ? (ProductOptionDto) optionGroup.getSelectedToggle().getUserData() : null;
            List<ProductExtraDto> chosenExtras = extraChecks.stream()
                    .filter(CheckBox::isSelected)
                    .map(cb -> (ProductExtraDto) cb.getUserData()).toList();
            session.getCart().add(new SessionContext.CartLine(product, null, qtySpinner.getValue(),
                    chosenOpt, chosenExtras, noteField.getText()));
            if (onCartUpdated != null) onCartUpdated.run();
            ToastManager.show(owner, "Sepete Eklendi", product.name() + " sepete eklendi.", ToastManager.ToastType.SUCCESS);
            dialog.close();
        });

        HBox actionRow = new HBox(16, new Label("Adet:"), qtySpinner, totalPriceLbl, new Region(), addBtn);
        HBox.setHgrow(actionRow.getChildren().get(3), Priority.ALWAYS);
        actionRow.setAlignment(Pos.CENTER_LEFT);
        content.getChildren().add(actionRow);

        // Müşteri Yorumları Bölümü (asenkron yüklenir)
        VBox reviewsBox = new VBox(8);
        Label revTitle = new Label("Müşteri Yorumları");
        revTitle.getStyleClass().add("card-title");
        reviewsBox.getChildren().addAll(revTitle, new Label("Yorumlar yükleniyor..."));
        content.getChildren().add(reviewsBox);

        UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/reviews/products/" + product.id(),
                        new TypeReference<com.lume.common.dto.ApiResponse<ProductReviewSummaryDto>>() {}),
                summary -> {
                    reviewsBox.getChildren().clear();
                    reviewsBox.getChildren().add(revTitle);
                    if (summary.reviews().isEmpty()) {
                        reviewsBox.getChildren().add(new Label("Bu ürün için henüz değerlendirme yapılmamış."));
                    } else {
                        for (ProductReviewDto r : summary.reviews().stream().limit(6).toList()) {
                            VBox rc = new VBox(4);
                            rc.getStyleClass().add("lume-card");
                            rc.setPadding(new Insets(10));
                            Label h = new Label("★".repeat(r.rating()) + " (" + r.ratingLabel() + ") • "
                                    + r.customerDisplayName() + " • " + TurkishFormatters.formatDateTime(r.createdAt()));
                            h.setStyle("-fx-font-weight: bold; -fx-text-fill: #C5A46D;");
                            Label cm = new Label(r.comment() != null ? r.comment() : "");
                            cm.setWrapText(true);
                            rc.getChildren().addAll(h, cm);
                            if (r.adminReply() != null && !r.adminReply().isBlank()) {
                                Label rep = new Label("Lumé Yönetici Yanıtı: " + r.adminReply());
                                rep.setWrapText(true);
                                rep.setStyle("-fx-font-style: italic; -fx-text-fill: #34483D;");
                                rc.getChildren().add(rep);
                            }
                            reviewsBox.getChildren().add(rc);
                        }
                    }
                },
                err -> {}
        );

        ScrollPane sp = new ScrollPane(content);
        sp.setFitToWidth(true);
        Scene scene = new Scene(sp, 760, 680);
        ThemeManager.applyTheme(scene, session.isDarkTheme());
        dialog.setScene(scene);
        dialog.show();
    }
}
