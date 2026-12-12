package com.lume.backend.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.lume.backend.entity.*;
import com.lume.backend.exception.LumeBusinessException;
import com.lume.backend.repository.*;
import com.lume.common.dto.TableDtos.*;
import com.lume.common.enums.DomainEnums.ReservationStatus;
import com.lume.common.enums.OrderStatus;
import com.lume.common.enums.TableStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.List;

@Service
public class TableAndQrService {

    private final RestaurantSectionRepository sectionRepository;
    private final RestaurantTableRepository tableRepository;
    private final TableSessionRepository sessionRepository;
    private final QrTableTokenRepository qrTokenRepository;
    private final OrderRepository orderRepository;
    private final ReservationRepository reservationRepository;
    private final EmployeeRepository employeeRepository;
    private final CustomerRepository customerRepository;
    private final AuditAndNotificationService notificationService;
    private final String publicBaseUrl;

    public TableAndQrService(
            RestaurantSectionRepository sectionRepository,
            RestaurantTableRepository tableRepository,
            TableSessionRepository sessionRepository,
            QrTableTokenRepository qrTokenRepository,
            OrderRepository orderRepository,
            ReservationRepository reservationRepository,
            EmployeeRepository employeeRepository,
            CustomerRepository customerRepository,
            AuditAndNotificationService notificationService,
            @Value("${lume.public-base-url:http://localhost:8085}") String publicBaseUrl
    ) {
        this.sectionRepository = sectionRepository;
        this.tableRepository = tableRepository;
        this.sessionRepository = sessionRepository;
        this.qrTokenRepository = qrTokenRepository;
        this.orderRepository = orderRepository;
        this.reservationRepository = reservationRepository;
        this.employeeRepository = employeeRepository;
        this.customerRepository = customerRepository;
        this.notificationService = notificationService;
        this.publicBaseUrl = publicBaseUrl;
    }

    public List<SectionDto> listSections() {
        List<RestaurantTable> allTables = tableRepository.findByActiveTrueOrderBySectionIdAscTableNumberAsc();
        return sectionRepository.findByActiveTrueOrderByDisplayOrderAsc().stream().map(s -> {
            List<RestaurantTable> secTables = allTables.stream().filter(t -> t.getSection().getId().equals(s.getId())).toList();
            long avail = secTables.stream().filter(t -> t.getStatus() == TableStatus.AVAILABLE).count();
            long occ = secTables.stream().filter(t -> t.getStatus() == TableStatus.OCCUPIED).count();
            return new SectionDto(s.getId(), s.getCode(), s.getName(), s.getDescription(), s.getDisplayOrder(),
                    secTables.size(), avail, occ);
        }).toList();
    }

    public List<TableDto> listTables(Long sectionId) {
        List<RestaurantTable> tables = sectionId == null
                ? tableRepository.findByActiveTrueOrderBySectionIdAscTableNumberAsc()
                : tableRepository.findBySectionIdAndActiveTrueOrderByTableNumberAsc(sectionId);
        return tables.stream().map(this::toTableDto).toList();
    }

    public TableDto getTable(Long tableId) {
        return toTableDto(tableRepository.findById(tableId)
                .orElseThrow(() -> new LumeBusinessException("Masa bulunamadı.")));
    }

