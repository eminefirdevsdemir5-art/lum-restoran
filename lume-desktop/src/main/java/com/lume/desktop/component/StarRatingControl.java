package com.lume.desktop.component;

import com.lume.common.utility.TurkishFormatters;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

/**
 * İnteraktif altın renkli 1–5 yıldız değerlendirme bileşeni.
 */
public class StarRatingControl extends HBox {

    private int rating = 5;
    private final Button[] stars = new Button[5];
    private final Label label = new Label("Mükemmel");

    public StarRatingControl(int initialRating) {
        super(6);
        setAlignment(Pos.CENTER_LEFT);
        this.rating = Math.max(1, Math.min(5, initialRating));

        for (int i = 0; i < 5; i++) {
            final int val = i + 1;
            Button btn = new Button("★");
            btn.setStyle("-fx-background-color: transparent; -fx-font-size: 22px; -fx-padding: 0 2 0 2; -fx-cursor: hand;");
            btn.setOnAction(e -> setRating(val));
            stars[i] = btn;
            getChildren().add(btn);
        }
        label.setStyle("-fx-font-weight: bold; -fx-text-fill: #C5A46D; -fx-padding: 0 0 0 8;");
        getChildren().add(label);
        refresh();
    }

    public int getRating() { return rating; }

    public void setRating(int rating) {
        this.rating = Math.max(1, Math.min(5, rating));
        refresh();
    }

    private void refresh() {
        for (int i = 0; i < 5; i++) {
            boolean active = i < rating;
            stars[i].setText(active ? "★" : "☆");
            stars[i].setStyle("-fx-background-color: transparent; -fx-font-size: 22px; -fx-padding: 0 2 0 2; -fx-cursor: hand; -fx-text-fill: "
                    + (active ? "#C5A46D" : "#9E9E9E") + ";");
        }
        label.setText(rating + " ★ • " + TurkishFormatters.ratingLabel(rating));
    }
}
