package com.lume.desktop.component;

import com.lume.common.dto.TableDtos.TableDto;
import com.lume.common.enums.DomainEnums.TableShape;
import com.lume.common.enums.TableStatus;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * 30 Masalık Görsel & Etkileşimli Restoran Yerleşim Planı (Salon, Bahçe, Teras).
 * - Salon: İç mekân parkesi, pencereler, dekoratif bitkiler, yuvarlak/kare masalar & sandalyeler
 * - Bahçe: Yeşil peyzaj, yürüyüş yolu, açık hava masaları, şemsiyeler & bitkiler
 * - Teras: Manzara korkuluğu, modern teras zemini, akşam fenerleri
 * - Yönetici modunda sürükle-bırak (Drag-and-Drop) ile yeni konum veritabanına kaydedilir.
 */
public class InteractiveFloorPlanPane extends StackPane {

    private static final double PLAN_W = 940;
    private static final double PLAN_H = 560;

    private final Canvas decorCanvas = new Canvas(PLAN_W, PLAN_H);
    private final Pane tableLayer = new Pane();
    private boolean dragEnabled = false;
    private Consumer<TableDto> onTableSelected;
    private BiConsumer<TableDto, double[]> onTableMoved;
    private Long selectedTableId;
    private String currentSectionCode = "SALON";
    private List<TableDto> currentTables = List.of();

    public InteractiveFloorPlanPane() {
        setMinSize(PLAN_W, PLAN_H);
        setPrefSize(PLAN_W, PLAN_H);
        setMaxSize(PLAN_W, PLAN_H);
        tableLayer.setPrefSize(PLAN_W, PLAN_H);
        getChildren().addAll(decorCanvas, tableLayer);
        setStyle("-fx-background-radius: 16; -fx-border-color: #C5A46D; -fx-border-width: 1.5; -fx-border-radius: 16;");
    }

    public void setDragEnabled(boolean dragEnabled) { this.dragEnabled = dragEnabled; }
    public void setOnTableSelected(Consumer<TableDto> onTableSelected) { this.onTableSelected = onTableSelected; }
    public void setOnTableMoved(BiConsumer<TableDto, double[]> onTableMoved) { this.onTableMoved = onTableMoved; }

    public void render(String sectionCode, List<TableDto> tables, Long selectedId) {
        this.currentSectionCode = sectionCode == null ? "SALON" : sectionCode.toUpperCase();
        this.currentTables = tables == null ? List.of() : tables;
        this.selectedTableId = selectedId;

        drawSectionArchitecture(this.currentSectionCode);
        tableLayer.getChildren().clear();

        for (TableDto t : this.currentTables) {
            StackPane node = buildTableNode(t);
            node.setLayoutX(t.posX());
            node.setLayoutY(t.posY());
            tableLayer.getChildren().add(node);
        }
    }

