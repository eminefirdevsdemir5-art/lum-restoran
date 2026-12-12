package com.lume.desktop.component;

import com.lume.common.dto.ManagementDtos.*;
import com.lume.common.utility.TurkishFormatters;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

import java.time.LocalDate;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Yönetici Paneli 28 İstatistik & JavaFX Charts (LineChart, BarChart, PieChart, AreaChart,
 * Yatay BarChart ve Halka Grafik) + Hover Tooltips + Tarih Filtresi + Ay Sonu 8 Soru.
 */
public final class AdminAnalyticsView {

    private AdminAnalyticsView() {}

    public static VBox build(AnalyticsBundleDto a, LocalDate from, LocalDate to, BiConsumer<LocalDate, LocalDate> onFilter) {
        VBox root = new VBox(18);
        root.setPadding(new Insets(18));

        // Filtre satırı
        DatePicker dpFrom = new DatePicker(from != null ? from : LocalDate.now().minusMonths(6));
        DatePicker dpTo = new DatePicker(to != null ? to : LocalDate.now());
        Button bDay = new Button("Günlük"); bDay.getStyleClass().add("btn-outline");
        Button bWeek = new Button("Haftalık"); bWeek.getStyleClass().add("btn-outline");
        Button bMonth = new Button("Aylık"); bMonth.getStyleClass().add("btn-outline");
        Button bYear = new Button("Yıllık"); bYear.getStyleClass().add("btn-outline");
        Button bApply = new Button("Uygula"); bApply.getStyleClass().add("btn-gold");

        bDay.setOnAction(e -> onFilter.accept(LocalDate.now(), LocalDate.now()));
        bWeek.setOnAction(e -> onFilter.accept(LocalDate.now().minusDays(7), LocalDate.now()));
        bMonth.setOnAction(e -> onFilter.accept(LocalDate.now().withDayOfMonth(1), LocalDate.now()));
        bYear.setOnAction(e -> onFilter.accept(LocalDate.now().withDayOfYear(1), LocalDate.now()));
        bApply.setOnAction(e -> onFilter.accept(dpFrom.getValue(), dpTo.getValue()));

        HBox filterBar = new HBox(8, new Label("📅 Tarih Aralığı:"), dpFrom, dpTo, bApply, bDay, bWeek, bMonth, bYear);
        filterBar.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("📊 28 Kapsamlı İşletme İstatistiği ve Gerçek Zamanlı Grafikler");
        title.getStyleClass().add("section-title");

        // Özet tekil metrikler (13, 14, 15, 16, 27, 28)
        FlowPane highlights = new FlowPane(12, 12);
        highlights.getChildren().addAll(
                miniMetric("13. Ort. Müşteri Harcaması", TurkishFormatters.formatCurrency(a.averageCustomerSpend())),
                miniMetric("14. Ort. Masa Kullanım Süresi", a.averageTableUsageMinutes() + " dk"),
                miniMetric("15. En Çok Tercih Edilen Masa", a.mostPreferredTable().label() + " (" + a.mostPreferredTable().extraInfo() + ")"),
                miniMetric("16. En Az Tercih Edilen Masa", a.leastPreferredTable().label() + " (" + a.leastPreferredTable().extraInfo() + ")"),
                miniMetric("27. Ort. Hazırlanma Süresi", a.averageOrderPrepMinutes() + " dk"),
                miniMetric("28. Rezervasyon İptal Oranı", "%" + a.reservationCancellationRatePct())
        );

        // Ay sonu 8 Yönetici Sorusu kartı
        VBox qaCard = new VBox(8);
        qaCard.getStyleClass().add("lume-card");
        qaCard.setPadding(new Insets(16));
        Label qaTitle = new Label("✦ Ay Sonu Yönetici Özeti (8 Kritik Soru – Gerçek Veritabanı Hesabı)");
        qaTitle.getStyleClass().add("card-title");
        qaCard.getChildren().add(qaTitle);
        GridPane qaGrid = new GridPane();
        qaGrid.setHgap(18); qaGrid.setVgap(6);
        int row = 0;
        for (var entry : a.monthEndExecutiveAnswers().entrySet()) {
            Label q = new Label("• " + entry.getKey());
            q.setStyle("-fx-font-weight: bold;");
            Label ans = new Label(entry.getValue());
            ans.getStyleClass().add("gold-text");
            qaGrid.addRow(row++, q, ans);
        }
        qaCard.getChildren().add(qaGrid);

        // Grafik Izgarası (2 sütunlu)
        GridPane charts = new GridPane();
        charts.setHgap(16); charts.setVgap(16);
        ColumnConstraints c1 = new ColumnConstraints(); c1.setPercentWidth(50);
        ColumnConstraints c2 = new ColumnConstraints(); c2.setPercentWidth(50);
        charts.getColumnConstraints().addAll(c1, c2);

        int r = 0;
        charts.add(wrapChart(lineChart("1. Günlük Gelir Grafiği (TL)", a.dailyRevenueSeries())), 0, r);
        charts.add(wrapChart(barChart("2. Haftalık Gelir Grafiği (TL)", a.weeklyRevenueSeries())), 1, r++);

        charts.add(wrapChart(areaChart("3. Aylık Gelir Grafiği (TL)", a.monthlyRevenueSeries())), 0, r);
        charts.add(wrapChart(barChart("4. Yıllık Gelir Grafiği (TL)", a.yearlyRevenueSeries())), 1, r++);

        charts.add(wrapChart(incomeExpenseChart("5. Aylık Gelir-Gider Karşılaştırması", a.incomeVsExpenseSeries())), 0, r);
        charts.add(wrapChart(lineChart("6. Aylık Net Kâr Grafiği (TL)", a.netProfitSeries())), 1, r++);

        charts.add(wrapChart(horizontalBarChart("7. En Çok Satılan Yemekler (Adet)", a.topSellingProducts())), 0, r);
        charts.add(wrapChart(horizontalBarChart("8. En Az Satılan Yemekler (Adet)", a.leastSellingProducts())), 1, r++);

        charts.add(wrapChart(barChart("9. En Yüksek Puanlı Yemekler", a.highestRatedProducts())), 0, r);
        charts.add(wrapChart(barChart("10. En Düşük Puanlı Yemekler", a.lowestRatedProducts())), 1, r++);

        charts.add(wrapChart(barChart("11. En Yoğun Günler (Sipariş)", a.busiestDays())), 0, r);
        charts.add(wrapChart(areaChart("12. En Yoğun Saatler (Sipariş)", a.busiestHours())), 1, r++);

        charts.add(wrapChart(donutChart("17. Salon, Bahçe ve Teras Tercih Oranları (%)", a.sectionPreferenceRates())), 0, r);
        charts.add(wrapChart(pieChart("18. Bölümlere Göre Gelir (TL)", a.revenueBySection())), 1, r++);

        charts.add(wrapChart(barChart("19. Bölümlere Göre Müşteri Memnuniyeti", a.satisfactionBySection())), 0, r);
        charts.add(wrapChart(barChart("20. Personel Performansı (Ort. Puan)", a.staffPerformance())), 1, r++);

        charts.add(wrapChart(lineChart("21. Müşteri Memnuniyetinin Aylık Değişimi", a.monthlySatisfactionTrend())), 0, r);
        charts.add(wrapChart(pieChart("22. Yıldız Puanı Dağılımı", a.starDistribution())), 1, r++);

        charts.add(wrapChart(barChart("23. En Çok Kullanılan Kampanyalar", a.topCampaigns())), 0, r);
        charts.add(wrapChart(donutChart("24. Sadakat Üyelik Seviyesi Dağılımı", a.loyaltyTierDistribution())), 1, r++);

        charts.add(wrapChart(barChart("25. En Çok Kullanılan Ödüller", a.topRewards())), 0, r);
        charts.add(wrapChart(pieChart("26. Yeni ve Tekrar Gelen Müşteri Oranı", a.newVsReturningCustomers())), 1, r);

        root.getChildren().addAll(title, filterBar, highlights, qaCard, charts);
        return root;
    }

