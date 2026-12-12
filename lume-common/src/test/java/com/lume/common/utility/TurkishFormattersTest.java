package com.lume.common.utility;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class TurkishFormattersTest {

    @Test
    void formatsTurkishCurrencyAndRatingsCorrectly() {
        assertEquals("1.650,00 TL", TurkishFormatters.formatCurrency(new BigDecimal("1650")));
        assertEquals("390,00 TL", TurkishFormatters.formatCurrency(new BigDecimal("390.0")));
        assertEquals("Çok kötü", TurkishFormatters.ratingLabel(1));
        assertEquals("Mükemmel", TurkishFormatters.ratingLabel(5));
        assertEquals(new BigDecimal("0.00"), TurkishFormatters.nonNegative(new BigDecimal("-42.5")));
    }
}