    private void drawSectionArchitecture(String sec) {
        GraphicsContext g = decorCanvas.getGraphicsContext2D();
        g.clearRect(0, 0, PLAN_W, PLAN_H);

        switch (sec) {
            case "BAHCE" -> {
                // Yeşil botanik çim alanlar ve taş yürüyüş yolu
                g.setFill(Color.web("#DCE8D5"));
                g.fillRoundRect(0, 0, PLAN_W, PLAN_H, 16, 16);
                g.setFill(Color.web("#C6DBBC"));
                g.fillRoundRect(18, 18, PLAN_W - 36, PLAN_H - 36, 14, 14);
                // Taş yürüyüş yolu
                g.setFill(Color.web("#EAE2D3"));
                g.fillRoundRect(24, PLAN_H / 2 - 22, PLAN_W - 48, 44, 12, 12);
                // Dekoratif bitkiler & çalılar
                for (double x = 35; x < PLAN_W - 20; x += 110) {
                    drawPlant(g, x, 34, 18);
                    drawPlant(g, x + 30, PLAN_H - 34, 18);
                }
                g.setFill(Color.web("#34483D"));
                g.fillText("🌿 BAHÇE BÖLÜMÜ • AÇIK HAVA & ŞEMSİYELİ MASALAR", 28, 22);
            }
            case "TERAS" -> {
                // Manzara şeridi (üst kısım panoramik mavi-altın ufuk)
                g.setFill(Color.web("#2B3B47"));
                g.fillRoundRect(0, 0, PLAN_W, 74, 16, 16);
                g.setFill(Color.web("#C5A46D"));
                g.fillRect(0, 70, PLAN_W, 4);
                g.setFill(Color.web("#F5F0E6"));
                g.fillText("🌅 PANORAMİK ŞEHİR & DENİZ MANZARASI • CAM KORKULUK", 28, 42);
                // Modern ahşap/antrasit teras deck zemini
                g.setFill(Color.web("#E9E2D4"));
                g.fillRect(0, 74, PLAN_W, PLAN_H - 74);
                g.setStroke(Color.web("#D8CEBD"));
                g.setLineWidth(1);
                for (double y = 96; y < PLAN_H; y += 26) {
                    g.strokeLine(10, y, PLAN_W - 10, y);
                }
                // Fenerler & bitkiler
                for (double x = 50; x < PLAN_W - 40; x += 180) {
                    g.setFill(Color.web("#C5A46D"));
                    g.fillOval(x, 78, 12, 12);
                    drawPlant(g, x + 6, PLAN_H - 28, 15);
                }
            }
            default -> {
                // SALON: Sıcak mermer/parke zemin, cam pencereler, iç mekân bitkileri
                g.setFill(Color.web("#F3EDE0"));
                g.fillRoundRect(0, 0, PLAN_W, PLAN_H, 16, 16);
                g.setStroke(Color.web("#E3D9C6"));
                g.setLineWidth(1);
                for (double x = 0; x < PLAN_W; x += 64) g.strokeLine(x, 28, x, PLAN_H - 16);
                for (double y = 28; y < PLAN_H; y += 64) g.strokeLine(16, y, PLAN_W - 16, y);

                // Üst duvar pencereleri
                g.setFill(Color.web("#BBD6E3"));
                for (double x = 90; x < PLAN_W - 140; x += 210) {
                    g.fillRoundRect(x, 6, 130, 12, 4, 4);
                    g.setStroke(Color.web("#C5A46D"));
                    g.strokeRoundRect(x, 6, 130, 12, 4, 4);
                }
                // Köşe dekoratif salon bitkileri
                drawPlant(g, 32, 36, 18);
                drawPlant(g, PLAN_W - 34, 36, 18);
                drawPlant(g, 32, PLAN_H - 32, 18);
                drawPlant(g, PLAN_W - 34, PLAN_H - 32, 18);
                g.setFill(Color.web("#34483D"));
                g.fillText("🏛 SALON BÖLÜMÜ • ANA İÇ MEKÂN & PENCERE KENARI", 28, PLAN_H - 12);
            }
        }
    }

    private void drawPlant(GraphicsContext g, double cx, double cy, double r) {
        g.setFill(Color.web("#34483D"));
        g.fillOval(cx - r, cy - r, r * 2, r * 2);
        g.setFill(Color.web("#5B825B"));
        g.fillOval(cx - r * 0.65, cy - r * 0.65, r * 1.3, r * 1.3);
    }

