package com.lume.backend.controller;

import com.lume.backend.entity.RestaurantTable;
import com.lume.backend.repository.RestaurantTableRepository;
import com.lume.backend.repository.TableSessionRepository;
import com.lume.backend.service.MenuService;
import com.lume.common.dto.MenuDtos.CategoryDto;
import com.lume.common.dto.MenuDtos.ProductDto;
import com.lume.common.utility.TurkishFormatters;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.HtmlUtils;

import java.util.List;

/**
 * Telefonla masa QR kodu okutulduğunda kullanılan YARDIMCI mobil menü modülü.
 * Ana uygulama kesinlikle JavaFX masaüstü uygulamasıdır.
 * Bu ekran yalnızca ilgili masanın dijital menüsünü salt okunur gösterir;
 * başka müşterilerin sipariş veya kişisel verilerine erişim vermez.
 */
@RestController
@RequestMapping("/qr")
public class QrCompanionWebController {

    private final RestaurantTableRepository tableRepository;
    private final TableSessionRepository sessionRepository;
    private final MenuService menuService;

    public QrCompanionWebController(
            RestaurantTableRepository tableRepository,
            TableSessionRepository sessionRepository,
            MenuService menuService
    ) {
        this.tableRepository = tableRepository;
        this.sessionRepository = sessionRepository;
        this.menuService = menuService;
    }

    @GetMapping(value = "/table/{qrKey}", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> mobileMenuForTable(
            @PathVariable String qrKey,
            @RequestParam(required = false) String session
    ) {
        RestaurantTable table = tableRepository.findByQrCodeKey(qrKey).orElse(null);
        if (table == null) {
            return ResponseEntity.status(404).body("<html><body style='font-family:sans-serif;padding:24px'><h2>Geçersiz QR Kod</h2><p>Masa kaydı bulunamadı.</p></body></html>");
        }

        boolean sessionVerified = session != null && sessionRepository
                .findFirstByTableIdAndStatusOrderByOpenedAtDesc(table.getId(), "OPEN")
                .map(s -> s.getSessionToken().equals(session))
                .orElse(false);

        List<CategoryDto> categories = menuService.listCategories(false);
        List<ProductDto> products = menuService.searchProducts(null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null);

        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html lang='tr'><head><meta charset='UTF-8'>")
                .append("<meta name='viewport' content='width=device-width,initial-scale=1'>")
                .append("<title>Lumé Restaurant – Masa ").append(HtmlUtils.htmlEscape(table.getTableCode())).append("</title>")
                .append("<style>")
                .append("body{margin:0;background:#F5F0E6;color:#232323;font-family:Segoe UI,sans-serif;}")
                .append("header{background:#34483D;color:#F5F0E6;padding:22px 16px;text-align:center;border-bottom:3px solid #C5A46D;}")
                .append("header h1{margin:0;color:#C5A46D;letter-spacing:2px;font-family:Georgia,serif;}")
                .append(".badge{display:inline-block;margin-top:8px;padding:4px 12px;border-radius:20px;background:#232323;color:#C5A46D;font-size:13px;}")
                .append(".sec{max-width:780px;margin:18px auto;padding:0 14px;}")
                .append(".cat{margin-top:24px;border-bottom:2px solid #C5A46D;padding-bottom:6px;color:#34483D;}")
                .append(".card{background:#fff;border-radius:12px;padding:14px;margin:10px 0;box-shadow:0 2px 8px rgba(0,0,0,.06);display:flex;justify-content:space-between;gap:12px;}")
                .append(".price{color:#34483D;font-weight:700;white-space:nowrap;font-size:15px;}")
                .append(".desc{font-size:13px;color:#555;margin:4px 0 0;}")
                .append(".note{font-size:12px;color:#777;text-align:center;padding:16px;}")
                .append("</style></head><body>")
                .append("<header><h1>LUMÉ RESTAURANT</h1><div>A Taste of Elegance</div>")
                .append("<div class='badge'>")
                .append(HtmlUtils.htmlEscape(table.getSection().getName()))
                .append(" • Masa ").append(HtmlUtils.htmlEscape(table.getTableCode()))
                .append(sessionVerified ? " • Aktif Masa Oturumu Doğrulandı" : " • Dijital Menü Önizleme")
                .append("</div></header><div class='sec'>");

        for (CategoryDto cat : categories) {
            List<ProductDto> catItems = products.stream().filter(p -> p.categoryId().equals(cat.id()) && p.available()).toList();
            if (catItems.isEmpty()) continue;
            html.append("<h2 class='cat'>").append(HtmlUtils.htmlEscape(cat.name())).append("</h2>");
            for (ProductDto p : catItems) {
                html.append("<div class='card'><div><strong>").append(HtmlUtils.htmlEscape(p.name())).append("</strong>")
                        .append("<p class='desc'>").append(HtmlUtils.htmlEscape(p.description())).append("</p></div>")
                        .append("<div class='price'>").append(HtmlUtils.htmlEscape(TurkishFormatters.formatCurrency(p.price()))).append("</div></div>");
            }
        }
        html.append("</div><div class='note'>Sipariş ve garson çağırma işlemleri için Lumé Restaurant masaüstü uygulamasını veya servis personelini kullanabilirsiniz.</div></body></html>");
        return ResponseEntity.ok(html.toString());
    }
}
