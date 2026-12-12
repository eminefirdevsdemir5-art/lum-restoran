package com.lume.backend.service;

import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.*;
import com.lume.common.dto.ManagementDtos.*;
import com.lume.common.enums.DomainEnums.ReportType;
import com.lume.common.utility.TurkishFormatters;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 15 farklı rapor için OOP Abstract/Polymorphic OpenPDF ve Apache POI Excel dışa aktarma servisi.
 * Tam Türkçe karakter desteği (Arial / DejaVu / Identity-H) sağlar.
 */
@Service
public class ReportExportService {

    public record ReportDataset(
            String title,
            LocalDate from,
            LocalDate to,
            List<String> summaryLines,
            List<String> headers,
            List<List<String>> rows
    ) {}

    /**
     * OOP Abstraction & Interface: Rapor dışa aktarıcı sözleşmesi.
     */
    public interface ReportExporter {
        byte[] export(ReportDataset dataset) throws Exception;
    }

    /**
     * OOP Inheritance: Ortak rapor doğrulama ve şablon akışı.
     */
    public abstract static class AbstractReportExporter implements ReportExporter {
        @Override
        public final byte[] export(ReportDataset dataset) throws Exception {
            if (dataset == null) throw new IllegalArgumentException("Rapor verisi boş olamaz.");
            return doExport(dataset);
        }
        protected abstract byte[] doExport(ReportDataset dataset) throws Exception;
    }

    private final AnalyticsService analyticsService;
    private final StaffAndFinanceService staffAndFinanceService;
    private final InventoryService inventoryService;
    private final ReservationService reservationService;

    public ReportExportService(
            AnalyticsService analyticsService,
            StaffAndFinanceService staffAndFinanceService,
            InventoryService inventoryService,
            ReservationService reservationService
    ) {
        this.analyticsService = analyticsService;
        this.staffAndFinanceService = staffAndFinanceService;
        this.inventoryService = inventoryService;
        this.reservationService = reservationService;
    }

    public byte[] exportPdf(ReportType type, LocalDate from, LocalDate to) {
        try {
            return new PdfReportExporter().export(buildDataset(type, from, to));
        } catch (Exception ex) {
            throw new RuntimeException("PDF raporu oluşturulamadı: " + ex.getMessage(), ex);
        }
    }

    public byte[] exportExcel(ReportType type, LocalDate from, LocalDate to) {
        try {
            return new ExcelReportExporter().export(buildDataset(type, from, to));
        } catch (Exception ex) {
            throw new RuntimeException("Excel raporu oluşturulamadı: " + ex.getMessage(), ex);
        }
    }