    private static VBox miniMetric(String label, String val) {
        VBox b = new VBox(4);
        b.getStyleClass().add("lume-kpi-card");
        b.setPrefWidth(275);
        Label l = new Label(label); l.getStyleClass().add("subtitle-text");
        Label v = new Label(val); v.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;"); v.setWrapText(true);
        b.getChildren().addAll(l, v);
        return b;
    }

    private static VBox wrapChart(Node chart) {
        VBox box = new VBox(chart);
        box.getStyleClass().add("lume-card");
        box.setPadding(new Insets(10));
        box.setPrefHeight(310);
        return box;
    }

    private static LineChart<String, Number> lineChart(String title, List<NamedValueDto> data) {
        LineChart<String, Number> c = new LineChart<>(new CategoryAxis(), new NumberAxis());
        c.setTitle(title); c.setLegendVisible(false); c.setAnimated(false);
        XYChart.Series<String, Number> s = new XYChart.Series<>();
        for (NamedValueDto d : data) s.getData().add(new XYChart.Data<>(d.label(), d.value()));
        c.getData().add(s);
        attachTooltips(s, data);
        return c;
    }

    private static AreaChart<String, Number> areaChart(String title, List<NamedValueDto> data) {
        AreaChart<String, Number> c = new AreaChart<>(new CategoryAxis(), new NumberAxis());
        c.setTitle(title); c.setLegendVisible(false); c.setAnimated(false);
        XYChart.Series<String, Number> s = new XYChart.Series<>();
        for (NamedValueDto d : data) s.getData().add(new XYChart.Data<>(d.label(), d.value()));
        c.getData().add(s);
        attachTooltips(s, data);
        return c;
    }