    private StackPane buildTableNode(TableDto t) {
        double w = Math.max(82, t.width());
        double h = Math.max(82, t.height());
        Color statusColor = Color.web(t.status().getColorHex());
        boolean isSel = selectedTableId != null && selectedTableId.equals(t.id());

        StackPane wrapper = new StackPane();
        wrapper.setPrefSize(w + 22, h + 22);
        wrapper.setStyle("-fx-cursor: " + (dragEnabled ? "move" : "hand") + ";");

        // Sandalyeler (kapasiteye göre masanın etrafında görsel noktalar)
        Pane chairsLayer = new Pane();
        chairsLayer.setPrefSize(w + 22, h + 22);
        int seats = Math.min(8, Math.max(2, t.capacity()));
        double cx = (w + 22) / 2.0;
        double cy = (h + 22) / 2.0;
        for (int i = 0; i < seats; i++) {
            double ang = (2 * Math.PI * i) / seats;
            double sx = cx + Math.cos(ang) * (w / 2.0 + 7);
            double sy = cy + Math.sin(ang) * (h / 2.0 + 7);
            Circle chair = new Circle(sx, sy, 6, Color.web("#6D5A47"));
            chair.setStroke(Color.web("#F5F0E6"));
            chair.setStrokeWidth(1.2);
            chairsLayer.getChildren().add(chair);
        }

        // Masa şekli (Yuvarlak / Kare / Dikdörtgen)
        javafx.scene.shape.Shape body;
        if (t.shape() == TableShape.ROUND) {
            Circle c = new Circle(Math.min(w, h) / 2.0);
            body = c;
        } else {
            Rectangle r = new Rectangle(w, h);
            r.setArcWidth(18);
            r.setArcHeight(18);
            body = r;
        }
        body.setFill(statusColor);
        body.setStroke(isSel ? Color.web("#FFD54F") : Color.web("#FFFFFF"));
        body.setStrokeWidth(isSel ? 4.0 : 2.2);

        String icon = switch (t.status()) {
            case AVAILABLE -> "✓";
            case OCCUPIED -> "●";
            case RESERVED -> "★";
            case CLEANING -> "✦";
        };
        Label codeLbl = new Label(icon + " " + t.tableCode());
        codeLbl.setStyle("-fx-text-fill: #FFFFFF; -fx-font-weight: bold; -fx-font-size: 13px;");
        Label capLbl = new Label(t.capacity() + " Kişi • " + t.status().getTurkishLabel());
        capLbl.setStyle("-fx-text-fill: #F5F0E6; -fx-font-size: 10px;");

        VBox labels = new VBox(2, codeLbl, capLbl);
        labels.setAlignment(Pos.CENTER);

        if ("BAHCE".equals(currentSectionCode)) {
            Label umb = new Label("☂");
            umb.setStyle("-fx-text-fill: rgba(255,255,255,0.65); -fx-font-size: 11px;");
            labels.getChildren().add(umb);
        }

        wrapper.getChildren().addAll(chairsLayer, body, labels);

        String tip = t.tableCode() + " (" + t.sectionName() + ")\n"
                + "Kapasite: " + t.capacity() + " kişi\n"
                + "Durum: " + t.status().getTurkishLabel() + "\n"
                + "Garson: " + t.assignedWaiterName()
                + (t.activeReservationInfo() != null ? "\nRezervasyon: " + t.activeReservationInfo() : "");
        Tooltip.install(wrapper, new Tooltip(tip));

        // Tıklama + Yönetici Sürükle-Bırak
        final double[] dragDelta = new double[4];
        wrapper.setOnMousePressed(e -> {
            dragDelta[0] = wrapper.getLayoutX() - e.getSceneX();
            dragDelta[1] = wrapper.getLayoutY() - e.getSceneY();
            dragDelta[2] = e.getSceneX();
            dragDelta[3] = e.getSceneY();
            if (onTableSelected != null) onTableSelected.accept(t);
        });
        wrapper.setOnMouseDragged(e -> {
            if (!dragEnabled) return;
            double nx = Math.max(15, Math.min(PLAN_W - w - 30, e.getSceneX() + dragDelta[0]));
            double ny = Math.max(25, Math.min(PLAN_H - h - 30, e.getSceneY() + dragDelta[1]));
            wrapper.setLayoutX(nx);
            wrapper.setLayoutY(ny);
        });
        wrapper.setOnMouseReleased(e -> {
            if (!dragEnabled) return;
            double dist = Math.hypot(e.getSceneX() - dragDelta[2], e.getSceneY() - dragDelta[3]);
            if (dist > 6 && onTableMoved != null) {
                onTableMoved.accept(t, new double[]{wrapper.getLayoutX(), wrapper.getLayoutY()});
            }
        });

        return wrapper;
    }
}