    private ReportDataset buildDataset(ReportType type, LocalDate from, LocalDate to) {
        LocalDate end = to != null ? to : LocalDate.now();
        LocalDate start = switch (type) {
            case DAILY_SALES -> end;
            case WEEKLY_SALES -> end.minusDays(7);
            case MONTHLY_SALES -> end.withDayOfMonth(1);
            case YEARLY_SALES -> end.withDayOfYear(1);
            default -> from != null ? from : end.minusMonths(6);
        };
        AnalyticsBundleDto a = analyticsService.computeAnalytics(start, end);
        FinanceSummaryDto fin = staffAndFinanceService.getFinanceSummary(start, end);

        List<String> summary = new ArrayList<>();
        List<String> headers = new ArrayList<>();
        List<List<String>> rows = new ArrayList<>();

        switch (type) {
            case DAILY_SALES, WEEKLY_SALES, MONTHLY_SALES, YEARLY_SALES -> {
                summary.add("Toplam Satış Geliri: " + TurkishFormatters.formatCurrency(fin.salesRevenue()));
                summary.add("Ortalama Müşteri Harcaması: " + TurkishFormatters.formatCurrency(a.averageCustomerSpend()));
                summary.add("En Çok Satan Ürün: " + (a.topSellingProducts().isEmpty() ? "-" : a.topSellingProducts().get(0).label()));
                headers.addAll(List.of("Dönem", "Gelir (TL)", "Detay"));
                List<NamedValueDto> series = switch (type) {
                    case DAILY_SALES -> a.dailyRevenueSeries();
                    case WEEKLY_SALES -> a.weeklyRevenueSeries();
                    case YEARLY_SALES -> a.yearlyRevenueSeries();
                    default -> a.monthlyRevenueSeries();
                };
                for (NamedValueDto nv : series) {
                    rows.add(List.of(nv.label(), TurkishFormatters.formatCurrency(nv.amount()), nv.extraInfo()));
                }
            }
            case INCOME_EXPENSE, NET_PROFIT -> {
                summary.add("Satış Geliri: " + TurkishFormatters.formatCurrency(fin.salesRevenue()));
                summary.add("Diğer Gelirler: " + TurkishFormatters.formatCurrency(fin.otherIncomeTotal()));
                summary.add("Toplam Gider: " + TurkishFormatters.formatCurrency(fin.totalExpenses()));
                summary.add("Net Kâr (İşletme Göstergesi): " + TurkishFormatters.formatCurrency(fin.netProfit()));
                headers.addAll(List.of("Ay", "Gelir (TL)", "Gider (TL)", "Net Kâr (TL)"));
                for (int i = 0; i < a.incomeVsExpenseSeries().size(); i++) {
                    NamedValueDto ie = a.incomeVsExpenseSeries().get(i);
                    NamedValueDto np = a.netProfitSeries().get(i);
                    rows.add(List.of(ie.label(),
                            TurkishFormatters.formatCurrency(BigDecimal.valueOf(ie.value())),
                            TurkishFormatters.formatCurrency(ie.amount()),
                            TurkishFormatters.formatCurrency(np.amount())));
                }
            }
            case TABLE_PREFERENCE -> {
                summary.add("En Çok Tercih Edilen Masa: " + a.mostPreferredTable().label() + " (" + a.mostPreferredTable().extraInfo() + ")");
                summary.add("En Az Tercih Edilen Masa: " + a.leastPreferredTable().label() + " (" + a.leastPreferredTable().extraInfo() + ")");
                summary.add("Ortalama Masa Kullanım Süresi: " + a.averageTableUsageMinutes() + " dk");
                headers.addAll(List.of("Bölüm", "Tercih Oranı (%)", "Oturum Sayısı"));
                for (NamedValueDto s : a.sectionPreferenceRates()) {
                    rows.add(List.of(s.label(), "%" + s.value(), s.amount().toPlainString()));
                }
            }
            case SECTION_COMPARISON -> {
                summary.add("Salon, Bahçe ve Teras Gelir, Tercih ve Memnuniyet Karşılaştırması");
                headers.addAll(List.of("Bölüm", "Gelir (TL)", "Tercih Oranı"));
                for (int i = 0; i < a.revenueBySection().size(); i++) {
                    NamedValueDto rev = a.revenueBySection().get(i);
                    String pref = a.sectionPreferenceRates().stream()
                            .filter(p -> p.label().equals(rev.label())).findFirst().map(NamedValueDto::extraInfo).orElse("-");
                    rows.add(List.of(rev.label(), TurkishFormatters.formatCurrency(rev.amount()), pref));
                }
            }
            case PRODUCT_SALES -> {
                summary.add("En Çok Satan İlk 10 Ürün");
                headers.addAll(List.of("Ürün Adı", "Satış Adedi", "Toplam Tutar"));
                for (NamedValueDto p : a.topSellingProducts()) {
                    rows.add(List.of(p.label(), String.valueOf((int) p.value()), TurkishFormatters.formatCurrency(p.amount())));
                }
            }
            case INVENTORY_STOCK -> {
                var invList = inventoryService.listInventory();
                long crit = invList.stream().filter(InventoryItemDto::critical).count();
                summary.add("Toplam Malzeme Çeşidi: " + invList.size() + " | Kritik Stok Sayısı: " + crit);
                headers.addAll(List.of("Kod", "Malzeme", "Mevcut Stok", "Birim", "Min. Seviye", "Durum", "Tedarikçi"));
                for (InventoryItemDto item : invList) {
                    rows.add(List.of(item.code(), item.name(), item.quantity().toPlainString(), item.unit(),
                            item.minThreshold().toPlainString(), item.critical() ? "KRİTİK" : "Normal", item.supplierName()));
                }
            }
            case STAFF_PERFORMANCE -> {
                summary.add("Garson ve Personel Servis Performans Raporu");
                headers.addAll(List.of("Personel", "Departman", "Görev", "Tamamlanan Sipariş", "Ort. Puan"));
                for (EmployeeDto emp : staffAndFinanceService.listEmployees(false)) {
                    rows.add(List.of(emp.firstName() + " " + emp.lastName(), emp.department(), emp.jobTitle(),
                            String.valueOf(emp.completedOrders()), String.valueOf(emp.averageCustomerRating())));
                }
            }
            case CUSTOMER_SATISFACTION -> {
                summary.add("Genel Ortalama Puan: " + a.kpis().averageCustomerRating() + " / 5.0");
                headers.addAll(List.of("Bölüm / Kriter", "Ortalama Puan", "Değerlendirme"));
                for (NamedValueDto s : a.satisfactionBySection()) {
                    rows.add(List.of(s.label(), String.valueOf(s.value()), s.extraInfo()));
                }
            }
            case RESERVATIONS -> {
                var resList = reservationService.listAllReservations(start, end);
                summary.add("Toplam Rezervasyon: " + resList.size() + " | İptal Oranı: %" + a.reservationCancellationRatePct());
                headers.addAll(List.of("Kod", "Müşteri", "Tarih", "Saat", "Bölüm / Masa", "Kişi", "Durum"));
                for (var r : resList) {
                    rows.add(List.of(r.reservationCode(), r.customerName(), TurkishFormatters.formatDate(r.reservationDate()),
                            TurkishFormatters.formatTime(r.startTime()), r.sectionName() + " / " + r.tableCode(),
                            String.valueOf(r.guestCount()), r.status().getLabel()));
                }
            }
            case LOYALTY_POINTS -> {
                summary.add("Lumé Privilege Üyelik Seviyesi Dağılımı");
                headers.addAll(List.of("Üyelik Seviyesi", "Üye Sayısı", "Detay"));
                for (NamedValueDto t : a.loyaltyTierDistribution()) {
                    rows.add(List.of(t.label(), String.valueOf((int) t.value()), t.extraInfo()));
                }
            }
            case CAMPAIGN_PERFORMANCE -> {
                summary.add("Kampanya Kullanım Performansı");
                headers.addAll(List.of("Kampanya Adı", "Kullanım Sayısı", "İndirim Değeri"));
                for (NamedValueDto c : a.topCampaigns()) {
                    rows.add(List.of(c.label(), String.valueOf((int) c.value()), c.amount().toPlainString()));
                }
            }
        }
        return new ReportDataset(type.getTurkishTitle(), start, end, summary, headers, rows);
    }