    @Transactional
    public TableDto openTable(Long tableId, TableOpenRequest req) {
        RestaurantTable table = tableRepository.findById(tableId)
                .orElseThrow(() -> new LumeBusinessException("Masa bulunamadı."));
        int guests = (req != null && req.guestCount() != null && req.guestCount() > 0) ? req.guestCount() : 2;
        if (guests > table.getCapacity() + 2) {
            throw new LumeBusinessException("Müşteri sayısı masa kapasitesini (" + table.getCapacity() + ") aşıyor.");
        }

        TableSession session = sessionRepository.findFirstByTableIdAndStatusOrderByOpenedAtDesc(tableId, "OPEN")
                .orElseGet(() -> {
                    TableSession s = new TableSession();
                    s.setTable(table);
                    s.setGuestCount(guests);
                    s.setOpenedAt(LocalDateTime.now());
                    s.setStatus("OPEN");
                    s.setSessionToken("SES-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase());
                    if (req != null && req.customerId() != null) {
                        s.setCustomer(customerRepository.findById(req.customerId()).orElse(null));
                    }
                    if (req != null && req.waiterId() != null) {
                        s.setWaiter(employeeRepository.findById(req.waiterId()).orElse(table.getAssignedWaiter()));
                    } else {
                        s.setWaiter(table.getAssignedWaiter());
                    }
                    s.setNotes(req != null ? req.notes() : null);
                    return sessionRepository.save(s);
                });

        table.setStatus(TableStatus.OCCUPIED);
        tableRepository.save(table);

        // Aktif masa oturumu için doğrulamalı QR erişim anahtarı oluştur
        QrTableToken qrToken = new QrTableToken();
        qrToken.setTable(table);
        qrToken.setTableSession(session);
        qrToken.setAccessToken(session.getSessionToken());
        qrToken.setExpiresAt(LocalDateTime.now().plusHours(6));
        qrToken.setActive(true);
        qrTokenRepository.save(qrToken);

        notificationService.broadcastRefresh("TABLE_UPDATED", "ALL", null,
                "Masa Açıldı", table.getTableCode() + " (" + table.getSection().getName() + ") açıldı.", table.getId());
        return toTableDto(table);
    }

    @Transactional
    public TableDto closeTable(Long tableId, boolean force) {
        RestaurantTable table = tableRepository.findById(tableId)
                .orElseThrow(() -> new LumeBusinessException("Masa bulunamadı."));
        List<Order> unpaid = orderRepository.findByTableIdAndStatusNotInOrderByOrderedAtDesc(tableId, List.of(OrderStatus.CANCELLED))
                .stream().filter(o -> o.getRemainingAmount().compareTo(BigDecimal.ZERO) > 0).toList();
        if (!force && !unpaid.isEmpty()) {
            throw new LumeBusinessException("Ödenmemiş hesap bulunduğundan masa kapatılamaz. Önce ödemeyi tamamlayın.");
        }
        sessionRepository.findFirstByTableIdAndStatusOrderByOpenedAtDesc(tableId, "OPEN").ifPresent(s -> {
            s.setStatus("CLOSED");
            s.setClosedAt(LocalDateTime.now());
            sessionRepository.save(s);
        });
        // Birleştirilmiş alt masaları da serbest bırak
        for (RestaurantTable child : tableRepository.findByActiveTrueOrderBySectionIdAscTableNumberAsc()) {
            if (tableId.equals(child.getMergedParentTableId())) {
                child.setMergedParentTableId(null);
                child.setStatus(TableStatus.CLEANING);
                tableRepository.save(child);
            }
        }
        table.setStatus(TableStatus.CLEANING);
        tableRepository.save(table);
        notificationService.broadcastRefresh("TABLE_UPDATED", "ALL", null,
                "Masa Kapatıldı", table.getTableCode() + " temizlik aşamasına alındı.", table.getId());
        return toTableDto(table);
    }

    @Transactional
    public TableDto updateStatus(Long tableId, TableStatus status) {
        RestaurantTable table = tableRepository.findById(tableId)
                .orElseThrow(() -> new LumeBusinessException("Masa bulunamadı."));
        table.setStatus(status);
        tableRepository.save(table);
        notificationService.broadcastRefresh("TABLE_UPDATED", "ALL", null,
                "Masa Durumu", table.getTableCode() + " -> " + status.getTurkishLabel(), table.getId());
        return toTableDto(table);
    }

    @Transactional
    public TableDto assignWaiter(Long tableId, Long employeeId) {
        RestaurantTable table = tableRepository.findById(tableId)
                .orElseThrow(() -> new LumeBusinessException("Masa bulunamadı."));
        Employee emp = employeeId != null ? employeeRepository.findById(employeeId)
                .orElseThrow(() -> new LumeBusinessException("Garson bulunamadı.")) : null;
        table.setAssignedWaiter(emp);
        tableRepository.save(table);
        sessionRepository.findFirstByTableIdAndStatusOrderByOpenedAtDesc(tableId, "OPEN").ifPresent(s -> {
            s.setWaiter(emp);
            sessionRepository.save(s);
        });
        return toTableDto(table);
    }

    @Transactional
    public TableDto transferTable(Long sourceTableId, Long targetTableId) {
        if (sourceTableId.equals(targetTableId)) {
            throw new LumeBusinessException("Kaynak ve hedef masa aynı olamaz.");
        }
        RestaurantTable source = tableRepository.findById(sourceTableId)
                .orElseThrow(() -> new LumeBusinessException("Kaynak masa bulunamadı."));
        RestaurantTable target = tableRepository.findById(targetTableId)
                .orElseThrow(() -> new LumeBusinessException("Hedef masa bulunamadı."));
        if (target.getStatus() != TableStatus.AVAILABLE) {
            throw new LumeBusinessException("Hedef masa boş olmalıdır.");
        }
        TableSession activeSession = sessionRepository.findFirstByTableIdAndStatusOrderByOpenedAtDesc(sourceTableId, "OPEN")
                .orElseThrow(() -> new LumeBusinessException("Taşınacak aktif masa oturumu bulunamadı."));
        activeSession.setTable(target);
        sessionRepository.save(activeSession);

        List<Order> orders = orderRepository.findByTableSessionIdOrderByOrderedAtDesc(activeSession.getId());
        for (Order o : orders) {
            o.setTable(target);
        }
        orderRepository.saveAll(orders);

        source.setStatus(TableStatus.CLEANING);
        target.setStatus(TableStatus.OCCUPIED);
        tableRepository.save(source);
        tableRepository.save(target);

        notificationService.broadcastRefresh("TABLE_UPDATED", "ALL", null,
                "Masa Değiştirildi", source.getTableCode() + " -> " + target.getTableCode(), target.getId());
        return toTableDto(target);
    }

    @Transactional
    public TableDto mergeTables(Long parentTableId, List<Long> childIds) {
        RestaurantTable parent = tableRepository.findById(parentTableId)
                .orElseThrow(() -> new LumeBusinessException("Ana masa bulunamadı."));
        if (childIds == null || childIds.isEmpty()) {
            throw new LumeBusinessException("Birleştirilecek masa seçilmedi.");
        }
        for (Long cid : childIds) {
            if (cid.equals(parentTableId)) continue;
            RestaurantTable child = tableRepository.findById(cid)
                    .orElseThrow(() -> new LumeBusinessException("Masa bulunamadı: " + cid));
            child.setMergedParentTableId(parentTableId);
            child.setStatus(TableStatus.OCCUPIED);
            tableRepository.save(child);
        }
        parent.setStatus(TableStatus.OCCUPIED);
        tableRepository.save(parent);
        notificationService.broadcastRefresh("TABLE_UPDATED", "ALL", null,
                "Masalar Birleştirildi", parent.getTableCode() + " ana masa olarak birleştirildi.", parent.getId());
        return toTableDto(parent);
    }

    @Transactional
    public TableDto createTable(TableCreateRequest req) {
        RestaurantSection section = sectionRepository.findById(req.sectionId())
                .orElseThrow(() -> new LumeBusinessException("Bölüm bulunamadı."));
        RestaurantTable t = new RestaurantTable();
        t.setSection(section);
        t.setTableCode(req.tableCode().trim().toUpperCase());
        t.setTableNumber(req.tableNumber());
        t.setCapacity(req.capacity());
        t.setShape(req.shape() != null ? req.shape() : com.lume.common.enums.DomainEnums.TableShape.ROUND);
        t.setPosX(req.posX());
        t.setPosY(req.posY());
        t.setWidth(req.width() > 40 ? req.width() : 92.0);
        t.setHeight(req.height() > 40 ? req.height() : 92.0);
        t.setQrCodeKey("QR-" + t.getTableCode() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        t = tableRepository.save(t);
        notificationService.broadcastRefresh("TABLE_UPDATED", "ALL", null,
                "Yeni Masa Eklendi", t.getTableCode() + " oluşturuldu.", t.getId());
        return toTableDto(t);
    }

    @Transactional
    public TableDto updateLayout(Long tableId, TableLayoutUpdateRequest req) {
        RestaurantTable t = tableRepository.findById(tableId)
                .orElseThrow(() -> new LumeBusinessException("Masa bulunamadı."));
        t.setPosX(req.posX());
        t.setPosY(req.posY());
        if (req.width() != null && req.width() >= 50) t.setWidth(req.width());
        if (req.height() != null && req.height() >= 50) t.setHeight(req.height());
        if (req.capacity() != null && req.capacity() >= 1) t.setCapacity(req.capacity());
        if (req.shape() != null) t.setShape(req.shape());
        tableRepository.save(t);
        notificationService.broadcastRefresh("TABLE_UPDATED", "ALL", null,
                "Yerleşim Güncellendi", t.getTableCode() + " konumu kaydedildi.", t.getId());
        return toTableDto(t);
    }

    /**
     * Lumé Restaurant logosu, masa numarası, bölüm ve QR kodu içeren markalı PNG üretir.
     */
    public QrInfoDto generateTableQr(Long tableId) {
        RestaurantTable table = tableRepository.findById(tableId)
                .orElseThrow(() -> new LumeBusinessException("Masa bulunamadı."));
        String sessionToken = sessionRepository.findFirstByTableIdAndStatusOrderByOpenedAtDesc(tableId, "OPEN")
                .map(TableSession::getSessionToken)
                .orElse("PREVIEW");
        String url = publicBaseUrl + "/qr/table/" + table.getQrCodeKey() + "?session=" + sessionToken;
        byte[] png = renderBrandedQrPng(table, url);
        return new QrInfoDto(
                table.getId(), table.getTableCode(), table.getSection().getName(),
                table.getQrCodeKey(), url, sessionToken, Base64.getEncoder().encodeToString(png)
        );
    }

    public byte[] generateTableQrBytes(Long tableId) {
        RestaurantTable table = tableRepository.findById(tableId)
                .orElseThrow(() -> new LumeBusinessException("Masa bulunamadı."));
        String sessionToken = sessionRepository.findFirstByTableIdAndStatusOrderByOpenedAtDesc(tableId, "OPEN")
                .map(TableSession::getSessionToken)
                .orElse("PREVIEW");
        String url = publicBaseUrl + "/qr/table/" + table.getQrCodeKey() + "?session=" + sessionToken;
        return renderBrandedQrPng(table, url);
    }

    private byte[] renderBrandedQrPng(RestaurantTable table, String url) {
        try {
            int qrSize = 280;
            Map<EncodeHintType, Object> hints = Map.of(
                    EncodeHintType.CHARACTER_SET, "UTF-8",
                    EncodeHintType.MARGIN, 1
            );
            BitMatrix matrix = new QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, qrSize, qrSize, hints);

            int cardW = 380;
            int cardH = 480;
            BufferedImage img = new BufferedImage(cardW, cardH, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            // Krem arka plan (#F5F0E6) ve Altın çerçeve (#C5A46D)
            g.setColor(new Color(0xF5, 0xF0, 0xE6));
            g.fillRect(0, 0, cardW, cardH);
            g.setColor(new Color(0xC5, 0xA4, 0x6D));
            g.setStroke(new BasicStroke(4f));
            g.drawRoundRect(12, 12, cardW - 24, cardH - 24, 24, 24);

            // Üst marka şeridi (Zümrüt #34483D)
            g.setColor(new Color(0x34, 0x48, 0x3D));
            g.fillRoundRect(22, 22, cardW - 44, 78, 16, 16);

            g.setColor(new Color(0xC5, 0xA4, 0x6D));
            g.setFont(new Font("Serif", Font.BOLD, 24));
            FontMetrics fmTitle = g.getFontMetrics();
            String brand = "LUMÉ RESTAURANT";
            g.drawString(brand, (cardW - fmTitle.stringWidth(brand)) / 2, 56);

            g.setColor(new Color(0xF5, 0xF0, 0xE6));
            g.setFont(new Font("SansSerif", Font.ITALIC, 12));
            FontMetrics fmSlogan = g.getFontMetrics();
            String slogan = "A Taste of Elegance";
            g.drawString(slogan, (cardW - fmSlogan.stringWidth(slogan)) / 2, 80);

            // QR alanı
            int qrX = (cardW - qrSize) / 2;
            int qrY = 114;
            g.setColor(Color.WHITE);
            g.fillRoundRect(qrX - 10, qrY - 10, qrSize + 20, qrSize + 20, 14, 14);
            g.setColor(new Color(0x23, 0x23, 0x23));
            for (int x = 0; x < qrSize; x++) {
                for (int y = 0; y < qrSize; y++) {
                    if (matrix.get(x, y)) {
                        g.fillRect(qrX + x, qrY + y, 1, 1);
                    }
                }
            }

            // Masa bilgisi
            g.setColor(new Color(0x23, 0x23, 0x23));
            g.setFont(new Font("SansSerif", Font.BOLD, 20));
            String tableLine = table.getSection().getName().toUpperCase() + "  •  MASA " + table.getTableCode();
            FontMetrics fmTable = g.getFontMetrics();
            g.drawString(tableLine, (cardW - fmTable.stringWidth(tableLine)) / 2, 434);

            g.setColor(new Color(0x55, 0x55, 0x55));
            g.setFont(new Font("SansSerif", Font.PLAIN, 12));
            String hint = "Dijital menüyü incelemek için okutunuz";
            FontMetrics fmHint = g.getFontMetrics();
            g.drawString(hint, (cardW - fmHint.stringWidth(hint)) / 2, 456);

            g.dispose();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(img, "png", out);
            return out.toByteArray();
        } catch (Exception ex) {
            throw new LumeBusinessException("QR kod üretilemedi: " + ex.getMessage());
        }
    }

    public TableDto toTableDto(RestaurantTable t) {
        TableSession active = sessionRepository.findFirstByTableIdAndStatusOrderByOpenedAtDesc(t.getId(), "OPEN").orElse(null);
        List<Order> activeOrders = active != null
                ? orderRepository.findByTableSessionIdOrderByOrderedAtDesc(active.getId()).stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED).toList()
                : List.of();
        BigDecimal billTotal = activeOrders.stream().map(Order::getRemainingAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        Long occupiedMin = active != null ? Duration.between(active.getOpenedAt(), LocalDateTime.now()).toMinutes() : null;

        String resInfo = reservationRepository.findByTableIdAndReservationDateAndStatusIn(
                        t.getId(), LocalDate.now(), List.of(ReservationStatus.CONFIRMED, ReservationStatus.PENDING))
                .stream().findFirst()
                .map(r -> r.getStartTime() + " - " + r.getCustomer().getUser().getFullName() + " (" + r.getGuestCount() + " kişi)")
                .orElse(null);

        return new TableDto(
                t.getId(), t.getSection().getId(), t.getSection().getCode(), t.getSection().getName(),
                t.getTableCode(), t.getTableNumber(), t.getCapacity(), t.getStatus(), t.getShape(),
                t.getPosX(), t.getPosY(), t.getWidth(), t.getHeight(),
                t.getAssignedWaiter() != null ? t.getAssignedWaiter().getId() : null,
                t.getAssignedWaiter() != null ? t.getAssignedWaiter().getUser().getFullName() : "Atanmadı",
                t.getMergedParentTableId(), t.getQrCodeKey(),
                active != null ? active.getId() : null,
                active != null ? active.getGuestCount() : null,
                active != null ? active.getOpenedAt() : null,
                occupiedMin, activeOrders.size(), billTotal, resInfo, t.isActive()
        );
    }
}