    private static BarChart<String, Number> barChart(String title, List<NamedValueDto> data) {
        BarChart<String, Number> c = new BarChart<>(new CategoryAxis(), new NumberAxis());
        c.setTitle(title); c.setLegendVisible(false); c.setAnimated(false);
        XYChart.Series<String, Number> s = new XYChart.Series<>();
        for (NamedValueDto d : data) s.getData().add(new XYChart.Data<>(d.label(), d.value()));
        c.getData().add(s);
        attachTooltips(s, data);
        return c;
    }

    private static BarChart<Number, String> horizontalBarChart(String title, List<NamedValueDto> data) {
        BarChart<Number, String> c = new BarChart<>(new NumberAxis(), new CategoryAxis());
        c.setTitle(title); c.setLegendVisible(false); c.setAnimated(false);
        XYChart.Series<Number, String> s = new XYChart.Series<>();
        for (NamedValueDto d : data) s.getData().add(new XYChart.Data<>(d.value(), d.label()));
        c.getData().add(s);
        return c;
    }

    private static BarChart<String, Number> incomeExpenseChart(String title, List<NamedValueDto> data) {
        BarChart<String, Number> c = new BarChart<>(new CategoryAxis(), new NumberAxis());
        c.setTitle(title); c.setAnimated(false);
        XYChart.Series<String, Number> inc = new XYChart.Series<>(); inc.setName("Gelir");
        XYChart.Series<String, Number> exp = new XYChart.Series<>(); exp.setName("Gider");
        for (NamedValueDto d : data) {
            inc.getData().add(new XYChart.Data<>(d.label(), d.value()));
            exp.getData().add(new XYChart.Data<>(d.label(), d.amount().doubleValue()));
        }
        c.getData().addAll(List.of(inc, exp));
        return c;
    }

    private static PieChart pieChart(String title, List<NamedValueDto> data) {
        var list = FXCollections.<PieChart.Data>observableArrayList();
        for (NamedValueDto d : data) {
            if (d.value() > 0) list.add(new PieChart.Data(d.label() + " (" + d.extraInfo() + ")", d.value()));
        }
        PieChart pc = new PieChart(list);
        pc.setTitle(title);
        pc.setLabelsVisible(true);
        pc.setLegendVisible(false);
        pc.setAnimated(false);
        return pc;
    }

    /**
     * Halka Grafik (Donut Chart): PieChart üzerine merkez dairesi bindirilir.
     */
    private static StackPane donutChart(String title, List<NamedValueDto> data) {
        PieChart pc = pieChart(title, data);
        Circle hole = new Circle(46, Color.web("#F5F0E6"));
        hole.setStroke(Color.web("#C5A46D"));
        hole.setStrokeWidth(2);
        StackPane sp = new StackPane(pc, hole);
        return sp;
    }

    private static void attachTooltips(XYChart.Series<String, Number> series, List<NamedValueDto> data) {
        for (int i = 0; i < series.getData().size() && i < data.size(); i++) {
            XYChart.Data<String, Number> pt = series.getData().get(i);
            NamedValueDto nv = data.get(i);
            pt.nodeProperty().addListener((obs, o, node) -> {
                if (node != null) {
                    String txt = nv.label() + ": " + String.format("%.2f", nv.value())
                            + (nv.extraInfo() != null && !nv.extraInfo().isBlank() ? " (" + nv.extraInfo() + ")" : "");
                    Tooltip.install(node, new Tooltip(txt));
                }
            });
        }
    }
}