    private static class PdfReportExporter extends AbstractReportExporter {
        @Override
        protected byte[] doExport(ReportDataset ds) throws Exception {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            Document doc = new Document(PageSize.A4, 36, 36, 54, 48);
            PdfWriter writer = PdfWriter.getInstance(doc, out);

            BaseFont bf = loadTurkishBaseFont();
            Font brandFont = new Font(bf, 20, Font.BOLD, new Color(0xC5, 0xA4, 0x6D));
            Font sloganFont = new Font(bf, 10, Font.ITALIC, new Color(0xF5, 0xF0, 0xE6));
            Font titleFont = new Font(bf, 15, Font.BOLD, new Color(0x23, 0x23, 0x23));
            Font subFont = new Font(bf, 9, Font.NORMAL, new Color(0x55, 0x55, 0x55));
            Font headerFont = new Font(bf, 10, Font.BOLD, Color.WHITE);
            Font cellFont = new Font(bf, 9, Font.NORMAL, new Color(0x23, 0x23, 0x23));
            Font footerFont = new Font(bf, 8, Font.NORMAL, new Color(0x66, 0x66, 0x66));

            writer.setPageEvent(new PdfPageEventHelper() {
                @Override
                public void onEndPage(PdfWriter w, Document d) {
                    ColumnText.showTextAligned(w.getDirectContent(), Element.ALIGN_RIGHT,
                            new Phrase("Lumé Restaurant • Sayfa " + w.getPageNumber(), footerFont),
                            d.right(), d.bottom() - 18, 0);
                }
            });

            doc.open();

            // Lüks Marka Üst Bandı
            PdfPTable banner = new PdfPTable(1);
            banner.setWidthPercentage(100);
            PdfPCell bCell = new PdfPCell();
            bCell.setBackgroundColor(new Color(0x34, 0x48, 0x3D));
            bCell.setBorderColor(new Color(0xC5, 0xA4, 0x6D));
            bCell.setBorderWidth(2f);
            bCell.setPadding(14);
            Paragraph pBrand = new Paragraph("LUMÉ RESTAURANT", brandFont);
            pBrand.setAlignment(Element.ALIGN_CENTER);
            Paragraph pSlogan = new Paragraph("A Taste of Elegance", sloganFont);
            pSlogan.setAlignment(Element.ALIGN_CENTER);
            bCell.addElement(pBrand);
            bCell.addElement(pSlogan);
            banner.addCell(bCell);
            doc.add(banner);

            doc.add(new Paragraph(" "));
            doc.add(new Paragraph(ds.title(), titleFont));
            doc.add(new Paragraph("Tarih Aralığı: " + TurkishFormatters.formatDate(ds.from())
                    + " - " + TurkishFormatters.formatDate(ds.to())
                    + "   |   Rapor Tarihi: " + TurkishFormatters.formatDateTime(LocalDateTime.now()), subFont));
            doc.add(new Paragraph(" "));

            // Özet Kutusu
            PdfPTable sumBox = new PdfPTable(1);
            sumBox.setWidthPercentage(100);
            PdfPCell sCell = new PdfPCell();
            sCell.setBackgroundColor(new Color(0xF5, 0xF0, 0xE6));
            sCell.setBorderColor(new Color(0xC5, 0xA4, 0x6D));
            sCell.setPadding(10);
            for (String line : ds.summaryLines()) {
                sCell.addElement(new Paragraph("• " + line, cellFont));
            }
            sumBox.addCell(sCell);
            doc.add(sumBox);
            doc.add(new Paragraph(" "));

            // Veri Tablosu
            if (!ds.headers().isEmpty()) {
                PdfPTable table = new PdfPTable(ds.headers().size());
                table.setWidthPercentage(100);
                table.setHeaderRows(1);
                for (String h : ds.headers()) {
                    PdfPCell hc = new PdfPCell(new Phrase(h, headerFont));
                    hc.setBackgroundColor(new Color(0x23, 0x23, 0x23));
                    hc.setPadding(7);
                    table.addCell(hc);
                }
                boolean alt = false;
                for (List<String> row : ds.rows()) {
                    for (String val : row) {
                        PdfPCell cc = new PdfPCell(new Phrase(val == null ? "" : val, cellFont));
                        cc.setBackgroundColor(alt ? new Color(0xFA, 0xF7, 0xF1) : Color.WHITE);
                        cc.setPadding(6);
                        table.addCell(cc);
                    }
                    alt = !alt;
                }
                doc.add(table);
            }

            doc.close();
            return out.toByteArray();
        }

