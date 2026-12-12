package com.lume.desktop.service;

import com.lume.common.dto.MenuDtos.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class SessionContextAndCartTest {

    @Test
    void calculatesSignatureBurgerWithExtrasAndOptionsUsingBigDecimal() {
        ProductDto burger = new ProductDto(1L, 7L, "Burgerler", "BRG-05", "Lumé Signature Burger",
                "desc", "ing", new BigDecimal("390.00"), 16, true, true, false, true,
                false, false, false, "İmza", 4.9, 12, 50, "/images/menu/brg_05.png", false,
                List.of(), List.of(), List.of());
        ProductOptionDto onionRings = new ProductOptionDto(1L, "Yan Ürün", "Soğan halkası", new BigDecimal("15.00"), true);
        ProductExtraDto cheddar = new ProductExtraDto(1L, "Ekstra cheddar", new BigDecimal("35.00"), null, BigDecimal.ONE, true);
        ProductExtraDto sauce = new ProductExtraDto(2L, "Özel sos", new BigDecimal("20.00"), null, BigDecimal.ONE, true);

        SessionContext ctx = new SessionContext("http://localhost:8085");
        ctx.getCart().add(new SessionContext.CartLine(burger, null, 2, onionRings, List.of(cheddar, sauce), "Sos ayrı"));

        // (390 + 15 + 35 + 20) * 2 = 920.00 TL
        assertEquals(0, new BigDecimal("920.00").compareTo(ctx.getCartSubtotal()));
    }
}