        private BaseFont loadTurkishBaseFont() throws Exception {
            List<String> candidates = List.of(
                    // Windows
                    "C:/Windows/Fonts/arial.ttf",
                    "C:/Windows/Fonts/segoeui.ttf",
                    "C:/Windows/Fonts/calibri.ttf",
                    // macOS
                    "/System/Library/Fonts/Supplemental/Arial.ttf",
                    "/System/Library/Fonts/Supplemental/Arial Unicode.ttf",
                    "/Library/Fonts/Arial.ttf",
                    "/System/Library/Fonts/Supplemental/Verdana.ttf",
                    "/System/Library/Fonts/Supplemental/Tahoma.ttf",
                    // Linux
                    "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
                    "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf",
                    "/usr/share/fonts/truetype/freefont/FreeSans.ttf"
            );
            for (String path : candidates) {
                try {
                    if (Files.exists(Path.of(path))) {
                        return BaseFont.createFont(path, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
                    }
                } catch (Exception ignored) {
                    // Sonraki sistem fontunu dene
                }
            }
            return BaseFont.createFont(BaseFont.HELVETICA, BaseFont.CP1250, BaseFont.NOT_EMBEDDED);
        }
    }

    private static class ExcelReportExporter extends AbstractReportExporter {
        @Override
        protected byte[] doExport(ReportDataset ds) throws Exception {
            try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                Sheet sheet = wb.createSheet("Lume Rapor");

                CellStyle titleStyle = wb.createCellStyle();
                org.apache.poi.ss.usermodel.Font tf = wb.createFont();
                tf.setBold(true);
                tf.setFontHeightInPoints((short) 14);
                titleStyle.setFont(tf);

                CellStyle headerStyle = wb.createCellStyle();
                headerStyle.setFillForegroundColor(IndexedColors.DARK_GREEN.getIndex());
                headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
                org.apache.poi.ss.usermodel.Font hf = wb.createFont();
                hf.setBold(true);
                hf.setColor(IndexedColors.WHITE.getIndex());
                headerStyle.setFont(hf);

                int rIdx = 0;
                Row r0 = sheet.createRow(rIdx++);
                Cell c0 = r0.createCell(0);
                c0.setCellValue("LUMÉ RESTAURANT – " + ds.title());
                c0.setCellStyle(titleStyle);

                Row r1 = sheet.createRow(rIdx++);
                r1.createCell(0).setCellValue("Tarih Aralığı: " + TurkishFormatters.formatDate(ds.from())
                        + " - " + TurkishFormatters.formatDate(ds.to()));

                for (String sum : ds.summaryLines()) {
                    Row rs = sheet.createRow(rIdx++);
                    rs.createCell(0).setCellValue(sum);
                }
                rIdx++;

                int headerRowIdx = rIdx;
                Row hr = sheet.createRow(rIdx++);
                for (int i = 0; i < ds.headers().size(); i++) {
                    Cell hc = hr.createCell(i);
                    hc.setCellValue(ds.headers().get(i));
                    hc.setCellStyle(headerStyle);
                }

                for (List<String> rowData : ds.rows()) {
                    Row dr = sheet.createRow(rIdx++);
                    for (int i = 0; i < rowData.size(); i++) {
                        dr.createCell(i).setCellValue(rowData.get(i) == null ? "" : rowData.get(i));
                    }
                }

                if (!ds.headers().isEmpty()) {
                    sheet.setAutoFilter(new CellRangeAddress(headerRowIdx, Math.max(headerRowIdx, rIdx - 1), 0, ds.headers().size() - 1));
                    for (int i = 0; i < ds.headers().size(); i++) {
                        sheet.autoSizeColumn(i);
                    }
                }
                wb.write(out);
                return out.toByteArray();
            }
        }
    }
}
